# Trident

A browser port of Minecraft: Java Edition 26.4.1, built for speed and low-end
hardware.

Trident starts from the official 26.4.1 client source and owns its browser
runtime, compiler fork and packaging. The target is a school Chromebook class
machine: WebGL2 baseline, no WebGPU requirement, no JSPI requirement and a hard
memory budget.

## Layout

- `official/26.4.1/`: unmodified official decompiled client source and resources
- `official/metadata/`: pinned version manifest and asset index
- `official/patches/java/`: mechanical javac-compatibility fixes staged over the official source
- `official/patches/resources/`: official asset-index objects for resources the client jar only stubs (title panorama faces and overlay)
- `official/build.gradle.kts`: baseline compile of the official source
- `docs/roadmap.md`: phase overview and current status
- `docs/phase-0/`: oracle provenance, source inventory, branding audit, budgets, baseline results
- `docs/phase-1/clean-port.md`: clean vanilla browser port milestone
- `docs/phase-2/status.md`: optimization and WebGL2 compatibility status
- `scripts/phase0/`: inventory generator
- `scripts/bench/`: oracle benchmark harness and report generator
- `bench/results/`: recorded benchmark runs

## Baseline compile

The clean official source compiles with JDK 25:

```sh
export JAVA_HOME=/home/e/.local/jdks/jdk-25
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew :official:compileJava --console=plain --no-daemon
```

`official/26.4.1/` stays byte for byte untouched. Mechanical fixes for the
decompiled baseline live in `official/patches/java/` and are staged into the
build by `stageOfficialJava`.


## TeaVM fork and web runtime

TeaVM is built from our reviewed fork at `HyperFrog7/trident-teavm`
(`teavm-0.13.1-trident.40`). The release jar set, including the tooling jar the
Gradle plugin loads, is checked against `third_party/teavm/manifest.json` by:

```sh
npm run fetch:teavm
```

The web target boots the official 26.4.1 client through TeaVM wasm-gc and
WebGL2, renders the title screen, creates a singleplayer world, renders terrain,
HUD and inventory, and accepts keyboard, mouse and wheel input. The current
working milestone is recorded in `docs/phase-0/vanilla-baseline.md` and tagged
`bare-vanilla-26.4.1`. Optimization changes and local measurements are in
`docs/phase-0/optimization-notes.md`, with the current phase summary in
`docs/phase-2/status.md`.

```sh
npm run build:web
```

`web/build/web/` holds `index.html`, `trident-input.js`, `trident-pack.js`,
`trident-assets.pack.gz`, `trident-assets-data.pack.gz` and
`wasm-gc/trident.wasm`. The title archive loads with the wasm module in
parallel; the data archive starts after the title screen is usable. Web builds
default to compact wasm-gc output with the TeaVM optimizer enabled on top of
fast dependency analysis (`tridentCompact=true`, `tridentFastOptimize=true`,
`teavm.fastGlobalAnalysis=true`, `tridentOptimization=BALANCED`). Full wasm
builds run in GitHub Actions (`client-probe.yml`, 12 GB Gradle heap) because the
local 7 GB host cannot hold the compiler heap. The runtime is built with the
Trident TeaVM jar overrides only; no Eaglercraft jars, sources or assets are
used.

## Phase map

- Phase 0 (complete): baseline oracle, clean-tree rules and budgets
- Phase 1 (complete): clean vanilla browser port, tagged `bare-vanilla-26.4.1`
- Phase 2 (in progress): optimization, WebGL2 compatibility and packaging

`docs/roadmap.md` is the top-level index. Phase 1 is recorded in
`docs/phase-1/clean-port.md` and Phase 2 in `docs/phase-2/status.md`.

## Phase 0

Phase 0 fixes the baseline before the clean port starts:

- keep the current working browser build frozen as a behavior oracle
- compile the official source tree as the clean baseline
- inventory every modified game file and every platform integration touchpoint
- record visible branding that must leave the clean tree
- measure oracle boot, frame timing and memory on a repeatable rig
- set the budgets every later stage has to pass

The oracle is held outside this repository at `../trident-oracle/` and in the
`minecraft-web` repository under tag `trident-oracle-161a3d67`.

### Phase 0 documents

- `docs/phase-0/oracle-provenance.md`: frozen oracle commit, artifact hash and official inputs
- `docs/phase-0/source-inventory.md`: oracle delta against the official source
- `docs/phase-0/branding-audit.md`: visible Eaglercraft branding and the clean-tree rules
- `docs/phase-0/budgets.md`: low-end targets and how they are measured
- `docs/phase-0/baseline-results.md`: oracle baseline numbers on the desktop SwiftShader rig

### Rebuilding the Phase 0 records

```sh
node scripts/phase0/inventory.mjs
node scripts/bench/oracle-bench.mjs --repeats 3 --timeout 140
node scripts/bench/bench-report.mjs
```
