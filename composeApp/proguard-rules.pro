# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-dontnote kotlinx.serialization.**
-keep class app.maket.model.** { *; }
-keepclassmembers class app.maket.** {
    *** Companion;
}
-keepclasseswithmembers class app.maket.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class app.maket.**$$serializer { *; }
