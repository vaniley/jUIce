# Testing

## Automated

Run `./gradlew build` on JDK 25. Tests check analytic spring regimes, different frame steps, retargeting, edge conditions, easing, interpolation, and config loading and migration. Java compilation enables lint checks. The Gradle Wrapper checks its distribution SHA-256 and GitHub Actions validates the committed wrapper.

Run `./gradlew :animation-core:benchmark` for the core microbenchmark. Use `./gradlew smokeClient` to run a staged copy of the packaged JAR in `build/smoke-client`. This profile keeps test worlds and configuration outside normal player profiles.

The tooltip follow regressions compare a 100 ms frame against two 50 ms frames at maximum configured speed and spring frequency, check that both simulations settle to the same position and angle, and check that a hinge flip restarts from rest and the moved rectangle is clamped to the viewport.

## Client verification matrix

| Area | Scenarios to exercise |
| --- | --- |
| Menus | Title, pause, graphical and sound settings, server list, world list |
| Widgets | Fast boundary crossing, press/release, keyboard tab and activation, disabled controls, low and high slider endpoints |
| Inventory | Player, creative, chest, shulker, furnace, crafting; pickup/drop, right click, drag distribution and shift-click |
| Rendering | Adjacent items, stack counts, bar transitions, enchanted glint, 2D/3D replacement pack models, tooltip layering, rotated tooltip text and embedded images during follow swing |
| Display | GUI scales, resize, focus loss and restore, fullscreen/windowed, low/high FPS, Vulkan and OpenGL where available |
| Settings | Reset, effect changes during play, reduced motion, Russian and English, Mod Menu installed and absent |
| Integration | Each compatible mod and backend listed in [Compatibility](COMPATIBILITY.md) in isolation, then common combinations |

## Verified in the local alpha smoke test

The packaged JAR ran under Fabric Loader 0.20.1 and Temurin 25.0.5+8 on Linux/Xvfb with Mesa llvmpipe OpenGL. The test used a 960 × 540 window, the vanilla resource pack, and no optional mods. The English run used GUI scale 2. A second run of the final package used Russian and GUI scale 1.

- Opened the title screen, Options, and the world list. Opened and used the multiplayer confirmation checkbox without joining a server.
- Opened jUIce Settings from the title, dragged the preview slider, clicked the item preview, and saved the debug option. The saved file contained the changed debug flag.
- Checked Russian settings and preview text. Dragged the vanilla master volume slider to both endpoints.
- Created a local world and opened the pause screen, creative inventory, survival inventory, and a chest.
- Hovered item and empty slots. Picked up and placed items, moved a damaged pickaxe, and shift-clicked it from the hotbar into the chest. The count and durability decorations used their usual anchors.
- Ran 26 passing automated tests and checked ZIP integrity. Two forced packaging runs of the final code produced identical distributable bytes.

The matrix above tracks remaining checks, including sustained frame-time comparisons, resource packs, Vulkan and optional mod combinations.


## Alpha.2 checks

- Verified the More tab, deferred tooltip rendering, text entry and selection, and the world list's wheel and scrollbar paths with packaged alpha.2.
- Loaded an alpha.1 configuration, changed a setting and verified that the file saved as schema 2 with the new flags. Automated checks cover Custom edits and reloads with Reduce Motion retained.
- Used a separate local world to check the selected hotbar frame, XP gain, health, effect icons, and action-bar messages. X11 frame captures contained intermediate positions for the adjacent hotbar transition and XP fill. A separate Custom run with Reduce Motion moved directly to the new slot and XP values.
- Passed 34 automated tests, covering the core, config migration, tooltip timing, list scroll state, and text field feedback.

## Alpha.3 demo capture

On 2026-12-02, the packaged alpha.3 JAR ran in an isolated Minecraft 26.3 profile with Fabric Loader 0.20.1 and Microsoft OpenJDK 25.0.1. The capture used a 960 × 540 Xvfb display, Mesa llvmpipe OpenGL, GUI scale 3 in Options, the vanilla resource pack, and no optional mods. The Bouncy preset was selected.

- Recorded title-screen button hover and press, the transition to Options, FOV slider drag and settling at both limits, tooltip appearance on the world creation screen, and inventory hover, pickup, placement, and stack splitting.
- Verified the WebP originals served by Modrinth retain their animation. Gallery thumbnails are static.
- Recaptured all four demos with curved pointer paths and stronger magnetism, item tilt, and slider impact settings. Frame inspection showed the Options screen oscillate after the FOV handle reached its limit while the cursor stayed still.
- Built the updated package and verified the icon path in `fabric.mod.json`, the matching PNG inside the JAR, and archive integrity.
- Ran 50 tests with zero failures during the clean alpha.3 release build. Verified that the packaged license matches the repository's GPL-3.0 text.

## 0.1.0 checks

- Ran `./gradlew clean build` under Temurin `25.0.5+8` with 68 passing automated tests (18 in `animation-core` and 50 in the main/client test suite) and zero skipped or failed cases.
- Ran `./gradlew :animation-core:benchmark` under Java `25.0.5+8-LTS` (750,000 timed ops/round): critical spring median `24.82 ns/op`, elastic spring `51.67 ns/op`, overdamped spring `64.48 ns/op`, settled spring `5.72 ns/op`, Bézier tween `58.17 ns/op` (checksum `374997.246622`).
- Launched the packaged `build/libs/juice-0.1.0.jar` via `./gradlew smokeClient` in `build/smoke-client` (Minecraft 26.3, Fabric Loader `0.20.1`, Vulkan `1.4.312 NVIDIA 580.196.07` on `NVIDIA GeForce GTX 1070`, Wayland SDL driver, vanilla resource pack, no optional mods): loaded `juice 0.1.0` and nested `dev_juicemod_animation-core 0.1.0`, built all texture atlases, and rendered the initial onboarding screen with zero Mixin or jUIce runtime errors in `latest.log`.
- Verified mod-combination startup via `./gradlew smokeClient` on `build/libs/juice-0.1.0.jar` (Minecraft 26.3, Fabric Loader `0.20.1`, Vulkan `1.4.312 NVIDIA 580.196.07` on `NVIDIA GeForce GTX 1070`, Wayland):
  - `fabric-api 0.169.0+26.3` + `modmenu 21.0.2` (`placeholder-api 3.2.0+26.3`) + `sodium 0.9.4-beta.3+mc26.3` + `iris 1.12.3+mc26.3` + `immediatelyfast 1.17.1+26.3` (60 loaded mods): clean startup, Mixin application, atlas creation, and `Sound engine started` with zero Mixin or jUIce errors.
  - `fabric-api 0.169.0+26.3` + `modmenu 21.0.2` + `roughlyenoughitems 26.3.824` (`architectury 22.1.7`, `cloth-config 26.3.161`, 58 loaded mods): clean startup and plugin registration with zero Mixin or jUIce errors.
  - `fabric-api 0.169.0+26.3` + `modmenu 21.0.2` + `jei 31.25.0.136` (`mezz_config 0.7.1`, 56 loaded mods): clean startup, JEI runtime build (`jei:fabric_gui`), and frame rendering with zero Mixin or jUIce errors.
  - Interactive in-game UI checks inside Sodium's settings screen, Iris shader pipelines, REI/JEI inventory overlays, and custom resource packs remain open.
- Verified SHA-256 digests: `juice-0.1.0.jar` (`c32efdbe643c3be4aec4bfd1308f6acdb74603d9bcc3180dbff44db4a473634d`) and `juice-0.1.0-sources.jar` (`34c2072a335ad2731c1a369909dbb71cfba8ff58911e05bf7cc1cfd305247c50`).

## Alpha.6 checks

- Ran `./gradlew clean build` on Temurin 25 with automated tests covering `animation-core` plus config persistence (`ConfigTest`), `ChatMotion`, `BossBarMotion`, `TabListMotion`, `SubtitleMotion`, `ToastMotion`, `ContainerArrival`, `FurnaceMotion`, `TabHoverMotion`, `RecipeBookMotion`, and `AdvancementsMotion`.
- Ran `runClient` under headless `gamescope` (`960 × 540`, `NVIDIA GeForce GTX 1070`, Fabric Loader 0.20.1, Minecraft 26.3, GUI scale 2, vanilla resource pack):
  - Verified the compact `j` Options button placement next to `Done` and inspected `jUIce Settings` (`More` tab).
  - Exercised `CreateWorldScreen` menu tabs, Creative inventory tabs, Survival inventory with Recipe Book open, lit Furnace screen (`Furnace crackles` subtitles active), custom Boss Bar, Chat messages, Recipe Toast, Tab list, and Advancements screen with zero Mixin or runtime errors in `latest.log`.

## Alpha.5 checks

- Ran `./gradlew clean build` under Temurin 25.0.5+8 with 62 passing automated tests (18 in `animation-core` and 44 client tests) and zero skipped or failing cases.
- Launched the packaged JAR via `./gradlew smokeClient` in an isolated headless `gamescope` session (`960 × 540`, `NVIDIA GeForce GTX 1070`, Fabric Loader 0.20.1, Minecraft 26.3, vanilla resource pack, no optional mods):
  - At GUI scale 2, verified `OptionsScreen` button placement and typed into the `Text Field Preview` on the `More` tab, observing the box micro-tremor and spring-animated character emergence from below with opacity fade-in.
  - At GUI scale 3 with a tuned Bouncy/Custom profile, verified and captured the in-game Creative Inventory tooltip follow lag and swing (`docs/media/tooltip-follow.webp`).
