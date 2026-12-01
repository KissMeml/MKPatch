package top.mkpatch.share;

public class Constants {

    public static final String ASSET_DIR = "assets/mkpatch/";

    /** Fixed bootstrap pointer; everything it references can be randomized per patch. */
    public static final String CONFIG_ASSET_PATH = ASSET_DIR + "config.json";

    public static final String DEFAULT_LOADER_DEX_ASSET_PATH = ASSET_DIR + "loader.bin";
    public static final String DEFAULT_PROVIDER_DEX_ASSET_PATH = ASSET_DIR + "mtprovider.dex";
    public static final String DEFAULT_ORIGINAL_APK_ASSET_PATH = ASSET_DIR + "origin.apk";
    public static final String DEFAULT_EMBEDDED_MODULES_ASSET_PATH = ASSET_DIR + "modules/";
    public static final String DEFAULT_SO_DIR = ASSET_DIR + "so/";
    public static final String DEFAULT_SO_NAME = "libmkpatch.so";

    public static String LOADER_DEX_ASSET_PATH = DEFAULT_LOADER_DEX_ASSET_PATH;
    public static String META_LOADER_DEX_ASSET_PATH = ASSET_DIR + "metaloader.dex";
    public static String PROVIDER_DEX_ASSET_PATH = DEFAULT_PROVIDER_DEX_ASSET_PATH;
    public static String ORIGINAL_APK_ASSET_PATH = DEFAULT_ORIGINAL_APK_ASSET_PATH;
    public static String EMBEDDED_MODULES_ASSET_PATH = DEFAULT_EMBEDDED_MODULES_ASSET_PATH;
    public static String SO_ASSET_DIR = DEFAULT_SO_DIR;
    public static String SO_NAME = DEFAULT_SO_NAME;

    /**
     * Applies the per-patch asset layout. Paths are only accepted under
     * {@code assets/} and are otherwise ignored, so a malformed config cannot
     * make the loader read outside the APK.
     */
    public static void applyConfig(PatchConfig config) {
        if (config == null) return;
        applyAssetPaths(
                config.loaderAsset,
                config.providerAsset,
                config.originAsset,
                config.modulesAsset,
                config.soDir,
                config.soName);
    }

    public static void applyAssetPaths(
            String loaderAsset,
            String providerAsset,
            String originAsset,
            String modulesAsset,
            String soDir,
            String soName) {
        LOADER_DEX_ASSET_PATH = safeAsset(loaderAsset, DEFAULT_LOADER_DEX_ASSET_PATH);
        PROVIDER_DEX_ASSET_PATH = safeAsset(providerAsset, DEFAULT_PROVIDER_DEX_ASSET_PATH);
        ORIGINAL_APK_ASSET_PATH = safeAsset(originAsset, DEFAULT_ORIGINAL_APK_ASSET_PATH);
        EMBEDDED_MODULES_ASSET_PATH = safeDir(modulesAsset, DEFAULT_EMBEDDED_MODULES_ASSET_PATH);
        SO_ASSET_DIR = safeDir(soDir, DEFAULT_SO_DIR);
        SO_NAME = soName != null && soName.startsWith("lib") && soName.endsWith(".so")
                && soName.indexOf('/') < 0 && soName.indexOf('\\') < 0
                ? soName : DEFAULT_SO_NAME;
    }

    private static String safeAsset(String value, String fallback) {
        return value != null && value.startsWith("assets/") && value.indexOf("..") < 0
                ? value : fallback;
    }

    private static String safeDir(String value, String fallback) {
        return value != null && value.startsWith("assets/") && value.endsWith("/")
                && value.indexOf("..") < 0 ? value : fallback;
    }

    final static public String PATCH_FILE_SUFFIX = "-mkpatched.apk";
    final static public String PATCH_ARCHIVE_SUFFIX = "-mkpatched.apks";
    final static public String PROXY_APP_COMPONENT_FACTORY = "top.mkpatch.metaloader.LSPAppComponentFactoryStub";
    final static public String MANAGER_PACKAGE_NAME = "top.mkpatch";
    final static public String REAL_GMS_PACKAGE_NAME = "com.google.android.gms";
    final static public int MIN_ROLLING_VERSION_CODE = 826;

    public static final int SIGBYPASS_NONE = 0;
    public static final int SIGBYPASS_BASIC = 1;
    public static final int SIGBYPASS_HIGH = 2;
    public static final int SIGBYPASS_EXTREME = 3;
    public static final int SIGBYPASS_SECCOMP = 4;
}
