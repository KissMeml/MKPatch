-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
 public static void check*(...);
 public static void throw*(...);
}
-assumenosideeffects class java.util.Objects {
    public static ** requireNonNull(...);
}
-assumenosideeffects public class kotlin.coroutines.jvm.internal.DebugMetadataKt {
   private static ** getDebugMetadataAnnotation(...) return null;
}
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.beust.jcommander.** { *; }
-keep interface com.beust.jcommander.** { *; }
-keep class top.mkpatch.patch.MKPatch { *; }
-keepclassmembers class top.mkpatch.patch.MKPatch {
    @com.beust.jcommander.Parameter <fields>;
}

-keepclassmembers class top.mkpatch.database.dao.** { *; }
-keep class top.mkpatch.database.entity.** { *; }
-keep class top.mkpatch.manager.ConfigProvider { *; }
-keep class top.mkpatch.Patcher$Options { *; }
-keep class top.mkpatch.share.LSPConfig { *; }
-keep class top.mkpatch.share.PatchConfig { *; }
-keep class org.lsposed.lspd.nativebridge.** { *; }
-keep class org.lsposed.hiddenapibypass.** { *; }
-keep class top.mkpatch.loader.SigBypass { *; }
-keep class top.mkpatch.ShizukuService { <init>(); }
-dontwarn com.google.auto.value.AutoValue$Builder
-dontwarn com.google.auto.value.AutoValue
-dontwarn org.lsposed.hiddenapibypass.**
-dontwarn com.squareup.moshi.**
-dontwarn retrofit2.**
-dontwarn okio.**

-keep class mkpatch.util.NeoPackageManager$AppInfo { *; }
-keep class mkpatch.util.NeoPackageManager$PatchedType { *; }
-keep class mkpatch.util.ModuleMetadataSnapshot { *; }
-keep class mkpatch.util.ModulePipeline { *; }
-keep class top.mkpatch.config.KeystorePreset { *; }

-dontwarn top.nkbe.nza.**
-keep class top.nkbe.nza.** {
    public protected *;
}

-dontwarn org.bouncycastle.**
-keep class org.bouncycastle.jce.provider.** {
    public protected *;
}
-keep class org.bouncycastle.jcajce.provider.** {
    public protected *;
}
-keep class org.bouncycastle.asn1.** {
    public protected *;
}

-dontwarn com.wind.meditor.**
-keep class com.wind.meditor.** {
    public protected *;
}

-dontwarn pxb.android.axml.**
-keep class pxb.android.axml.** {
    public protected *;
}

-keep class top.mkpatch.patch.** {
    public protected *;
}


# Gson reflection model for the update manifest.
-keep class top.mkpatch.network.UpdateChecker$Info { *; }
-keepclassmembers class top.mkpatch.network.UpdateChecker$Info { <fields>; }
