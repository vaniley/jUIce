# Configuration

Open **Options → j** (compact icon next to **Done**) for the settings screen and interactive preview. When installed, Mod Menu links to the same settings. The controls apply immediately. **Done** or Escape saves in the background. **Cancel** restores the configuration active when the screen opened. The preview uses a vanilla diamond texture so it can also run from the title screen.

| Preset | Intent |
| --- | --- |
| Subtle | Low amplitude for a response close to vanilla |
| Smooth | Calm response with critical damping |
| Juicy | Default response with magnetism, shine, and gentle spring motion |
| Bouncy | More pronounced spring motion |
| Custom | User-defined effects and parameters |
| Reduced Motion | Stationary controls with simple highlights where applicable |

`config/juice.json` is a versioned per-profile file. It stores global enable, intensity, speed, spring parameters and debug state alongside button, slider, inventory, and extended UI options. Schema version 3 adds press spring tuning, shine cooldown and probability, slider track swell and edge impact (with optional vertical/tilt shake), stack/pulse scales, and fine-grained extended UI settings. Schema version 2 validates bounds and supplies defaults. Version 1 files retain their saved settings and inherit the selected preset’s extended UI defaults. The legacy migration still reads the unversioned or version 0 keys `motionIntensity` and `animationSpeed`. An unsupported newer schema is preserved. Before replacing invalid JSON, jUIce saves a copy as `juice.json.broken-*.bak`. The file is created when a changed configuration is first saved. Use **Restore Defaults** to restore Juicy or **Reset This Tab** inside any category tab to reset only that section. Preset changes retain the global enable and debug flags. Editing effect settings selects Custom.

Each category tab presents a scrollable list grouped into labeled sections with descriptive tooltips, Basic/Advanced mode switching, modified-from-default markers, inactive states for disabled sub-options, and right-click / Backspace reset on numeric sliders. Button shine defaults to a 2-second per-element cooldown and a random probability so cursor micro-touches do not trigger a glint every frame.

The **More** tab has controls and fine-tuning for tooltips (including follow lag and swing angle), list scrolling and highlights, text fields (focus blend, caret pulse fade, click/type tremor, and character pop lift), menu transitions, optional widget staggering, container/tab/recipe-book/furnace animations, advancement pan/node motion, and HUD/overlay effects (hotbar, XP, health, hunger, effects, chat entrance/scroll, boss bars, player tab list, subtitles, and toasts). **Reduce Motion** stays enabled when another edit switches the profile to Custom. This switch removes spatial motion, including tooltip follow and swing, text tremor and character pop-in, animated progress fill, shine, and caret dimming while preserving applicable opacity and highlight effects. The Reduced Motion preset also turns off the list and transition modules. Stagger is off by default in every preset.

Debug mode is off by default. In active inventory screens it displays active tracked states, update time, spring values and velocity, and original and transformed item bounds. Widget diagnostics show the original and visual geometry and spring telemetry for the hovered or keyboard-focused control. Debug rendering has its own cost. Disable it for performance comparisons.
