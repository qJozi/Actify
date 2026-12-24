
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

val localProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) {
        localFile.inputStream().use { input ->
            this.load(input)
        }
    }
}

val discordClientId =
    (project.findProperty("DISCORD_CLIENT_ID") as String?)
        ?: localProperties.getProperty("DISCORD_CLIENT_ID")
        ?: "YOUR_DISCORD_CLIENT_ID"

android {
    namespace = "com.actify.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.actify.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 10003
        versionName = "1.0.3"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }

        externalNativeBuild {
            cmake {
                cppFlags += "-std=c++20"
            }
        }

        buildConfigField(
            "String",
            "DISCORD_CLIENT_ID",
            "\"${discordClientId.replace("\"", "\\\"")}\""
        )
    }

    buildFeatures {
        buildConfig = true
        prefab = true
    }

    ndkVersion = "27.2.12479018"

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(files("libs/discord_partner_sdk.aar"))

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-ktx:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.datastore:datastore-preferences:1.1.2")
}
