#!/usr/bin/env node
// Measures the frozen oracle build with hard process and page timeouts.
import { chromium } from '@playwright/test';
import { spawnSync } from 'node:child_process';
import crypto from 'node:crypto';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';

const DEFAULTS = {
  oracle: '/home/e/repos/trident-oracle/minecraft-web-161a3d67.html',
  out: 'bench/results/oracle-baseline.json',
  screenshot: 'bench/results/oracle-title.png',
  repeats: 3,
  timeoutSec: 150,
  sampleMs: 5000,
  chromium: process.env.CHROMIUM_PATH || '/usr/bin/chromium',
  viewport: { width: 1280, height: 720 },
  label: 'oracle-161a3d67-local-headless-swiftshader',
};

function parseArgs(argv) {
  const opts = { ...DEFAULTS, headed: false };
  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i];
    const next = () => {
      if (i + 1 >= argv.length) throw new Error(`missing value for ${arg}`);
      return argv[++i];
    };
    if (arg === '--oracle') opts.oracle = next();
    else if (arg === '--out') opts.out = next();
    else if (arg === '--screenshot') opts.screenshot = next();
    else if (arg === '--repeats') opts.repeats = Number(next());
    else if (arg === '--timeout') opts.timeoutSec = Number(next());
    else if (arg === '--sample-ms') opts.sampleMs = Number(next());
    else if (arg === '--chromium') opts.chromium = next();
    else if (arg === '--label') opts.label = next();
    else if (arg === '--headed') opts.headed = true;
    else if (arg === '--no-screenshot') opts.screenshot = null;
    else if (arg === '--help' || arg === '-h') {
      console.log('usage: node scripts/bench/oracle-bench.mjs [--oracle path] [--out path] [--repeats n] [--timeout sec] [--sample-ms ms] [--chromium path] [--label text] [--headed] [--no-screenshot]');
      process.exit(0);
    } else throw new Error(`unknown argument: ${arg}`);
  }
  if (!Number.isFinite(opts.repeats) || opts.repeats < 1) throw new Error('--repeats must be >= 1');
  if (!Number.isFinite(opts.timeoutSec) || opts.timeoutSec < 10) throw new Error('--timeout must be >= 10');
  if (!Number.isFinite(opts.sampleMs) || opts.sampleMs < 500) throw new Error('--sample-ms must be >= 500');
  return opts;
}

function sha256File(file) {
  return crypto.createHash('sha256').update(fs.readFileSync(file)).digest('hex');
}

function chromiumVersion(exe) {
  const res = spawnSync(exe, ['--version'], { encoding: 'utf8', timeout: 5000 });
  return (res.stdout || res.stderr || '').trim() || null;
}

function stats(values) {
  const v = values.filter((x) => Number.isFinite(x)).sort((a, b) => a - b);
  if (!v.length) return null;
  const at = (p) => v[Math.min(v.length - 1, Math.max(0, Math.floor((v.length - 1) * p)))];
  return {
    n: v.length,
    min: v[0],
    median: v.length % 2 ? v[(v.length - 1) / 2] : (v[v.length / 2 - 1] + v[v.length / 2]) / 2,
    max: v[v.length - 1],
    p95: at(0.95),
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
      LayoutCount: metrics.LayoutCount ?? null,
      TaskDuration: metrics.TaskDuration ?? null,
      ScriptDuration: metrics.ScriptDuration ?? null,
    };
  } catch (err) {
    out.metricsError = String(err);
  }
  try {
    const heap = await cdp.send('Runtime.getHeapUsage');
    out.runtimeHeap = {
      usedSize: heap.usedSize,
      totalSize: heap.totalSize,
      embedderHeapUsedSize: heap.embedderHeapUsedSize ?? null,
      backingStorageSize: heap.backingStorageSize ?? null,
    };
  } catch (err) {
    out.heapError = String(err);
  }
  try {
    out.performanceMemory = await page.evaluate(() => {
      const m = performance.memory;
      return m ? { usedJSHeapSize: m.usedJSHeapSize, totalJSHeapSize: m.totalJSHeapSize, jsHeapSizeLimit: m.jsHeapSizeLimit } : null;
    });
  } catch (err) {
    out.performanceMemoryError = String(err);
  }
  out.process = readProcessTreeRss(profileDir);
  return out;
}

function pageInfoScript() {
  const c = document.querySelector('canvas');
  const loading = document.getElementById('loading_screen');
  let loadingVisible = false;
  if (loading) {
    const style = getComputedStyle(loading);
    loadingVisible = style.display !== 'none' && style.visibility !== 'hidden' && loading.offsetParent !== null;
  }
  return {
    gameReady: window.__eaglerGameReady === true,
    menuReady: window.__eaglerMenuReady === true,
    worldReady: window.__eaglerWorldReady === true,
    terrainReady: window.__eaglerTerrainReady === true,
    liteMode: window.__eaglerLiteModeActive === true,
    title: document.title,
    readyState: document.readyState,
    loadingVisible,
    canvas: c ? { width: c.width, height: c.height } : null,
  };
}

function sleep(ms) {
  return new Promise((r) => setTimeout(r, ms));
}

async function runOnce(opts, runIndex, browserInfo) {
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
    menuReadyMs: null,
    gameReadyMs: null,
    firstFrameReadyMs: null,
    navigation: null,
    ready: null,
    canvasSample: null,
    frameSample: null,
    memory: {},
    consoleErrors: [],
    pageErrors: [],
    bootMarkers: [],
    screenshot: shotPath,
    error: null,
    totalMs: null,
  };
  let context = null;
  let cdp = null;
  let watchdog = null;
  let timedOut = false;

  const deadline = Date.now() + opts.timeoutSec * 1000;
  const timeoutPromise = new Promise((_, reject) => {
    watchdog = setTimeout(() => {
      timedOut = true;
      reject(new Error(`run timeout after ${opts.timeoutSec}s`));
    }, opts.timeoutSec * 1000);
  });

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
        '--autoplay-policy=no-user-gesture-required',
      ],
    });
    const page = context.pages()[0] ?? (await context.newPage());
    cdp = await context.newCDPSession(page);
    await cdp.send('Performance.enable');

    page.on('console', (msg) => {
      const text = msg.text();
      const elapsed = Date.now() - runStart;
      if (msg.type() === 'error') {
        if (result.consoleErrors.length < 25) result.consoleErrors.push({ atMs: elapsed, text: text.slice(0, 600) });
      } else if (/web boot OK|eagler-titleprobe|eagler-gzip-selftest|resources loaded|fatal|crash/i.test(text)) {
        if (result.bootMarkers.length < 60) result.bootMarkers.push({ atMs: elapsed, type: msg.type(), text: text.slice(0, 400) });
      }
    });
    page.on('pageerror', (err) => {
      if (result.pageErrors.length < 25) {
        result.pageErrors.push({ atMs: Date.now() - runStart, text: String(err && err.stack ? err.stack : err).slice(0, 800) });
      }
    });

    await page.addInitScript(() => {
      window.__tridentBench = { pageErrors: [] };
      window.addEventListener('error', (e) => {
        if (window.__tridentBench.pageErrors.length < 50) window.__tridentBench.pageErrors.push(String(e.message || e.error || e));
      });
    });

    const navStart = Date.now();
    try {
      await page.goto('file://' + path.resolve(opts.oracle), { waitUntil: 'load', timeout: Math.max(5000, deadline - Date.now()) });
      result.loadMs = Date.now() - navStart;
    } catch (err) {
      result.loadError = String(err).slice(0, 600);
      result.loadMs = Date.now() - navStart;
    }
    try {
      result.navigation = await page.evaluate(() => {
        const e = performance.getEntriesByType('navigation')[0];
        if (!e) return null;
        return {
          domContentLoadedMs: e.domContentLoadedEventEnd,
          loadEventMs: e.loadEventEnd,
          responseEndMs: e.responseEnd ? e.responseEnd - e.startTime : null,
          transferSize: e.transferSize ?? null,
          encodedBodySize: e.encodedBodySize ?? null,
          decodedBodySize: e.decodedBodySize ?? null,
        };
      });
    } catch {}
    result.memory.afterLoad = await collectMemory(page, cdp, profileDir);

    let lastInfo = null;
    while (Date.now() < deadline) {
      try {
        lastInfo = await page.evaluate(pageInfoScript);
      } catch (err) {
        lastInfo = { error: String(err).slice(0, 300) };
      }
      const elapsed = Date.now() - runStart;
      if (lastInfo && lastInfo.menuReady && result.menuReadyMs == null) result.menuReadyMs = elapsed;
      if (lastInfo && lastInfo.gameReady && result.gameReadyMs == null) result.gameReadyMs = elapsed;
      if (lastInfo && lastInfo.menuReady && lastInfo.gameReady) {
        result.firstFrameReadyMs = Math.max(result.menuReadyMs, result.gameReadyMs);
        break;
      }
      await sleep(150);
    }
    result.ready = lastInfo;
    if (result.menuReadyMs == null && lastInfo && lastInfo.menuReady) result.menuReadyMs = Date.now() - runStart;
    if (result.gameReadyMs == null && lastInfo && lastInfo.gameReady) result.gameReadyMs = Date.now() - runStart;
    if (result.firstFrameReadyMs == null && (result.menuReadyMs != null || result.gameReadyMs != null)) {
      result.firstFrameReadyMs = Math.max(result.menuReadyMs ?? 0, result.gameReadyMs ?? 0);
    }
    result.memory.ready = await collectMemory(page, cdp, profileDir);

    try {
      result.canvasSample = await page.evaluate(() => new Promise((resolve) => {
        const c = document.querySelector('canvas');
        if (!c) return resolve({ error: 'no canvas' });
        requestAnimationFrame(() => {
          try {
            const gl = c.getContext('webgl2') || c.getContext('webgl');
            if (!gl) return resolve({ error: 'no webgl context' });
            gl.bindFramebuffer(gl.READ_FRAMEBUFFER, null);
            const center = new Uint8Array(4);
            const corner = new Uint8Array(4);
            gl.readPixels(Math.max(0, c.width >> 1), Math.max(0, c.height >> 1), 1, 1, gl.RGBA, gl.UNSIGNED_BYTE, center);
            gl.readPixels(2, 2, 1, 1, gl.RGBA, gl.UNSIGNED_BYTE, corner);
            resolve({ width: c.width, height: c.height, center: Array.from(center), corner: Array.from(corner) });
          } catch (err) {
            resolve({ error: String(err) });
          }
        });
      }));
    } catch (err) {
      result.canvasSample = { error: String(err).slice(0, 300) };
    }

    try {
      await page.evaluate((durationMs) => {
        window.__tridentBench.frames = [];
        window.__tridentBench.sampleStart = performance.now();
        const start = performance.now();
        const frames = [];
        return new Promise((resolve) => {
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
              meanIntervalMs: intervals.length ? intervals.reduce((a, b) => a + b, 0) / intervals.length : null,
              medianIntervalMs: pct(0.5),
              p95IntervalMs: pct(0.95),
              maxIntervalMs: pct(1),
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
        });
      }, opts.sampleMs).then((sample) => {
        result.frameSample = sample;
      });
    } catch (err) {
      result.frameSample = { error: String(err).slice(0, 300) };
    }
    result.memory.afterSample = await collectMemory(page, cdp, profileDir);

    if (shotPath) {
      try {
        fs.mkdirSync(path.dirname(shotPath), { recursive: true });
        await page.screenshot({ path: shotPath, timeout: 15000 });
      } catch (err) {
        result.screenshotError = String(err).slice(0, 300);
      }
    }
    result.ok = true;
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
        try { if (context?.browser()) await context.browser().close(); } catch {}
      })(),
      sleep(8000),
    ]);
    spawnSync('pkill', ['-f', profileDir], { stdio: 'ignore', timeout: 3000 });
    try { fs.rmSync(profileDir, { recursive: true, force: true, maxRetries: 2 }); } catch {}
  }
  result.totalMs = Date.now() - runStart;
  result.browserInfo = browserInfo;
  return result;
}

function summarize(runs) {
  const good = runs.filter((r) => r.ok && !r.timedOut);
  const pick = (fn) => stats(good.map(fn).filter((x) => Number.isFinite(x)));
  return {
    runs: runs.length,
    ok: good.length,
    loadMs: pick((r) => r.loadMs),
    menuReadyMs: pick((r) => r.menuReadyMs),
    gameReadyMs: pick((r) => r.gameReadyMs),
    firstFrameReadyMs: pick((r) => r.firstFrameReadyMs),
    fps: pick((r) => r.frameSample?.fps),
    medianFrameMs: pick((r) => r.frameSample?.medianIntervalMs),
    p95FrameMs: pick((r) => r.frameSample?.p95IntervalMs),
    titleJsHeapUsedBytes: pick((r) => r.memory?.ready?.runtimeHeap?.usedSize ?? r.memory?.ready?.metrics?.JSHeapUsedSize),
    titleProcessRssBytes: pick((r) => r.memory?.ready?.process?.rssBytes),
    afterSampleJsHeapUsedBytes: pick((r) => r.memory?.afterSample?.runtimeHeap?.usedSize ?? r.memory?.afterSample?.metrics?.JSHeapUsedSize),
    afterSampleProcessRssBytes: pick((r) => r.memory?.afterSample?.process?.rssBytes),
  };
}

async function main() {
  const opts = parseArgs(process.argv.slice(2));
  const oracle = path.resolve(opts.oracle);
  if (!fs.existsSync(oracle)) throw new Error(`oracle not found: ${oracle}`);
  const outPath = path.resolve(opts.out);
  if (opts.screenshot) fs.mkdirSync(path.dirname(path.resolve(opts.screenshot)), { recursive: true });
  fs.mkdirSync(path.dirname(outPath), { recursive: true });

  const browserInfo = {
    chromium: opts.chromium,
    version: chromiumVersion(opts.chromium),
    headless: !opts.headed,
    args: ['--no-sandbox', '--disable-dev-shm-usage', '--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist', '--enable-webgl', '--autoplay-policy=no-user-gesture-required'],
  };
  const env = {
    platform: process.platform,
    arch: process.arch,
    node: process.version,
    cpu: os.cpus()[0]?.model ?? null,
    cores: os.cpus().length,
    totalMemBytes: os.totalmem(),
    loadavgAtStart: os.loadavg(),
    timestamp: new Date().toISOString(),
    hostname: os.hostname(),
  };
  const result = {
    format: 'trident-oracle-bench-v1',
    label: opts.label,
    environment: env,
    browser: browserInfo,
    oracle: {
      path: oracle,
      bytes: fs.statSync(oracle).size,
      sha256: sha256File(oracle),
    },
    options: {
      repeats: opts.repeats,
      timeoutSec: opts.timeoutSec,
      sampleMs: opts.sampleMs,
      viewport: opts.viewport,
    },
    runs: [],
    summary: null,
  };

  for (let i = 0; i < opts.repeats; i++) {
    console.error(`[oracle-bench] run ${i + 1}/${opts.repeats} start`);
    const run = await runOnce(opts, i, browserInfo);
    result.runs.push(run);
    console.error(`[oracle-bench] run ${i + 1}/${opts.repeats} ${run.ok ? 'ok' : 'failed'} total=${run.totalMs}ms load=${run.loadMs ?? '-'}ms menu=${run.menuReadyMs ?? '-'}ms game=${run.gameReadyMs ?? '-'}ms fps=${run.frameSample?.fps?.toFixed?.(1) ?? '-'}`);
  }
  result.summary = summarize(result.runs);
  fs.writeFileSync(outPath, JSON.stringify(result, null, 2) + '\n');
  console.log(JSON.stringify({ out: outPath, summary: result.summary }, null, 2));
}

main().catch((err) => {
  console.error(err && err.stack ? err.stack : String(err));
  process.exit(1);
});
