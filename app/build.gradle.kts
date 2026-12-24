import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val releaseSigningProperties = Properties().apply {
    val propertiesFile = rootProject.file("signing/release.properties")
    if (propertiesFile.isFile) {
        propertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "moe.melody.music"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "moe.melody.music"
        minSdk = 33
        targetSdk = 37
        versionCode = (findProperty("appVersionCode") as String?)?.toInt() ?: 86
        versionName = (findProperty("appVersionName") as String?) ?: "3.0.1"
        buildConfigField(
            "boolean",
            "UPDATE_FLOW_TEST",
            providers.gradleProperty("updateFlowTest")
                .map { it.toBoolean().toString() }.getOrElse("false"),
        )
        buildConfigField(
            "boolean",
            "ARTWORK_CONTRAST_TEST_ALBUM",
            providers.gradleProperty("artworkContrastTestAlbum")
                .map { it.toBoolean().toString() }.getOrElse("false"),
        )
        buildConfigField(
            "boolean",
            "LISTENING_DEMO_DATA",
            providers.gradleProperty("listeningDemoData")
                .map { it.toBoolean().toString() }.getOrElse("false"),
        )
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    androidResources {
        localeFilters += listOf("zh-rCN")
    }

    signingConfigs {
        create("release") {
            val keyFile = rootProject.file(
                releaseSigningProperties.getProperty("storeFile", "signing/melody-release.jks"),
            )
            storeFile = keyFile
            storePassword = providers.environmentVariable("MELODY_KEYSTORE_PASSWORD").orNull
                ?: releaseSigningProperties.getProperty("storePassword")
            keyAlias = providers.environmentVariable("MELODY_KEY_ALIAS").orNull
                ?: releaseSigningProperties.getProperty("keyAlias", "melody")
            keyPassword = providers.environmentVariable("MELODY_KEY_PASSWORD").orNull
                ?: releaseSigningProperties.getProperty("keyPassword") ?: storePassword
            enableV1Signing = false
            enableV2Signing = true
            enableV3Signing = false
            enableV4Signing = false
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isDebuggable = false
            isJniDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            // Public releases never contain fixture generators or simulated updates.
            buildConfigField("boolean", "UPDATE_FLOW_TEST", "false")
            buildConfigField("boolean", "ARTWORK_CONTRAST_TEST_ALBUM", "false")
            buildConfigField("boolean", "LISTENING_DEMO_DATA", "false")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "/META-INF/LICENSE"
            excludes += "/META-INF/LICENSE.txt"
            excludes += "/META-INF/NOTICE"
            excludes += "/META-INF/NOTICE.txt"

            excludes += "META-INF/**/LICENSE"
            excludes += "META-INF/**/LICENSE.txt"
            excludes += "META-INF/**/NOTICE"
            excludes += "META-INF/**/NOTICE.txt"

            excludes += "**/*.kotlin_builtins"

            excludes += "DebugProbesKt.bin"

            excludes += "META-INF/**/*.version"
            excludes += "META-INF/*.version"

            excludes += "META-INF/services/d8"
            excludes += "META-INF/services/t80"

        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)

            allWarningsAsErrors.set(true)
            suppressWarnings.set(false)
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
        resValues = false
        aidl = true
    }
}

composeCompiler {
    includeSourceInformation.set(false)
    includeTraceMarkers.set(false)
    stabilityConfigurationFiles.set(listOf(project.layout.projectDirectory.file("compose-stability.conf")))
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.activity.compose)

    implementation("androidx.compose.foundation:foundation:1.13.0")
    implementation("androidx.compose.foundation:foundation-layout:1.13.0")
    implementation("androidx.compose.animation:animation:1.13.0")
    implementation("androidx.compose.animation:animation-core:1.13.0")
    implementation("androidx.compose.ui:ui:1.13.0")
    implementation("androidx.compose.ui:ui-graphics:1.13.0")
    implementation("androidx.compose.ui:ui-text:1.13.0")
    implementation("androidx.compose.ui:ui-unit:1.13.0")
    implementation("androidx.compose.ui:ui-geometry:1.13.0")
    implementation("androidx.compose.ui:ui-util:1.13.0")

    implementation(libs.androidx.core.ktx)

    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.miuix.ui)
    implementation(libs.miuix.material)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.squircle)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.glass)
    implementation(libs.miuix.icons.symbol)
    implementation(project(":miuix-nav"))

    implementation(libs.navigationevent.compose)

    implementation("androidx.media3:media3-exoplayer:1.11.0")

    implementation("androidx.media3:media3-session:1.11.0")

    implementation("androidx.media3:media3-datasource:1.11.0")

    implementation("androidx.media3:media3-database:1.11.0")

    implementation("androidx.documentfile:documentfile:1.0.1")

    implementation("io.github.kyant0:taglib:1.0.6")

    implementation(libs.okhttp3)

    implementation(libs.reorderable)

    implementation(libs.focus.api)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    compileOnly(project(":hidden-api"))

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

// The patched Android runtime supplies these same upstream navigation classes.
configurations.configureEach {
    exclude(group = "top.yukonga.miuix.kmp", module = "miuix-nav-android")
}
