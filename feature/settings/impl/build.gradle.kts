plugins {
    alias(libs.plugins.shine.android.feature.impl)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.example.shine.feature.settings"
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.domain)
    implementation(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(projects.core.navigation)

    implementation(projects.feature.home.api)
    implementation(projects.feature.planix.api)
    implementation(projects.feature.profile.api)
    implementation(projects.feature.alarm.api)
    implementation(projects.feature.map.api)
    implementation(projects.feature.recorder.api)
    implementation(projects.feature.shortcut.api)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.biometric.compose)
    implementation(libs.coil.compose)

    testImplementation(projects.core.testing)
    testImplementation(testFixtures(projects.feature.shortcut.api))
}
