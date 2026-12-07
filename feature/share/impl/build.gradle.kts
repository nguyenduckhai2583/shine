plugins {
    alias(libs.plugins.shine.android.feature.impl)
}

android {
    namespace = "com.example.shine.feature.share"
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.datastore)
    implementation(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(projects.core.navigation)

    implementation(projects.feature.share.api)
    implementation(projects.feature.home.api)

    implementation(libs.androidx.core.ktx)
    implementation(libs.coil.compose)

    testImplementation(projects.core.testing)
}
