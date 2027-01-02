#!/usr/bin/env node
import { createServer } from "node:http";
import { existsSync, readFileSync } from "node:fs";
import { extname, join, resolve, dirname } from "node:path";
import { fileURLToPath } from "node:url";
import { chromium } from "@playwright/test";

const root = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const webRoot = process.env.TRIDENT_WEB_DIR
	? resolve(process.env.TRIDENT_WEB_DIR)
	: join(root, "web", "build", "web");
const port = Number(process.env.TRIDENT_SMOKE_PORT || 8812);
const types = {
	".html": "text/html; charset=utf-8",
	".js": "text/javascript; charset=utf-8",
	".wasm": "application/wasm",
	".css": "text/css; charset=utf-8",
};

if (!existsSync(join(webRoot, "index.html"))) {
	throw new Error("web/build/web is missing; run pnpm build:web first");
}

const server = createServer((req, res) => {
	const pathname = decodeURIComponent(new URL(req.url, "http://127.0.0.1").pathname);
	const rel = pathname === "/" ? "index.html" : pathname.slice(1);
	const file = resolve(webRoot, rel);
	if (!file.startsWith(webRoot) || !existsSync(file)) {
		res.writeHead(404).end("not found");
		return;
	}
	res.writeHead(200, { "content-type": types[extname(file)] || "application/octet-stream" });
	res.end(readFileSync(file));
});

await new Promise(resolveListen => server.listen(port, "127.0.0.1", resolveListen));
const chromiumPath = process.env.CHROMIUM_PATH || (existsSync("/usr/bin/chromium") ? "/usr/bin/chromium" : undefined);
const browser = await chromium.launch({
	executablePath: chromiumPath,
	headless: true,
	args: ["--no-sandbox", "--use-gl=angle", "--use-angle=swiftshader", "--enable-unsafe-swiftshader"],
});

const errors = [];
try {
	const page = await browser.newPage({ viewport: { width: 1280, height: 720 } });
	page.on("pageerror", error => errors.push(error.message));
	page.on("console", message => {
		// The client logs its expected missing-sound warnings and the OpenAL
		// startup failure through console.error; only unexpected errors fail.
		const text = message.text();
		const expected = text.startsWith("[WARN] minecraft:") || text.includes("Error starting SoundSystem");
		if (message.type() === "error" && !expected) {
			errors.push(text);
		}
	});
	await page.goto(`http://127.0.0.1:${port}/index.html`);
	await page.waitForFunction(
		() => window.__tridentStatus && (window.__tridentStatus.titleReady === "true" || window.__tridentStatus.error),
		null,
		{ timeout: 120000 },
	);
	const result = await page.evaluate(() => {
		const status = window.__tridentStatus;
		const canvas = document.getElementById("trident-canvas");
		if (!canvas || !window.__tridentTeavm) {
			return { status, failure: "canvas or runtime missing" };
		}
		const gl = canvas.getContext("webgl2");
		const pixel = new Uint8Array(4);
		gl.readPixels(640, 360, 1, 1, gl.RGBA, gl.UNSIGNED_BYTE, pixel);
		return { status, width: canvas.width, height: canvas.height, pixel: Array.from(pixel), diagnostic: window.__tridentStatus.diagnostic };
	});
	if (!result.status.ready || result.status.error) {
		throw new Error(`runtime did not become ready: ${JSON.stringify(result)}`);
	}
	if (result.diagnostic !== "client-constructed") {
		throw new Error(`client did not finish constructing: ${JSON.stringify(result)}`);
	}
	if (result.width !== 1280 || result.height !== 720) {
		throw new Error(`unexpected canvas size: ${result.width}x${result.height}`);
	}
	if (result.pixel[0] === 0 && result.pixel[1] === 0 && result.pixel[2] === 0 && result.pixel[3] === 0) {
		throw new Error(`canvas was not painted: ${JSON.stringify(result)}`);
	}
	if (errors.length > 0) {
		throw new Error(`browser errors: ${errors.join("; ")}`);
	}
	console.log(JSON.stringify(result));
} finally {
	await browser.close();
	server.close();
}
