plugins {
    alias(libs.plugins.shine.android.library)
}

android {
    namespace = "com.example.shine.feature.shortcut.api"
}

dependencies {
    api(projects.core.model)
}
