plugins {
    alias(libs.plugins.shine.android.feature.api)
}

android {
    namespace = "com.example.shine.feature.recorder.api"
}

dependencies {
    api(projects.core.navigation)
}
