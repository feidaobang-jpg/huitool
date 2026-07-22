# Add project specific ProGuard rules here.

-keepattributes SourceFile,LineNumberTable

# iText PDF (merge, compress, text extraction)
-keep class com.itextpdf.** { *; }
-dontwarn com.itextpdf.**
-dontwarn org.slf4j.**

# ML Kit / Firebase (existing integrations)
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
