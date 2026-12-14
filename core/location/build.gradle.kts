plugins {
    alias(libs.plugins.shine.android.library)
    alias(libs.plugins.shine.hilt)
}

android {
    namespace = "com.example.shine.core.location"
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.play.services.location)
}
