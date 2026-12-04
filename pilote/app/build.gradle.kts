plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.discolow.pilote"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.discolow.pilote"
        // AccessibilityService.takeScreenshot() existe depuis Android 11.
        minSdk = 30
        targetSdk = 35
        versionCode = 3
        versionName = "1.0.2"
        ndk { abiFilters += listOf("arm64-v8a") }
    }

    // Clé de signature fixe, versionnée : les mises à jour s'installent par-dessus l'ancienne version.
    signingConfigs {
        create("pilote") {
            storeFile = file("pilote.keystore")
            storePassword = "android"
            keyAlias = "pilote"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("pilote")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("pilote")
        }
    }

    packaging {
        jniLibs { useLegacyPackaging = true }
        resources { excludes += listOf("META-INF/*.kotlin_module", "META-INF/versions/**", "META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*") }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            // Les aperçus d'interface (Robolectric) seulement sur demande.
            if (System.getenv("PREVIEW") != "1") it.exclude("**/PreviewTest*")
        }
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    // IA locale : LiteRT-LM (Google), modèles Gemma 4 au format .litertlm, sur le GPU du téléphone.
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.20.1")
    // IA en ligne : SDK officiel de Claude (Anthropic).
    implementation("com.anthropic:anthropic-java:3.17.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    testImplementation("junit:junit:4.13.2")
    // org.json est fourni par Android, mais pas dans les tests sur PC.
    testImplementation("org.json:json:20250517")
    testImplementation("org.robolectric:robolectric:4.16")
}
