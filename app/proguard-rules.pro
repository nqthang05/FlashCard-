# Keep Room entities & DAOs for R8 release optimization
-keep class com.sotaytuvung.app.data.local.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep @androidx.room.Entity class *
-keepclassmembers @androidx.room.Entity class * { *; }

# Keep domain models & backup models
-keep class com.sotaytuvung.app.domain.model.** { *; }
-keep class com.sotaytuvung.app.data.backup.** { *; }

# Keep BroadcastReceivers
-keep class com.sotaytuvung.app.notification.ReminderReceiver { *; }
-keep class com.sotaytuvung.app.notification.BootReceiver { *; }

# Preserve Kotlin metadata & coroutine safety
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
