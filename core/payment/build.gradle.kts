plugins {
    alias(libs.plugins.shine.android.library)
    alias(libs.plugins.shine.hilt)
    alias(libs.plugins.shine.android.test)
}

android {
    namespace = "com.example.shine.core.payment"
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
    implementation(libs.play.billing.ktx)
}
