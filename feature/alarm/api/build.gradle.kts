plugins {
    alias(libs.plugins.shine.android.feature.api)
}

android {
    namespace = "com.example.shine.feature.alarm.api"
}

dependencies {
    api(projects.core.navigation)
}
