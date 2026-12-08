-keep class com.burnos.app.BurnOsApp { *; }
-keep class com.burnos.app.MainActivity { *; }
-keep class com.burnos.app.data.timer.TimerAlarmReceiver { *; }

# Room database
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.burnos.app.**$$serializer { *; }
-keepclassmembers class com.burnos.app.** {
    *** Companion;
}
