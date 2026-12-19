# SQLCipher charge ses classes depuis le code natif (JNI).
-keep class net.zetetic.database.** { *; }
-dontwarn net.zetetic.database.**
# Défis et contenus lus depuis assets/*.json (kotlinx.serialization).
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.discolow.jeveux.**$$serializer { *; }
-keepclassmembers class com.discolow.jeveux.** { *** Companion; }
