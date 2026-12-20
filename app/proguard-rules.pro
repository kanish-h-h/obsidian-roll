# kotlinx-serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.obsidianroll.**$$serializer { *; }
-keepclassmembers class com.obsidianroll.** { *** Companion; }
-keepclasseswithmembers class com.obsidianroll.** { kotlinx.serialization.KSerializer serializer(...); }
