plugins {
    alias(libs.plugins.shine.android.library)
    alias(libs.plugins.shine.hilt)
    alias(libs.plugins.shine.android.test)
}

android {
    namespace = "com.example.shine.core.shortcut"
}

dependencies {
    implementation(projects.core.navigation)
    implementation(projects.feature.channel.api)
    implementation(projects.feature.home.api)

    implementation(libs.androidx.core.ktx)

    testImplementation(projects.core.testing)
}
