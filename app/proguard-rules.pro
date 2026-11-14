# Nothing is read by reflection: the defaults are enough.
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Video effects (pixel cleaner): ExoPlayer finds the effect pipeline by name at run time.
-keep class androidx.media3.effect.** { *; }

# ML Kit text recognition (the score clock reads the channel's own scoreboard): kept whole, as R8 may otherwise
# strip classes it reaches by reflection.
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_text_common.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_text_bundled_common.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_common.** { *; }
-keep class com.google.android.gms.internal.mlkit_common.** { *; }
-keep class com.google.android.gms.common.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
