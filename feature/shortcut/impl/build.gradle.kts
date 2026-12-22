plugins {
    alias(libs.plugins.shine.android.library)
    alias(libs.plugins.shine.hilt)
    alias(libs.plugins.shine.android.test)
}

android {
    namespace = "com.example.shine.feature.shortcut"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.navigation)
    implementation(projects.core.session)
    implementation(projects.feature.shortcut.api)
    implementation(projects.feature.home.api)
    implementation(projects.feature.channel.api)
    implementation(projects.feature.dm.api)

    implementation(libs.androidx.core.ktx)
    implementation(libs.coil)

    testImplementation(projects.core.testing)
    testImplementation(testFixtures(projects.feature.shortcut.api))
}
