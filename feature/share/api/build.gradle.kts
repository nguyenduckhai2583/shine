plugins {
    alias(libs.plugins.shine.android.feature.api)
}

android {
    namespace = "com.example.shine.feature.share.api"
}

dependencies {
    api(projects.core.navigation)
}
