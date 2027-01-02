// Loads the packed vanilla resource archives into memory so Java can read
// resources synchronously through ResourceStore. The title archive holds
// everything outside data/. The world archive carries the data pack and starts
// downloading only after the title screen is usable.
(function () {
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

  async function fetchArchive(url) {
    const response = await fetch(url);
    if (!response.ok) {
      throw new Error("resource pack fetch failed: " + url + " HTTP " + response.status);
    }
    const compressed = new Uint8Array(await response.arrayBuffer());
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
    const loaded = await fetchArchive("trident-assets.pack.gz");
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
      return result.join("\n");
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
      return Array.from(namespaces).join("\n");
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
        const loaded = await fetchArchive("trident-assets-data.pack.gz");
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

  window.tridentPackReady = loadTitleArchive();
})();
