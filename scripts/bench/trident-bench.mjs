#!/usr/bin/env node
// Measures the built Trident web client on a local HTTP server.
import { chromium } from '@playwright/test';
import { spawnSync } from 'node:child_process';
import { createServer } from 'node:http';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import zlib from 'node:zlib';

const DEFAULTS = {
  dir: 'web/build/web',
  out: 'bench/results/trident-baseline.json',
  screenshot: 'bench/results/trident-title.png',
  repeats: 1,
  timeoutSec: 180,
  sampleMs: 5000,
  chromium: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
  viewport: { width: 1280, height: 720 },
  label: 'trident-local-headless-swiftshader',
  compress: true,
};

function parseArgs(argv) {
  const opts = { ...DEFAULTS, headed: false };
  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i];
    const next = () => {
      if (i + 1 >= argv.length) throw new Error(`missing value for ${arg}`);
      return argv[++i];
    };
    if (arg === '--dir') opts.dir = next();
    else if (arg === '--out') opts.out = next();
    else if (arg === '--screenshot') opts.screenshot = next();
    else if (arg === '--repeats') opts.repeats = Number(next());
    else if (arg === '--timeout') opts.timeoutSec = Number(next());
    else if (arg === '--sample-ms') opts.sampleMs = Number(next());
    else if (arg === '--chromium') opts.chromium = next();
    else if (arg === '--label') opts.label = next();
    else if (arg === '--headed') opts.headed = true;
    else if (arg === '--no-screenshot') opts.screenshot = null;
    else if (arg === '--no-compress') opts.compress = false;
    else if (arg === '--help' || arg === '-h') {
      console.log('usage: node scripts/bench/trident-bench.mjs [--dir path] [--out path] [--repeats n] [--timeout sec] [--sample-ms ms] [--chromium path] [--label text] [--headed] [--no-screenshot] [--no-compress]');
      process.exit(0);
    } else throw new Error(`unknown argument: ${arg}`);
  }
  if (!Number.isFinite(opts.repeats) || opts.repeats < 1) throw new Error('--repeats must be >= 1');
  if (!Number.isFinite(opts.timeoutSec) || opts.timeoutSec < 10) throw new Error('--timeout must be >= 10');
  if (!Number.isFinite(opts.sampleMs) || opts.sampleMs < 500) throw new Error('--sample-ms must be >= 500');
  return opts;
}

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.wasm': 'application/wasm',
  '.json': 'application/json',
  '.css': 'text/css; charset=utf-8',
  '.gz': 'application/gzip',
};

function compressible(ext) {
  return ext === '.html' || ext === '.js' || ext === '.wasm' || ext === '.json' || ext === '.css';
}

function startServer(root, compress) {
  const rootAbs = path.resolve(root);
  const gzipCache = new Map();
  const requests = [];
  const server = createServer((req, res) => {
    const pathname = decodeURIComponent(new URL(req.url, 'http://127.0.0.1').pathname);
    const rel = pathname === '/' ? 'index.html' : pathname.slice(1);
    const file = path.resolve(rootAbs, rel);
    if (!file.startsWith(rootAbs) || !fs.existsSync(file) || fs.statSync(file).isDirectory()) {
      res.writeHead(404).end('not found');
      requests.push({ path: pathname, status: 404, wireBytes: 0, bodyBytes: 0, encoding: null });
      return;
    }
    const ext = path.extname(file).toLowerCase();
    const raw = fs.readFileSync(file);
    let body = raw;
    let encoding = null;
    if (compress && compressible(ext) && /\bgzip\b/.test(req.headers['accept-encoding'] || '')) {
      body = gzipCache.get(file);
      if (!body) {
        body = zlib.gzipSync(raw, { level: 6 });
        gzipCache.set(file, body);
      }
      encoding = 'gzip';
    }
    const headers = { 'content-type': MIME[ext] || 'application/octet-stream', 'content-length': body.length };
    if (encoding) headers['content-encoding'] = encoding;
    res.writeHead(200, headers);
    res.end(body);
    requests.push({ path: pathname, status: 200, wireBytes: body.length, bodyBytes: raw.length, encoding });
  });
  return { server, requests };
}

function stats(values) {
  const v = values.filter((x) => Number.isFinite(x)).sort((a, b) => a - b);
  if (!v.length) return null;
  return {
    n: v.length,
    min: v[0],
    median: v.length % 2 ? v[(v.length - 1) / 2] : (v[v.length / 2 - 1] + v[v.length / 2]) / 2,
    max: v[v.length - 1],
  };
}

function readProcessTreeRss(profileDir) {
  try {
    const names = fs.readdirSync('/proc').filter((n) => /^\d+$/.test(n));
    const info = new Map();
    for (const name of names) {
      try {
        const cmd = fs.readFileSync(`/proc/${name}/cmdline`, 'utf8').replace(/\0/g, ' ');
        const stat = fs.readFileSync(`/proc/${name}/stat`, 'utf8');
        const close = stat.lastIndexOf(')');
        const rest = stat.slice(close + 2).trim().split(/\s+/);
        const ppid = Number(rest[1]);
        let rss = 0;
        try {
          const status = fs.readFileSync(`/proc/${name}/status`, 'utf8');
          const m = status.match(/^VmRSS:\s+(\d+)\s+kB/m);
          if (m) rss = Number(m[1]) * 1024;
        } catch {}
        info.set(Number(name), { cmd, ppid, rss });
      } catch {}
    }
    const roots = [];
    for (const [pid, p] of info) if (p.cmd.includes(profileDir)) roots.push(pid);
    const wanted = new Set(roots);
    let changed = true;
    while (changed) {
      changed = false;
      for (const [pid, p] of info) {
        if (!wanted.has(pid) && wanted.has(p.ppid)) {
          wanted.add(pid);
          changed = true;
        }
      }
    }
    let bytes = 0;
    for (const pid of wanted) bytes += info.get(pid).rss || 0;
    return { processes: wanted.size, rssBytes: bytes };
  } catch {
    return { processes: 0, rssBytes: null };
  }
}

async function collectMemory(page, cdp, profileDir) {
  const out = {};
  try {
    const perf = await cdp.send('Performance.getMetrics');
    const metrics = Object.fromEntries(perf.metrics.map((m) => [m.name, m.value]));
    out.metrics = {
      JSHeapUsedSize: metrics.JSHeapUsedSize ?? null,
      JSHeapTotalSize: metrics.JSHeapTotalSize ?? null,
      Documents: metrics.Documents ?? null,
      Nodes: metrics.Nodes ?? null,
      Frames: metrics.Frames ?? null,
      TaskDuration: metrics.TaskDuration ?? null,
      ScriptDuration: metrics.ScriptDuration ?? null,
    };
  } catch (err) {
    out.metricsError = String(err);
  }
  try {
    const heap = await cdp.send('Runtime.getHeapUsage');
    out.runtimeHeap = { usedSize: heap.usedSize, totalSize: heap.totalSize };
  } catch (err) {
    out.heapError = String(err);
  }
  try {
    out.hardwareConcurrency = await page.evaluate(() => navigator.hardwareConcurrency);
  } catch {}
  out.process = readProcessTreeRss(profileDir);
  return out;
}

function sleep(ms) {
  return new Promise((r) => setTimeout(r, ms));
}

async function runOnce(opts, runIndex, rootAbs, server, requests) {
  const runStart = Date.now();
  const profileDir = fs.mkdtempSync(path.join(os.tmpdir(), 'trident-bench-'));
  const shotPath = opts.screenshot
    ? path.resolve(opts.screenshot).replace(/(\.[a-z0-9]+)?$/i, runIndex === 0 ? '$1' : `-run${runIndex + 1}$1`)
    : null;
  const result = {
    run: runIndex + 1,
    startedAt: new Date().toISOString(),
    ok: false,
    timedOut: false,
    loadMs: null,
    readyMs: null,
    titleReadyMs: null,
    titleReadyAtMs: null,
    status: null,
    navigation: null,
    frameSample: null,
    memory: {},
    consoleErrors: [],
    pageErrors: [],
    screenshot: shotPath,
    error: null,
    totalMs: null,
  };
  let context = null;
  let cdp = null;
  let timedOut = false;
  const deadline = runStart + opts.timeoutSec * 1000;
  let watchdog = null;
  const timeoutPromise = new Promise((_, reject) => {
    watchdog = setTimeout(() => {
      timedOut = true;
      reject(new Error(`run timeout after ${opts.timeoutSec}s`));
    }, opts.timeoutSec * 1000);
  });
  const requestStart = requests.length;

  const work = (async () => {
    context = await chromium.launchPersistentContext(profileDir, {
      executablePath: opts.chromium,
      headless: !opts.headed,
      viewport: opts.viewport,
      deviceScaleFactor: 1,
      timeout: 20000,
      args: [
        '--no-sandbox',
        '--disable-dev-shm-usage',
        '--use-gl=angle',
        '--use-angle=swiftshader',
        '--enable-unsafe-swiftshader',
        '--ignore-gpu-blocklist',
        '--enable-webgl',
      ],
    });
    const page = context.pages()[0] ?? (await context.newPage());
    cdp = await context.newCDPSession(page);
    await cdp.send('Performance.enable');
    page.on('console', (msg) => {
      if (msg.type() !== 'error') return;
      const text = msg.text();
      if (result.consoleErrors.length < 25) result.consoleErrors.push({ atMs: Date.now() - runStart, text: text.slice(0, 600) });
    });
    page.on('pageerror', (err) => {
      if (result.pageErrors.length < 25) result.pageErrors.push({ atMs: Date.now() - runStart, text: String(err && err.stack ? err.stack : err).slice(0, 800) });
    });

    const navStart = Date.now();
    await page.goto(`http://127.0.0.1:${opts.port}/index.html`, { waitUntil: 'domcontentloaded', timeout: 30000 });
    result.loadMs = Date.now() - navStart;
    result.navigation = await page.evaluate(() => {
      const e = performance.getEntriesByType('navigation')[0];
      if (!e) return null;
      return {
        domContentLoadedMs: e.domContentLoadedEventEnd,
        loadEventMs: e.loadEventEnd,
        responseEndMs: e.responseEnd ? e.responseEnd - e.startTime : null,
      };
    });
    try {
      await page.waitForFunction(() => {
        const s = window.__tridentStatus;
        return s && (s.titleReady === 'true' || s.error);
      }, null, { timeout: Math.max(1000, deadline - Date.now()) });
    } catch (err) {
      if (timedOut) throw err;
      result.waitError = String(err).slice(0, 400);
    }
    result.readyMs = Date.now() - runStart;
    const status = await page.evaluate(() => ({
      status: window.__tridentStatus,
      nowMs: performance.now(),
    }));
    result.status = status.status;
    result.titleReadyAtMs = status.nowMs;
    if (status.status && status.status.titleReady === 'true') {
      result.titleReadyMs = status.status.titleReadyAt != null ? status.status.titleReadyAt : status.nowMs;
    }
    result.memory.title = await collectMemory(page, cdp, profileDir);

    result.frameSample = await page.evaluate((durationMs) => new Promise((resolve) => {
      const frames = [];
      const start = performance.now();
      let done = false;
      const finish = () => {
        if (done) return;
        done = true;
        const end = performance.now();
        const intervals = [];
        for (let i = 1; i < frames.length; i++) intervals.push(frames[i] - frames[i - 1]);
        intervals.sort((a, b) => a - b);
        const pct = (p) => intervals.length ? intervals[Math.min(intervals.length - 1, Math.max(0, Math.floor((intervals.length - 1) * p)))] : null;
        resolve({
          frames: frames.length,
          windowMs: end - start,
          fps: frames.length > 1 ? ((frames.length - 1) * 1000) / (frames[frames.length - 1] - frames[0]) : 0,
          medianIntervalMs: pct(0.5),
          p95IntervalMs: pct(0.95),
        });
      };
      const safety = setTimeout(finish, durationMs + 1500);
      const step = (t) => {
        frames.push(t);
        if (performance.now() - start >= durationMs) {
          clearTimeout(safety);
          finish();
        } else requestAnimationFrame(step);
      };
      requestAnimationFrame(step);
    }), opts.sampleMs);
    result.memory.afterSample = await collectMemory(page, cdp, profileDir);

    if (shotPath) {
      try {
        fs.mkdirSync(path.dirname(shotPath), { recursive: true });
        await page.screenshot({ path: shotPath, timeout: 30000 });
      } catch (err) {
        result.screenshotError = String(err).slice(0, 300);
      }
    }
    result.ok = result.status && result.status.titleReady === 'true';
  })();

  try {
    await Promise.race([work, timeoutPromise]);
  } catch (err) {
    result.error = String(err && err.message ? err.message : err).slice(0, 800);
    if (timedOut) result.timedOut = true;
  } finally {
    if (watchdog) clearTimeout(watchdog);
    await Promise.race([
      (async () => {
        try { if (context) await context.close(); } catch {}
      })(),
      sleep(8000),
    ]);
    spawnSync('pkill', ['-f', profileDir], { stdio: 'ignore', timeout: 3000 });
    try { fs.rmSync(profileDir, { recursive: true, force: true, maxRetries: 2 }); } catch {}
  }
  result.requests = requests.slice(requestStart);
  result.transfer = {
    requests: result.requests.length,
    wireBytes: result.requests.reduce((a, r) => a + r.wireBytes, 0),
    bodyBytes: result.requests.reduce((a, r) => a + r.bodyBytes, 0),
  };
  result.totalMs = Date.now() - runStart;
  return result;
}

async function main() {
  const opts = parseArgs(process.argv.slice(2));
  const rootAbs = path.resolve(opts.dir);
  if (!fs.existsSync(path.join(rootAbs, 'index.html'))) throw new Error(`index.html not found under ${rootAbs}`);
  const outPath = path.resolve(opts.out);
  fs.mkdirSync(path.dirname(outPath), { recursive: true });
  const { server, requests } = startServer(rootAbs, opts.compress);
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  opts.port = server.address().port;
  const browserVersion = spawnSync(opts.chromium, ['--version'], { encoding: 'utf8', timeout: 5000 });
  const result = {
    format: 'trident-bench-v1',
    label: opts.label,
    environment: {
      platform: process.platform,
      arch: process.arch,
      node: process.version,
      cpu: os.cpus()[0]?.model ?? null,
      cores: os.cpus().length,
      totalMemBytes: os.totalmem(),
      loadavgAtStart: os.loadavg(),
      timestamp: new Date().toISOString(),
    },
    browser: {
      chromium: opts.chromium,
      version: (browserVersion.stdout || browserVersion.stderr || '').trim() || null,
      headless: !opts.headed,
    },
    build: {
      dir: rootAbs,
      bytes: fs.readdirSync(rootAbs, { recursive: true })
        .map((rel) => path.join(rootAbs, String(rel)))
        .filter((file) => fs.statSync(file).isFile())
        .reduce((sum, file) => sum + fs.statSync(file).size, 0),
    },
    options: {
      repeats: opts.repeats,
      timeoutSec: opts.timeoutSec,
      sampleMs: opts.sampleMs,
      viewport: opts.viewport,
      compress: opts.compress,
    },
    runs: [],
    summary: null,
  };
  try {
    for (let i = 0; i < opts.repeats; i++) {
      console.error(`[trident-bench] run ${i + 1}/${opts.repeats} start`);
      const run = await runOnce(opts, i, rootAbs, server, requests);
      result.runs.push(run);
      console.error(`[trident-bench] run ${i + 1}/${opts.repeats} ${run.ok ? 'ok' : 'failed'} total=${run.totalMs}ms ready=${run.readyMs ?? '-'}ms title=${run.titleReadyMs ?? '-'}ms fps=${run.frameSample?.fps?.toFixed?.(1) ?? '-'} wire=${run.transfer.wireBytes}`);
    }
  } finally {
    server.close();
  }
  const good = result.runs.filter((r) => r.ok);
  const pick = (fn) => stats(good.map(fn));
  result.summary = {
    runs: result.runs.length,
    ok: good.length,
    readyMs: pick((r) => r.readyMs),
    titleReadyMs: pick((r) => r.titleReadyMs),
    fps: pick((r) => r.frameSample?.fps),
    titleJsHeapUsedBytes: pick((r) => r.memory?.title?.runtimeHeap?.usedSize),
    titleProcessRssBytes: pick((r) => r.memory?.title?.process?.rssBytes),
    transferWireBytes: pick((r) => r.transfer?.wireBytes),
  };
  fs.writeFileSync(outPath, JSON.stringify(result, null, 2) + '\n');
  console.log(JSON.stringify({ out: outPath, summary: result.summary }, null, 2));
}

main().catch((err) => {
  console.error(err && err.stack ? err.stack : String(err));
  process.exit(1);
});
