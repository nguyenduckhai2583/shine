plugins {
    alias(libs.plugins.shine.android.feature.api)
}

android {
    namespace = "com.example.shine.feature.map.api"
}

dependencies {
    api(projects.core.navigation)
}
