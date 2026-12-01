# jUIce

**Give your Minecraft UI some juice.**

jUIce is a client-side Fabric mod that gives vanilla Minecraft controls a physical response while keeping their textures, layouts, and controls familiar.

| Area | Effects |
| --- | --- |
| Buttons | Hover scale, magnetic motion, diagonal shine, press, focus, highlight, shadow, and toggle response |
| Sliders | Animated handle emphasis, drag deformation, and settling |
| Extended UI | Tooltip fade and scale, smooth selection-list scrolling, text field focus and caret, short menu transitions, and HUD feedback |
| Containers | Item hover scale, magnetism, tilt, slot highlight, carried item pickup, nearby placement and count pulses, and durability width transitions on tracked slots |
| Settings | Presets, per-effect controls, live preview, English and Russian, optional Mod Menu entry point |

This alpha targets **Minecraft Java Edition 26.3** with **Fabric Loader 0.20.1 or later** and **Java 25**. Coverage and outstanding checks are recorded in [Compatibility](docs/COMPATIBILITY.md) and [Testing](docs/TESTING.md).

## Install

1. Set up a Minecraft 26.3 Fabric profile.
2. Place the jUIce release JAR in the profile's `mods` directory. The JAR includes the Fabric resource loading modules it uses. You can also install Mod Menu for a shortcut to jUIce settings.
3. Open **Options → jUIce Settings** to choose a preset or adjust effects.

jUIce runs on the client and requires no installation on a server.

## Build and run

Use JDK 25 from your terminal.

```sh
./gradlew build
./gradlew runClient
./gradlew smokeClient
./gradlew :animation-core:benchmark
```

The smoke task launches the packaged artifact in a separate test profile. The installable JAR is `build/libs/juice-0.1.0-alpha.2.jar`. See [Architecture](docs/ARCHITECTURE.md), [Configuration](docs/CONFIGURATION.md), and [Roadmap](docs/ROADMAP.md).

The repository uses the MIT License as a provisional choice pending confirmation for public release.
