plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Version und Signatur kommen aus der Wurzel (build.gradle.kts, docs/releasing.md).
val atriumVersionName = rootProject.extra["atriumVersionName"] as String
val atriumVersionCode = rootProject.extra["atriumVersionCode"] as Int
@Suppress("UNCHECKED_CAST")
val atriumSigning = rootProject.extra["atriumSigning"] as Map<String, String>?

// Name von APK und AAB: atrium-<X.Y.Z>-<versionCode>-release.apk. Der Updater liest den Versionscode aus dem Namen
// des Release-Assets (UpdateAssetName in core, docs/releasing.md).
base {
    archivesName.set("atrium-$atriumVersionName-$atriumVersionCode")
}

android {
    namespace = "de.axelcypher.atrium"
    compileSdk = 37

    defaultConfig {
        applicationId = "de.axelcypher.atrium"
        // Android 13: einfarbige Icon-Ebenen (AdaptiveIconDrawable.getMonochrome) ohne Versionsabfrage.
        minSdk = 33
        targetSdk = 37
        versionCode = atriumVersionCode
        versionName = atriumVersionName
    }

    signingConfigs {
        if (atriumSigning != null) {
            create("release") {
                storeFile = file(atriumSigning.getValue("ANDROID_KEYSTORE_FILE"))
                storePassword = atriumSigning.getValue("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = atriumSigning.getValue("ANDROID_KEY_ALIAS")
                keyPassword = atriumSigning.getValue("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        abortOnError = true
        warningsAsErrors = true
        checkReleaseBuilds = true
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.kotlinx.coroutines.android)
    debugImplementation(libs.compose.ui.tooling)
    testImplementation(libs.junit)
}
