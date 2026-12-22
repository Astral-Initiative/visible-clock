buildscript {
    configurations.all {
        resolutionStrategy {
            // AGP pulls in a Kotlin Gradle plugin older than the version that
            // fixes the build-cache deserialization issue; keep it patched.
            // Stay below 2.4.30: CodeQL's Kotlin extractor rejects newer versions.
            force("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
}
