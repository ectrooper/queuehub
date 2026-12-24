# Core consumer proguard rules
-keep class com.ljcf.queuehub.core.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json *;
}
