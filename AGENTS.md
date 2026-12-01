# jUIce contributor instructions

- Keep source code, documentation, commits, and default strings in English. Add Russian translations alongside new user-facing English strings.
- Follow the workspace RTK instructions in `/home/user/.codex/RTK.md` when available. Use official release metadata, target client bytecode, and upstream source for Minecraft and Fabric API research. Use the workspace OmniRoute search tool when available.
- Use Java 25 and `./gradlew`. Run `./gradlew build` for changes to code or the build. Run `./gradlew :animation-core:benchmark` for core performance changes.
- Keep the animation core independent of Minecraft, Fabric, system time, and render state. Pass monotonic elapsed time into animation state.
- Keep version-specific hooks small and anchored to a verified vanilla extraction call. Preserve hitboxes, focus, narration, action timing, inventory and network behavior.
- Scope all temporary render-state changes around extraction and restore them in `finally`. Use vanilla sprites, models, and render pipelines.
- Verify reproducible visual failures in an isolated client instance. Record the version, graphics backend, GUI scale, and tested mod combination.
- Update the compatibility, testing, and task documents when scope or verification changes.
- Preserve existing user edits. Use Conventional Commits. Publishing, tagging a public release, and pushing require explicit authorization.
