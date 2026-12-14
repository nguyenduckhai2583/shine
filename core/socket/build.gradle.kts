plugins {
    alias(libs.plugins.shine.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.shine.hilt)
    alias(libs.plugins.shine.android.test)
}

android {
    namespace = "com.example.shine.core.socket"
}

dependencies {
    api(projects.core.model)
    api(libs.kotlinx.serialization.json)

    implementation(projects.core.common)
    implementation(projects.core.datastore)

    implementation(libs.socket.io.client) {
        exclude(group = "org.json", module = "json")
    }

    testImplementation(testFixtures(projects.core.datastore))
    testImplementation(libs.androidx.datastore.preferences)
}
