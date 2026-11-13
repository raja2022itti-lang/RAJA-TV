# Nothing is read by reflection: the defaults are enough.
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Video effects (pixel cleaner): ExoPlayer finds the effect pipeline by name at run time.
-keep class androidx.media3.effect.** { *; }
