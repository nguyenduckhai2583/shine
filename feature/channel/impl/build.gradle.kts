plugins {
    alias(libs.plugins.shine.android.feature.impl)
}

android {
    namespace = "com.example.shine.feature.channel"
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.datastore)
    implementation(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(projects.core.navigation)
    implementation(projects.core.shortcut)

    implementation(projects.feature.channel.api)
    implementation(projects.feature.home.api)
    implementation(projects.feature.conversationSettings.api)

    testImplementation(projects.core.testing)
}
