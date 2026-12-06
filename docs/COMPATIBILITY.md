# Compatibility

jUIce targets Minecraft Java Edition **26.3** on **Fabric** and **Java 25**. The mod is installed on the client. Vanilla servers and servers with other loaders can be used wherever a client of this version can normally connect. Each version port should be built and verified against its own client jar because UI extraction signatures and layer boundaries change between versions.

## Research baseline

On 2026-12-01, Mojang listed 26.3 as the latest release and 26.4-pre-2 as a snapshot. The 26.3 release metadata specifies Java 25. The shipped client has unobfuscated Mojang names, so this target uses Fabric's unobfuscated Loom plugin and needs no separate mappings dependency. Research identified Fabric Loader 0.20.1, Loom 1.19.6, and the 26.3 Fabric API release 0.168.0+26.3. See the [Mojang version manifest](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json), [Fabric loader metadata](https://meta.fabricmc.net/v2/versions/loader/26.3), [Loom metadata](https://maven.fabricmc.net/net/fabricmc/fabric-loom/maven-metadata.xml), [Fabric API metadata](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml), and [Fabric example mod for 26.3](https://github.com/FabricMC/fabric-example-mod/tree/26.3).

The distributed 26.3 client bytecode establishes these integration seams.

| Area | Verified vanilla extraction seam |
| --- | --- |
| Buttons | `AbstractWidget.extractRenderState` checks the original hitbox and scissor before dispatching to `AbstractButton.extractWidgetRenderState`. Its `extractContents` call contains visual extraction. `extractDefaultSprite` submits the standard background before standard labels and icons. |
| Sliders | `AbstractSliderButton.extractWidgetRenderState` submits the track and handle with separate sprite calls, followed by the label. The handle can move independently of the track and input value. |
| Containers | `AbstractContainerScreen.extractContents` assigns the current hovered slot before the back highlight, slots, and front highlight passes. `extractSlot` submits real and synthetic items separately from decorations. The container origin is already applied to the pose in these passes. |
| Item models | `GuiGraphicsExtractor.item` copies the current pose into `GuiItemRenderState`. `GuiRenderer.submitBlitFromItemAtlas` uses that pose for the final model-atlas quad. The effect can use the existing item model and glint pipeline. |

These seams operate during GUI extraction. Minecraft submits the extracted render state later. Backend-specific drawing or direct OpenGL state changes at an extraction hook would bypass that contract. [Fabric rendering concepts](https://docs.fabricmc.net/develop/rendering/basic-concepts)

## Other GUI animation mods

[SmoothGui](https://github.com/Ezzenix/SmoothGui) animates screen geometry and has separate mouse and EMI integration. Its screen wrappers demonstrate how whole-screen transforms spread into background and overlay behavior. Widget-local motion keeps the transformed region smaller and can preserve vanilla coordinate handling.

[Animated GUI](https://github.com/dev-limucc/animated-gui) uses wall-clock tweens and associates inventory changes by inspecting source and destination stacks. Multiple identical stacks and server-driven updates can make such associations ambiguous. Both mods can affect container extraction. Enable overlapping effects individually when diagnosing visual conflicts.

## Mod and resource pack checks

The alpha.3 demo capture exercised vanilla menus and the player inventory on Linux/Xvfb with Mesa llvmpipe OpenGL and no optional mods. The [capture notes](TESTING.md#alpha3-demo-capture) list the tested interactions. Startup smoke tests for `0.1.0` also verified clean Mixin loading and initialization with `Fabric API 0.169.0+26.3`, `Mod Menu 21.0.2`, `Sodium 0.9.4-beta.3`, `Iris 1.12.3+26.3`, `ImmediatelyFast 1.17.1+26.3`, `REI 26.3.824`, and `JEI 31.25.0.136` (see [0.1.0 checks](TESTING.md#010-checks)); interactive in-game overlay and shader checks remain open.

The risk notes below are based on upstream source and published versions. Each mod combination needs a separate in-game check. Button sprites submitted by vanilla’s default background hook receive the face effects. Custom image buttons can use the scale and movement from the general button extraction hook.

| Project | Overlap and checks |
| --- | --- |
| [Sodium](https://github.com/CaffeineMC/sodium/releases) | Sodium's video settings use their own widgets. Assess their coverage separately from vanilla video and audio settings. |
| [Iris](https://github.com/IrisShaders/Iris) | Check resource-pack sprites, enchanted items, and overlays with shaders enabled. Select an Iris and Sodium pair accepted by their mod metadata. An [upstream report](https://github.com/CaffeineMC/sodium/issues/4009) records a 26.3 loader rejection for Sodium 0.9.3 with Iris 1.11.7. |
| [ImmediatelyFast](https://github.com/RaphiMC/ImmediatelyFast/tree/26.3) | Its 26.3 code changes GUI layer lookup and item-atlas preparation. Check overlap, clipping, glint, and nearby item decorations with the relevant optimizations enabled. |
| [ModernFix](https://github.com/embeddedt/ModernFix) | The upstream 26.3 Fabric release was unavailable in the [project version index](https://modrinth.com/mod/modernfix/versions) examined on 2026-12-01. Use the official artifact when available and verify resource reloads and repeated container opens. |
| [Mod Menu](https://github.com/TerraformersMC/ModMenu/tree/26.3) | Check the optional config entry point, opening the settings screen, and returning to the mod list. Also launch the client without Mod Menu. |
| [EMI](https://github.com/emilyploszaj/emi) | The upstream 26.3 Fabric release was unavailable in the [project version index](https://modrinth.com/mod/emi/versions) examined on 2026-12-01. Check recipe overlay placement and input routing if a compatible release becomes available. |
| [REI](https://github.com/shedaniel/RoughlyEnoughItems/tree/26.3) and [JEI](https://github.com/mezz/JustEnoughItems/tree/26.3) | These overlays share inventory screen space and input. Check recipe and usage keys, panel clicks, creative tabs, and slots adjacent to an overlay. Their custom widgets may bypass vanilla hooks. |
| Resource packs | Verify transparent button sprites and replacement hover sprites. Check 2D and 3D item models, enchanted glint, oversized models, stack counts, and tooltip layering. |
| [Chat Animation](https://modrinth.com/mod/chatanimation) | jUIce automatically disables its own chat entrance and scroll animation when `chatanimation` is loaded to prevent double movement. |

For a compatibility report, include the Minecraft, Fabric Loader, jUIce, and other mod versions, the active resource packs and graphics backend, the screen and reproduction steps, and the smallest configuration that reproduces the issue.
