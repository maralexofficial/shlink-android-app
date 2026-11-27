import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val manualDebugSigning = listOf(
    "LINKPILOT_KEYSTORE_PATH",
    "LINKPILOT_KEYSTORE_PASSWORD",
    "LINKPILOT_KEY_ALIAS",
    "LINKPILOT_KEY_PASSWORD",
).all { !System.getenv(it).isNullOrBlank() }

val releaseSigningConfigured = listOf(
    "LINKPILOT_RELEASE_KEYSTORE_PATH",
    "LINKPILOT_RELEASE_KEYSTORE_PASSWORD",
    "LINKPILOT_RELEASE_KEY_ALIAS",
    "LINKPILOT_RELEASE_KEY_PASSWORD",
).all { !System.getenv(it).isNullOrBlank() }

android {
    namespace = "xyz.maralex.linkpilot"
    compileSdk = 36
    defaultConfig {
        applicationId = "xyz.maralex.linkpilot"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        if (manualDebugSigning) {
            create("manualDebug") {
                storeFile = file(System.getenv("LINKPILOT_KEYSTORE_PATH")!!)
                storePassword = System.getenv("LINKPILOT_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("LINKPILOT_KEY_ALIAS")
                keyPassword = System.getenv("LINKPILOT_KEY_PASSWORD")
            }
        }
        if (releaseSigningConfigured) {
            create("release") {
                storeFile = file(System.getenv("LINKPILOT_RELEASE_KEYSTORE_PATH")!!)
                storePassword = System.getenv("LINKPILOT_RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("LINKPILOT_RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("LINKPILOT_RELEASE_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("debug") {
            if (manualDebugSigning) {
                signingConfig = signingConfigs.getByName("manualDebug")
            }
        }
        getByName("release") {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    testOptions { animationsDisabled = true }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
