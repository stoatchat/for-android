# OkHttp's optional TLS providers and GraalVM support aren't on the desktop classpath
-dontwarn okhttp3.internal.platform.**
-dontwarn okhttp3.internal.graal.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# RaTeX's desktop font loader targets an older Skiko API; maths doesn't render on desktop yet
-dontwarn io.ratex.**

# Implementations loaded through ServiceLoader (META-INF/services)
-keep class * implements coil3.util.FetcherServiceLoaderTarget { *; }
-keep class * implements coil3.util.DecoderServiceLoaderTarget { *; }
-keep class * implements io.ktor.client.HttpClientEngineContainer { *; }
-keep class * implements io.ktor.serialization.kotlinx.KotlinxSerializationExtensionProvider { *; }
-keep class * implements java.sql.Driver { *; }
-keep class * implements org.freedesktop.dbus.spi.transport.ITransportProvider { *; }

# sqlite-jdbc binds its native library through JNI by class and member name
-keep class org.sqlite.** { *; }

# Enum settings are restored by name through reflection
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    public static kotlin.enums.EnumEntries getEntries();
}

# JNA calls back into Java by name; FileKit's Linux dialogs reach it through D-Bus, which is reflective too
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keep class org.freedesktop.dbus.** { *; }
-keep class io.github.vinceglb.filekit.** { *; }
