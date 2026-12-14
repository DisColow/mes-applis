plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.discolow.defile"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.discolow.defile"
        // AccessibilityService.takeScreenshot() existe depuis Android 11.
        minSdk = 30
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Clé de signature fixe, versionnée : les mises à jour s'installent par-dessus l'ancienne version.
    signingConfigs {
        create("defile") {
            storeFile = file("defile.keystore")
            storePassword = "android"
            keyAlias = "defile"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("defile")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("defile")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            // Les captures d'écran (Robolectric, ~200 Mo à télécharger) seulement sur demande.
            if (System.getenv("PREVIEW") != "1") it.exclude("**/PreviewTest*")
        }
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // Captures de l'interface rendues sur PC (test lancé seulement avec PREVIEW=1).
    testImplementation("org.robolectric:robolectric:4.14.1")
}
