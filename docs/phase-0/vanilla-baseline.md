# Bare vanilla baseline

The official Minecraft Java Edition 26.4.1 client now boots and plays in the
browser through the Trident TeaVM fork and WebGL2 backend. The working commit is
tagged `bare-vanilla-26.4.1`. This is the frozen starting point for the
optimization work that follows.

## What is verified

- The client boots on the title screen and creates a singleplayer world through
  the normal title screen flow.
- The integrated server starts and accepts the local player.
- Terrain, sky, clouds, water, entities near spawn, first-person hand, hotbar,
  health and hunger HUD, tutorial toast and the survival inventory screen render.
- Mouse look, walking with W, and closing and opening the inventory with E work.
- The world keeps ticking and rendering after the first frame, including the
  automatic world screenshot write through the virtual filesystem.
- No render-frame exception remains in the local probe run, and the status
  object reports `worldReady: true`.

## Local probe setup

- Host: AMD Ryzen 5 7520U, 7 GB RAM, headless Chromium with ANGLE SwiftShader
  software WebGL2 at 1280x720.
- Build: `client-probe.yml` with `optimization=BALANCED`, `debug=true`,
  `fast=true`, `heap=8g` (CI artifact `trident-client-web`).
- Query overrides: `rd=3&sd=5` on the page, which only lowers render and
  simulation distance for the local software-rendered test. The default options
  path is unchanged.
- Timings on this debug software build are not reference-machine budget values:
  title ready about 22 to 24 s, player joined about 64 to 65 s, `worldReady`
  about 86 to 87 s. The normal automated frame loop yields once per client tick
  so the single-threaded TeaVM runtime can service both the client and the
  integrated server.

## Screenshot checks

Probe captures under `/tmp/world3-*.png` confirmed the following after the
first in-world frame:

- `before`: first-person overworld view with grass, trees, sky and HUD.
- `turn`: mouse movement changed the yaw to face a tree and terrain.
- `move`: holding W moved the player forward.
- `inv`: pressing E opened the survival inventory with the player model,
  crafting grid and inventory slots.

The images are local test artifacts and are not committed.

## Known ceilings at this tag

- OpenAL is not implemented, so Minecraft logs the usual SoundSystem failure
  and runs without audio.
- The probe uses a debug BALANCED build and software WebGL2. Performance,
  memory, payload size, worker count and compressed code budgets are not signed
  off on the reference low-end machine yet.
- Default render distance without the `rd` override and long-session stability
  have not been measured.
- WebGL2 backend gaps remain for array and 3D textures, indirect and multi-draw
  paths, and some texture upload/copy variants that the current vanilla path
  does not exercise.
