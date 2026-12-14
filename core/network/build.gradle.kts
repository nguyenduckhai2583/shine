plugins {
    alias(libs.plugins.shine.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.shine.hilt)
    alias(libs.plugins.shine.android.test)
}

android {
    namespace = "com.example.shine.core.network"
}

dependencies {
    api(projects.core.model)
    api(projects.core.datastore)
    implementation(projects.core.session)
    implementation(projects.core.common)

    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp.logging.interceptor)

    testImplementation(testFixtures(projects.core.datastore))
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.androidx.datastore.preferences)
}
