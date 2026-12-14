# Keep rules for SafeSpend / Luong Ngay release builds (TDCN & TKKT)
-keep class com.tdcn.luongngay.model.** { *; }
-keepclassmembers enum com.tdcn.luongngay.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
