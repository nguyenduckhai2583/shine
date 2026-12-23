package com.example.shine.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion

internal fun configureKotlinAndroid(
    libraryExtension: LibraryExtension,
) {
    libraryExtension.apply {
        compileSdk {
            version = release(37) {
                minorApiLevel = 2
            }
        }

        defaultConfig {
            minSdk = 26
        }

        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
    }
}
