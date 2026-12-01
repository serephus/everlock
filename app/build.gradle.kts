import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Optional release signing. Create `keystore.properties` in the project root
// (it is gitignored) with:
//
//   storeFile=release.jks
//   storePassword=...
//   keyAlias=...
//   keyPassword=...
//
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use(::load)
    }
}

// TTLock credentials are never committed. Resolve them at build time from the
// environment, a Gradle property, or the gitignored local.properties.
//
//   TTLOCK_CLIENT_ID=... TTLOCK_CLIENT_SECRET=... gradle assembleDebug
//
// The values are embedded in the resulting APK, so only the source tree is safe
// to publish.
val localPropertiesFile = rootProject.file("local.properties")
val localProperties = Properties().apply {
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use(::load)
    }
}

fun secret(name: String, fallback: String): String =
    System.getenv(name)
        ?: providers.gradleProperty(name).orNull
        ?: localProperties.getProperty(name)
        ?: fallback

fun String.asBuildConfigString(): String =
    "\"" + replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val ttlockClientId = secret("TTLOCK_CLIENT_ID", "dummy_client_id")
val ttlockClientSecret = secret("TTLOCK_CLIENT_SECRET", "dummy_client_secret")
val ttlockBaseUrl = secret("TTLOCK_BASE_URL", "https://cnapi.ttlock.com/")

android {
    namespace = "dev.serephus.everlock"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "dev.serephus.everlock"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField("String", "TTLOCK_CLIENT_ID", ttlockClientId.asBuildConfigString())
        buildConfigField("String", "TTLOCK_CLIENT_SECRET", ttlockClientSecret.asBuildConfigString())
        buildConfigField("String", "TTLOCK_BASE_URL", ttlockBaseUrl.asBuildConfigString())
    }

    signingConfigs {
        if (keystoreProperties.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Falls back to the debug key so `assembleRelease` works out of the box.
            // Configure `keystore.properties` before publishing anything.
            signingConfig = signingConfigs.findByName("release")
                ?: signingConfigs.getByName("debug")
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    constraints {
        implementation(libs.androidx.vectordrawable)
        implementation(libs.androidx.vectordrawable.animated)
    }

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)

    // TTLock's closed-source BLE SDK. The POM already declares its own
    // transitive dependencies (appcompat, gson, okhttp and Nordic DFU).
    implementation(libs.ttlock)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    debugImplementation(libs.androidx.ui.tooling)
}
