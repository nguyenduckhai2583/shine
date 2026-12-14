plugins {
    alias(libs.plugins.shine.android.library)
    alias(libs.plugins.shine.hilt)
}

android {
    namespace = "com.example.shine.core.fcm"
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
}
