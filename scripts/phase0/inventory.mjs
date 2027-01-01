#!/usr/bin/env node
import { createHash } from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const repoRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');

function parseArgs(argv) {
  const args = {};
  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i];
    if (!arg.startsWith('--')) continue;
    const key = arg.slice(2);
    const next = argv[i + 1];
    if (next && !next.startsWith('--')) {
      args[key] = next;
      i++;
    } else {
      args[key] = true;
    }
  }
  return args;
}

const args = parseArgs(process.argv.slice(2));
const oracleRoot = path.resolve(args.oracle || path.join(repoRoot, '../minecraft-web'));
const officialRoot = path.resolve(args.official || path.join(repoRoot, 'official/26.4.1'));
const outDir = path.resolve(args.out || path.join(repoRoot, 'docs/phase-0'));

const TEXT_EXTENSIONS = new Set([
  '.java', '.kt', '.kts', '.gradle', '.js', '.mjs', '.cjs', '.ts', '.tsx',
  '.json', '.html', '.htm', '.css', '.txt', '.md', '.sh', '.properties',
  '.yml', '.yaml', '.xml', '.toml', '.fsh', '.vsh', '.glsl', '.mcmeta',
  '.conf', '.cfg', '.lang', '.csv', '.svg', '.jfc', '.bat', '.html'
]);

function toPosix(value) {
  return value.split(path.sep).join('/');
}

function walkFiles(root, current = root, acc = []) {
  const entries = fs.readdirSync(current, { withFileTypes: true }).sort((a, b) => a.name.localeCompare(b.name));
  for (const entry of entries) {
    const full = path.join(current, entry.name);
    if (entry.isDirectory()) {
      walkFiles(root, full, acc);
    } else if (entry.isFile()) {
      acc.push(toPosix(path.relative(root, full)));
    }
  }
  return acc;
}

function sha256Buffer(buffer) {
  return createHash('sha256').update(buffer).digest('hex');
}

function sha256File(file) {
  return sha256Buffer(fs.readFileSync(file));
}

function isTextPath(file) {
  return TEXT_EXTENSIONS.has(path.extname(file).toLowerCase());
}

function eaglerMentionCount(text) {
  const matches = text.match(/eaglercraft|eagler/gi);
  return matches ? matches.length : 0;
}

function bytes(n) {
  if (n < 1024) return `${n} B`;
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KiB`;
  if (n < 1024 * 1024 * 1024) return `${(n / 1024 / 1024).toFixed(1)} MiB`;
  return `${(n / 1024 / 1024 / 1024).toFixed(2)} GiB`;
}

function packageLabel(rel) {
  const parts = rel.split('/');
  if (parts.length >= 4) return parts.slice(0, 4).join('/');
  return parts.slice(0, Math.max(1, parts.length - 1)).join('/');
}

function classifyAddedResource(rel, sha1, assetIndex) {
  if (rel.startsWith('assets/eagler/')) return 'eagler_asset';
  if (rel === 'pack.png' || rel === 'version.json') return 'official_client_metadata';
  if (rel === 'lang.tmp.epk') return 'generated_language_epk';
  if (rel.startsWith('assets/minecraft/resourcepacks/')) return 'official_resource_pack_extract';
  if (rel.startsWith('assets/')) {
    const key = rel.slice('assets/'.length);
    const asset = assetIndex?.objects?.[key];
    if (asset && asset.hash === sha1) return 'official_asset_object';
  }
  if (rel.startsWith('assets/minecraft/')) return 'minecraft_asset_addition';
  if (rel.startsWith('data/minecraft/')) return 'minecraft_data_addition';
  return 'other_addition';
}

function sha1File(file) {
  return createHash('sha1').update(fs.readFileSync(file)).digest('hex');
}

function classifyModifiedResource(rel) {
  if (rel.endsWith('.fsh') || rel.endsWith('.vsh')) return 'shader';
  if (rel.startsWith('assets/minecraft/lang/')) return 'language';
  if (rel.startsWith('assets/minecraft/font/')) return 'font';
  if (rel.startsWith('assets/minecraft/textures/')) return 'texture';
  if (rel.startsWith('assets/minecraft/shaders/')) return 'shader_support';
  return 'other';
}

function classifyJavaChange(rel, status, mentions) {
  if (status === 'deleted') return 'removed_for_port';
  if (rel.startsWith('net/lax1dude/eaglercraft/')) return 'platform_package';
  if (mentions > 0) return 'platform_coupled';
  if (status === 'added') return 'port_helper';
  return 'browser_patch';
}

function compareMaps(officialMap, gameMap, fileKind) {
  const modified = [];
  const added = [];
  const deleted = [];
  for (const [rel, official] of officialMap) {
    const game = gameMap.get(rel);
    if (!game) {
      deleted.push({ path: rel, official });
    } else if (official.sha256 !== game.sha256) {
      modified.push({ path: rel, official, game });
    }
  }
  for (const [rel, game] of gameMap) {
    if (!officialMap.has(rel)) {
      added.push({ path: rel, game });
    }
  }
  return { modified, added, deleted };
}

if (!fs.existsSync(path.join(oracleRoot, 'game/src/main/java'))) {
  throw new Error(`Oracle tree not found at ${oracleRoot}`);
}
if (!fs.existsSync(path.join(officialRoot, 'version.json'))) {
  throw new Error(`Official source tree not found at ${officialRoot}`);
}

fs.mkdirSync(outDir, { recursive: true });

// Official manifest. This records the exact unmodified source baseline.
const officialFiles = walkFiles(officialRoot);
const officialManifestRecords = [];
let officialTotalBytes = 0;
for (const rel of officialFiles) {
  const full = path.join(officialRoot, rel);
  const size = fs.statSync(full).size;
  officialTotalBytes += size;
  officialManifestRecords.push({ path: rel, size, sha256: sha256File(full) });
}
const manifestDigest = createHash('sha256');
for (const record of officialManifestRecords) {
  manifestDigest.update(`${record.path}\t${record.size}\t${record.sha256}\n`);
}
const officialManifest = {
  format: 'trident-official-source-manifest-v1',
  root: toPosix(path.relative(repoRoot, officialRoot)),
  version: JSON.parse(fs.readFileSync(path.join(officialRoot, 'version.json'), 'utf8')),
  fileCount: officialManifestRecords.length,
  javaFileCount: officialManifestRecords.filter((r) => r.path.endsWith('.java')).length,
  totalBytes: officialTotalBytes,
  manifestSha256: manifestDigest.digest('hex'),
  records: officialManifestRecords
};
fs.writeFileSync(path.join(outDir, 'official-manifest.json'), JSON.stringify(officialManifest, null, 2) + '\n');

const officialHashMap = new Map(officialManifestRecords.map((r) => [r.path, r]));

// Verify the clean tree's official source matches the oracle source snapshot.
const oracleSourceRoot = path.join(oracleRoot, 'source');
const oracleSourceFiles = walkFiles(oracleSourceRoot);
const oracleSourceSet = new Set(oracleSourceFiles);
let oracleSourceMismatches = 0;
for (const rel of oracleSourceFiles) {
  const official = officialHashMap.get(rel);
  if (!official) {
    oracleSourceMismatches++;
    continue;
  }
  const full = path.join(oracleSourceRoot, rel);
  const size = fs.statSync(full).size;
  if (size !== official.size || sha256File(full) !== official.sha256) {
    oracleSourceMismatches++;
  }
}
for (const record of officialManifestRecords) {
  if (!oracleSourceSet.has(record.path)) oracleSourceMismatches++;
}

// Java comparison.
const oracleJavaRoot = path.join(oracleRoot, 'game/src/main/java');
const officialJavaMap = new Map();
for (const record of officialManifestRecords) {
  if (record.path.endsWith('.java')) {
    officialJavaMap.set(record.path, record);
  }
}
const oracleJavaFiles = walkFiles(oracleJavaRoot);
const gameJavaMap = new Map();
for (const rel of oracleJavaFiles) {
  const full = path.join(oracleJavaRoot, rel);
  gameJavaMap.set(rel, { size: fs.statSync(full).size, sha256: sha256File(full) });
}
const javaDiff = compareMaps(officialJavaMap, gameJavaMap, 'java');
const javaChanged = [];
for (const item of javaDiff.modified) {
  const full = path.join(oracleJavaRoot, item.path);
  const mentions = eaglerMentionCount(fs.readFileSync(full, 'utf8'));
  javaChanged.push({
    path: item.path,
    status: 'modified',
    category: classifyJavaChange(item.path, 'modified', mentions),
    eaglerMentions: mentions,
    officialBytes: item.official.size,
    gameBytes: item.game.size,
    officialSha256: item.official.sha256,
    gameSha256: item.game.sha256
  });
}
for (const item of javaDiff.added) {
  const full = path.join(oracleJavaRoot, item.path);
  const mentions = eaglerMentionCount(fs.readFileSync(full, 'utf8'));
  javaChanged.push({
    path: item.path,
    status: 'added',
    category: classifyJavaChange(item.path, 'added', mentions),
    eaglerMentions: mentions,
    officialBytes: null,
    gameBytes: item.game.size,
    officialSha256: null,
    gameSha256: item.game.sha256
  });
}
for (const item of javaDiff.deleted) {
  javaChanged.push({
    path: item.path,
    status: 'deleted',
    category: classifyJavaChange(item.path, 'deleted', 0),
    eaglerMentions: 0,
    officialBytes: item.official.size,
    gameBytes: null,
    officialSha256: item.official.sha256,
    gameSha256: null
  });
}
javaChanged.sort((a, b) => a.path.localeCompare(b.path));

const javaByStatus = {};
const javaByCategory = {};
for (const change of javaChanged) {
  javaByStatus[change.status] = (javaByStatus[change.status] || 0) + 1;
  javaByCategory[change.category] = (javaByCategory[change.category] || 0) + 1;
}

// Resource comparison.
const oracleResourceRoot = path.join(oracleRoot, 'game/src/main/resources');
const officialResourceMap = new Map();
for (const record of officialManifestRecords) {
  if (record.path.startsWith('assets/') || record.path.startsWith('data/')) {
    officialResourceMap.set(record.path, record);
  }
}
const oracleResourceFiles = walkFiles(oracleResourceRoot);
const gameResourceMap = new Map();
for (const rel of oracleResourceFiles) {
  const full = path.join(oracleResourceRoot, rel);
  gameResourceMap.set(rel, { size: fs.statSync(full).size, sha256: sha256File(full) });
}
const resourceDiff = compareMaps(officialResourceMap, gameResourceMap, 'resource');
const modifiedResources = resourceDiff.modified.map((item) => {
  const full = path.join(oracleResourceRoot, item.path);
  let mentions = 0;
  if (isTextPath(item.path)) {
    try {
      mentions = eaglerMentionCount(fs.readFileSync(full, 'utf8'));
    } catch {
      mentions = 0;
    }
  }
  return {
    path: item.path,
    category: classifyModifiedResource(item.path),
    eaglerMentions: mentions,
    officialBytes: item.official.size,
    gameBytes: item.game.size,
    officialSha256: item.official.sha256,
    gameSha256: item.game.sha256
  };
});
const assetIndexPath = path.join(repoRoot, 'official/metadata/asset-index-36.json');
const assetIndex = fs.existsSync(assetIndexPath)
  ? JSON.parse(fs.readFileSync(assetIndexPath, 'utf8'))
  : null;
const addedResourcesByCategory = {};
const addedResourcePaths = [];
for (const item of resourceDiff.added) {
  const full = path.join(oracleResourceRoot, item.path);
  const assetSha1 = item.path.startsWith('assets/') ? sha1File(full) : null;
  const category = classifyAddedResource(item.path, assetSha1, assetIndex);
  addedResourcesByCategory[category] ||= { count: 0, bytes: 0, paths: [] };
  addedResourcesByCategory[category].count++;
  addedResourcesByCategory[category].bytes += item.game.size;
  addedResourcesByCategory[category].paths.push(item.path);
  addedResourcePaths.push({ path: item.path, category, bytes: item.game.size });
}
for (const bucket of Object.values(addedResourcesByCategory)) {
  bucket.paths.sort();
}
const deletedResourcePaths = resourceDiff.deleted.map((item) => item.path).sort();

const eaglerAssets = addedResourcesByCategory.eagler_asset || { count: 0, bytes: 0, paths: [] };

// All text files in the oracle repository that mention Eagler.
const scannedRoots = fs.readdirSync(oracleRoot, { withFileTypes: true })
  .filter((entry) => entry.isDirectory())
  .map((entry) => entry.name)
  .filter((name) => !['.git', 'build', '.gradle', 'node_modules', 'source', 'game', 'release'].includes(name))
  .sort();
const touchpointFiles = [];
let scannedTextFiles = 0;

function scanTree(root, relPrefix = '', excluded = []) {
  if (!fs.existsSync(root)) return;
  const entries = fs.readdirSync(root, { withFileTypes: true }).sort((a, b) => a.name.localeCompare(b.name));
  for (const entry of entries) {
    const full = path.join(root, entry.name);
    const rel = relPrefix ? `${relPrefix}/${entry.name}` : entry.name;
    if (entry.isDirectory()) {
      if (entry.name === 'build' || entry.name === 'node_modules' || entry.name === '.git' || entry.name === '.gradle') continue;
      if (excluded.some((prefix) => rel === prefix || rel.startsWith(prefix + '/'))) continue;
      scanTree(full, rel, excluded);
      continue;
    }
    if (!entry.isFile()) continue;
    if (!isTextPath(entry.name)) continue;
    const stat = fs.statSync(full);
    if (stat.size > 5 * 1024 * 1024) continue;
    scannedTextFiles++;
    let text;
    try {
      text = fs.readFileSync(full, 'utf8');
    } catch {
      continue;
    }
    const count = eaglerMentionCount(text);
    if (count > 0) {
      touchpointFiles.push({ path: toPosix(path.relative(oracleRoot, full)), occurrences: count });
    }
  }
}

for (const rootName of scannedRoots) {
  scanTree(path.join(oracleRoot, rootName), rootName);
}
scanTree(path.join(oracleRoot, 'game/src/main/java'), 'game/src/main/java');
scanTree(path.join(oracleRoot, 'game/src/main/resources'), 'game/src/main/resources');
scanTree(path.join(oracleRoot, 'game/src/test'), 'game/src/test');

const touchpointByBucket = {};
for (const item of touchpointFiles) {
  const parts = item.path.split('/');
  let bucket;
  if (item.path.startsWith('game/src/main/java/net/lax1dude/')) {
    bucket = 'game/src/main/java/net/lax1dude';
  } else if (item.path.startsWith('game/src/main/java/')) {
    bucket = 'game/src/main/java (outside net.lax1dude)';
  } else if (item.path.startsWith('game/src/main/resources/')) {
    bucket = 'game/src/main/resources';
  } else {
    bucket = parts[0];
  }
  touchpointByBucket[bucket] ||= { files: 0, occurrences: 0 };
  touchpointByBucket[bucket].files++;
  touchpointByBucket[bucket].occurrences += item.occurrences;
}

const platformFiles = {};
for (const moduleName of ['game/src/main/java/net/lax1dude', 'platform', 'platform-teavm', 'platform-lwjgl', 'teavm-compat', 'wasm-toolchain', 'target_lwjgl_desktop', 'target_teavm', 'target_teavm_spike', 'target_teavm_wasm_gc', 'target_teavm_wasm_gc_mesh', 'target_teavm_wasm_gc_server']) {
  const full = path.join(oracleRoot, moduleName);
  if (!fs.existsSync(full)) continue;
  const files = walkFiles(full).filter((rel) => !rel.startsWith('build/'));
  let total = 0;
  for (const rel of files) total += fs.statSync(path.join(full, rel)).size;
  platformFiles[moduleName] = { files: files.length, bytes: total };
}

const inventory = {
  format: 'trident-oracle-inventory-v1',
  oracle: {
    repository: 'HyperFrog7/minecraft-web',
    path: oracleRoot,
    commit: '161a3d67bdcfea3b62d169d7eacd917b7a70b0cf',
    tag: 'trident-oracle-161a3d67'
  },
  official: {
    path: toPosix(path.relative(repoRoot, officialRoot)),
    version: officialManifest.version,
    fileCount: officialManifest.fileCount,
    javaFileCount: officialManifest.javaFileCount,
    totalBytes: officialManifest.totalBytes,
    manifestSha256: officialManifest.manifestSha256,
    oracleSourceCopyMismatches: oracleSourceMismatches
  },
  java: {
    officialFiles: officialJavaMap.size,
    oracleFiles: gameJavaMap.size,
    modified: javaDiff.modified.length,
    added: javaDiff.added.length,
    deleted: javaDiff.deleted.length,
    byStatus: javaByStatus,
    byCategory: javaByCategory,
    files: javaChanged
  },
  resources: {
    officialFiles: officialResourceMap.size,
    oracleFiles: gameResourceMap.size,
    modified: modifiedResources.length,
    added: resourceDiff.added.length,
    deleted: resourceDiff.deleted.length,
    modifiedFiles: modifiedResources.sort((a, b) => a.path.localeCompare(b.path)),
    addedByCategory: addedResourcesByCategory,
    deletedPaths: deletedResourcePaths
  },
  platform: platformFiles,
  touchpoints: {
    scannedTextFiles,
    filesWithMentions: touchpointFiles.length,
    byBucket: touchpointByBucket,
    files: touchedSorted()
  },
  eaglerAssets: {
    count: eaglerAssets.count,
    bytes: eaglerAssets.bytes,
    paths: eaglerAssets.paths
  }
};

function touchedSorted() {
  return touchpointFiles.slice().sort((a, b) => a.path.localeCompare(b.path));
}

fs.writeFileSync(path.join(outDir, 'inventory.json'), JSON.stringify(inventory, null, 2) + '\n');

console.log(`Oracle: ${oracleRoot}`);
console.log(`Official files: ${officialManifest.fileCount} (${officialManifest.javaFileCount} Java), ${bytes(officialTotalBytes)}`);
console.log(`Official source copy mismatches: ${oracleSourceMismatches}`);
console.log(`Java: modified ${inventory.java.modified}, added ${inventory.java.added}, deleted ${inventory.java.deleted}`);
console.log(`Java categories: ${JSON.stringify(inventory.java.byCategory)}`);
console.log(`Resources: modified ${inventory.resources.modified}, added ${inventory.resources.added}, deleted ${inventory.resources.deleted}`);
console.log(`Added resource categories: ${JSON.stringify(Object.fromEntries(Object.entries(addedResourcesByCategory).map(([k, v]) => [k, v.count])))}`);
console.log(`Text files scanned: ${scannedTextFiles}, files mentioning Eagler: ${touchpointFiles.length}`);
console.log(`Touchpoints by bucket: ${JSON.stringify(touchpointByBucket)}`);
console.log(`Platform files: ${JSON.stringify(platformFiles)}`);
console.log(`Wrote ${path.relative(repoRoot, path.join(outDir, 'official-manifest.json'))} and ${path.relative(repoRoot, path.join(outDir, 'inventory.json'))}`);
