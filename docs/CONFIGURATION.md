# Configuration

Open **Options → jUIce Settings** for the settings screen and interactive preview. When installed, Mod Menu links to the same settings. The controls apply immediately. **Done** or Escape saves in the background. **Cancel** restores the configuration active when the screen opened. The preview uses a vanilla diamond texture so it can also run from the title screen.

| Preset | Intent |
| --- | --- |
| Subtle | Low amplitude for a response close to vanilla |
| Smooth | Calm response with critical damping |
| Juicy | Default response with magnetism, shine, and gentle spring motion |
| Bouncy | More pronounced spring motion |
| Custom | User-defined effects and parameters |
| Reduced Motion | Stationary controls with simple highlights where applicable |

`config/juice.json` is a versioned per-profile file. It stores global enable, intensity, speed, spring parameters and debug state alongside button, slider, inventory, and extended UI options. Schema version 2 validates bounds and supplies defaults. Version 1 files retain their saved settings and inherit the selected preset’s extended UI defaults. The legacy migration still reads the unversioned or version 0 keys `motionIntensity` and `animationSpeed`. An unsupported newer schema is preserved. Before replacing invalid JSON, jUIce saves a copy as `juice.json.broken-*.bak`. The file is created when a changed configuration is first saved. Use **Restore Defaults** to restore Juicy. Preset changes retain the global enable and debug flags. Editing effect settings selects Custom.

The **More** tab has separate controls for tooltips, list scrolling and highlights, text fields, menu transitions, optional widget staggering, and the HUD effects as groups. **Reduce Motion** stays enabled when another edit switches the profile to Custom. This switch removes spatial motion, animated progress fill, shine, and caret dimming while preserving applicable opacity and highlight effects. The Reduced Motion preset also turns off the list and transition modules. Stagger is off by default in every preset.

Debug mode is off by default. In active inventory screens it displays active tracked states, update time, spring values and velocity, and original and transformed item bounds. Widget diagnostics show the original and visual geometry and spring telemetry for the hovered or keyboard-focused control. Debug rendering has its own cost. Disable it for performance comparisons.
