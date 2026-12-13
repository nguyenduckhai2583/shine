plugins {
    alias(libs.plugins.shine.android.library)
    alias(libs.plugins.shine.hilt)
    alias(libs.plugins.shine.android.test)
}

android {
    namespace = "com.example.shine.core.shortcut"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.session)

    implementation(libs.androidx.core.ktx)
    implementation(libs.coil)

    testImplementation(projects.core.testing)
}
