# ProGuard / R8 rules for Uni Planner

-keep class com.example.widget.** { *; }
-keep class androidx.glance.** { *; }
-keep class com.example.service.UniMailNotificationListenerService { *; }
-keep class com.example.reminders.** { *; }

# Keep Room entities, DAOs, and generated database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class com.example.data.local.** { *; }
-keep class com.example.data.local.**_Impl { *; }

# Keep Firebase App Check & Play Integrity provider classes
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.play.core.integrity.** { *; }

# Keep annotation attributes & Kotlin metadata for serialization / reflection
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep,includedescriptorclasses class com.example.**$$serializer { *; }

# Strip debug, verbose, and info Log calls from release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
