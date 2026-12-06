plugins {
    alias(libs.plugins.shine.android.feature.api)
}

android {
    namespace = "com.example.shine.feature.workspace.api"
}

dependencies {
    api(projects.core.navigation)
}
