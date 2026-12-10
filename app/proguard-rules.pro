# LiteRT-LM calls back into its Kotlin classes from native code, and reads them with Gson.
-keep class com.google.ai.edge.litertlm.** { *; }
-dontwarn com.google.ai.edge.litertlm.**
# The Open Transcribe contract's parcelables cross process boundaries.
-keep class org.opentranscribe.api.** { *; }
