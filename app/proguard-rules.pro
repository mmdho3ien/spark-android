# Preserve annotations, generic signatures, and inner-class metadata required by
# Cloud Firestore reflection, Kotlinx Serialization, Hilt, and Jetpack Glance.
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# ---------------------------------------------------------------------------
# Cloud Firestore DTOs (toObject reflection + @PropertyName + no-arg ctors)
# ---------------------------------------------------------------------------
-keep class com.spark.app.data.remote.dto.** {
    *;
}
-keepclassmembers class com.spark.app.data.remote.dto.** {
    public <init>(...);
    *;
}

# ---------------------------------------------------------------------------
# Kotlinx Serialization & Type-Safe Navigation Compose routes
# ---------------------------------------------------------------------------
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.spark.app.navigation.** {
    *;
}
-keep,includedescriptorclasses class com.spark.app.navigation.**$$serializer {
    *;
}
-keepclassmembers class com.spark.app.navigation.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}

# ---------------------------------------------------------------------------
# Hilt + WorkManager workers (reflection-instantiated via HiltWorkerFactory)
# ---------------------------------------------------------------------------
-keep class com.spark.app.widget.WidgetMoodSchedulerWorker {
    *;
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# ---------------------------------------------------------------------------
# Jetpack Glance Home Screen Widget & Receiver
# ---------------------------------------------------------------------------
-keep class com.spark.app.widget.SparkGlanceWidget {
    *;
}
-keep class com.spark.app.widget.SparkWidgetReceiver {
    *;
}
-keep class * extends androidx.glance.appwidget.GlanceAppWidget {
    *;
}
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    *;
}
