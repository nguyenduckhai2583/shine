plugins {
    alias(libs.plugins.shine.android.library)
    alias(libs.plugins.shine.hilt)
    alias(libs.plugins.shine.android.test)
}

android {
    namespace = "com.example.shine.core.session"

    testFixtures {
        enable = true
    }
}

dependencies {
    api(projects.core.model)
    api(libs.kotlinx.coroutines.core)
    implementation(projects.core.common)
    implementation(projects.core.datastore)

    testFixturesApi(projects.core.model)
    testFixturesApi(projects.core.datastore)
    testFixturesApi(testFixtures(projects.core.datastore))
}
