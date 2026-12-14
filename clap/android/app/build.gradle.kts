plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.chaquo.python")
}

// Processeurs visés : arm64-v8a (téléphones). La CI compile aussi une version x86_64 pour
// l'émulateur avec -Pabis=x86_64.
val abis = ((findProperty("abis") as String?) ?: "arm64-v8a").split(",").map { it.trim() }

// Même numéro de version que Clap pour Windows (clap/clap/__init__.py).
val clapVersion = Regex("__version__ = \"([^\"]+)\"")
    .find(file("../../clap/__init__.py").readText())!!.groupValues[1]

android {
    namespace = "fr.mesapplis.clap"
    compileSdk = 35

    defaultConfig {
        applicationId = "fr.mesapplis.clap"
        minSdk = 29
        targetSdk = 35
        // Numéro de compilation de la CI : chaque nouvel APK s'installe par-dessus le précédent.
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = clapVersion
        ndk { abiFilters += abis }
    }

    // Clé de signature fixe, versionnée avec l'appli : les mises à jour s'installent
    // par-dessus l'ancienne version.
    signingConfigs {
        create("clap") {
            storeFile = file("clap.keystore")
            storePassword = "clap-android"
            keyAlias = "clap"
            keyPassword = "clap-android"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("clap")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("clap")
        }
    }
    buildFeatures { buildConfig = true }
    // FFmpeg, FFprobe et whisper-cli (compilés par native/build.sh) : rangés comme bibliothèques
    // natives et extraits sur le téléphone, pour pouvoir être lancés.
    sourceSets { getByName("main") { jniLibs.srcDirs("../native/libs") } }
    packaging {
        jniLibs {
            useLegacyPackaging = true
            pickFirsts += "**/libc++_shared.so"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

chaquopy {
    defaultConfig {
        version = "3.12"
        pip {
            install("pillow")    // mesure des textes (comme sur Windows)
            install("edge-tts")  // voix naturelles en ligne du mode fun
        }
        // L'interface (HTML, JS, police) est lue depuis le disque par le serveur local.
        extractPackages("clap")
    }
    sourceSets {
        getByName("main") { srcDir("build/python-src") }
    }
}

// Le code Python de Clap (dossier clap/clap) est partagé avec la version Windows.
val copyPython by tasks.registering(Sync::class) {
    from("../../clap") { exclude("**/__pycache__/**") }
    into(layout.buildDirectory.dir("python-src/clap"))
}
tasks.named("preBuild") { dependsOn(copyPython) }
// Les tâches de Chaquopy qui lisent build/python-src doivent attendre la copie.
tasks.configureEach { if (name.contains("Python") && name != "copyPython") dependsOn(copyPython) }

dependencies {
    // Visages (YuNet) et détourage (U²-Net) : les mêmes modèles que sur Windows.
    implementation("org.opencv:opencv:4.12.0")
}
