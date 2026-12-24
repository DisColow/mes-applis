plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "fr.mesapplis.relance"
    compileSdk = 35

    defaultConfig {
        applicationId = "fr.mesapplis.relance"
        minSdk = 29
        targetSdk = 35
        versionCode = 14
        versionName = "1.12"
    }

    // Clé de signature fixe, versionnée avec l'appli : l'empreinte SHA-1 ne change jamais,
    // ce qui est indispensable pour la connexion Google Tasks (déclarée dans Google Cloud)
    // et pour pouvoir installer les mises à jour par-dessus l'ancienne version.
    signingConfigs {
        create("relance") {
            storeFile = file("relance.keystore")
            storePassword = "relance-android"
            keyAlias = "relance"
            keyPassword = "relance-android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("relance")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("relance")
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
            // Les captures d'écran (Robolectric, gros téléchargement) seulement sur demande.
            if (System.getenv("PREVIEW") != "1") it.exclude("**/PreviewTest*")
            // Miroir Maven facultatif pour le moteur Android de Robolectric (si Maven Central refuse).
            System.getenv("ROBOLECTRIC_REPO")?.let { url -> it.systemProperty("robolectric.dependency.repo.url", url) }
        }
    }
}

dependencies {
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    testImplementation("junit:junit:4.13.2")
    // org.json réel pour les tests sur PC (celui d'android.jar n'est qu'une coquille vide).
    testImplementation("org.json:json:20240303")
    // Captures d'écran rendues sur PC (test lancé seulement avec PREVIEW=1).
    testImplementation("org.robolectric:robolectric:4.14.1")
}
