#!/usr/bin/env node
import { existsSync, readFileSync, readdirSync, statSync, writeFileSync, mkdirSync } from "node:fs";
import { dirname, join, relative, resolve, sep } from "node:path";
import { gzipSync, inflateSync } from "node:zlib";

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

// Panorama sides are 1024x1024 opaque PNGs and dominate startup decode time when
// jzlib inflates them one pixel row at a time in wasm. Store the pixels raw with
// an Up-delta filter so the outer gzip carries the compression and the client just
// adds each row to the one above it before upload.
function encodeRawPanorama(data) {
	if (data.length < 33 || data.readUInt32BE(0) !== 0x89504e47) {
		return null;
	}
	let width = 0;
	let height = 0;
	let bitDepth = 0;
	let colorType = -1;
	let interlace = 0;
	const idat = [];
	let offset = 8;
	while (offset + 12 <= data.length) {
		const length = data.readUInt32BE(offset);
		const type = data.toString("ascii", offset + 4, offset + 8);
		const start = offset + 8;
		if (start + length + 4 > data.length) {
			return null;
		}
		if (type === "IHDR") {
			width = data.readUInt32BE(start);
			height = data.readUInt32BE(start + 4);
			bitDepth = data[start + 8];
			colorType = data[start + 9];
			interlace = data[start + 12];
		} else if (type === "IDAT") {
			idat.push(data.subarray(start, start + length));
		} else if (type === "IEND") {
			break;
		}
		offset = start + length + 4;
	}
	// The raw format is opaque RGB. Transparent RGBA images such as the title
	// overlay must stay PNG so their alpha survives.
	if (width <= 0 || height <= 0 || bitDepth !== 8 || colorType !== 2 || interlace !== 0) {
		return null;
	}
	const channels = colorType === 6 ? 4 : 3;
	const stride = width * channels;
	const raw = inflateSync(Buffer.concat(idat));
	if (raw.length !== (stride + 1) * height) {
		return null;
	}
	const rgb = Buffer.alloc(width * height * 3);
	let previous = Buffer.alloc(stride);
	for (let y = 0; y < height; y++) {
		const filter = raw[y * (stride + 1)];
		const src = y * (stride + 1) + 1;
		const current = Buffer.alloc(stride);
		for (let i = 0; i < stride; i++) {
			let value = raw[src + i];
			const left = i >= channels ? current[i - channels] : 0;
			const up = previous[i];
			const upLeft = i >= channels ? previous[i - channels] : 0;
			if (filter === 1) {
				value += left;
			} else if (filter === 2) {
				value += up;
			} else if (filter === 3) {
				value += (left + up) >>> 1;
			} else if (filter === 4) {
				const p = left + up - upLeft;
				const pa = Math.abs(p - left);
				const pb = Math.abs(p - up);
				const pc = Math.abs(p - upLeft);
				value += pa <= pb && pa <= pc ? left : pb <= pc ? up : upLeft;
			} else if (filter !== 0) {
				return null;
			}
			current[i] = value & 0xff;
		}
		const row = y * width * 3;
		if (channels === 4) {
			for (let x = 0; x < width; x++) {
				rgb[row + x * 3] = current[x * 4];
				rgb[row + x * 3 + 1] = current[x * 4 + 1];
				rgb[row + x * 3 + 2] = current[x * 4 + 2];
			}
		} else {
			current.copy(rgb, row, 0, stride);
		}
		previous = current;
	}
	const out = Buffer.alloc(16 + width * height * 3);
	out.write("TRIDRGBU", 0, "ascii");
	out.writeUInt32LE(width, 8);
	out.writeUInt32LE(height, 12);
	const rowBytes = width * 3;
	for (let y = 0; y < height; y++) {
		const src = y * rowBytes;
		const dst = 16 + src;
		if (y === 0) {
			rgb.copy(out, dst, src, src + rowBytes);
		} else {
			const prev = src - rowBytes;
			for (let i = 0; i < rowBytes; i++) {
				out[dst + i] = (rgb[src + i] - rgb[prev + i]) & 0xff;
			}
		}
	}
	return out;
}

function readEntry(path, full) {
	const data = readFileSync(full);
	if (path.startsWith("assets/minecraft/textures/gui/title/background/panorama") && path.endsWith(".png")) {
		const raw = encodeRawPanorama(data);
		if (raw) {
			return raw;
		}
	}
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
