import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Version comes from version.properties, Unity Ads ids from ads.properties (both in the repo root).
val vp = Properties().also { p -> rootProject.file("version.properties").inputStream().use { p.load(it) } }
val ap = Properties().also { p -> rootProject.file("ads.properties").inputStream().use { p.load(it) } }
fun adProp(k: String, default: String = "") = ap.getProperty(k, default).trim()

android {
    namespace = "com.panchang.widget"       // code package (kept), NOT the store package name
    compileSdk = 36

    defaultConfig {
        applicationId = "com.swinfinity.calendarproplus"   // store package name: permanent once published
        minSdk = 28
        targetSdk = 36
        versionCode = vp.getProperty("VERSION_CODE").trim().toInt()
        versionName = vp.getProperty("VERSION_NAME").trim()
        buildConfigField("String", "PRIVACY_URL", "\"${adProp("PRIVACY_URL")}\"")
        buildConfigField("String", "UNITY_GAME_ID", "\"${adProp("UNITY_GAME_ID")}\"")
        buildConfigField("String", "UNITY_BANNER_PLACEMENT_ID", "\"${adProp("UNITY_BANNER_PLACEMENT_ID", "Banner_Android")}\"")
        buildConfigField("String", "UNITY_REWARDED_PLACEMENT_ID", "\"${adProp("UNITY_REWARDED_PLACEMENT_ID", "Rewarded")}\"")
    }

    buildFeatures { buildConfig = true }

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
        debug {
            // Ads.kt uses testMode = BuildConfig.DEBUG, so debug builds always show Unity test ads.
        }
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
    implementation("com.unity3d.ads:unity-ads:4.14.1")
}
