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

## Post-milestone optimization pass

After the `bare-vanilla-26.4.1` milestone (`02ae806e`), the title path was
optimized in small focused commits. Local numbers are still headless Chromium
with SwiftShader, run on the same host with `rd=3&sd=5`, and are useful for
relative comparison only.

| Commit | Change | Title ready (s) | Title JS heap (MB) |
| --- | --- | ---: | ---: |
| `61432420` | panorama byte-array reconstruct | 19.78 to 19.93 | 375.8 |
| `f8d46296` | bulk native image copies, array mip and solidify paths | 15.92 to 16.25 | 376.5 |
| `75a23b19` | model discovery slots, maps and variant parsing | included below | |
| `2e055bdd` | release native blocks, zero-copy image buffers, fast base64 | 15.58 to 15.79 | 343.1 |
| `cecbb036` | CPU assembly of atlas mip levels | 14.68 to 14.84 | 343.8 |
| `08d6fac1` | cached Identifier hash codes | 14.55 to 14.66 | 343.1 |
| `6fe2d78f` | lazy block state occlusion, skylight and support checks | 12.30 to 12.37 | 327.6 |
| `58e57575` | indexed block state neighbour construction, cached property validation | 12.13 to 12.27 | 328.3 |
| `212345d9` | lazy block state property codecs | 12.02 to 12.15 | 325.8 |
| `c3452e15` | lazy block state collision caches | 11.75 to 12.10 | 324.1 |
| `3076e312` | lazy block state light, shape occlusion, map colour, fluid and tick flags | 11.96 to 12.07 | 324.2 |
| `d20664c5` | shared variant roots across identical selector definitions, merged as `109eabb7` | 12.12 to 12.24 | 324.2 to 325.2 |
| `90dda262` | model, blockstate and item resources loaded in one task each | 10.04 to 10.09 | 323.3 to 324.1 |

Profile runs behind those changes (`profile-2` through `profile-7`, not merged):

- `Bootstrap.bootStrap()` was dominated by `Blocks` class initialization.
  Block states are now created with indexed neighbour tables, property
  validation skips repeated shared property objects, and the block state
  caches (occlusion, skylight, face support, collision) build on first use
  instead of during class initialization. On the same host, `bootstrapCoreAt`
  moved from about 6.2 s to about 3.6 s.
- `TextureAtlas.uploadInitialContents` used one scratch texture and GPU blit per
  static sprite. Assembling each mip level on the CPU into one image dropped
  the atlas upload phase from 1313 ms to 426 ms; the blocks atlas alone moved
  from 856 ms to 332 ms. Per-sprite mip generation for the blocks atlas fell
  from 591 ms to 173 ms after array-based mip generation.
- `ModelDiscovery` allocation reductions cut `discover` block roots from
  1627 ms to 1350 ms and item roots from 852 ms to 640 ms.
- `MemoryUtil.nmemFree` now removes the block and its address entry, so the
  native block table no longer retains freed buffers. `TextureUtil` and
  `NativeImage` read byte-array resources without extra copies, and
  `NativeImage` copies and fills through pixel arrays.
- Lazy block state caches had to be validated in world as well: the local
  `probe-world3` flow reached a playable in-world frame on the `c3452e15`
  artifact in about 61.7 s with title ready at about 12.2 s, no page errors and
  the same screenshots flow as earlier builds.
- `profile-6` and `profile-7` added listener, model manager and constructor
  markers. On that stack, model loading took 5.6 s of the 7.6 s constructor:
  model JSON parse 379 ms, blockstate load 1.24 s, item info 163 ms, discovery
  1.89 s, model bake 843 ms and the rest in graph bookkeeping. Most of the
  remaining cost came from creating one `CompletableFuture` per resource in
  `loadBlockModels`, `loadBlockStates` and `ClientItemInfoLoader`: TeaVM runs
  these inline but still pays future, continuation and array overhead for
  7,200+ resources. Loading each set in a single task dropped client
  construction from about 11.4 s to 9.3 s and the title from about 12.1 s to
  about 10.05 s. The `90dda262` artifact also reached an in-world frame at
  61.6 s with title ready at 10.3 s, `levelAt` 59.3 s, no page errors (only the
  expected missing OpenAL device warning).

Title archive size is unchanged at 6,175,323 bytes gzipped; the deferred data
archive is 3,041,051 bytes gzipped. The raw wasm is about 111.3 MB. The 20.6 MB
gzip -9 compressed wasm measurement from the earlier table is still the
reference for the code budget; this pass did not change the runtime module
size materially.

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
- The local title path now spends about 10.0 to 10.1 s from page start to
  usable title, including 1.6 s of wasm load, 3.6 s of bootstrap and about
  5.7 s of client construction and resource reload; more runtime and
  data-loading work is needed to approach the cold title budget on a low-end
  machine.
- OpenAL audio, FreeType, `STBImageResize` and some WebGL2 array/3D texture and
  indirect draw paths remain incomplete, as recorded for the bare vanilla tag.
