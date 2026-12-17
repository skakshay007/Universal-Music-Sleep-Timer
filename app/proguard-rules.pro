# ==============================================================================
# ProGuard / R8 Rules for Universal Music Sleep Timer (Release Build)
# Ensures 100% of app features, Android components, and DataStore enums remain
# intact while allowing R8 to shrink unused library code and icon resources.
# ==============================================================================

# Keep all application classes, methods, and constructors to prevent any
# feature regressions in MediaSession, AlarmManager, or Compose state handling.
-keep class com.universalsleeptimer.** { *; }

# Explicitly preserve AndroidManifest entry points (Application, Activity,
# NotificationListenerService, and BroadcastReceivers)
-keep public class com.universalsleeptimer.SleepTimerApplication
-keep public class com.universalsleeptimer.MainActivity
-keep public class com.universalsleeptimer.service.MusicNotificationListenerService
-keep public class com.universalsleeptimer.receiver.TimerCompletionReceiver
-keep public class com.universalsleeptimer.receiver.BootCompletedReceiver

# Preserve all enum values & valueOf() methods used for DataStore persistence
-keepclassmembers enum com.universalsleeptimer.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve line numbers and source file names for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
