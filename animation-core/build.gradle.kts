plugins { `java-library` }

version = rootProject.version
group = rootProject.group

repositories { mavenCentral() }

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
    withSourcesJar()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

val benchmark = sourceSets.create("benchmark") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

tasks.register<JavaExec>("benchmark") {
    group = "verification"
    description = "Run the allocation-free animation-core timing harness."
    classpath = benchmark.runtimeClasspath
    mainClass = "dev.juicemod.core.AnimationBenchmark"
}
