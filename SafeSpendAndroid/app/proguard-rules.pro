# Keep rules for SafeSpend release builds
-keep class com.tdcn.luongngay.model.** { *; }
-keepclassmembers enum com.tdcn.luongngay.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
