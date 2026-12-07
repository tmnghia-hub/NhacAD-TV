-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.tvmusic.data.remote.dto.**$$serializer { *; }
-keepclassmembers class com.example.tvmusic.data.remote.dto.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.tvmusic.data.remote.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}
