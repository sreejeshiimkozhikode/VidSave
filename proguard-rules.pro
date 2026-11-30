# VidSave ProGuard / R8 rules
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-dontwarn okhttp3.**
-dontwarn okio.**
