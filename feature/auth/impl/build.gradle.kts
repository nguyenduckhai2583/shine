plugins {
    alias(libs.plugins.shine.android.feature.impl)
}

android {
    namespace = "com.example.shine.feature.auth"
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.navigation)
    implementation(projects.feature.auth.api)

    testImplementation(projects.core.testing)
    testImplementation(projects.core.model)
}
