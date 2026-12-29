# Keep kotlinx.serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.divitrack.app.**$$serializer { *; }
-keepclassmembers class com.divitrack.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.divitrack.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
