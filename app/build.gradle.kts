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
        val appVersion = "0.2.3-dev"
        versionCode = 1
        versionName = appVersion
        // Optional logging is on by default for *-dev builds, off for stable releases.
        buildConfigField(
            "boolean",
            "DEV_LOGGING_DEFAULT",
            appVersion.contains("-dev").toString(),
        )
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

    packaging {
        resources.excludes.addAll(
            listOf(
                "META-INF/LICENSE.md",
                "MLICENSE",
                "LICENSE",
                "NOTICE",
                "META-INF/DEPENDENCIES",
                "META-INF/notice",
                "META-INF/licenses",
            ),
        )
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")

    // Bouncy Castle cryptography (critical Dependabot fix)
    implementation("org.bouncycastle:bcprov-jdk18on:1.85")
    implementation("org.bouncycastle:bcpkix-jdk18on:1.85")

    // Guava utility library (Android variant)
    implementation("com.google.guava:guava:33.7.2-android")

    // JDOM2 XML parser
    implementation("org.jdom:jdom2:2.0.6.1")

    // Commons Lang utility library
    implementation("org.apache.commons:commons-lang3:3.18.0")

    // Apache HttpClient (legacy; consider migrating to HttpURLConnection)
    implementation("org.apache.httpcomponents:httpclient:4.5.13")
}
