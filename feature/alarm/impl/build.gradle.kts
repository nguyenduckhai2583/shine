plugins {
    alias(libs.plugins.shine.android.feature.impl)
}

android {
    namespace = "com.example.shine.feature.alarm"
}

dependencies {
    implementation(projects.core.ads)
    implementation(projects.core.alarm)
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.navigation)

    implementation(projects.feature.alarm.api)
    implementation(projects.feature.home.api)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.service)

    testImplementation(projects.core.testing)
    testImplementation(projects.core.model)
}
