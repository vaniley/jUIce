<div align="center">
  <img src="src/main/resources/assets/juice/icon.png" width="128" height="128" alt="jUIce logo">
  <h1>jUIce</h1>
  <p><strong>Give your Minecraft UI some juice.</strong></p>
  <p>Client-side motion for the vanilla interface of Minecraft Java Edition.</p>
  <p>
    <a href="https://modrinth.com/mod/juice-ui">Modrinth</a> ·
    <a href="https://github.com/vaniley/jUIce/releases">GitHub Releases</a> ·
    <a href="docs/CONFIGURATION.md">Configuration</a>
  </p>
  <p><strong>Minecraft 26.3</strong> · <strong>Fabric</strong> · <strong>Java 25</strong></p>
</div>

jUIce gives buttons, sliders, inventory items, and other vanilla UI elements a physical response. Buttons follow the cursor and compress on click. Slider handles stretch during a drag. Items tilt on hover and pulse when moved. The vanilla textures, layout, and input are preserved.

## See it in motion

Recorded in Minecraft 26.3 with a tuned Bouncy preset. Select a preview to open the full-size animation.

| Magnetic buttons | Slider impact and shake |
| --- | --- |
| [![A menu button follows the cursor, catches a glint, and compresses on click](https://cdn.modrinth.com/data/1yrCmlkq/images/c9c4b6067dff874ced132b760b7d7e392a650518.webp)](https://cdn.modrinth.com/data/1yrCmlkq/images/c9c4b6067dff874ced132b760b7d7e392a650518.webp) | [![The Options menu shakes and settles after the FOV slider hits its limits](https://cdn.modrinth.com/data/1yrCmlkq/images/d77eb700351acad208608f04ba6ba80a594f8af2.webp)](https://cdn.modrinth.com/data/1yrCmlkq/images/d77eb700351acad208608f04ba6ba80a594f8af2.webp) |
| **Tooltip follow and swing** | **Inventory feedback** |
| [![The tooltip corner trails the cursor while the rest of the tooltip swings around it and settles in Creative Inventory](https://cdn.modrinth.com/data/1yrCmlkq/images/04f1eeb903a7a0b1e91b70c154265f0ecd045f36.webp)](https://cdn.modrinth.com/data/1yrCmlkq/images/04f1eeb903a7a0b1e91b70c154265f0ecd045f36.webp) | [![Inventory items lean toward the cursor as a player moves apples and splits an amethyst stack](https://cdn.modrinth.com/data/1yrCmlkq/images/b60931e741c479d79ac87f1a500cb89f14f93189.webp)](https://cdn.modrinth.com/data/1yrCmlkq/images/b60931e741c479d79ac87f1a500cb89f14f93189.webp) |

## What moves

| Area | Effects |
| --- | --- |
| Buttons and toggles | Magnetic hover, diagonal shine, spring press, focus emphasis, and toggle feedback |
| Sliders | Handle stretch and lag, track emphasis, settling, and optional screen shake when a fast drag hits the end of the range |
| Inventory | Item tilt and hover scale, slot highlights, pickup and placement feedback, stack pulses, durability bar transitions, brief container screen pop-in, creative tab lift, recipe book slide-in and tile hover, and furnace flame/progress smoothing |
| Menus and text | Compact `j` Options entry next to Done, tooltip transitions with cursor-follow lag and swing, smooth scrolling in supported lists, menu tab feedback, advancements inertial pan and node hover, text-field focus, click/type tremor, spring character pop-in, caret feedback, and short menu arrivals |
| HUD | Animated hotbar selection, XP, health, hunger, effects, action-bar feedback, chat entrance/scroll, boss bar health smoothing, player tab list reveal, subtitle slide-in, and toast gliding |

## Install

1. Set up **Minecraft Java Edition 26.3** with **Fabric Loader 0.20.1 or later** and **Java 25**.
2. Download the jUIce JAR from [Modrinth](https://modrinth.com/mod/juice-ui/versions) or [GitHub Releases](https://github.com/vaniley/jUIce/releases) and place it in the profile's `mods` folder. The required Fabric resource loader modules are bundled. Mod Menu is optional.
3. Launch the game and open **Options → j** (or via **Mod Menu**).

jUIce runs on the client and can be used in singleplayer and on servers that accept a vanilla 26.3 client. See the [compatibility notes](docs/COMPATIBILITY.md) for tested environments and mod combinations.

## Tune the motion

Start with **Juicy** for the default feel, **Subtle** for smaller movement, **Smooth** for a calmer response, or **Bouncy** for more pronounced spring motion. **Reduced Motion** keeps applicable highlights while removing spatial effects.

The settings screen has a live preview and Basic and Advanced views. Adjust global intensity and speed or fine-tune individual effects, including button magnetism, slider impact, and inventory tilt. Settings are available in English and Russian. See the [configuration guide](docs/CONFIGURATION.md).

## Build from source

Use JDK 25 and the Gradle wrapper.

```sh
./gradlew build
./gradlew runClient
./gradlew smokeClient
```

The distributable is `build/libs/juice-0.1.0.jar`. The smoke task launches that artifact in a separate Fabric profile. See [Architecture](docs/ARCHITECTURE.md), [Testing](docs/TESTING.md), and the [Changelog](CHANGELOG.md).

## По-русски

jUIce добавляет анимации ванильным кнопкам, ползункам, подсказкам, предметам и контейнерам, полям текста, достижениям и элементам HUD. Для установки нужны **Minecraft Java Edition 26.3**, **Fabric Loader 0.20.1 или новее** и **Java 25**. Поместите JAR в папку `mods` и откройте **Настройки → j** (или через Mod Menu). Там можно выбрать пресет, уменьшить движение и настроить отдельные эффекты.

## License

Copyright © 2026 jUIce contributors. jUIce is licensed under the [GNU General Public License, version 3 only](LICENSE).
