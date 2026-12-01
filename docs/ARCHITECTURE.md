# Architecture

| Layer | Responsibility |
| --- | --- |
| `animation-core` | Scalar springs, tweens, easing, interpolation, independent channels and elapsed-time input. Plain Java with deterministic unit tests. |
| `src/main` | Client-only mod metadata, translations, and configuration persistence. Gson is supplied by Minecraft. |
| `src/client` | Fabric initialization, version-specific mixins, widget, inventory, tooltip, list, text field, transition and HUD adapters, and settings screens. |
| Gradle | Builds the client JAR and includes the core, Fabric API Base and Fabric Resource Loader as nested JARs. Mod Menu is a compile-only integration. |

Input follows vanilla code. Effect state samples the vanilla-controlled widget state, cursor, or observed inventory snapshot. The extractor reads the resulting visual transform and submits existing GUI sprites and models. States belong to the widget or screen that renders them. Inventory keeps four reusable slot records and one carried-item spring per active screen. Menu arrivals are armed by real screen changes and discarded on interruption or completion. While a standard list scrolls, visible rows and the scrollbar consume the same vanilla scroll offset used for input.

Port by keeping the pure core and configuration shared and rebuilding the client adapter against the target game's shipped names and descriptors. Reserve a separate Gradle target or branch for versions with incompatible extraction APIs. Introduce a multi-version source layout when a second target has passing build and runtime checks.
