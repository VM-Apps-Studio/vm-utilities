# Keep Room database, entities, and DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Keep ML Kit Barcode Scanning & CameraX classes
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
-keep class androidx.camera.** { *; }

# Keep ZXing Core barcode generation
-keep class com.google.zxing.** { *; }

# Keep app data models and backup structures
-keep class com.vm.utilities.data.db.** { *; }
-keep class com.vm.utilities.data.repository.EmergencyCardModel { *; }
-keep class com.vm.utilities.data.repository.EmergencyContact { *; }

# Strip verbose debug/info logs in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
