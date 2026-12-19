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
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
