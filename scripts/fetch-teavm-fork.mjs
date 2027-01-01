#!/usr/bin/env node
import { createHash } from "node:crypto";
import { execFileSync } from "node:child_process";
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const root = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const manifestPath = join(root, "third_party", "teavm", "manifest.json");
const manifest = JSON.parse(readFileSync(manifestPath, "utf8"));
const outDir = join(root, "third_party", "teavm");
const fromDirArg = process.argv.indexOf("--from-dir");
const fromDir = fromDirArg >= 0 ? process.argv[fromDirArg + 1] : null;

function sha256(path) {
	return createHash("sha256").update(readFileSync(path)).digest("hex");
}

function verified() {
	for (const [name, expected] of Object.entries(manifest.files)) {
		const dest = join(outDir, name);
		if (!existsSync(dest) || sha256(dest) !== expected) {
			return false;
		}
	}
	return true;
}

mkdirSync(outDir, { recursive: true });

if (fromDir) {
	for (const name of Object.keys(manifest.files)) {
		execFileSync("cp", [join(fromDir, name), join(outDir, name)], { stdio: "inherit" });
	}
} else if (!verified()) {
	const base = `https://github.com/${manifest.repository}/releases/download/${manifest.tag}`;
	for (const name of Object.keys(manifest.files)) {
		console.log(`fetch ${base}/${name}`);
		const response = await fetch(`${base}/${name}`, { redirect: "follow" });
		if (!response.ok) {
			throw new Error(`download failed for ${name}: HTTP ${response.status}`);
		}
		writeFileSync(join(outDir, name), Buffer.from(await response.arrayBuffer()));
	}
}

for (const [name, expected] of Object.entries(manifest.files)) {
	const actual = sha256(join(outDir, name));
	if (actual !== expected) {
		throw new Error(`${name} checksum mismatch: expected ${expected}, got ${actual}`);
	}
	console.log(`${name} ${actual}`);
}
