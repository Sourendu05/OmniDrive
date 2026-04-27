# OmniDrive — ProGuard / R8 rules

# ── Kotlin ────────────────────────────────────────────────────────────────────
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-keepclassmembers class **$WhenMappings {
    <fields>;
}
-keepclassmembers class kotlin.Lazy {
    <fields>;
}

# ── Kotlinx Serialization ─────────────────────────────────────────────────────
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class **$$serializer {
    static **$$serializer INSTANCE;
}
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class ** {
    @kotlinx.serialization.SerialName <methods>;
}

# ── Kotlinx Coroutines ────────────────────────────────────────────────────────
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**

# ── Ktor ──────────────────────────────────────────────────────────────────────
-dontwarn io.ktor.**
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { *; }

# ── OkHttp (used by Ktor on Android/Desktop) ──────────────────────────────────
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# ── Koin DI ───────────────────────────────────────────────────────────────────
-keep class org.koin.** { *; }
-keepclassmembers class * {
    @org.koin.core.annotation.KoinInternalApi *;
}
-dontwarn org.koin.**

# ── Coil ──────────────────────────────────────────────────────────────────────
-keep class coil3.** { *; }
-dontwarn coil3.**

# ── Napier (logging) ──────────────────────────────────────────────────────────
-keep class io.github.aakira.napier.** { *; }
-dontwarn io.github.aakira.napier.**

# ── Multiplatform Settings ────────────────────────────────────────────────────
-keep class com.russhwolf.settings.** { *; }
-dontwarn com.russhwolf.settings.**

# ── AndroidX Security (EncryptedSharedPreferences) ───────────────────────────
-keep class androidx.security.crypto.** { *; }
-dontwarn androidx.security.crypto.**

# ── AndroidX Browser (Chrome Custom Tabs) ────────────────────────────────────
-keep class androidx.browser.** { *; }
-dontwarn androidx.browser.**

# ── OmniDrive application classes ─────────────────────────────────────────────
-keep class org.sourendu.omnidrive.** { *; }
-keepclassmembers class org.sourendu.omnidrive.** {
    *;
}

# ── Preserve enums ────────────────────────────────────────────────────────────
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ── Preserve Parcelables ──────────────────────────────────────────────────────
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# ── Remove debug logging in release ───────────────────────────────────────────
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# ── Strip Napier debug/verbose logs in release ────────────────────────────────
# Napier's log methods are no-ops in release when the antilog is not installed,
# but this ensures R8 fully strips the call sites and string arguments.
-assumenosideeffects class io.github.aakira.napier.Napier {
    public static void v(...);
    public static void d(...);
    public static void i(...);
}
