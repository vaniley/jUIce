# Release staging

1. Confirm the license, platform project ownership, repository URL, and publication permission.
2. Update the version in `gradle.properties` and the changelog.
3. Run `./gradlew clean build` under Java 25. Verify the installable JAR and checksum its contents with `sha256sum build/libs/juice-<version>.jar`.
4. Run `./gradlew smokeClient` to smoke-test a staged copy of the installable JAR in an isolated Fabric 26.3 profile before release. Record confirmed compatibility.
5. Prepare Modrinth and CurseForge entries with Minecraft 26.3, Fabric, client-only, the release channel, and the changelog. Retain the source archive alongside the distributable binary. Mod Menu is optional. The required Fabric resource loader modules are packaged in the mod.

CI stores build artifacts for review. Public tags and uploads require release approval and stay out of build workflows.
