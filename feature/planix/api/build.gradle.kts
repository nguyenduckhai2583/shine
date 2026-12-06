plugins {
    alias(libs.plugins.shine.android.feature.api)
}

android {
    namespace = "com.example.shine.feature.planix.api"
}

dependencies {
    api(projects.core.navigation)
}
