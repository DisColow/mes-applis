import java.net.URI
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

/** Récupère les modèles à la compilation (62 Mo) et vérifie leur somme : ils sont ensuite contenus dans l'APK. */
abstract class Modeles : DefaultTask() {
    @get:Input abstract val fichiers: MapProperty<String, String>
    @get:OutputDirectory abstract val dossier: DirectoryProperty
    @TaskAction fun run() = fichiers.get().forEach { (nom, source) ->
        val (sha, url) = source.split(" "); val f = dossier.file(nom).get().asFile
        fun somme() = MessageDigest.getInstance("SHA-256").digest(f.readBytes()).joinToString("") { "%02x".format(it) }
        for (essai in 1..4) {
            if (f.exists() && somme() == sha) return@forEach
            try { URI(url).toURL().openStream().use { i -> f.outputStream().use { i.copyTo(it) } } } catch (e: java.io.IOException) { if (essai == 4) throw e; Thread.sleep(essai * 5000L) }
        }
        check(somme() == sha) { "$nom : le fichier téléchargé n'est pas celui attendu" }
    }
}
val modeles = tasks.register<Modeles>("modeles") {
    val hf = "https://huggingface.co"
    fichiers.set(mapOf(
        "separation.onnx" to "229ad3bb96a037e89d8ed86732d6d3675856e6a07c3e3f02896eac01ec7ee4be $hf/fastrolling/uvr/resolve/0ebf2741d46513ffcb86a8118c2e077da8b6a651/MDX_Net_Models/UVR_MDXNET_1_9703.onnx",
        "locuteurs.onnx" to "220ad67ca923bef2fa91f2390c786097bf305bceb5e261d4af67b38e938e1079 $hf/csukuangfj/sherpa-onnx-pyannote-segmentation-3-0/resolve/9403a6902bb58e3d5ae8c7e77c3422de279db2e0/model.onnx",
        "empreinte.onnx" to "ce2c5db3fb2c438f1d58de35577c951bc27ea0d41ef74968de4a480a1a59e39b $hf/csukuangfj/speaker-embedding-models/resolve/7829dca2f727a909e19d85983779c16db91a8f98/wespeaker_en_voxceleb_resnet34_LM.onnx"))
    dossier.set(layout.projectDirectory.dir("modeles"))
}

// -PessaiEmulateur : la version finale (réduite par R8), plus ce qu'il faut pour l'essayer dans un émulateur.
val essai = project.hasProperty("essaiEmulateur")

android {
    if (essai) testBuildType = "release"
    namespace = "com.discolow.traquevoix"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.discolow.traquevoix"
        minSdk = 29
        targetSdk = 35
        versionCode = 2
        versionName = "1.0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Clé de signature fixe, versionnée : les mises à jour s'installent par-dessus l'ancienne version.
    signingConfigs {
        create("traquevoix") {
            storeFile = file("traquevoix.keystore")
            storePassword = "android"
            keyAlias = "traquevoix"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("traquevoix")
            ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("traquevoix")
            ndk { abiFilters += if (essai) listOf("x86_64") else listOf("arm64-v8a") }
            if (essai) { proguardFiles("essai-rules.pro"); testProguardFiles("essai-test-rules.pro") }
        }
    }

    sourceSets.getByName("main").assets.srcDir("modeles")
    androidResources { noCompress += "onnx" }
    buildFeatures { compose = true }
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
            it.testLogging { events("failed"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
            it.maxHeapSize = "3g"
            it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
            it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
            // Les captures d'écran (Robolectric) seulement sur demande.
            if (System.getenv("PREVIEW") != "1") it.exclude("**/CapturesTest*")
        }
    }
}
tasks.named("preBuild") { dependsOn(modeles) }

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    // Fait tourner les modèles.
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.28.0")
    testImplementation("com.microsoft.onnxruntime:onnxruntime:1.28.0")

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
