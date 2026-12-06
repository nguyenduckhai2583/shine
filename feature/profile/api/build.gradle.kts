plugins {
    alias(libs.plugins.shine.android.feature.api)
}

android {
    namespace = "com.example.shine.feature.profile.api"
}

dependencies {
    api(projects.core.navigation)
}
