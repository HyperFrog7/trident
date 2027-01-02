#!/usr/bin/env node
import { existsSync, readFileSync, readdirSync, statSync, writeFileSync, mkdirSync } from "node:fs";
import { dirname, join, relative, resolve, sep } from "node:path";
import { gzipSync } from "node:zlib";

const sourceDir = resolve(process.argv[2] ?? "official/26.4.1");
const outputPath = resolve(process.argv[3] ?? "web/src/main/webapp/trident-assets.pack.gz");
const overlayDir = process.argv[4] ? resolve(process.argv[4]) : null;
const dataOutputPath = outputPath.replace(/\.pack\.gz$/, "-data.pack.gz");

function walk(dir, out) {
	for (const entry of readdirSync(dir, { withFileTypes: true })) {
		const full = join(dir, entry.name);
		if (entry.isDirectory()) {
			walk(full, out);
		} else if (entry.isFile()) {
			out.push(full);
		}
	}
}

const files = [];
for (const required of ["assets", "data"]) {
	const dir = join(sourceDir, required);
	if (!existsSync(dir)) {
		console.error(`missing resource directory: ${dir}\n`);
		process.exit(1);
	}
	walk(dir, files);
}
for (const name of ["pack.png", "version.json", "pack.mcmeta"]) {
	const full = join(sourceDir, name);
	if (existsSync(full) && statSync(full).isFile()) {
		files.push(full);
	}
}

const filesByPath = new Map();
for (const full of files) {
	filesByPath.set(relative(sourceDir, full).split(sep).join("/"), full);
}
if (overlayDir && existsSync(overlayDir)) {
	const overlayFiles = [];
	walk(overlayDir, overlayFiles);
	for (const full of overlayFiles) {
		filesByPath.set(relative(overlayDir, full).split(sep).join("/"), full);
	}
}

function buildArchive(prefix, entries, path) {
	const headerSize = 12 + entries.reduce((sum, e) => sum + 2 + Buffer.byteLength(e.path) + 8, 0);
	const totalPayload = entries.reduce((sum, e) => sum + e.data.length, 0);
	const buffer = Buffer.allocUnsafe(headerSize + totalPayload);
	buffer.write("TRIDPK01", 0, "ascii");
	buffer.writeUInt32LE(entries.length, 8);

	let cursor = 12;
	let offset = 0;
	for (const entry of entries) {
		const pathBytes = Buffer.from(entry.path, "utf8");
		if (pathBytes.length > 0xffff) {
			throw new Error(`path too long: ${entry.path}`);
		}
		buffer.writeUInt16LE(pathBytes.length, cursor);
		cursor += 2;
		pathBytes.copy(buffer, cursor);
		cursor += pathBytes.length;
		buffer.writeUInt32LE(offset, cursor);
		buffer.writeUInt32LE(entry.data.length, cursor + 4);
		cursor += 8;
		offset += entry.data.length;
	}
	if (cursor !== headerSize) {
		throw new Error("header size mismatch");
	}
	for (const entry of entries) {
		entry.data.copy(buffer, cursor);
		cursor += entry.data.length;
	}
	if (cursor !== buffer.length) {
		throw new Error("payload size mismatch");
	}

	const compressed = gzipSync(buffer, { level: 9 });
	mkdirSync(dirname(path), { recursive: true });
	writeFileSync(path, compressed);
	console.log(
		`${prefix} asset pack: ${entries.length} files, ${(buffer.length / 1048576).toFixed(1)} MiB raw, ` +
		`${(compressed.length / 1048576).toFixed(1)} MiB gzipped -> ${path}`
	);
}

function minifyJson(text) {
	let out = "";
	let inString = false;
	let escaped = false;
	let start = 0;
	for (let i = 0; i < text.length; i++) {
		const ch = text.charCodeAt(i);
		if (inString) {
			if (escaped) {
				escaped = false;
			} else if (ch === 0x5c) {
				escaped = true;
			} else if (ch === 0x22) {
				inString = false;
			}
			continue;
		}
		if (ch === 0x22) {
			inString = true;
		} else if (ch <= 0x20) {
			out += text.slice(start, i);
			start = i + 1;
		}
	}
	return start === 0 ? text : out + text.slice(start);
}

function readEntry(path, full) {
	const data = readFileSync(full);
	if (!path.endsWith(".json")) {
		return data;
	}
	const text = data.toString("utf8");
	if (text.includes("\ufeff")) {
		return data;
	}
	try {
		const compact = minifyJson(text);
		JSON.parse(compact);
		return Buffer.from(compact, "utf8");
	} catch {
		return data;
	}
}

const allEntries = Array.from(filesByPath, ([path, full]) => ({
	path,
	data: readEntry(path, full)
})).sort((a, b) => (a.path < b.path ? -1 : a.path > b.path ? 1 : 0));

// Data packs are only opened when a world starts, so they ship separately and load
// after the title screen is usable. That keeps them out of the title payload.
buildArchive("title", allEntries.filter(entry => !entry.path.startsWith("data/")), outputPath);
buildArchive("world", allEntries.filter(entry => entry.path.startsWith("data/")), dataOutputPath);
