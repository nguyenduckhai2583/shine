plugins {
    alias(libs.plugins.shine.android.feature.impl)
}

android {
    namespace = "com.example.shine.feature.payment"
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.navigation)

    implementation(projects.feature.payment.api)

    implementation(libs.androidx.lifecycle.viewmodel.compose)

    testImplementation(projects.core.testing)
    testImplementation(projects.core.model)
}
