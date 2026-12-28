# R8 / ProGuard hardening & stability rules for Kopnus Credit Assistant

# Repackage obfuscated classes and hide original source filenames in stack traces
-repackageclasses ''
-allowaccessmodification
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,Exceptions,InnerClasses

# Strip verbose debug/info log calls in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Room Database, Entities, and DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep @androidx.room.Database class * { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-dontwarn androidx.room.**

# Manifest components referenced by Android OS
-keep class com.example.MainActivity { *; }
-keep class com.example.domain.UpdatePackageReplacedReceiver { *; }
-keep class * extends android.content.BroadcastReceiver { *; }

# Keep AndroidX / Compose / Lifecycle / DataStore internals safe
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-dontwarn androidx.datastore.**

# ML Kit bundled OCR & Play Services
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.common.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.android.datatransport.**

# CameraX
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**

# ZXing QR generator
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**
