# Roadmap

Trident work is tracked in phases. Phase 0 records the frozen oracle, the
budgets and the clean-tree rules. Phase 1 delivers the clean vanilla port.
Phase 2 brings that port inside the budgets and makes it reliable across
browser WebGL2 implementations.

## Phase 0: baseline and rules

Status: complete. Documents live in `docs/phase-0/`.

Phase 0 froze the existing browser build as a behavior oracle, compiled the
official 26.4.1 tree as the clean baseline, inventoried the oracle delta,
recorded the branding rules and set the low-end Chromebook budgets.

## Phase 1: clean browser port

Status: complete. Tag `bare-vanilla-26.4.1` at commit `02ae806e`. Document:
`docs/phase-1/clean-port.md`.

The official 26.4.1 client boots through TeaVM wasm-gc and the Trident WebGL2
backend. The title screen, a singleplayer world, terrain, HUD, inventory and
keyboard, mouse and wheel input all work. The build uses no third-party client
code, assets or branding.

## Phase 2: optimization and compatibility

Status: in progress. Document: `docs/phase-2/status.md`.

Phase 2 covers the performance, payload, memory and browser compatibility work
needed to approach the Phase 0 budgets. Current work includes TeaVM output
reductions, resource archive splitting, WebGL2 correctness fixes for strict
ANGLE drivers, and single-file HTML packaging.

## Later phases

Not scheduled. No later phase starts before Phase 2 has reference low-end
measurements for title startup, first playable frame, frame rate and memory.
