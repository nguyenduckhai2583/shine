plugins {
    alias(libs.plugins.shine.android.feature.impl)
}

android {
    namespace = "com.example.shine.feature.workspace"
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.domain)
    implementation(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(projects.core.navigation)
    implementation(projects.feature.shortcut.api)
    implementation(projects.feature.workspace.api)

    testImplementation(projects.core.testing)
    testImplementation(testFixtures(projects.feature.shortcut.api))
}
