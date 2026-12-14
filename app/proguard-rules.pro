# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Preserve line numbers with compact SourceFile attribute for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep ViewModel constructor invoked via reflection by ViewModelProvider
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}

# Preserve enum names persisted in SharedPreferences
-keep enum com.example.model.CountdownSortOption { *; }
-keep enum com.example.model.AppThemeMode { *; }

# Keep AndroidX EdgeToEdge entry points & backward-compatibility API shims unobfuscated,
# and preserve surviving AndroidX class names (including R8 API-level synthetic outlines)
# so Google Play Console static analysis recognizes official enableEdgeToEdge() usage.
-keep class androidx.activity.EdgeToEdge** { *; }
-keep class androidx.activity.SystemBarStyle** { *; }
-keepnames class androidx.**
-keeppackagenames androidx.**

# Strip debug/verbose logging from release DEX
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

