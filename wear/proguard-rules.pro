# Keep rules for Wear OS module
-keep class com.ljcf.queuehub.wear.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json *;
}
