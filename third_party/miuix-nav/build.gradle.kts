plugins {
    id("com.android.library")
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "top.yukonga.miuix.kmp.nav"
    compileSdk = 37
    compileSdkMinor = 2
    defaultConfig { minSdk = 33 }
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation("androidx.compose.foundation:foundation")
    implementation(libs.miuix.squircle)
    implementation(libs.miuix.material)
    implementation(libs.navigationevent.compose)
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime:2.11.0")
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel:2.11.0")
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.5.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
}
