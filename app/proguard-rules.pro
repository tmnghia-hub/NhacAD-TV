-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.example.tvmusic.data.remote.dto.**$$serializer { *; }
-keepclassmembers class com.example.tvmusic.data.remote.dto.** { *** Companion; }
-keepclasseswithmembers class com.example.tvmusic.data.remote.dto.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.example.tvmusic.data.local.**$$serializer { *; }
-keep class io.github.anilbeesetti.nextlib.** { *; }
-keepclassmembers class com.example.tvmusic.data.local.** { *** Companion; }
-keepclasseswithmembers class com.example.tvmusic.data.local.** { kotlinx.serialization.KSerializer serializer(...); }

# Các lớp tuỳ chọn mà OkHttp/Guava tham chiếu nhưng không có trên Android: tránh R8 báo lỗi "missing class".
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.checkerframework.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
