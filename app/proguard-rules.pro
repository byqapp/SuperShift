# Keep @Keep annotated classes and members (models, local serialization)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
    @androidx.annotation.Keep <methods>;
}

# Local models & Room entities
-keep class com.example.data.model.** { *; }
-keep class com.example.data.local.** { *; }

# Moshi & Retrofit DTO / reflection / codegen support
-keep class com.example.data.remote.ApiHolidayDto { *; }
-keep class com.example.data.remote.ApiHolidayDtoJsonAdapter { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keepclassmembers,allowobfuscation,allowshrinking interface retrofit2.Call
-keepclassmembers,allowobfuscation,allowshrinking class * extends retrofit2.Retrofit

# Preserve source file & line numbers for crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
