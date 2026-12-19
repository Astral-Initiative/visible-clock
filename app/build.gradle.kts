plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "ai.zianrust.visibleclock"
    compileSdk = 36

    defaultConfig {
        applicationId = "ai.zianrust.visibleclock"
        minSdk = 33
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0-dev"
    }

    // Release signing is opt-in: CI decodes the keystore from secrets and exports
    // KEYSTORE_FILE / KEYSTORE_PASSWORD / KEY_ALIAS / KEY_PASSWORD. Local builds
    // without those variables remain unsigned (or debug-signed, like before).
    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("KEYSTORE_FILE")
            if (!keystorePath.isNullOrBlank()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        getByName("release") {
            if (!System.getenv("KEYSTORE_FILE").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
