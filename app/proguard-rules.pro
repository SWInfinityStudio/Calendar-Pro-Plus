-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep class com.panchang.widget.Widget42Provider
-keep class com.panchang.widget.Widget22Provider
-keep class com.panchang.widget.MidnightReceiver

# Start.io SDK keep rules
-keepattributes Exceptions, InnerClasses, Signature, Deprecated, SourceFile, LineNumberTable, *Annotation*, EnclosingMethod
-keep class com.startapp.** { *; }
-dontwarn com.startapp.**
