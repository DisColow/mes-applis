plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// -PessaiEmulateur : la version finale (réduite par R8), plus ce qu'il faut pour l'essayer dans un émulateur.
val essai = project.hasProperty("essaiEmulateur")

android {
    if (essai) testBuildType = "release"
    namespace = "com.discolow.conteur"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.discolow.conteur"
        minSdk = 29
        targetSdk = 35
        versionCode = 11
        versionName = "2.2.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Clé de signature fixe, versionnée : les mises à jour s'installent par-dessus l'ancienne version.
    signingConfigs {
        create("conteur") {
            storeFile = file("conteur.keystore")
            storePassword = "android"
            keyAlias = "conteur"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("conteur")
            // x86_64 : pour l'émulateur des tests.
            ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("conteur")
            ndk { abiFilters += if (essai) listOf("x86_64") else listOf("arm64-v8a") }
            if (essai) proguardFiles("essai-rules.pro")
        }
    }

    buildFeatures { compose = true }
    androidResources { noCompress += listOf("gz", "onnx") }
    packaging {
        jniLibs {
            useLegacyPackaging = true
            // Interfaces C et C++ de sherpa-onnx : inutiles ici, seule l'interface Java sert.
            excludes += listOf("**/libsherpa-onnx-c-api.so", "**/libsherpa-onnx-cxx-api.so")
        }
        resources { excludes += listOf("META-INF/*.kotlin_module", "META-INF/versions/**", "META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        // Affiche les mesures des tests (mots faux, répliques attribuées…).
        unitTests.all { it.testLogging { events("failed"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "2g"
            it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
            // Les captures d'écran (Robolectric) seulement sur demande.
            if (System.getenv("PREVIEW") != "1") it.exclude("**/CapturesTest*")
        }
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    // Repérage des pages dans l'image : tout se passe sur le téléphone.
    implementation("com.google.mlkit:text-recognition:16.0.1")
    // Lecture des pages : PP-OCRv5, exécuté par ONNX Runtime (bibliothèque livrée avec sherpa-onnx, voir outils/onnx_java.py).
    implementation(files("libs/onnxruntime-java.jar"))
    testImplementation("com.microsoft.onnxruntime:onnxruntime:1.28.0")
    // Texte contenu dans les PDF.
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    // IA locale : LiteRT-LM (Google), modèles Gemma 4.
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.21.0")
    // Voix hors ligne : sherpa-onnx et le modèle Supertonic 3.
    implementation("k2-fsa:sherpa-onnx:2.0.4@aar")

    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation(platform("androidx.compose:compose-bom:2025.10.01"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
}
