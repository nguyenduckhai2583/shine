plugins {
    alias(libs.plugins.shine.android.feature.api)
}

android {
    namespace = "com.example.shine.feature.auth.api"
}

dependencies {
    api(projects.core.navigation)
}
