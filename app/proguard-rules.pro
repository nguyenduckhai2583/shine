# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to the flags specified
# in getDefaultProguardFile("proguard-android-optimize.txt").

# Keep annotations and generic signatures for reflection/serialization
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep file names, line numbers, and readable exception names for Firebase Crashlytics stack traces
-keepattributes SourceFile,LineNumberTable
-keepnames public class * extends java.lang.Exception
