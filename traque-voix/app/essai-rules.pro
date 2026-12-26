# Pour l'essai dans l'émulateur seulement : le test appelle directement le code de l'appli et ces bibliothèques communes.
-keep class com.discolow.traquevoix.** { *; }
-keep class kotlin.** { *; }
-keep class kotlinx.** { *; }
-keep class androidx.tracing.** { *; }
-keep class androidx.concurrent.** { *; }
-keep class com.google.common.util.concurrent.** { *; }
-keep class androidx.core.content.FileProvider { *; }
