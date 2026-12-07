# =========================================================================
# NOOR Islamic App — Production R8 Obfuscation & Hardening Rules
# =========================================================================

-repackageclasses 'o'
-allowaccessmodification
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations

# Strip verbose/debug/info logs from release APK to prevent data leakage
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep NOOR Firestore & Cloud POJOs/data models (reflection used by Firebase Firestore)
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
-keep class com.example.data.cloud.** { *; }
-keepclassmembers class com.example.data.cloud.** { *; }
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keepclassmembers @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }

# Keep Moshi Codegen & Retrofit API DTOs
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers @com.squareup.moshi.JsonClass class * { *; }
-keep class com.example.data.remote.**JsonAdapter { *; }
-keep class com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
-keepclassmembers class com.example.data.remote.** { *; }

# Keep Kotlin Serialization & Kotlin Metadata for Moshi / Compose / Room
-keep class kotlin.Metadata { *; }
-keepclassmembers class * {
    @kotlinx.serialization.* <fields>;
}

# Room Database Entities, DAOs, and TypeConverters
-keep class * extends androidx.room.RoomDatabase
-keep class com.example.data.local.db.** { *; }
-keepclassmembers class com.example.data.local.db.** { *; }

# Credential Manager & Google Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Firebase Auth & Firestore
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

# OkHttp & Retrofit warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepattributes Exceptions,Signature,InnerClasses,EnclosingMethod
-keepclassmembers interface * {
    @retrofit2.http.* <methods>;
}

# Android Manifest components (Activity-Aliases, Receivers, Widgets, Services)
-keep class com.example.MainActivity { *; }
-keep class com.example.NoorApplication { *; }
-keep class com.example.audio.** { *; }
-keep class com.example.notifications.** { *; }
-keep class com.example.widgets.** { *; }
