plugins {
    alias(libs.plugins.shine.android.feature.impl)
}

android {
    namespace = "com.example.shine.feature.home"
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.domain)
    implementation(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(projects.core.navigation)
    implementation(projects.feature.shortcut.api)

    implementation(projects.feature.home.api)
    implementation(projects.feature.planix.api)
    implementation(projects.feature.profile.api)
    implementation(projects.feature.alarm.api)
    implementation(projects.feature.map.api)

    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.coil.compose)

    testImplementation(projects.core.testing)
}
