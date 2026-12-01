import org.gradle.api.tasks.bundling.AbstractArchiveTask

plugins {
    id("net.fabricmc.fabric-loom") version "1.19.6"
}

val minecraftVersion: String by project
val loaderVersion: String by project
val modMenuVersion: String by project
val modVersion: String by project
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
