plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "ai.zianrust.visibleclock"
    compileSdk = 37

    defaultConfig {
        applicationId = "ai.zianrust.visibleclock"
        minSdk = 33
        targetSdk = 37
        val appVersion = "0.4.1-dev"
        versionCode = 1
        versionName = appVersion
        val isDevBuild = appVersion.contains("-dev")
        // Developer UI and optional logging are on by default for *-dev builds.
        buildConfigField("boolean", "DEV_BUILD", isDevBuild.toString())
        buildConfigField("boolean", "DEV_LOGGING_DEFAULT", isDevBuild.toString())
        // Shown on the info screen; kept from the actual build so it cannot go stale.
        buildConfigField("String", "BUILD_GRADLE", "\"${gradle.gradleVersion}\"")
        buildConfigField("String", "BUILD_AGP", "\"${libs.versions.agp.get()}\"")
        buildConfigField("String", "BUILD_KOTLIN", "\"${libs.versions.kotlin.gradle.plugin.get()}\"")
        buildConfigField("String", "BUILD_JDK", "\"${System.getProperty("java.version")}\"")
        buildConfigField("String", "BUILD_COMPILE_SDK", "\"$compileSdk\"")
        buildConfigField("String", "BUILD_MIN_SDK", "\"$minSdk\"")
        buildConfigField("String", "BUILD_TARGET_SDK", "\"$targetSdk\"")
    }

    buildFeatures {
        buildConfig = true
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
    testImplementation("org.json:json:20261213")
}
