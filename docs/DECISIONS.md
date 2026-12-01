# Decisions

## 001 · Minecraft 26.3 with Fabric and Java 25

Use the current stable release with unobfuscated Mojang names and Fabric's non-remapping Loom plugin. Pin exact development versions and expose runtime compatibility for the tested game version.

## 002 · Boundaries at visual extraction

Use local Mixin hooks on vanilla extraction calls. Local visual transforms keep input, screen data, server traffic, and narration in the game. Existing pipelines retain textures, scissor handling, and item-model processing.

## 003 · Elapsed time and closed-form spring updates

Use monotonic wall-time deltas, explicit elapsed-time inputs, and closed-form damped oscillator solutions. Integrate toward spring targets while retaining velocity. Long client pauses can clear ephemeral effects.

## 004 · Resource loading and settings

Use Minecraft's Gson and vanilla widgets to keep the settings path independent of optional integrations. Vendor the two Fabric modules used for translation resource discovery. Keep Mod Menu as a compile-only integration.

## 005 · Inventory feedback stays local

Observe recent carried and hovered stack changes for local feedback. Animate the presentation of a changed stack without moving a copy between slots. A quick move may update multiple identical stacks, so infer no trajectory from those changes.

## 006 · Release and licensing

Use MIT provisionally. Confirm the license, platform accounts, and project metadata before public release. CI builds artifacts without publishing them.


## 007 · List wheel motion uses one scroll offset

Advance the standard selection list's vanilla scroll position while wheel inertia is active. Draw, click, and locate rows in this one coordinate space. Release pending wheel motion on direct keyboard or scrollbar updates.

## 008 · Screen motion is tied to actual navigation

Arm a short arrival on selected menu screen changes. Screen initialization and layout rebuilds keep their existing lifecycle. Animate common controls locally and fade a low-opacity scrim before deferred elements. Close or redirect immediately on vanilla input. Delay only the small visual lift when stagger is enabled.
