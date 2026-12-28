# Preserve kotlinx.serialization metadata & DTOs under R8
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.raincoatmouse.musicmind.**$$serializer { *; }
-keepclassmembers class com.raincoatmouse.musicmind.** {
    *** Companion;
}
-keepclasseswithmembers class com.raincoatmouse.musicmind.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.raincoatmouse.musicmind.core.network.** { *; }
-keep class com.raincoatmouse.musicmind.domain.model.** { *; }

# Retrofit interfaces & generic signatures
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep interface com.raincoatmouse.musicmind.core.network.** { *; }
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Readable release stack traces for Play Console / Crashlytics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
