import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Version comes from version.properties, AdMob ids from ads.properties (both in the repo root).
val vp = Properties().also { p -> rootProject.file("version.properties").inputStream().use { p.load(it) } }
val ap = Properties().also { p -> rootProject.file("ads.properties").inputStream().use { p.load(it) } }
fun adProp(k: String) = ap.getProperty(k, "").trim()

// Google's public test ids (always used by debug builds)
val testApp = "ca-app-pub-3940256099942544~3347511713"
val testBanner = "ca-app-pub-3940256099942544/6300978111"
val testRewarded = "ca-app-pub-3940256099942544/5224354917"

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
            manifestPlaceholders["admobAppId"] = testApp
            buildConfigField("String", "BANNER_UNIT_ID", "\"$testBanner\"")
            buildConfigField("String", "REWARDED_UNIT_ID", "\"$testRewarded\"")
        }
        release {
            manifestPlaceholders["admobAppId"] = adProp("ADMOB_APP_ID")
            buildConfigField("String", "BANNER_UNIT_ID", "\"${adProp("BANNER_UNIT_ID")}\"")
            buildConfigField("String", "REWARDED_UNIT_ID", "\"${adProp("REWARDED_UNIT_ID")}\"")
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
    implementation("com.google.android.gms:play-services-ads:23.6.0")
    implementation("com.google.android.ump:user-messaging-platform:3.0.0")
}
