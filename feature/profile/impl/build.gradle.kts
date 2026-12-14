plugins {
    alias(libs.plugins.shine.android.feature.impl)
}

android {
    namespace = "com.example.shine.feature.profile"
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.navigation)
    implementation(projects.feature.shortcut.api)

    implementation(projects.feature.profile.api)
    implementation(projects.feature.home.api)
    implementation(projects.feature.camera.api)

    implementation(libs.coil.compose)

    testImplementation(projects.core.testing)
    testImplementation(projects.core.model)
}
