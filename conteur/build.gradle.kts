plugins {
    id("com.android.application") version "8.13.2" apply false
    // Kotlin 2.4 : nécessaire pour lire la bibliothèque LiteRT-LM (IA locale), compilée en Kotlin 2.4.
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.4.21" apply false
}
