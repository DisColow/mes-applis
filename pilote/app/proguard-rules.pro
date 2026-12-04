# LiteRT-LM : appels JNI depuis le code natif, et réflexion Kotlin pour les outils.
-keep class com.google.ai.edge.litertlm.** { *; }
-keep class com.google.ai.edge.litert.** { *; }
-keep class kotlin.Metadata { *; }
# Le SDK Claude fournit ses propres règles (META-INF/proguard) ; on ignore les classes JVM absentes d'Android.
-dontwarn **
