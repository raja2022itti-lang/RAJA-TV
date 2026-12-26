plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.raja.tv"
    compileSdk = 35

    // The CI's run number, so every build installs over the one before.
    val buildNumber = (System.getenv("GITHUB_RUN_NUMBER") ?: System.getenv("CI_PIPELINE_IID"))?.toIntOrNull() ?: 1

    defaultConfig {
        applicationId = "com.raja.tv"
        minSdk = 23
        targetSdk = 35
        versionCode = buildNumber
        versionName = "1.0.$buildNumber"
        // RAJA Panel (Cloudflare worker): the customer signs in with only a username and password.
        val panelUrl = System.getenv("RAJA_PANEL_URL") ?: "https://raja-tv.ctcnvzw6kj.workers.dev"
        manifestPlaceholders["appLabel"] = "@string/app_name"
        // Only the screen test in CI (its own made-up server, on the emulator's host); never in an APK given to anyone.
        buildConfigField("boolean", "UITEST", if (System.getenv("RAJA_UITEST") == "1") "true" else "false")
        // The owner's own app, beside the customers' one, with its stream controls. Never published.
        val mine = System.getenv("RAJA_PRIVATE") == "1"
        buildConfigField("boolean", "MINE", mine.toString())
        if (mine) {
            applicationId = "com.raja.tv.mine"
            versionName = "خاص 1.$buildNumber"
            manifestPlaceholders["appLabel"] = "RAJA TV خاص"
        }
        buildConfigField("String", "PANEL_URL", "\"$panelUrl\"")
        // Test build (RAJA_EXPERIMENTAL=1, only the test workflow): installs next to the real app, never replaces it,
        // and never offers itself an update (its version code is above every release).
        if (System.getenv("RAJA_EXPERIMENTAL") == "1") {
            applicationId = "com.raja.tv.exp"
            versionCode = 900000 + buildNumber
            versionName = "1.0.$buildNumber-" + (System.getenv("RAJA_TEST_NAME") ?: "test")
            manifestPlaceholders["appLabel"] = "RAJA TV (تجريبي)"
        }
    }

    // The release key comes from the CI's secret variables (never kept in the code).
    val keyFile = System.getenv("RAJA_KEYSTORE_FILE")
    signingConfigs {
        if (keyFile != null) {
            create("raja") {
                storeFile = file(keyFile)
                storePassword = System.getenv("RAJA_KEY_PASSWORD")
                keyAlias = "raja"
                keyPassword = System.getenv("RAJA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (keyFile != null) signingConfigs.getByName("raja") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        checkReleaseBuilds = false
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    val media3 = "1.5.0"
    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-exoplayer-hls:$media3")
    implementation("androidx.media3:media3-ui:$media3")
    implementation("androidx.media3:media3-datasource-okhttp:$media3")
    // Frame effects (the experimental pixel cleaner runs as a video effect).
    implementation("androidx.media3:media3-effect:$media3")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    // Reads the match clock and score drawn on the channel's picture, on the device (no internet), for the score clock.
    implementation("com.google.mlkit:text-recognition:16.0.1")

    testImplementation("junit:junit:4.13.2")
    // The real org.json for tests that read the panel's JSON (Android's copy is a stub on the JVM).
    testImplementation("org.json:json:20240303")
    // A small HTTP server for the download tests.
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
}
