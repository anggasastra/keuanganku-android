# Keep Supabase & KotlinX Serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.anggasastra.keuanganku.data.model.**$$serializer { *; }
-keepclassmembers class com.anggasastra.keuanganku.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.anggasastra.keuanganku.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
