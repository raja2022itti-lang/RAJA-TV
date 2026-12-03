plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.raja.sadu"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.raja.sadu"
        minSdk = 24
        targetSdk = 34
        // Numbered by the build on GitHub: every build installs over the one before.
        val n = System.getenv("RAJASADU_BUILD")?.toIntOrNull()?.coerceAtLeast(68) ?: 68
        versionCode = n
        versionName = "1.0.$n"
    }
    // Signed with the same key as RAJA TV (signing/raja.jks.enc, unlocked on GitHub), so updates install over.
    signingConfigs {
        create("release") {
            val keyFile = System.getenv("RAJA_KEYSTORE_FILE")
            if (keyFile != null) {
                storeFile = file(keyFile)
                storePassword = System.getenv("RAJA_KEY_PASSWORD")
                keyAlias = "raja"
                keyPassword = System.getenv("RAJA_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (System.getenv("RAJA_KEYSTORE_FILE") != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint { checkReleaseBuilds = false; abortOnError = false }
}
