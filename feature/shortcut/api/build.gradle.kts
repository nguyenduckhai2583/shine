plugins {
    alias(libs.plugins.shine.android.library)
}

android {
    namespace = "com.example.shine.feature.shortcut.api"

    testFixtures {
        enable = true
    }
}

dependencies {
    api(projects.core.model)
    api(libs.androidx.core.ktx)
}
