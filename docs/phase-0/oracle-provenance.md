# Oracle provenance

The oracle is the existing working browser build in `../minecraft-web`. It is a behavior reference for Phase 0 and later parity checks only. No code, assets or branding from it enter the clean Trident tree; the clean tree is built from official Minecraft 26.4.1 source and `dev.trident.*` code only.

## Frozen oracle build

| Item | Value |
| --- | --- |
| Repository | `HyperFrog7/minecraft-web` (private) |
| Commit | `161a3d67bdcfea3b62d169d7eacd917b7a70b0cf` |
| Commit date | 2027-01-01 04:17:42 -05:00 |
| Commit subject | Speed up standalone packaging and cache Gradle in CI |
| Tag | `trident-oracle-161a3d67` |
| CI run | `53118257922`, workflow Build standalone client |
| CI result | success, started 2027-01-01T09:17:46Z, finished 2027-01-01T09:30:28Z |
| Build mode | fast (q4 packaging) |
| Local artifact | `/home/e/repos/trident-oracle/minecraft-web-161a3d67.html` |
| Artifact bytes | 244,132,042 |
| Artifact sha256 | `bb1325e63faf387204363aae8ec84c77bcf2861e0622344b90cfc846bc53772c` |

The artifact was re-hashed on local disk after copying from the CI artifact download and matched the recorded sha256.

## Official inputs

| Input | Location | Size | Digest |
| --- | --- | ---: | --- |
| Version manifest entry | `official/metadata/26.4.1.json` | 48 KiB | sha256 `b0e7f5a121135215c64a5476fef26b7051e90f0e5201b9057d61cf566b074ca3` |
| Asset index 36 | `official/metadata/asset-index-36.json` | 613 KiB | sha256 `35073ab9ea74b14f7ba02c2ebe47c058e0f54542169ba2df7c111a3e55d6647c` |
| Official client jar | `/home/e/repos/trident-oracle/client-26.4.1.jar` | 42,629,497 | sha1 `c51ee711a01fe08367403248f57ab6be85b372ac`, sha256 `32a48281531d930e37901a7dda4bfa945f4ad92cbd3bd00308bfcc63a52809a1` |
| Staged official source | `official/26.4.1/` | 61,109,981 in 29,611 files | manifest sha256 `e3f379e308ae4de66b4ea866f24dcb5848631f1f1f0d081122c1e7563405f632` |

Version metadata from `official/26.4.1/version.json`:

- id `26.4.1`, world version 5141, protocol version 779
- resource pack version 104.0, data pack version 129.0
- build time 2026-12-17T14:34:37+00:00
- Java component `java-runtime-epsilon`, Java 25
- main class `net.minecraft.client.main.Main`

## Source verification

`scripts/phase0/inventory.mjs` compared every official file in `official/26.4.1/` against the copy under `../minecraft-web/game/src/main/java` and `game/src/main/resources` before the inventory was generated. The comparison found zero copy mismatches: all 7,537 official Java files and 22,067 official resource files match the oracle's copies byte for byte, so the delta measured in `source-inventory.md` is the oracle's edits, not a staging error.

The full per-file manifest with sizes and sha256 digests lives in `docs/phase-0/official-manifest.json`.

## Reproducing the oracle

The oracle is not rebuilt as part of Trident. Its tag `trident-oracle-161a3d67` in `../minecraft-web` identifies the exact source; the CI run above produced the single HTML from that commit. `scripts/bench/oracle-bench.mjs` benchmarks the frozen HTML with hard timeouts and writes `bench/results/oracle-baseline.json`.

The local JDK used for the clean-tree baseline compile is JDK 25 at `/home/e/.local/jdks/jdk-25`; `./gradlew :official:compileJava` uses it and builds 11,761 classes with 10 deprecation warnings.
