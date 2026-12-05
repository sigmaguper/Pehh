plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "dev.sigma.systemuix"
    compileSdk = 35
    defaultConfig {
        applicationId = "dev.sigma.systemuix"
        minSdk = 29
        targetSdk = 35
        versionCode = 4
        versionName = "0.4.0-native"
    }
    buildFeatures { compose = true }
    kotlinOptions { jvmTarget = "17" }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    compileOnly("de.robv.android.xposed:api:82")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
