buildscript {
    configurations.all {
        resolutionStrategy {
            // AGP pulls in a Kotlin Gradle plugin older than the version that
            // fixes the build-cache deserialization issue; keep it patched.
            // Stay below 2.4.30: CodeQL's Kotlin extractor rejects newer versions.
            force("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
            // AGP's apksig/bcpkix chain pulls Bouncy Castle 1.80.2, affected by
            // CVE-2026-12860 (RSA PKCS#1 verification); patched in 1.85.
            force("org.bouncycastle:bcprov-jdk18on:1.85")
            force("org.bouncycastle:bcutil-jdk18on:1.85")
            force("org.bouncycastle:bcpkix-jdk18on:1.85")
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
}
