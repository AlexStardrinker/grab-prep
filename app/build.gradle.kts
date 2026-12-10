plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.screenshot)
}

android {
    namespace = "com.grabprep.app"
    // Current AndroidX/Compose releases need API 37.1+ to compile against. targetSdk stays 36.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.grabprep.app"
        minSdk = 26
        targetSdk = 36
        // CI run number, so each test build installs as a newer version.
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // Shared debug key (standard public "android" passwords, NOT a release key) so every
        // CI build installs as an update over the previous one on test phones.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // The Play Store upload key. It never lives in the repo: the path and passwords come from
        // environment variables (the Release workflow sets them from GitHub secrets; see
        // docs/release-checklist.md). Without them the release build is simply left unsigned.
        System.getenv("UPLOAD_KEYSTORE_FILE")?.let { path ->
            create("upload") {
                storeFile = file(path)
                storePassword = System.getenv("UPLOAD_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("UPLOAD_KEY_ALIAS") ?: "upload"
                keyPassword = System.getenv("UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        // The free test unlock ("Unlock all recipes") exists in debug and preview builds only.
        debug {
            buildConfigField("boolean", "TEST_UNLOCK", "true")
        }
        release {
            buildConfigField("boolean", "TEST_UNLOCK", "false")
            signingConfig = signingConfigs.findByName("upload")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        // The test download for phones: built like release (optimised, which starts several times
        // faster than a debug build) but signed with the shared debug key and with the test unlock.
        create("preview") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("boolean", "TEST_UNLOCK", "true")
            matchingFallbacks += "release"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    androidResources {
        // Lists the app's languages for Android 13+ "App languages" settings (from res/values-xx
        // and res/resources.properties). Phones in other languages get English.
        generateLocaleConfig = true
        // The photo pack is read in place from the APK, so it must be stored uncompressed (it is all WebP already).
        noCompress += "pack"
    }

    experimentalProperties["android.experimental.enableScreenshotTest"] = true

    buildFeatures {
        compose = true
        // BuildConfig.DEBUG turns on the test unlock in debug builds only.
        buildConfig = true
    }
}

ksp {
    // Keep Room's schema history in git so future database migrations can be checked.
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.generateKotlin", "true")
}

dependencies {
    implementation(project(":matching"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.play.billing)
    // Installs the startup profile (src/main/baseline-prof.txt) so the app is precompiled on first run.
    implementation(libs.androidx.profileinstaller)

    screenshotTestImplementation(libs.screenshot.validation.api)
    screenshotTestImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
