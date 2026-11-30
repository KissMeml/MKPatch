-keep class top.mkpatch.metaloader.** {
    *;
}
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class * extends androidx.room.Entity {
    <fields>;
}
-keep interface * extends androidx.room.Dao {
    <methods>;
}

-dontwarn androidx.annotation.NonNull
-dontwarn androidx.annotation.Nullable
-dontwarn androidx.annotation.VisibleForTesting

# Keep R8-renamed metaloader classes out of the default package so they cannot
# shadow, or be shadowed by, the target app's short class names.
-repackageclasses 'top.mkpatch.metaloader.impl'
