# Keep source file names and line numbers for crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Firebase
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# Firestore data classes - keep all fields for Firestore serialization
-keep class com.calmconnect.data.** { *; }

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** { volatile <fields>; }

# Compose
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# OkHttp WebSocket
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# Coil
-dontwarn coil.**

# Keep enum classes
-keepclassmembers enum * { public static **[] values(); public static ** valueOf(java.lang.String); }

# Prevent stripping interface info for type-safe viewmodels
-keep class * implements androidx.lifecycle.ViewModel { *; }

# Android
-keepclassmembers class * extends android.app.Activity {
   public void *(android.view.View);
}
