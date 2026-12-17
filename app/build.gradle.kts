import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

// Load release signing configuration from untracked keystore.properties or environment variables.
// Secrets are never hardcoded in source control.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    FileInputStream(keystorePropertiesFile).use { stream ->
        keystoreProperties.load(stream)
    }
}

val releaseStoreFilePath: String? =
    (keystoreProperties.getProperty("storeFile") ?: System.getenv("RELEASE_STORE_FILE"))?.trim()
val releaseStorePassword: String? =
    (keystoreProperties.getProperty("storePassword") ?: System.getenv("RELEASE_STORE_PASSWORD"))?.trim()
val releaseKeyAlias: String? =
    (keystoreProperties.getProperty("keyAlias") ?: System.getenv("RELEASE_KEY_ALIAS"))?.trim()
val releaseKeyPassword: String? =
    (keystoreProperties.getProperty("keyPassword") ?: System.getenv("RELEASE_KEY_PASSWORD"))?.trim()

val hasReleaseSigningCredentials = !releaseStoreFilePath.isNullOrBlank() &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank() &&
    rootProject.file(releaseStoreFilePath).exists()

// Fail fast if a release artifact build is requested without valid release signing credentials,
// preventing Gradle from silently producing an unsigned or unexpectedly signed release APK/AAB.
gradle.taskGraph.whenReady {
    val isReleaseArtifactTask = allTasks.any { task ->
        task.project == project && (
            task.name.equals("assembleRelease", ignoreCase = true) ||
                task.name.equals("packageRelease", ignoreCase = true) ||
                task.name.equals("bundleRelease", ignoreCase = true) ||
                task.name.startsWith("signRelease", ignoreCase = true)
            )
    }
    if (isReleaseArtifactTask && !hasReleaseSigningCredentials) {
        throw GradleException(
            "Release signing credentials are missing or invalid. " +
                "Configure 'keystore.properties' or set RELEASE_STORE_FILE, RELEASE_STORE_PASSWORD, " +
                "RELEASE_KEY_ALIAS, and RELEASE_KEY_PASSWORD before building a release artifact."
        )
    }
}

android {
    namespace = "com.universalsleeptimer"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.universalsleeptimer"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigningCredentials) {
                storeFile = rootProject.file(releaseStoreFilePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigningCredentials) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            applicationIdSuffix = ""
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = libs.versions.composeCompiler.get()
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.androidx.ui.tooling)
}
