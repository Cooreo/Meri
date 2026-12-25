plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "app.meridian"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.meridian"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    val keystorePath = System.getenv("MERIDIAN_KEYSTORE")
    val releaseStorePassword = System.getenv("MERIDIAN_STORE_PASSWORD")
    val releaseKeyPassword = System.getenv("MERIDIAN_KEY_PASSWORD")
    val releaseKeyAlias = System.getenv("MERIDIAN_KEY_ALIAS")

    signingConfigs {
        create("release") {
            if (!keystorePath.isNullOrBlank()) {
                storeFile = file(keystorePath)
                storePassword = releaseStorePassword
                keyPassword = releaseKeyPassword
                keyAlias = releaseKeyAlias
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (!keystorePath.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}
