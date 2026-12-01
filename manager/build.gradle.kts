import java.util.Base64
import java.util.Locale
import com.android.build.api.artifact.SingleArtifact

val defaultManagerPackageName: String by rootProject.extra
val apiCode: Int by rootProject.extra
val verCode: Int by rootProject.extra
val verName: String by rootProject.extra
val coreVerCode: Int by rootProject.extra
val coreVerName: String by rootProject.extra
val miuixVersion = mkpatch.versions.miuix.get()

fun decodeSha256Hex(value: String): ByteArray {
    require(value.length == 64) { "Manager signature digest must be 64 hex chars: $value" }
    return ByteArray(value.length / 2) { index ->
        value.substring(index * 2, index * 2 + 2).toInt(16).toByte()
    }
}

fun encodeAllowlistEntry(value: String): String {
    val key = 0x5A
    val obfuscated = decodeSha256Hex(value).map { byte -> (byte.toInt() xor key).toByte() }.toByteArray()
    return Base64.getEncoder().encodeToString(obfuscated)
}

plugins {
    alias(libs.plugins.agp.app)
    alias(mkpatch.plugins.kotlin.android)
    alias(mkpatch.plugins.compose.compiler)
    alias(mkpatch.plugins.google.devtools.ksp)
    alias(mkpatch.plugins.rikka.tools.refine)
    id("kotlin-parcelize")
}

android {
    lint {
        disable += setOf("MissingTranslation", "ExtraTranslation")
    }

    defaultConfig {
        applicationId = defaultManagerPackageName
        val managerSignatureAllowlist = (
            System.getenv("MKPATCH_MANAGER_SIGNATURE_SHA256")
                ?: project.findProperty("mkpatchManagerSignatureSha256")?.toString()
                ?: listOf(
                    "DB73788534AFFC4BFA3AE16040A2D3A2C2B63EDEA1E07F3A1CF9AFF4DD0995A8",
                    "F3154AE0ACC3AFABA322AA6F1D3A77DF832B0EDF8728D4EED5C666E2AD026D73",
                ).joinToString(",")
            )
            .split(',', ';', ' ', '\n', '\r', '\t')
            .map { it.trim().uppercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(",") { encodeAllowlistEntry(it) }
        buildConfigField("String", "MANAGER_SIGNATURE_SHA256_ALLOWLIST", "\"$managerSignatureAllowlist\"")
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        jniLibs {
            excludes += "lib/*/libandroidx.graphics.path.so"
            excludes += "lib/*/libdatastore_shared_counter.so"
        }
        resources {
            excludes += "kotlin/**"
            excludes += "META-INF/androidx*"
            excludes += "META-INF/androidx/**"
            excludes += "META-INF/*.version"
            excludes += "DebugProbesKt.bin"
            excludes += "**/*.properties"
            excludes += "org/bouncycastle/**"
            excludes += "META-INF/versions/**"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true      // 启用 R8/ProGuard 进行代码压缩、优化和混淆。
            isShrinkResources = true    // 启用资源缩减，移除未被引用的资源文件。
            isDebuggable = false        // 发布版本禁止调试。
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        all {
            sourceSets[name].assets.srcDirs(rootProject.projectDir.resolve("out/assets/$name"))
        }
    }

    buildFeatures {
        aidl = true
        compose = true
        buildConfig = true
    }

    namespace = "top.mkpatch"

}

androidComponents {
    onVariants { variant ->
        val variantLowered = variant.name.lowercase()
        val variantCapped = variant.name.replaceFirstChar { it.uppercase() }

        val assetsSourceDir = rootProject.layout.projectDirectory.dir("out/assets/${variant.name}").asFile
        val mergedAssetsDir = layout.buildDirectory.dir("intermediates/assets/$variantLowered/merge${variantCapped}Assets")
        val staleLoaderDex = mergedAssetsDir.map { it.file("mkpatch/loader.dex") }.get().asFile

        val copyAssetsTaskProvider = tasks.register<Copy>("copy${variantCapped}Assets") {
            dependsOn(":meta-loader:copy$variantCapped")
            dependsOn(":patch-loader:copy$variantCapped")

            doFirst {
                staleLoaderDex.delete()
            }
            into(mergedAssetsDir)

            from(assetsSourceDir)
        }

        tasks.configureEach {
            if (name == "merge${variantCapped}Assets") {
                dependsOn(copyAssetsTaskProvider)
            }
        }

        tasks.register<Copy>("build$variantCapped") {
            dependsOn("assemble$variantCapped")
            from(variant.artifacts.get(SingleArtifact.APK))
            into("${rootProject.projectDir}/out/$variantLowered")
            rename(".*.apk", "MKPatch-v$verName-$verCode-$variantLowered.apk")
        }
    }
}

dependencies {
    implementation(projects.patch)
    implementation(projects.share.android)
    implementation(projects.share.java)
    implementation("vector:daemon-service")

    implementation(platform(mkpatch.androidx.compose.bom))
    implementation(mkpatch.androidx.activity.compose)
    implementation(mkpatch.androidx.compose.material.icons.extended)
    implementation(mkpatch.androidx.compose.material3)
    implementation(mkpatch.androidx.compose.ui)
    implementation(mkpatch.androidx.compose.ui.tooling.preview)
    implementation(mkpatch.androidx.core.ktx)
    implementation(mkpatch.androidx.core.splashscreen)
    implementation("com.google.android.material:material:1.12.0")
    implementation(mkpatch.androidx.datastore.preferences)
    implementation(mkpatch.coil.compose)
    implementation(libs.gson)
    implementation(mkpatch.androidx.lifecycle.viewmodel.compose)
    implementation("androidx.preference:preference-ktx:1.2.1")
    implementation(mkpatch.androidx.room.ktx)
    implementation(mkpatch.androidx.room.runtime)
    implementation("com.squareup.okhttp3:okhttp:5.3.2")
    implementation("com.squareup.okhttp3:okhttp-dnsoverhttps:5.3.2")

    implementation(libs.gson)
    implementation(mkpatch.rikka.shizuku.api)
    implementation(mkpatch.rikka.shizuku.provider)
    implementation(mkpatch.rikka.refine)
    //implementation(mkpatch.raamcosta.compose.destinations)
    implementation("me.zhanghai.android.appiconloader:appiconloader:1.5.0")
    implementation(mkpatch.hiddenapibypass)

    // miuix & Haze
    implementation(mkpatch.haze)
    implementation(mkpatch.hazeBlur)
    implementation(mkpatch.backdrop)
    implementation("top.yukonga.miuix.kmp:miuix-blur:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-ui:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-preference:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-icons:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-nav:$miuixVersion")
    implementation("androidx.navigationevent:navigationevent-compose:1.1.2")
    implementation(mkpatch.androidx.webkit)


    annotationProcessor(mkpatch.androidx.room.compiler)
    compileOnly(mkpatch.rikka.hidden.stub)
    ksp(mkpatch.androidx.room.compiler)
    //ksp(mkpatch.raamcosta.compose.destinations.ksp)

    debugImplementation(mkpatch.androidx.compose.ui.tooling)
    debugImplementation(mkpatch.androidx.customview)
    debugImplementation(mkpatch.androidx.customview.poolingcontainer)

}
