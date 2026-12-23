# Keep Glance ActionCallback zero-arg constructors invoked via reflection
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
