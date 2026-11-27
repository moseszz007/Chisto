# R8 rules for Canta. Shrinking is ON: without it every Compose icon and
# unused library member is shipped, which made the APK ~32 MB.

# App entry points and anything reached by name from the manifest. AGP keeps
# manifest components itself; keeping the whole (small) app package also
# protects Shizuku/hidden-API glue from over-eager shrinking.
-keep class io.github.samolego.canta.** { *; }
-keep class io.github.samolego.canta.**$$serializer { *; }

# Privileged plumbing: Shizuku resolves services through reflection and
# HiddenApiBypass patches the runtime.
-keep class rikka.shizuku.** { *; }
-keep class org.lsposed.hiddenapibypass.** { *; }

# The hidden framework interfaces used through binder proxies are compile-time
# stubs, but keep their signatures when the framework version is newer.
-keep public class android.content.pm.** { *; }

# androidx.startup initializes components named in manifest meta-data.
-keep class androidx.startup.** { *; }

# dadb is used directly; keeping its small public surface avoids surprises
# around the ADB key/signing helpers.
-keep class dadb.** { *; }

# Ktor discovers its HTTP engine through ServiceLoader at runtime.
-keep class io.ktor.client.HttpClientEngineContainer { *; }
-keep class io.ktor.client.engine.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }

# Enum helpers and serialization metadata.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# Ktor's debug detector references JVM-only management classes on Android.
-dontwarn java.lang.management.ManagementFactory
-dontwarn java.lang.management.RuntimeMXBean

# Keep the line numbers so crash reports remain readable.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
