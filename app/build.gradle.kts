plugins {
    // AGP 9 compiles Kotlin itself; only the Compose compiler plugin is extra.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.albis.yt2mp"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.albis.yt2mp"
        // 29 is where MediaStore can take a download without asking for a
        // storage permission. Below it the user meets a permission dialog,
        // which this app is meant never to show.
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        ndk { abiFilters += "arm64-v8a" }

        // No key ships in the APK — an APK is a zip. The phone only ever talks
        // to our own endpoint, which holds the credentials.
        buildConfigField("String", "AI_ENDPOINT", "\"\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    // yt-dlp, python and ffmpeg ship as .so files that are exec'd from
    // nativeLibraryDir. A compressed .so cannot be executed, so legacy
    // packaging (and extractNativeLibs in the manifest) is mandatory.
    packaging {
        jniLibs.useLegacyPackaging = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.youtubedl.library)
    implementation(libs.youtubedl.ffmpeg)
}
