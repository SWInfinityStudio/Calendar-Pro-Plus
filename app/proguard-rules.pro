-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep class com.panchang.widget.Widget42Provider
-keep class com.panchang.widget.Widget22Provider
-keep class com.panchang.widget.MidnightReceiver

# Unity Ads SDK keep rules
-keepattributes SourceFile,LineNumberTable
-keepattributes JavascriptInterface
-keep class com.unity3d.** { *; }
-dontwarn com.unity3d.**
