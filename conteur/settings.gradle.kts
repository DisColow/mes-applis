pluginManagement {
    repositories {
        google()
        // Miroir officiel de Maven Central chez Google : Maven Central refuse souvent les serveurs de GitHub (erreur 429).
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Miroir officiel de Maven Central chez Google : Maven Central refuse souvent les serveurs de GitHub (erreur 429).
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        // sherpa-onnx (synthèse vocale) n'est publié que dans les releases GitHub du projet.
        ivy {
            url = uri("https://github.com/k2-fsa/sherpa-onnx/releases/download")
            patternLayout { artifact("v[revision]/[module]-[revision].[ext]") }
            metadataSources { artifact() }
            content { includeGroup("k2-fsa") }
        }
    }
}
rootProject.name = "Conteur"
include(":app")
