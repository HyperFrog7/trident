// Loads the packed vanilla resource archive into memory so Java can read
// resources synchronously through ResourceStore.
(function () {
  function parseArchive(bytes) {
    const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
    const magic = new TextDecoder("ascii").decode(bytes.subarray(0, 8));
    if (magic !== "TRIDPK01") {
      throw new Error("invalid resource pack magic: " + magic);
    }
    const count = view.getUint32(8, true);
    let cursor = 12;
    const decoder = new TextDecoder("utf-8");
    const index = new Map();
    for (let i = 0; i < count; i++) {
      const pathLength = view.getUint16(cursor, true);
      cursor += 2;
      const path = decoder.decode(bytes.subarray(cursor, cursor + pathLength));
      cursor += pathLength;
      const offset = view.getUint32(cursor, true);
      const size = view.getUint32(cursor + 4, true);
      cursor += 8;
      index.set(path, [offset, size]);
    }
    return { bytes, base: cursor, index };
  }

  function toBase64(bytes, start, length) {
    let binary = "";
    const chunk = 0x8000;
    for (let i = 0; i < length; i += chunk) {
      binary += String.fromCharCode.apply(null, bytes.subarray(start + i, start + Math.min(i + chunk, length)));
    }
    return btoa(binary);
  }

  window.tridentPackReady = (async function () {
    const response = await fetch("trident-assets.pack.gz");
    if (!response.ok) {
      throw new Error("resource pack fetch failed: HTTP " + response.status);
    }
    const compressed = new Uint8Array(await response.arrayBuffer());
    const stream = new Blob([compressed]).stream().pipeThrough(new DecompressionStream("gzip"));
    const raw = new Uint8Array(await new Response(stream).arrayBuffer());
    const archive = parseArchive(raw);
    window.__tridentPackGet = function (path) {
      const entry = archive.index.get(path);
      if (!entry) {
        return null;
      }
      return toBase64(archive.bytes, archive.base + entry[0], entry[1]);
    };
    window.__tridentPackHas = function (path) {
      return archive.index.has(path);
    };
    window.__tridentPackList = function (prefix) {
      const result = [];
      for (const path of archive.index.keys()) {
        if (path.startsWith(prefix)) {
          result.push(path);
        }
      }
      return result.join("\n");
    };
    window.__tridentPackNamespaces = function (typeDir) {
      const prefix = typeDir + "/";
      const namespaces = new Set();
      for (const path of archive.index.keys()) {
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
    return archive.index.size;
  })();
})();
