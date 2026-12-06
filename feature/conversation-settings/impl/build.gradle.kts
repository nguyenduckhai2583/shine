plugins {
    alias(libs.plugins.shine.android.feature.impl)
}

android {
    namespace = "com.example.shine.feature.conversationsettings"
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(projects.core.navigation)

    implementation(projects.feature.conversationSettings.api)

    implementation(libs.androidx.compose.material.icons.extended)

    testImplementation(projects.core.testing)
}
