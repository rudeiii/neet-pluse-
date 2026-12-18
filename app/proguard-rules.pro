# NeetPulse Release ProGuard / R8 Rules
# Keeps Firestore DTOs, Room entities, and stack-trace metadata intact when minification is enabled.

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Firestore DTOs & @Keep models
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.data.model.** { *; }

# Firebase & Credential Manager reflection hooks
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class androidx.credentials.** { *; }
-dontwarn androidx.credentials.**
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Room generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
