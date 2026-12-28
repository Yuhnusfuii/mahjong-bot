plugins {
    id("org.jetbrains.kotlin.jvm")
}

// Everything that doesn't need Android: detection, search, the bot's main loop.
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    // test classes don't depend on each other
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4)
    maxHeapSize = "768m"
}

/** `gradlew :core:look -Pmain=com.mahjongbot.core.FramesKt`: runs a main of the tests. */
tasks.register<JavaExec>("look") {
    classpath = sourceSets["test"].runtimeClasspath
    mainClass = providers.gradleProperty("main").orElse("com.mahjongbot.core.FramesKt")
    args = providers.gradleProperty("with").orElse("").get().split(" ").filter { it.isNotEmpty() }
    workingDir = rootDir
    maxHeapSize = "1500m"
}
