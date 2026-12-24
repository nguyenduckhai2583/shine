plugins {
    alias(libs.plugins.shine.android.library)
    alias(libs.plugins.shine.android.library.compose)
    alias(libs.plugins.shine.android.test)
}

android {
    namespace = "com.example.shine.core.designsystem"

    testOptions {
        unitTests.all {
            it.failOnNoDiscoveredTests.set(false)
        }
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(libs.androidx.activity.compose)
}
