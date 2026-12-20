plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "fr.mesapplis.depart"
    compileSdk = 35

    defaultConfig {
        applicationId = "fr.mesapplis.depart"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Clé de signature fixe, versionnée avec l'appli : les mises à jour s'installent
    // par-dessus l'ancienne version.
    signingConfigs {
        create("depart") {
            storeFile = file("depart.keystore")
            storePassword = "depart-android"
            keyAlias = "depart"
            keyPassword = "depart-android"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("depart")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("depart")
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
        unitTests.isReturnDefaultValues = true
        unitTests.all {
            // Les captures d'écran (Robolectric, ~200 Mo à télécharger) seulement sur demande.
            if (System.getenv("PREVIEW") != "1") it.exclude("**/PreviewTest*")
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // org.json réel pour les tests sur PC (celui d'Android n'existe que sur le téléphone).
    testImplementation("org.json:json:20240303")
    // Captures d'écran de l'appli rendues sur PC (test lancé seulement avec PREVIEW=1).
    testImplementation("org.robolectric:robolectric:4.14.1")
}
