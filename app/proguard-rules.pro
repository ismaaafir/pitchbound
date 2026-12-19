# Game data is read from classpath resources under /pitchbound/ — keep them.
-keepclassmembers class online.vibeskill.pitchbound.core.** { *; }

# Room creates <Name>_Impl databases by reflection (WorkManager's WorkDatabase too). R8 full mode drops
# the no-arg constructor unless it is kept explicitly, which crashed every release launch in 0.1.1.
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# OkHttp optional TLS providers (pulled in by mediation adapters); not shipped, never loaded.
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn okhttp3.internal.platform.**
