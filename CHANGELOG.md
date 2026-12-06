# Changelog

## 0.1.0

First stable release for Minecraft Java Edition 26.3, Fabric Loader 0.20.1+, and Java 25, graduating from `0.1.0-alpha.1` through `0.1.0-alpha.6`:

- **Buttons, toggles & sliders**: Magnetic hover, diagonal shine, spring press and toggle pulse, slider handle stretch and lag, track emphasis, and optional screen shake on fast edge impact.
- **Inventory & containers**: Item hover tilt and magnetism, slot highlights, pickup/placement/stack pulses, durability bar transitions, container screen pop-in arrival, creative tab lift, recipe book slide-in and tile hover, and furnace flame/progress smoothing.
- **Menus, tooltips, lists, text & advancements**: Deferred tooltip fade, resize ease, and cursor-follow lag and swing; smooth wheel scrolling and row highlights in selection lists; text-field focus, caret fade, click/type tremor, and character pop-in; menu arrival transitions and optional stagger; advancements inertial pan and node hover scaling.
- **HUD & overlays**: Smooth hotbar selection, XP, health, hunger, effects, action-bar notifications, chat entrance/scroll (auto-yielding to `chatanimation`), boss bar health smoothing, player tab list reveal, subtitle slide-in, and toast gliding.
- **Settings & localization**: Compact `j` Options entry next to `Done`, optional Mod Menu integration, live previews, Basic and Advanced views, 6 presets (`Subtle`, `Smooth`, `Juicy`, `Bouncy`, `Custom`, `Reduced Motion`), schema v3 persistence with legacy migration, and full English and Russian translations.

## 0.1.0-alpha.6

- Add spring-animated chat message entrance and smooth scroll interpolation (automatically yields when `chatanimation` is loaded).
- Add spring-smoothed boss bar health fill/drain and subtle vertical hit/entrance nudge.
- Add crisp slide-and-scale reveal for the multiplayer player tab list when holding `Tab`, plus horizontal slide-in for newly audible HUD subtitles and underdamped spring entrance/slot gliding for toasts.
- Add brief container screen pop-in arrival (keeping full-screen background dim unscaled), hover/selection lift on menu and creative tabs, slide-in for the recipe book drawer, hover scaling on recipe tiles, and spring smoothing on furnace flame and smelting progress bars.
- Add inertial drag coasting, smoothed wheel scrolling, and node hover scaling to the advancements screen.
- Replace the wide Options menu settings button with a compact `j` icon button next to `Done`, and add per-feature toggles under **More → Screens / HUD** with English and Russian translations.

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
