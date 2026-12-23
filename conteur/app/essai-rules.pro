# Pour l'essai dans l'émulateur seulement : le test appelle directement le code de l'appli.
-dontobfuscate
-keep class com.discolow.conteur.** { *; }
-keep class kotlin.** { *; }
-keep class kotlinx.** { *; }
