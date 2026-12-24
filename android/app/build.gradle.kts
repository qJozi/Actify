plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

val localProperties = java.util.Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) localFile.inputStream().use { load(it) }
}
val discordClientId = (project.findProperty("DISCORD_CLIENT_ID") as String?)
    ?: localProperties.getProperty("DISCORD_CLIENT_ID")
    ?: "YOUR_DISCORD_CLIENT_ID"

android {
    namespace = "com.actify.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.actify.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 10001
        versionName = "1.0.1"
        buildConfigField("String", "DISCORD_CLIENT_ID", "\"${discordClientId.replace("\"", "\\\"")}\"")
    }
    buildFeatures { buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-ktx:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.2")
}
