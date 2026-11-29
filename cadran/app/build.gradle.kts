plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "fr.mesapplis.cadran"
    compileSdk = 35

    defaultConfig {
        applicationId = "fr.mesapplis.cadran"
        minSdk = 29
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"
    }

    // Clé de signature fixe, versionnée avec l'appli : les mises à jour s'installent
    // par-dessus l'ancienne version.
    signingConfigs {
        create("cadran") {
            storeFile = file("cadran.keystore")
            storePassword = "cadran-android"
            keyAlias = "cadran"
            keyPassword = "cadran-android"
            // Toutes les signatures : v1 (anciens installeurs), v2 et v3 (Android 7 et plus).
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("cadran")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("cadran")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            // Les captures d'écran (Robolectric, ~200 Mo à télécharger) seulement sur demande.
            if (System.getenv("PREVIEW") != "1") it.exclude("**/PreviewTest*")
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // Captures d'écran de l'appli rendues sur PC (test lancé seulement avec PREVIEW=1).
    testImplementation("org.robolectric:robolectric:4.14.1")
}
