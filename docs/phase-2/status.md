# Phase 2: optimization and compatibility

Status: in progress.

Phase 2 turns the working Phase 1 port into a build that approaches the low-end
Chromebook budgets in `docs/phase-0/budgets.md` and behaves correctly on strict
WebGL2 drivers. Full per-commit local measurements live in
`docs/phase-0/optimization-notes.md`.

## Work completed so far

### TeaVM output and build defaults

- Compact wasm-gc generation (`teavm.wasm-gc.compact`, fork `.37`) is on by
  default through `tridentCompact=true`.
- Fast dependency analysis plus the normal TeaVM optimizer run by default:
  `teavm.fastGlobalAnalysis=true`, `tridentFastOptimize=true` (fork `.38` and
  `.40`) and `tridentOptimization=BALANCED`.
- The tooling jar is pinned alongside the core, class library, fiber and JSO
  jars in `third_party/teavm/manifest.json`.
- Binaryen `wasm-opt -Oz` was tested and rejected. It required an off-by-default
  V8 flag for the emitted heap types and produced larger gzip and Brotli output
  than the unoptimized module.

### Resource loading and startup

- The resource archive is split into a title archive and a deferred data
  archive. The data archive starts only after the title screen is usable, and
  input arriving before it settles is buffered and replayed.
- The page starts the title archive load and the wasm load in parallel.
- Model, blockstate and item resources load in one task per set instead of one
  future per resource (`90dda262`).
- Block state cards and derived properties are created lazily or shared:
  indexed neighbour tables, lazy property codecs, lazy collision, occlusion,
  skylight and support caches, and shared variant roots (`6fe2d78f`,
  `58e57575`, `212345d9`, `c3452e15`, `3076e312`, `109eabb7`).
- Texture atlas mip levels are assembled on the CPU into one upload instead of
  one texture blit per sprite (`cecbb036`).
- Native image copies, resource reads and `MemoryUtil.nmemFree` were tightened
  to avoid extra copies and retained native blocks.

### Packaging

- `scripts/build-singlefile.mjs` builds a standalone HTML file with the packed
  resources, input bridge, wasm runtime and gzip-compressed wasm embedded
  inline. It needs no network or sibling files (`cbfc0408`).

### WebGL2 compatibility

- Uniform buffers receive 16 bytes of tail slack for std140 trailing rounding.
  Bindings stretch to the shader block size reported by
  `getActiveUniformBlockParameter` (`gl.UNIFORM_BLOCK_DATA_SIZE`, `0x8A40`) when
  the Java slice is smaller than the block (`8320ffb3`, enum correction in the
  follow-up commit).
- Stale GL errors are drained before texture upload and copy operations, so a
  failed check reports the operation that ran rather than an older error
  (`8320ffb3`).
- Context creation uses `preserveDrawingBuffer: false` and falls back to plain
  `getContext("webgl2")` if the attributed request fails (`8320ffb3`).
- Chrome 159 on Linux started with `--enable-features=Vulkan` and
  `--enable-unsafe-web-gpu` creates a hardware ANGLE WebGL2 context and reaches
  `titleReady` with zero GL errors, but the compositor presents every canvas
  layer black, including a plain 2D canvas test page. Launching the same Chrome
  build without the Vulkan feature renders the title and world normally.

The std140 fix addresses the Chrome failure where strict ANGLE logged repeated
`GL_INVALID_OPERATION` uniform buffer size errors and then threw
`copyBufferToTexture failed for minecraft:default/0 (GL error 1282)` during
`LoadingOverlay`. A rebuilt single-file artifact from commit `96a98f13`
verified on hardware ANGLE with zero GL errors: the title screen rendered and a
new singleplayer world reached `worldReady`. The same content rendered under
SwiftShader on the earlier fix check.

### Fast CI probes

`client-probe.yml` now defaults to `optimization=NONE`, which maps to TeaVM's
lazy SIMPLE pipeline and skips devirtualization, class initializer analysis,
inlining and optimization. A probe build completed in 3m49s instead of 12m47s.
The resulting artifact is larger (44.9 MB single-file HTML versus 39.8 MB) and
unoptimized; pass `-f optimization=BALANCED` when producing a release build
that matches the measured budgets. Compiled official and platform baseline
caches and the packed asset cache are keyed separately so platform fixes do
not force official recompilation.

## Current local measurements

These numbers are from the desktop host with headless Chromium and ANGLE
SwiftShader software WebGL2 at 1280x720, `rd=3&sd=5`. They are relative
comparison numbers, not reference low-end sign-off values.

| Measure | Latest local value | Budget | State |
| --- | ---: | ---: | --- |
| Raw wasm | about 111.3 MB | not a budget row | reference |
| Compressed wasm (`gzip -9`) | 20.6 MB | client code 25 MB or less | meets target locally |
| Title archive gzipped | 6,175,323 bytes | title payload 15 MB or less, aim 10 MB | meets target locally |
| Deferred data archive gzipped | 3,041,051 bytes | loaded after title | not on title path |
| Title ready | 10.04 to 10.09 s | 4 s warm, 8 s cold on reference hardware | needs reference measurement |
| Title JS heap | 323.3 to 324.1 MB | part of 200 MB process RSS budget | over target locally |
| Title process tree RSS | about 2.2 GB | 200 MB | over target locally |
| In-world ready | about 61.6 s on the `90dda262` artifact | first playable frame 10 s | needs reference measurement |
| In-world FPS | about 8.5 on SwiftShader | 30 FPS at 720p, RD3 | needs reference hardware |
| Dedicated workers | 0 | min(hardwareConcurrency - 1, 3) or fewer | meets target |
| SharedArrayBuffer and JSPI | not used | not allowed as dependencies | meets target |

The world timing and FPS rows are software-rendered local observations. The
200 MB title and 600 MB in-world memory budgets, the 4 s and 8 s title budgets,
the 10 s first playable frame budget and the 30 FPS budget remain open until
measured on the reference low-end machine.

## Open work

- Validate the `8320ffb3` WebGL2 fix on SwiftShader with the rebuilt artifact
  and repeat the world check on that backend as well.
- Measure warm title, cold title, first playable frame, frame rate and process
  memory on the reference low-end Chromebook class machine.
- Reduce startup and memory further, especially retained model, texture and
  block state data after title construction.
- Complete or explicitly gate the remaining WebGL2 gaps and OpenAL audio.
- Record each stage report against the budget rows it affects.

## Scope decisions

The shipping target is TeaVM wasm-gc. A separate TeaVM JavaScript single-file
target was considered and deferred; it is not part of the current Phase 2
exit criteria.
