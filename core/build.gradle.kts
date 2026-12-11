import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

// Reines Kotlin ohne Android: alles, was sich ohne Gerät testen lässt (docs/architecture.md).
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    explicitApi()
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        allWarningsAsErrors.set(true)
    }
}

dependencies {
    // Speicherform der Bereiche (Areas, AreasJson).
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
