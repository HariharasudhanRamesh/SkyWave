# Add project specific ProGuard rules here.
# Preserve stack trace line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Rules for NewPipeExtractor & Rhino JS engine
-keep class org.schabi.newpipe.** { *; }
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**

# Preserve InnerTube, Supabase & JSON data models
-keep class com.example.model.** { *; }
-keep class com.example.data.remote.** { *; }
-keep class com.example.data.local.** { *; }

# Preserve AndroidX Media3 ExoPlayer & Session classes
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# OkHttp & Kotlin Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
