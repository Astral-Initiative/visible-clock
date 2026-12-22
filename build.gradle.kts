buildscript {
    configurations.all {
        resolutionStrategy {
            // AGP pulls in a Kotlin Gradle plugin older than the version that
            // fixes the build-cache deserialization issue; keep it patched.
            force("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
}
