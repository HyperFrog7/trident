#!/usr/bin/env node
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { gzipSync } from "node:zlib";

const root = resolve(dirname(new URL(import.meta.url).pathname), "..");
const webDir = resolve(process.argv[2] || process.env.TRIDENT_WEB_DIR || resolve(root, "web", "build", "web"));
const outPath = resolve(process.argv[3] || resolve(root, "build", "minecraft-singlefile.html"));

function read(name) {
	const path = resolve(webDir, name);
	if (!existsSync(path)) {
		throw new Error(`missing input ${path}`);
	}
	return readFileSync(path);
}

function script(source) {
	return String(source).replace(/<\/script/gi, "<\\/script");
}

const index = read("index.html").toString("utf8");
const packSource = read("trident-pack.js").toString("utf8");
const inputSource = read("trident-input.js").toString("utf8");
const runtimeSource = read("wasm-gc/trident.wasm-runtime.js").toString("utf8");
if (!index.includes('TeaVM.wasmGC.load("wasm-gc/trident.wasm"')) {
	throw new Error("unexpected web index.html boot script");
}

const titlePack = read("trident-assets.pack.gz").toString("base64");
const dataPack = read("trident-assets-data.pack.gz").toString("base64");
const wasmGzip = gzipSync(read("wasm-gc/trident.wasm"), { level: 9 }).toString("base64");

const packLoader = `(function () {
  const archives = [];
  const index = new Map();
  const packStats = {
    compressedBytes: 0,
    calls: 0,
    bytes: 0,
    base64Chars: 0,
    jsMillis: 0,
    deferredCompressedBytes: 0
  };
  window.__tridentPackDeferredReady = false;
  window.__tridentPackStats = () => packStats;

  function parseArchive(bytes, archiveIndex) {
    const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
    const magic = new TextDecoder("ascii").decode(bytes.subarray(0, 8));
    if (magic !== "TRIDPK01") {
      throw new Error("invalid resource pack magic: " + magic);
    }
    const count = view.getUint32(8, true);
    let cursor = 12;
    const decoder = new TextDecoder("utf-8");
    const entries = [];
    for (let i = 0; i < count; i++) {
      const pathLength = view.getUint16(cursor, true);
      cursor += 2;
      const path = decoder.decode(bytes.subarray(cursor, cursor + pathLength));
      cursor += pathLength;
      const offset = view.getUint32(cursor, true);
      const size = view.getUint32(cursor + 4, true);
      cursor += 8;
      entries.push([path, offset, size]);
    }
    const base = cursor;
    for (const [path, offset, size] of entries) {
      index.set(path, [archiveIndex, base + offset, size]);
    }
  }

  function decodeBase64Node(id) {
    const node = document.getElementById(id);
    if (!node) {
      throw new Error("missing embedded payload " + id);
    }
    const text = node.textContent.replace(/\\s+/g, "");
    const binary = atob(text);
    const bytes = new Uint8Array(binary.length);
    for (let i = 0; i < binary.length; i++) {
      bytes[i] = binary.charCodeAt(i);
    }
    return bytes;
  }

  async function readArchive(id) {
    const compressed = decodeBase64Node(id);
    const stream = new Blob([compressed]).stream().pipeThrough(new DecompressionStream("gzip"));
    const raw = new Uint8Array(await new Response(stream).arrayBuffer());
    return { compressedBytes: compressed.length, raw };
  }

  function toBase64(bytes, start, length) {
    let binary = "";
    const chunk = 0x8000;
    for (let i = 0; i < length; i += chunk) {
      binary += String.fromCharCode.apply(null, bytes.subarray(start + i, start + Math.min(i + chunk, length)));
    }
    return btoa(binary);
  }

  function installArchive(compressedBytes, raw, deferred) {
    const archive = { bytes: raw, base: 0 };
    parseArchive(raw, archives.length);
    archives.push(archive);
    if (deferred) {
      packStats.deferredCompressedBytes += compressedBytes;
    } else {
      packStats.compressedBytes += compressedBytes;
    }
    packStats.rawBytes = (packStats.rawBytes || 0) + raw.length;
    packStats.entries = index.size;
  }

  async function loadTitleArchive() {
    const loaded = await readArchive("trident-pack-title");
    installArchive(loaded.compressedBytes, loaded.raw, false);
    packStats.decodedAt = performance.now();
    window.__tridentPackGet = function (path) {
      const entry = index.get(path);
      if (!entry) {
        return null;
      }
      const started = performance.now();
      const encoded = toBase64(archives[entry[0]].bytes, entry[1], entry[2]);
      packStats.calls++;
      packStats.bytes += entry[2];
      packStats.base64Chars += encoded.length;
      packStats.jsMillis += performance.now() - started;
      return encoded;
    };
    window.__tridentPackHas = function (path) {
      return index.has(path);
    };
    window.__tridentPackList = function (prefix) {
      const result = [];
      for (const path of index.keys()) {
        if (path.startsWith(prefix)) {
          result.push(path);
        }
      }
      return result.join("\\n");
    };
    window.__tridentPackNamespaces = function (typeDir) {
      const prefix = typeDir + "/";
      const namespaces = new Set();
      for (const path of index.keys()) {
        if (!path.startsWith(prefix)) {
          continue;
        }
        const slash = path.indexOf("/", prefix.length);
        if (slash > prefix.length) {
          namespaces.add(path.substring(prefix.length, slash));
        }
      }
      return Array.from(namespaces).join("\\n");
    };
    return index.size;
  }

  let deferredPromise = null;
  window.tridentPackLoadDeferred = function () {
    if (deferredPromise) {
      return deferredPromise;
    }
    deferredPromise = (async () => {
      try {
        const loaded = await readArchive("trident-pack-data");
        installArchive(loaded.compressedBytes, loaded.raw, true);
        packStats.deferredReadyAt = performance.now();
        window.__tridentPackDeferredReady = true;
      } catch (error) {
        window.__tridentPackDeferredError = String(error);
        console.error(error);
      } finally {
        window.dispatchEvent(new Event("trident-pack-settled"));
      }
    })();
    return deferredPromise;
  };

  window.tridentStartPack = function () {
    window.tridentPackReady = loadTitleArchive();
    return window.tridentPackReady;
  };
  window.tridentDecodeGzipPayload = async function (id) {
    const compressed = decodeBase64Node(id);
    const stream = new Blob([compressed]).stream().pipeThrough(new DecompressionStream("gzip"));
    return new Uint8Array(await new Response(stream).arrayBuffer());
  };
})();`;

const boot = `<script>
const status = { ready: false, error: null, diagnostic: null };
window.__tridentStatus = status;
window.getTridentStatus = () => status;
status.pageStartAt = performance.now();
(async () => {
  const packReady = window.tridentStartPack().then(() => {
    status.packReadyAt = performance.now();
  });
  const wasmBytes = await window.tridentDecodeGzipPayload("trident-wasm-gz");
  status.wasmDecodedAt = performance.now();
  const teavmReady = TeaVM.wasmGC.load(wasmBytes, {
    stackDeobfuscator: { enabled: false },
    installImports(o) {
      if (o.teavmConsole) {
        let out = "";
        let err = "";
        o.teavmConsole.putcharStdout = c => {
          if (c === 10) { console.log(out); out = ""; } else { out += String.fromCharCode(c); }
        };
        o.teavmConsole.putcharStderr = c => {
          if (c === 10) { console.error(err); err = ""; } else { err += String.fromCharCode(c); }
        };
      }
    }
  });
  const [, teavm] = await Promise.all([packReady, teavmReady]);
  window.__tridentTeavm = teavm;
  status.wasmReadyAt = performance.now();
  teavm.exports.main([]);
  status.mainReturnedAt = performance.now();
  if (window.tridentInstallInput) {
    window.tridentInstallInput(teavm.exports, () => document.getElementById("trident-canvas"));
  }
  status.ready = true;
  status.readyAt = performance.now();
  let deferredPackStarted = false;
  function tick(ms) {
    if (status.firstFrameAt === undefined) {
      status.firstFrameAt = performance.now();
    }
    teavm.exports.tridentFrame(ms / 1000);
    if (!deferredPackStarted && status.titleReady === "true") {
      deferredPackStarted = true;
      window.tridentPackLoadDeferred();
    }
    if (teavm.exports.takeClipboardWrite) {
      const pending = teavm.exports.takeClipboardWrite();
      if (pending && navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(pending).catch(() => {});
      }
    }
    requestAnimationFrame(tick);
  }
  requestAnimationFrame(tick);
})().catch(error => {
  status.error = String(error);
  console.error(error);
});
</script>`;

const html = `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<link rel="icon" href="data:,">
<title>Minecraft 26.4.1</title>
<style>
html, body { margin: 0; width: 100%; height: 100%; overflow: hidden; background: #111; }
#root { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; }
#trident-canvas { max-width: 100%; max-height: 100%; }
</style>
</head>
<body>
<div id="root"></div>
<script>${script(packLoader)}</script>
<script>${script(inputSource)}</script>
<script>${script(runtimeSource)}</script>
<script id="trident-pack-title" type="application/octet-stream">${titlePack}</script>
<script id="trident-pack-data" type="application/octet-stream">${dataPack}</script>
<script id="trident-wasm-gz" type="application/octet-stream">${wasmGzip}</script>
${boot}
</body>
</html>
`;

mkdirSync(dirname(outPath), { recursive: true });
writeFileSync(outPath, html);
console.log(`${outPath} ${Buffer.byteLength(html)} bytes`);
