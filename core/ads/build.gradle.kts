plugins {
    alias(libs.plugins.shine.android.library)
    alias(libs.plugins.shine.android.library.compose)
    alias(libs.plugins.shine.hilt)
    alias(libs.plugins.shine.android.test)
}

android {
    namespace = "com.example.shine.core.ads"
}

dependencies {
    implementation(projects.core.common)
    implementation(libs.play.services.ads)
    implementation(libs.user.messaging.platform)
}
