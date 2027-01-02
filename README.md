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
- `docs/phase-0/`: oracle provenance, source inventory, branding audit, budgets, baseline results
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
(`teavm-0.13.1-trident.27`). The release jars are checked against
`third_party/teavm/manifest.json` by:

```sh
npm run fetch:teavm
```

The current web target is a minimal runtime probe that compiles with the fork,
creates a WebGL2 canvas and paints a frame:

```sh
npm run build:web
npm run smoke:web
```

`web/build/web/` holds `index.html`, `wasm-gc/trident.wasm` and
`wasm-gc/trident.wasm-runtime.js`. The runtime is built with the Trident TeaVM
jar overrides only; no Eaglercraft jars or sources are used.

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
