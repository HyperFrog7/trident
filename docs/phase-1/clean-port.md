# Phase 1: clean browser port

Status: complete. Milestone tag `bare-vanilla-26.4.1` at commit
`02ae806e`. The detailed milestone probe record is in
`docs/phase-0/vanilla-baseline.md`.

## Scope

Phase 1 built a browser client from the official Minecraft: Java Edition
26.4.1 source without using third-party client code, assets or branding. The
official tree in `official/26.4.1/` stays untouched. Mechanical javac fixes
live in `official/patches/java/` and resource overlays in
`official/patches/resources/`.

## Delivered runtime

- TeaVM fork `teavm-0.13.1-trident.40` compiles the official client to
  wasm-gc. The release jars are checked against `third_party/teavm/manifest.json`.
- The Trident WebGL2 backend in `platform/src/main/java/dev/trident/webgl2/`
  implements the RenderPearl device, command encoder, buffer, texture, pipeline
  and surface interfaces used by the client.
- GLSL ES shaders and the uniform, sampler, framebuffer and draw paths cover the
  vanilla title and in-world renderer.
- The browser platform layer in `platform/src/main/java/dev/trident/` supplies
  the resource store, the virtual file system, input events, clipboard bridge
  and client entry point.
- `web/src/main/webapp/` contains the page shell, packed resource loader and
  browser input bridge. The client boots with a packed vanilla resource
  archive and runs without a server-side runtime.

## Verified at the tag

Local probe setup: AMD Ryzen 5 7520U, 7 GB RAM, headless Chromium with ANGLE
SwiftShader software WebGL2 at 1280x720, `rd=3&sd=5` overrides.

- The title screen renders and accepts input.
- A singleplayer world is created through the normal title flow, and the
  integrated server accepts the local player.
- Terrain, sky, clouds, water, nearby entities, first-person hand, hotbar,
  health and hunger HUD, tutorial toast and the survival inventory render.
- Mouse look, walking, inventory open and close, and the virtual world
  screenshot write work.
- The status object reports `titleReady` and `worldReady`, with no render-frame
  exception in the probe run.

## Known limits carried into Phase 2

- OpenAL audio is not implemented, so the client runs without sound.
- WebGL2 array and 3D texture paths, indirect and multi-draw paths and some
  texture upload or copy variants remain incomplete. The vanilla path does not
  exercise all of them.
- The milestone build was a debug BALANCED build measured on software WebGL2.
  The Phase 0 performance, memory, payload and worker budgets were not yet
  signed off.
