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

// LinkPilot deliberately uses the same protected keystore for DEBUG and
// Release builds. GitHub Actions supplies the LINKPILOT_* repository secrets;
// the decoded runner-local path is exposed as LINKPILOT_KEYSTORE_PATH.
val releaseSigningConfigured = manualDebugSigning

android {
    namespace = "xyz.maralex.linkpilot"
    compileSdk = 36
    defaultConfig {
        applicationId = "xyz.maralex.linkpilot"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.0"
    }
    signingConfigs {
        if (manualDebugSigning) {
            create("manualDebug") {
                storeFile = file(System.getenv("LINKPILOT_KEYSTORE_PATH")!!)
                storePassword = System.getenv("LINKPILOT_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("LINKPILOT_KEY_ALIAS")
                keyPassword = System.getenv("LINKPILOT_KEY_PASSWORD")
            }
            create("release") {
                storeFile = file(System.getenv("LINKPILOT_KEYSTORE_PATH")!!)
                storePassword = System.getenv("LINKPILOT_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("LINKPILOT_KEY_ALIAS")
                keyPassword = System.getenv("LINKPILOT_KEY_PASSWORD")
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
    buildFeatures {
        compose = true
        // Generates BuildConfig.VERSION_NAME for the in-app update check.
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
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
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.zxing.core)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
