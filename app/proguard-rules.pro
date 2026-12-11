# LiteRT-LM calls back into its Kotlin classes from native code, and reads them with Gson.
-keep class com.google.ai.edge.litertlm.** { *; }
-dontwarn com.google.ai.edge.litertlm.**
# The Open Transcribe contract's parcelables cross process boundaries.
-keep class org.opentranscribe.api.** { *; }
# WorkManager (pulled in by LiteRT-LM through Play's ai-delivery) starts at launch and finds its
# Room database by name ("WorkDatabase_Impl"); renamed, the release build crashed at once.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
