plugins {
    alias(libs.plugins.shine.android.feature.api)
}

android {
    namespace = "com.example.shine.feature.camera.api"
}

dependencies {
    api(projects.core.navigation)
}
