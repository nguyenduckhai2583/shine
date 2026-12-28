plugins {
    alias(libs.plugins.shine.android.feature.impl)
}

android {
    namespace = "com.example.shine.feature.dm"
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.session)
    implementation(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(projects.core.navigation)
    implementation(projects.feature.shortcut.api)

    implementation(projects.feature.dm.api)
    implementation(projects.feature.home.api)
    implementation(projects.feature.conversationSettings.api)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.biometric.compose)

    testImplementation(projects.core.testing)
    testImplementation(testFixtures(projects.feature.shortcut.api))
}
