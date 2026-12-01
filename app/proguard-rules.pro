# R8 keep rules for TapeBrief
-dontwarn kotlin.annotations.jvm.**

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
