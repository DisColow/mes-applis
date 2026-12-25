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
    namespace = "com.discolow.echo"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.discolow.echo"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Clé de signature fixe, versionnée : les mises à jour s'installent par-dessus l'ancienne version.
    signingConfigs {
        create("echo") {
            storeFile = file("echo.keystore")
            storePassword = "android"
            keyAlias = "echo"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("echo")
            ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("echo")
            ndk { abiFilters += if (essai) listOf("x86_64") else listOf("arm64-v8a") }
            if (essai) { proguardFiles("essai-rules.pro"); testProguardFiles("essai-test-rules.pro") }
        }
    }

    buildFeatures { compose = true }
    packaging {
        jniLibs { useLegacyPackaging = true }
        resources {
            excludes += listOf("META-INF/*.kotlin_module", "META-INF/versions/**", "META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*")
            // D'ICU, seule l'écriture des nombres en lettres sert.
            excludes += listOf("brkitr", "coll", "curr", "lang", "region", "translit", "unit", "zone").map { "com/ibm/icu/impl/data/icudata/$it/**" }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.testLogging { events("failed"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
            it.maxHeapSize = "3g"
            it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
            it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
            // Les captures d'écran (Robolectric) seulement sur demande.
            if (System.getenv("PREVIEW") != "1") it.exclude("**/CapturesTest*")
        }
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    // Fait tourner les modèles de voix.
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.28.0")
    testImplementation("com.microsoft.onnxruntime:onnxruntime:1.28.0")
    // Traduction hors ligne.
    implementation("com.google.mlkit:translate:17.0.3")
    // Nombres en lettres, dans une trentaine de langues.
    implementation("com.ibm.icu:icu4j:77.1")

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
