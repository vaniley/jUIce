import net.fabricmc.loom.task.prod.ClientProductionRunTask
import org.gradle.api.tasks.bundling.AbstractArchiveTask

plugins {
    id("net.fabricmc.fabric-loom") version "1.19.6"
}

val minecraftVersion = providers.gradleProperty("minecraftVersion").get()
val loaderVersion = providers.gradleProperty("loaderVersion").get()
val modMenuVersion = providers.gradleProperty("modMenuVersion").get()
val modVersion = providers.gradleProperty("modVersion").get()
version = modVersion
group = "dev.juicemod"

repositories {
    mavenCentral()
    maven("https://maven.terraformersmc.com/releases") {
        content { includeGroup("com.terraformersmc") }
    }
}

loom {
    splitEnvironmentSourceSets()
    mods {
        register("juice") {
            sourceSet(sourceSets.main.get())
            sourceSet(sourceSets.named("client").get())
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    implementation("net.fabricmc:fabric-loader:$loaderVersion")
    val resourceLoader = "net.fabricmc.fabric-api:fabric-resource-loader-v1:3.1.2+5d24f3835d"
    val fabricBase = "net.fabricmc.fabric-api:fabric-api-base:2.1.0+83db0abb5d"
    runtimeOnly(resourceLoader)
    include(resourceLoader)
    include(fabricBase)
    implementation(project(":animation-core"))
    include(project(":animation-core"))
    compileOnly("com.google.code.gson:gson:2.14.0")
    add("clientCompileOnly", "com.terraformersmc:modmenu:$modMenuVersion") {
        isTransitive = false
    }
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("com.google.code.gson:gson:2.14.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

allprojects {
    tasks.withType<AbstractArchiveTask>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }
    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.compilerArgs.add("-Xlint:all")
    }
    tasks.withType<Test>().configureEach { useJUnitPlatform() }
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
    withSourcesJar()
}

tasks.processResources {
    val metadata = mapOf("version" to modVersion, "minecraft" to minecraftVersion, "loader" to loaderVersion)
    inputs.properties(metadata)
    filesMatching("fabric.mod.json") { expand(metadata) }
}

tasks.jar { from("LICENSE") }

val smokeArtifacts = layout.buildDirectory.dir("smoke-artifacts")
val stageSmokeArtifact = tasks.register<Sync>("stageSmokeArtifact") {
    from(tasks.jar)
    into(smokeArtifacts)
}

tasks.register<ClientProductionRunTask>("smokeClient") {
    dependsOn(stageSmokeArtifact)
    group = "verification"
    description = "Launch the packaged jUIce JAR in an isolated Fabric client."
    mods.from(tasks.jar.flatMap { jar -> smokeArtifacts.map { it.file(jar.archiveFileName.get()) } })
    runDir.set(layout.buildDirectory.dir("smoke-client"))
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
    jvmArgs.add("--enable-native-access=ALL-UNNAMED")
    programArgs.addAll("--width", "960", "--height", "540")
}
