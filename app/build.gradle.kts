import com.android.build.api.dsl.ProductFlavor
import java.util.Properties

fun loadEnv(envName: String): Properties = Properties().apply {
    file("env/$envName.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

fun ProductFlavor.buildTypedConfigField(
    key: String,
    rawValue: String,
) {
    val (type, value) =
        when {
            rawValue.equals("true", ignoreCase = true) || rawValue.equals("false", ignoreCase = true) -> {
                "boolean" to rawValue.lowercase()
            }

            rawValue.toIntOrNull() != null -> {
                "int" to rawValue
            }

            rawValue.toLongOrNull() != null -> {
                "long" to "${rawValue}L"
            }

            else -> {
                "String" to "\"$rawValue\""
            }
        }
    buildConfigField(type, key, value)
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.shine.android.application.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.androidx.baselineprofile)
    alias(libs.plugins.shine.android.test)
}

android {
    namespace = "com.example.shine"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 2
            }
    }

    defaultConfig {
        applicationId = "com.example.shine"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += listOf("environment")

    productFlavors {
        val manifestKeys =
            setOf(
                "APP_NAME",
                "DEEP_LINK_HOST",
                "MAPS_API_KEY",
                "ADMOB_APP_ID",
            )

        listOf("dev", "prod").forEach { envName ->
            create(envName) {
                dimension = "environment"
                val env = loadEnv(envName)

                env.getProperty("APP_SUFFIX")?.takeIf { it.isNotBlank() }?.let { suffix ->
                    applicationIdSuffix = suffix
                    versionNameSuffix = suffix
                }

                for (key in manifestKeys) {
                    manifestPlaceholders[key] = env.getProperty(key).orEmpty()
                }

                for ((key, value) in env) {
                    buildTypedConfigField(key.toString(), value.toString())
                }
            }
        }
    }

    signingConfigs {
        create("release") {
            storeFile = file("keystore.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    androidResources {
        generateLocaleConfig = true
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }
}

androidComponents {
    finalizeDsl { extension ->
        val debugSigning = extension.signingConfigs.getByName("debug")
        listOf("nonMinifiedRelease", "benchmarkRelease").forEach { buildTypeName ->
            extension.buildTypes.findByName(buildTypeName)?.signingConfig = debugSigning
        }
    }
}

baselineProfile {
    automaticGenerationDuringBuild = false
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.analytics)
    implementation(projects.core.remoteconfig)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(projects.core.session)
    implementation(projects.core.network)
    implementation(projects.core.socket)
    implementation(projects.core.data)
    implementation(projects.core.domain)
    implementation(projects.core.designsystem)
    implementation(projects.core.payment)
    implementation(projects.core.ads)
    implementation(projects.core.location)
    implementation(projects.core.alarm)
    implementation(projects.core.audio)
    implementation(projects.core.navigation)
    implementation(projects.core.fcm)
    implementation(projects.feature.auth.api)
    implementation(projects.feature.auth.impl)
    implementation(projects.feature.planix.api)
    implementation(projects.feature.planix.impl)
    implementation(projects.feature.workspace.api)
    implementation(projects.feature.workspace.impl)
    implementation(projects.feature.profile.api)
    implementation(projects.feature.profile.impl)
    implementation(projects.feature.channel.api)
    implementation(projects.feature.channel.impl)
    implementation(projects.feature.camera.api)
    implementation(projects.feature.camera.impl)
    implementation(projects.feature.home.api)
    implementation(projects.feature.home.impl)
    implementation(projects.feature.settings.impl)
    implementation(projects.feature.dm.api)
    implementation(projects.feature.dm.impl)
    implementation(projects.feature.conversationSettings.api)
    implementation(projects.feature.conversationSettings.impl)
    implementation(projects.feature.alarm.api)
    implementation(projects.feature.alarm.impl)
    implementation(projects.feature.payment.api)
    implementation(projects.feature.payment.impl)
    implementation(projects.feature.map.api)
    implementation(projects.feature.map.impl)
    implementation(projects.feature.share.api)
    implementation(projects.feature.share.impl)
    implementation(projects.feature.notification.impl)
    implementation(projects.feature.widget.impl)
    implementation(projects.feature.shortcut.api)
    implementation(projects.feature.shortcut.impl)
    implementation(projects.feature.recorder.api)
    implementation(projects.feature.recorder.impl)

    implementation(libs.play.app.update)
    implementation(libs.play.app.update.ktx)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(projects.benchmarks)

    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.compose.material3.adaptive.navigation3)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.kotlinx.serialization.json)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)

    testImplementation(projects.core.testing)

    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
