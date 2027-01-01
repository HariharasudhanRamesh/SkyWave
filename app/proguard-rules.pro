# Preserve stack trace line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Rules for NewPipeExtractor & Rhino JS engine
-keep class org.schabi.newpipe.** { *; }
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**
-dontwarn org.jsoup.**
-dontwarn com.grack.nanojson.**

# Preserve InnerTube, Supabase, Room & app data models
-keep class com.example.model.** { *; }
-keep class com.example.data.remote.** { *; }
-keep class com.example.data.local.** { *; }
-keep class com.example.BuildConfig { *; }

# Preserve Android entry points, Services, Quick Settings Tiles & 10 Home Screen Widgets
-keep class com.example.SkyWaveApp { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.playback.** { *; }
-keep class com.example.os.** { *; }
-keep class com.example.widget.** { *; }

# Preserve Room generated DAOs & Database implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Dao interface * { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Preserve AndroidX Media3 ExoPlayer & Session classes
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# OkHttp, Coil & Kotlin Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn coil.**
-dontwarn kotlin.Metadata
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepclassmembers class kotlinx.coroutines.** { *; }

# Desugar / JSR305 warnings
-dontwarn javax.annotation.**
-dontwarn org.checkerframework.**
-dontwarn org.slf4j.**

# Rhino JS Engine optional desktop-JDK references (never used on Android)
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**
