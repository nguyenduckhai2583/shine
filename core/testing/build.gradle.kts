plugins {
    alias(libs.plugins.shine.android.library)
}

android {
    namespace = "com.example.shine.core.testing"
}

dependencies {
    api(projects.core.common)
    api(projects.core.analytics)
    api(projects.core.remoteconfig)
    api(projects.core.data)
    api(projects.core.domain)
    api(projects.core.location)
    api(projects.core.model)
    api(projects.feature.shortcut.api)
    api(projects.core.session)
    api(testFixtures(projects.core.datastore))
    api(testFixtures(projects.core.session))

    api(libs.androidx.paging.common)
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
    api(libs.turbine)
}
