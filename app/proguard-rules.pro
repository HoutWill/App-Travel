# Tov Na — R8 / ProGuard keep rules for release builds

# Native C++ JNI bridge & terrain custom layers (called directly by C++ libtovna_bridges.so)
-keepclasseswithmembernames class com.example.travelapp.feature.featuredmap.SlopedBridgeCustomLayer {
    native <methods>;
}
-keepclasseswithmembernames class com.example.travelapp.feature.featuredmap.TerrainMeshCustomLayer {
    native <methods>;
}
-keep class com.example.travelapp.feature.featuredmap.SlopedBridgeCustomLayer { *; }
-keep class com.example.travelapp.feature.featuredmap.TerrainMeshCustomLayer { *; }

# MapLibre OpenGL native bindings & CustomLayer host
-keep class org.maplibre.android.** { *; }
-dontwarn org.maplibre.android.**
-keep class com.mapbox.** { *; }
-dontwarn com.mapbox.**

# Kotlinx Serialization (navigation routes, manifests, search index)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.travelapp.**$$serializer { *; }
-keepclassmembers class com.example.travelapp.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.travelapp.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database entities & generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# osmdroid & ok/coil optional warnings
-dontwarn org.osmdroid.**
-dontwarn okhttp3.**
-dontwarn okio.**
