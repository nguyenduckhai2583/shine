plugins {
    alias(libs.plugins.shine.android.feature.api)
    alias(libs.plugins.shine.android.test)
}

android {
    namespace = "com.example.shine.feature.channel.api"
}

dependencies {
    api(projects.core.navigation)
    implementation(libs.androidx.core.ktx)

    testImplementation(projects.core.testing)
}
