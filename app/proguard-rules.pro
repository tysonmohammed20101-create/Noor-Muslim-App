# Preserve line numbers for debugging crashes
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Kotlin metadata and runtime annotations
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations

# Moshi & Retrofit JSON models
-keep class com.example.data.remote.** { *; }
-keep class com.example.domain.model.** { *; }
-keep class com.squareup.moshi.** { *; }
-keepclasseswithmembers class * {
    @com.squareup.moshi.* <methods>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }

# Retrofit & OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepattributes Exceptions
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Room database entities & DAOs
-keep class com.example.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Prayer calculation (Batoul Apps Adhan)
-keep class com.batoulapps.adhan.** { *; }

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# App Services, Receivers, Widget Provider
-keep class com.example.service.** { *; }
-keep class com.example.widget.** { *; }
-keep class com.example.NoorApplication { *; }
-keep class com.example.MainActivity { *; }
