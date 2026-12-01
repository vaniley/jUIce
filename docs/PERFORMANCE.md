# Performance

Target a small increment in GUI frame time on an ordinary client, with no background animation work while gameplay shows no relevant GUI. The client uses per-widget state, a bounded reusable per-container slot pool, and vanilla render pipelines. The core benchmark measures elapsed time and reports throughput for spring updates.

```sh
./gradlew :animation-core:benchmark
```

Record JVM, hardware, sample size, and preset with each result. In-game measurements must distinguish core math, extraction and operation-wrapper overhead, and extra GUI geometry. Wrapper calls use a variadic interface, so inspect warmed-up allocations with JFR before claiming allocation-free rendering.

A local run on an AMD Ryzen 5 2600 with Eclipse Temurin 25.0.5+8 used five warm-up rounds and nine timed rounds of 750,000 operations per case.

| Case | Median (ns/op) | Measured range (ns/op) |
| --- | ---: | ---: |
| Critical spring | 18.35 | 17.47–21.08 |
| Elastic spring | 49.03 | 47.01–59.34 |
| Overdamped spring | 58.66 | 53.50–72.20 |
| Settled spring | 5.25 | 4.84–5.70 |
| Bézier tween | 55.11 | 53.27–61.65 |

## Frame-time comparison

1. Use the same game build, graphics backend, resolution, GUI scale, resource packs, and mods. Disable VSync and use the same frame limit.
2. Warm up each setup. Use a fixed test world and repeat the same pointer paths in the main menu, a large container, and a slider screen. Sample an idle interval and a moving interval separately.
3. Capture three alternating runs each for vanilla Fabric, jUIce installed and disabled, and jUIce enabled with Juicy. Record the median and 95th and 99th percentiles of frame time alongside renderer, JVM, and machine.
4. Use JFR allocation and CPU profiles to investigate a repeatable regression. Leave jUIce debug mode off. Include repeated screen opens and closures in the memory check.

No controlled in-game A/B result is available yet. Profile large selection lists separately because updates use vanilla entry repositioning as the rendered scroll offset changes.
