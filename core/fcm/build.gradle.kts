plugins {
    alias(libs.plugins.shine.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.shine.hilt)
    alias(libs.plugins.shine.android.test)
}

android {
    namespace = "com.example.shine.core.fcm"
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.crashlytics)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(projects.core.testing)
}
