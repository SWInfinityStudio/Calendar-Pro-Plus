import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Version comes from version.properties (repo root). Bump it on every update.
val vp = Properties().also { p -> rootProject.file("version.properties").inputStream().use { p.load(it) } }

android {
    namespace = "com.panchang.widget"       // code package (kept), NOT the Play package name
    compileSdk = 36

    defaultConfig {
        applicationId = "com.calendarpro.plus"   // Play package name: permanent once published
        minSdk = 28
        targetSdk = 36                           // Google Play requires API 36 from 31 Aug 2026
        versionCode = vp.getProperty("VERSION_CODE").trim().toInt()
        versionName = vp.getProperty("VERSION_NAME").trim()
    }

    signingConfigs {
        create("release") {
            val ks = System.getenv("KEYSTORE_FILE")
            if (ks != null && file(ks).exists()) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (System.getenv("KEYSTORE_FILE") != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    lint { checkReleaseBuilds = false }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
}
