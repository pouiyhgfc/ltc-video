plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "nl.ltc.video"
    compileSdk = 37

    defaultConfig {
        applicationId = "nl.ltc.video"
        minSdk = 33
        targetSdk = 36
        // -Pcode en -Pnaam alleen voor de proef met updates (hulp/update_proef.py)
        versionCode = providers.gradleProperty("code").orNull?.toInt() ?: 6
        versionName = providers.gradleProperty("naam").orNull ?: "1.2.2"
        // hier kijkt de app naar updates; bij de proef is dat de computer zelf, zonder https
        val proefbron = providers.gradleProperty("updates").orNull
        manifestPlaceholders += mapOf("updates" to (proefbron ?: "https://github.com/pouiyhgfc/ltc-video/releases/"), "zonderSlot" to (proefbron != null).toString())
        // gewone telefoons; x86_64 alleen voor de proeftelefoon op de computer (-Pproef)
        ndk { abiFilters += if (providers.gradleProperty("proef").isPresent) listOf("arm64-v8a", "x86_64") else listOf("arm64-v8a") }
    }

    // De echte sleutel staat niet in de repo. Zonder sleutel bouw je een testversie met de standaardsleutel van Android Studio;
    // die kan niet over een officiële versie heen worden gezet.
    val sleutel = System.getenv("LTC_SLEUTEL")?.let { rootProject.file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (sleutel != null) create("ltc") {
            storeFile = sleutel
            storePassword = System.getenv("LTC_SLEUTEL_WACHTWOORD")
            keyAlias = "ltc"
            keyPassword = System.getenv("LTC_SLEUTEL_WACHTWOORD")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), rootProject.file("proguard-rules.pro"))
            signingConfig = signingConfigs.getByName(if (sleutel != null) "ltc" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }
}

dependencies {
    implementation(project(":deel"))
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.ui.compose)
    implementation(libs.nextlib.media3ext)
    testImplementation(libs.junit)
}
