# ONNX Runtime et la traduction : appels depuis le code natif.
-keep class ai.onnxruntime.** { *; }
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_translate.** { *; }
# ICU charge une partie de ses classes par leur nom.
-keep class com.ibm.icu.impl.** { *; }
-keep class com.ibm.icu.text.** { *; }
-keep class kotlin.Metadata { *; }
-dontwarn **
