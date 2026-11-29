-dontobfuscate
-keep class com.beust.jcommander.** { *; }
-keep class top.mkpatch.Patcher$Options { *; }
-keep class top.mkpatch.share.LSPConfig { *; }
-keep class top.mkpatch.share.PatchConfig { *; }
-keep class org.lsposed.lspd.nativebridge.** { *; }
-keep class top.mkpatch.loader.SigBypass { *; }
-keepclassmembers class org.lsposed.patch.MKPatch {
    private <fields>;
}
-dontwarn com.google.auto.value.AutoValue$Builder
-dontwarn com.google.auto.value.AutoValue
