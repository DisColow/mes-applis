plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.discolow.bouclier"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.discolow.bouclier"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2"
    }

    // Clé de signature fixe, versionnée : les mises à jour s'installent par-dessus l'ancienne version.
    signingConfigs {
        create("bouclier") {
            storeFile = file("bouclier.keystore")
            storePassword = "android"
            keyAlias = "bouclier"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("bouclier")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("bouclier")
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
    // org.json réel pour les tests sur PC (celui d'android.jar n'est qu'une coquille vide).
    testImplementation("org.json:json:20240303")
    // Captures de l'interface rendues sur PC (test lancé seulement avec PREVIEW=1).
    testImplementation("org.robolectric:robolectric:4.14.1")
}
