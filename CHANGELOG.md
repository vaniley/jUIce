# Changelog

## 0.1.0-alpha.5

- Add subtle text-field micro-tremor on click, typing, and deletion, plus spring-animated character emergence from slightly below with opacity fade-in. Add `Text Field Tremor` and `Character Pop Lift` settings under **More → Text Fields & Transitions** (preserving schema version 3 compatibility).
- Prevent right-clicking inactive sliders in `jUIce Settings` from resetting values, and refresh dependent shine control states live when dragging `Button Shine Opacity`.
- Place the `jUIce Settings` button in the next free cell of `OptionsScreen`'s grid layout, use a weak screen reference in `SliderImpactPresentation`, and remove an unused import in `CheckboxMixin`.
- Replace the scripted tooltip preview in `README.md` with an in-game Minecraft 26.3 capture.

## 0.1.0-alpha.4

- Make deferred tooltips follow the cursor: the corner nearest the cursor trails it slightly and the rest of the tooltip swings around that corner and settles. Add Tooltip Follow Lag and Tooltip Swing settings. Saved profiles receive the defaults without a schema change.
- Keep tooltip follow stable on long frames and when the positioner flips sides or the screen changes. Only cursor-positioned tooltips move, and the tooltip stays inside the viewport.

## 0.1.0-alpha.3

- Add tunable button press springs, compression, and shine timing.
- Add slider track emphasis, drag stretch, smoothing, and optional screen shake when fast drags reach the ends of the track.
- Refine inventory item motion, tooltip rendering, list highlights, menu arrivals, and HUD feedback.
- Group settings into scrollable sections with Basic and Advanced views, per-tab reset, and schema version 3 migration.
- Package the new jUIce icon and adopt GPL-3.0-only.

## 0.1.0-alpha.2

- Animate deferred vanilla tooltips with a brief fade and restrained scale.
- Add smooth wheel scrolling, hovered row and scrollbar feedback to standard selection lists.
- Animate text field focus and caret while preserving the original editing and IME behavior.
- Add a brief appearance for supported menus, with optional per-widget stagger.
- Add HUD feedback for the hotbar, experience, health, hunger, effects, and action-bar notifications.
- Add the More settings tab and schema version 2 migration for existing profiles.

## 0.1.0-alpha.1

- Target Minecraft 26.3 on Fabric and Java 25.
- Add a standalone animation core with analytic springs, tweens, interpolation, and independent channels.
- Animate vanilla button and slider extraction with original input geometry.
- Add inventory hover transforms, highlights, carried item pickup, local placement and count feedback, and durability width transitions.
- Add settings, presets, English and Russian localization, and optional Mod Menu integration.
- Add a reproducible Gradle build, automated tests, a core benchmark, and release staging guidance.
