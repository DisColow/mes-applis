plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "fr.mesapplis.croix"
    compileSdk = 35

    defaultConfig {
        // Identifiant inchangé depuis « Croix » (l'ancien nom) : la mise à jour s'installe par-dessus,
        // sans perdre le carnet.
        applicationId = "fr.mesapplis.croix"
        minSdk = 29
        targetSdk = 35
        versionCode = 12
        versionName = "2.1"
    }

    // Clé de signature fixe, versionnée avec l'appli : les mises à jour s'installent
    // par-dessus l'ancienne version.
    signingConfigs {
        create("croix") {
            storeFile = file("impulsions.keystore")
            storePassword = "croix-android"
            keyAlias = "croix"
            keyPassword = "croix-android"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("croix")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("croix")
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
    // org.json réel pour les tests sur PC (celui d'android.jar n'est qu'une coquille vide).
    testImplementation("org.json:json:20240303")
    // Captures d'écran de l'appli rendues sur PC (test lancé seulement avec PREVIEW=1).
    testImplementation("org.robolectric:robolectric:4.14.1")
}
