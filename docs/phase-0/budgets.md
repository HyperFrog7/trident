# Low-end budgets

These are the pass/fail targets for the browser build on a school Chromebook class machine: 4 GB RAM, dual-core Celeron or ARM CPU, weak integrated GPU, WebGL2 baseline. WebGPU is optional and never required. No JSPI and no SharedArrayBuffer dependence.

Every later stage is checked against these budgets. A stage that regresses a budget does not pass for that metric even if it adds features.

## Budget table

| Budget | Target | Measured as |
| --- | --- | --- |
| Warm title | 4 s or less | navigation start to the title screen accepting input, warm HTTP cache, on the reference low-end machine |
| Cold title | 8 s or less | navigation start to the title screen accepting input, cold HTTP cache, on the reference low-end machine |
| First playable frame | 10 s or less | navigation start to the first in-world frame where the player can move, new world creation included, on the reference low-end machine |
| In-world frame rate | 30 FPS at 1280x720, render distance 3 | frame rate over a 30 s walking and turning sample in a flat world with default simulation distance |
| Title memory | 200 MB or less | sum of browser process RSS for the page while sitting on the title screen, after garbage collection settles |
| In-world memory | 600 MB or less | sum of browser process RSS after five minutes in the test world, including worker threads |
| Workers | `min(hardwareConcurrency - 1, 3)` or fewer | peak live dedicated worker count during title and in-world samples |
| Title payload | 15 MB or less, aim 10 MB | compressed bytes fetched from the origin to reach the title screen, excluding service worker install artifacts counted separately in client code |
| Client code | 25 MB compressed or less | compressed JavaScript, Wasm modules, workers and service worker bytes shipped with the build |

Notes:

- The 200 MB and 600 MB memory budgets count the whole page process tree, because a school Chromebook's 4 GB is shared with Chrome and the OS. JS heap and Wasm linear memory are reported separately during development for diagnosis.
- Render distance 3 means 3 chunks; simulation distance defaults to the render distance unless a scenario says otherwise.
- Frame rate is reported as mean FPS over the sample plus median, p95 and max frame intervals. The 30 FPS gate uses mean FPS at the target resolution and render distance; p95 intervals are recorded to catch hitches.
- Title payload and client code are measured with transfer compression enabled (Brotli or gzip depending on host support) and also recorded uncompressed.
- The reference low-end machine is needed for budget verdicts. The current local host is a desktop Ryzen 5 7520U running headless Chromium with SwiftShader; it is suitable for relative iteration but not for signing off these targets.

## Baseline comparison

The frozen oracle at `minecraft-web` commit `161a3d67` is the starting reference. Its local baseline (see `baseline-results.md`) on the desktop SwiftShader rig:

| Measure | Oracle baseline (desktop, SwiftShader, local file) | Budget | Gap |
| --- | --- | --- | --- |
| Title ready | 34.6 s median from navigation start | 4 s warm / 8 s cold on reference Chromebook | far outside; portable layer and smaller payload required |
| First playable frame | not measured in Phase 0 (world join pending) | 10 s | pending |
| In-world FPS | not measured in Phase 0 | 30 FPS at 720p RD3 | pending |
| Title JS heap | 615 MB | counted in process RSS budget | far outside |
| Title process tree RSS | 2.77 GB | 200 MB | far outside |
| Title payload | 244 MB single HTML | 15 MB (aim 10 MB) | about 16x over aim |
| Workers | up to 3 separate Wasm workers in the oracle architecture | `min(threads - 1, 3)` | architecture to keep bounded |
| Client code | not isolated in the single-HTML oracle | 25 MB compressed | pending |

The oracle's 49 FPS sample on desktop SwiftShader does not transfer to a low-end Chromebook, which is why the frame budget is a hard gate measured only on the reference class machine.

## How budgets are checked

- `scripts/bench/oracle-bench.mjs` establishes the measurement pattern for the oracle: hard timeouts, repeated runs, CDP metrics, process tree RSS, frame sampling and screenshot capture.
- Trident adds an equivalent bench script for its own build and runs it on the low-end reference and on the desktop rig. Both JSON outputs are committed under `bench/results/`.
- Title payload and client code byte counts come from the built `dist/` tree and a headless load that records transfer sizes.
- Worker count is recorded from a page-side counter and the Chromium process list.
- Each roadmap stage from Stage 3 onward states which budget rows it is checked against and records the measured values in its stage report.
