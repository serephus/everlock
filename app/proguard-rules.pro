# TTLock's BLE SDK is closed source and uses reflection/Gson internally.
-keep class com.ttlock.** { *; }
-keep interface com.ttlock.** { *; }
-dontwarn com.ttlock.**

# Nordic DFU is pulled in transitively by the TTLock SDK.
-keep class no.nordicsemi.android.** { *; }
-dontwarn no.nordicsemi.android.**

# Gson DTOs.
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class dev.serephus.everlock.data.** { *; }
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses
-keepattributes EnclosingMethod
