# Optimization notes after the bare vanilla tag

The `bare-vanilla-26.4.1` tag is the frozen working baseline. The work below
keeps the vanilla presentation and improves payload size, code size and local
startup timings. All local numbers were taken on the desktop host with
headless Chromium 158 using ANGLE SwiftShader software WebGL2 at 1280x720 with
`rd=3&sd=5`; they are useful for relative comparison and are not reference
Chromebook budget sign-off values.

## Build and runtime changes

- TeaVM fork `.37` repairs compact wasm-gc branch result types by inserting a
  guarded cast when a coroutine restore or spill branch carries a wider
  reference type into a narrower struct block result. Compact generation is
  enabled by default with `tridentCompact=true` (`teavm.wasm-gc.compact`).
- Fork `.38` adds a `teavm.fastOptimize` switch so the normal TeaVM optimizer
  pipeline runs on top of the fast dependency analyzer. Fork `.39` and `.40`
  package and release the tooling jar alongside the core, class library, fiber
  and JSO jars, because the Gradle plugin loads `TeaVMTool` from the tooling
  artifact. Trident pins the `.40` jars in `third_party/teavm/manifest.json`.
- Trident builds now default to `teavm.fastGlobalAnalysis=true`,
  `tridentFastOptimize=true`, `tridentOptimization=BALANCED` and
  `tridentCompact=true`. A 12g Gradle heap is used by the CI workflows;
  builds previously failed with `OutOfMemoryError` in wasm emission at 8g.
- The resource archive is split into a title archive (`trident-assets.pack.gz`,
  all non-`data/` assets) and a deferred data archive
  (`trident-assets-data.pack.gz`, `data/`), which starts fetching once the
  title screen is usable. Input is buffered until the deferred archive settles
  so an early click is replayed.
- `index.html` starts the title archive fetch and the wasm streaming compile
  together instead of awaiting the resource archive before loading wasm.
- Binaryen `wasm-opt -Oz` was tested and rejected as a default step: it reduces
  the raw wasm from 145.1 MB to 126.7 MB, but the emitted `exact` heap types
  require a V8 flag that is off by default, and both gzip (27.4 MB) and Brotli
  (18.8 MB) output are larger than the unoptimized module.

## Measured results

Local headless SwiftShader, same `probe-perf` flow, `rd=3&sd=5`:

| Measure | Compact `.37` baseline | Optimized `.40` build | Change |
| --- | ---: | ---: | ---: |
| wasm raw | 145,135,983 B | 111,302,268 B | -23.3% |
| wasm `gzip -9` | 24,421,310 B | 20,603,756 B | -15.6% |
| title wasm ready | 2.65 s | 1.70 s | -0.95 s |
| title bootstrap core done | 8.85 s | 6.54 s | -2.31 s |
| title `clientConstructedAt` | 23.61 s | 18.52 s | -5.09 s |
| title ready | 25.69 s | 20.43 s | -20.5% |
| title JS heap | 537.1 MB | 517.3 MB | -3.7% |
| player joined | 67.16 s | 52.64 s | -21.6% |
| world ready | 90.09 s | 80.42 s | -10.7% |
| world sample FPS | 8.26 | 8.51 | +3.0% |
| world JS heap | 731.3 MB | 711.4 MB | -2.7% |

A separate single `probe-title` run with the parallel archive and wasm start
measured title ready at 20.04 s, with the 5.80 MB title archive finishing
inside the 1.73 s wasm load.

Payload and code sizes:

- Title archive: 5,804,753 bytes gzipped (11,787 entries, 10.0 MiB raw).
- Deferred data archive: 3,081,143 bytes gzipped (10,282 entries, 10.3 MiB raw).
- Title payload to reach the title screen: 5.8 MB plus html/js, within the
  15 MB budget and the 10 MB aim.
- Client compressed code (`gzip -9` wasm): 20.6 MB, within the 25 MB budget.
  The baseline wasm gzipped to 24.4 MB.
- No dedicated workers are created by the web shell, and there is no
  `SharedArrayBuffer` or JSPI dependency.

Title bootstrap phases on the optimized local build: `pageStart` to wasm ready
1.73 s, `Bootstrap.bootStrap()` finishes at 6.54 s, `new Minecraft(config)`
finishes at 18.52 s (resource reload and model/texture setup dominate), and
the title screen accepts input at 20.0 to 20.4 s.

## Remaining ceilings

- Local timings are software-rendered SwiftShader numbers on a desktop CPU.
  Reference low-end Chromebook measurements for warm title, cold title and
  first playable frame are still pending.
- Title process-tree RSS on the local SwiftShader setup is about 2.24 GB, of
  which 438 MB is the title JS heap; the 200 MB process RSS budget is not met
  locally and needs work on live resource and object retention after the
  reference measurement exists. In-world process RSS, including the GPU
  process, is also far above the 600 MB budget locally.
- Local in-world sample FPS is software-limited at about 8.5 FPS. The
  reference-GPU 30 FPS gate has not been measured.
- The title bootstrap still spends about 12 s in Java resource reload and
  client construction; more compiler/runtime work is needed to approach the
  cold title budget on a low-end machine.
- OpenAL audio, FreeType, `STBImageResize` and some WebGL2 array/3D texture and
  indirect draw paths remain incomplete, as recorded for the bare vanilla tag.
