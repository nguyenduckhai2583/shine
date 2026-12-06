plugins {
    alias(libs.plugins.shine.android.feature.api)
    alias(libs.plugins.shine.android.library.compose)
}

android {
    namespace = "com.example.shine.feature.home.api"
}

dependencies {
    api(projects.core.navigation)
    implementation(libs.androidx.core.ktx)
    implementation(libs.hilt.android)
}
