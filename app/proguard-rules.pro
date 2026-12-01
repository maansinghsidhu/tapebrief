# R8 keep rules for TapeBrief
-dontwarn kotlin.annotations.jvm.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn javax.annotation.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.checkerframework.**
-dontwarn com.google.j2objc.annotations.**
-dontwarn java.lang.invoke.StringConcatFactory

-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}

# Vosk (Kaldi) offline speech recognizer & JNA native bindings
-keep class org.vosk.** { *; }
-keep class com.sun.jna.** { *; }
-keepclassmembers class * extends com.sun.jna.Structure {
    public *;
}
-dontwarn org.vosk.**
-dontwarn com.sun.jna.**
-dontwarn java.awt.**

# Optional whisper.cpp JNI bridge
-keepclasseswithmembers class io.appfactory.tapebrief.platform.stt.WhisperCppEngine {
    native <methods>;
}

# Preserve Credential Manager + Google Identity reflection targets in Play release builds
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
