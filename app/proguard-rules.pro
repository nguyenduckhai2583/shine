# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to the flags specified
# in getDefaultProguardFile("proguard-android-optimize.txt").

# Keep annotations and generic signatures for reflection/serialization
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep file names, line numbers, and custom exceptions for readable Firebase Crashlytics stack traces
-keepattributes SourceFile,LineNumberTable
-keep public class * extends java.lang.Exception

# Kotlinx Serialization rules
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}

# Keep Glance ActionCallback zero-arg constructors invoked via reflection
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
