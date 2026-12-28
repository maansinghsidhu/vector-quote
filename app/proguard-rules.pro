# VectorQuote R8 Full Mode ProGuard Rules

# Kotlinx Serialization
-keepattributes *Annotation*, EnclosingMethod, InnerClasses, Signature, Exceptions, SourceFile, LineNumberTable
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.northfield.vectorquote.**$$serializer { *; }
-keepclassmembers class com.northfield.vectorquote.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.vectorquote.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-dontwarn androidx.room.paging.**
-keepclassmembers class com.northfield.vectorquote.data.local.** { *; }

# Google Play Billing v8
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.api.**

# Credential Manager + Google ID + Play Services Auth
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class com.google.android.gms.auth.** { *; }
-dontwarn com.google.android.gms.**

# Firebase Auth, Firestore, AI Logic
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Glance AppWidget
-keep class androidx.glance.** { *; }
-keep class com.northfield.vectorquote.widget.** { *; }
