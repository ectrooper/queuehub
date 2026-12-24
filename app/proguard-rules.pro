# ==========================================
# QUEUE HUB - ProGuard / R8 Production Rules
# ==========================================

# 1. PRESERVE APP DATA CLASSES & MODELS (Moshi & Firebase Serialization)
-keep class com.ljcf.queuehub.data.** { *; }
-keep class com.ljcf.queuehub.notifications.data.** { *; }
-keep class com.ljcf.queuehub.widget.** { *; }

# Preserve all serializable constructors and @Json fields only on classes that use @Json
-keepclasseswithmembers class * {
    @com.squareup.moshi.Json <fields>;
    <init>(...);
}

# Preserve POIType enum used by WidgetDataState
-keep class com.ljcf.queuehub.ui.POIType { *; }

# Moshi Codegen & Reflection
-keep class com.squareup.moshi.** { *; }
-keepclasseswithmembers class * {
    @com.squareup.moshi.JsonQualifier <methods>;
}
-dontwarn com.squareup.moshi.**

# 2. FIREBASE & GOOGLE PLAY SERVICES (Evita ClassNotFoundException / Validation crash)
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# 3. CRONET & HTTP/3 SUPPORT (Evita fallos en transporte UDP y puente OkHttp)
-keep class org.chromium.net.** { *; }
-keep class com.google.android.gms.net.** { *; }
-keep class com.google.net.cronet.okhttptransport.** { *; }
-dontwarn org.chromium.net.**
-dontwarn com.google.net.cronet.okhttptransport.**

# 4. OSMDROID (Evita optimizaciones agresivas de mapas y vistas nativas)
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# 5. RETROFIT & OKHTTP
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, Signature, InnerClasses, EnclosingMethod
-keepclassmembers,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**

# 6. ROOM DATABASE
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.**

# 7. WORKMANAGER
-keep class * extends androidx.work.ListenableWorker {
    <init>(android.content.Context, androidx.work.WorkerParameters);
}
-dontwarn androidx.work.**

# 8. GLANCE & WIDGETS
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback { *; }
-keep class com.ljcf.queuehub.widget.** { *; }
-dontwarn androidx.glance.**

# 9. CRASH REPORTING & MAPPING PRESERVATION
-keepattributes SourceFile, LineNumberTable, EnclosingMethod, InnerClasses, KotlinMetadata
-renamesourcefileattribute SourceFile

# 10. GLOBAL WARNING SUPPRESSION (Última red de seguridad para dependencias externas)
-dontwarn **
