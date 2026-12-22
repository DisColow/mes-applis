plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "fr.mesapplis.cap"
    compileSdk = 35

    defaultConfig {
        applicationId = "fr.mesapplis.cap"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        // Le moteur de carte est natif : on ne garde que les processeurs utiles
        // (téléphones, plus x86_64 pour l'émulateur qui fait les captures d'écran).
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }

    // Clé de signature fixe, versionnée avec l'appli : les mises à jour s'installent
    // par-dessus l'ancienne version.
    signingConfigs {
        create("cap") {
            storeFile = file("cap.keystore")
            storePassword = "cap-android"
            keyAlias = "cap"
            keyPassword = "cap-android"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        debug { signingConfig = signingConfigs.getByName("cap") }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("cap")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("org.maplibre.gl:android-sdk:11.13.5")

    testImplementation("junit:junit:4.13.2")
    // org.json réel pour les tests sur PC (celui d'Android n'existe que sur le téléphone).
    testImplementation("org.json:json:20240303")
}
