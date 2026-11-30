# ReelCounter R8 / ProGuard Rules for Google Play Release (.aab)

# Preserve custom Kotlin serialization models if any
-keepattributes *Annotation*,InnerClasses,Signature
-dontnote kotlinx.serialization.**

# Preserve Android Services, BroadcastReceivers, and AppWidgetProviders declared in AndroidManifest.xml
-keep public class * extends android.app.Application
-keep public class * extends android.accessibilityservice.AccessibilityService
-keep public class * extends android.appwidget.AppWidgetProvider
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends androidx.lifecycle.ViewModel
-keep public class * extends androidx.lifecycle.AndroidViewModel

# SQLiteOpenHelper
-keep class com.reelcounter.app.data.db.** { *; }

# Keep Canvas / View constructors instantiated dynamically
-keepclassmembers class com.reelcounter.app.platform.overlay.WatcherEmojiView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
}
