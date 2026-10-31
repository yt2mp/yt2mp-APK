plugins {
    // AGP 9 compiles Kotlin itself; only the Compose compiler plugin is extra.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // Renders the @Preview screens to PNGs so the interface can be reviewed
    // without a device.
    alias(libs.plugins.screenshot)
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
        versionCode = 6
        versionName = "0.1.5"

        // Release ships arm64 only; python and ffmpeg weigh ~40MB per ABI and
        // no real phone this targets needs another one.
        ndk { abiFilters += "arm64-v8a" }

        // No key ships in the APK — an APK is a zip. The phone only ever talks
        // to our own endpoint, which holds the credentials.
        buildConfigField("String", "AI_ENDPOINT", "\"https://yt2mp.onrender.com\"")
    }

    buildTypes {
        debug {
            // Emulators are x86_64, so the debug APK carries that too —
            // otherwise installing there fails with NO_MATCHING_ABIS.
            ndk { abiFilters += "x86_64" }
        }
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

    experimentalProperties["android.experimental.enableScreenshotTest"] = true

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        // arm64 only is deliberate: bundling python and ffmpeg for every ABI
        // would multiply the APK size for devices this is not aimed at.
        disable += "ChromeOsAbiSupport"
        // Adaptive icons need the -v26 qualifier on the folder even though
        // minSdk is past it; dropping it stops the resource resolving.
        disable += "ObsoleteSdkInt"
        warningsAsErrors = false
        abortOnError = true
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
    implementation(libs.androidx.lifecycle.service)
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

    screenshotTestImplementation(libs.androidx.compose.ui.tooling)
    screenshotTestImplementation(libs.screenshot.validation.api)
}
