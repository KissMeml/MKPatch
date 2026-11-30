-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-allowaccessmodification
-renamesourcefileattribute SourceFile

# Native code loads this entry by its original binary name and invokes onLoad().
-keep class top.mkpatch.loader.LSPApplication {
    public static void onLoad();
}

# Gson serializes/deserializes these by field name across patcher, manager and loader.
-keep class top.mkpatch.share.PatchConfig { *; }
-keep class top.mkpatch.share.LSPConfig { *; }

# JNI registration uses literal bridge class names.
-keep class org.lsposed.lspd.nativebridge.** { *; }
-keep class org.matrix.vector.nativebridge.** { *; }

# Public Xposed/libxposed API names are part of the module ABI.
-keep class de.robv.android.xposed.** { *; }
-keep class android.app.AndroidAppHelper { *; }
-keep class android.content.res.** { *; }
-keep class io.github.libxposed.api.** { *; }
-keep class io.github.libxposed.service.** { *; }
-keep class org.lsposed.lspd.models.** { *; }
-keep class org.lsposed.lspd.service.** { *; }
-keep class org.matrix.vector.ipc.** { *; }
-keep class xposed.dummy.** { *; }

# Legacy resource initialization rewrites the classloader parent at runtime so
# XResources can resolve the generated xposed.dummy super classes.
-keep class org.matrix.vector.Startup { *; }
-keep class org.matrix.vector.legacy.** { *; }
-keep class org.matrix.vector.nativebridge.ResourcesHook { *; }

# Preserve all Vector framework, IPC, bridge and implementation classes
-keep class org.matrix.vector.** { *; }

# Preserve MKPatch loader, service and specific utility classes
-keep class top.mkpatch.loader.** { *; }
-keep class top.mkpatch.service.** { *; }
-keep class top.mkpatch.util.LocalInjectedModuleService { *; }
-keep class top.mkpatch.util.ManagerRemoteServiceBridge { *; }
-keep class top.mkpatch.util.ModuleLoader { *; }
-keep class top.mkpatch.util.MKPatchRemoteStore { *; }

-dontwarn android.content.res.Resources
-dontwarn android.content.res.Resources$Theme
-dontwarn android.content.res.AssetManager
-dontwarn android.content.res.TypedArray
-dontwarn android.app.**
-dontwarn android.content.**
-dontwarn android.os.**
-dontwarn android.view.**
-dontwarn com.android.internal.**

# Keep R8-renamed loader classes out of the default package. Target apps such
# as QQ already define short class names (e.g. `d`), and a parent-first class
# loader would otherwise resolve the app's class instead of the loader's,
# producing NoSuchFieldError during LSPApplication.<clinit>.
-repackageclasses 'top.mkpatch.loader.impl'
