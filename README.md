# MKPatch

[![Build](https://github.com/KissMeml/MKPatch/actions/workflows/build.yml/badge.svg?branch=dev)](https://github.com/KissMeml/MKPatch/actions/workflows/build.yml) [![Download](https://img.shields.io/github/v/release/KissMeml/MKPatch-site?color=orange&logoColor=orange&label=Download&logo=DocuSign)](https://github.com/KissMeml/MKPatch-site/releases/latest) [![Total](https://shields.io/github/downloads/KissMeml/MKPatch-site/total?logo=Bookmeter&label=Counts&logoColor=yellow&color=yellow)](https://github.com/KissMeml/MKPatch-site/releases)

> Rootless Xposed framework powered by Vector core.

Official website / 官网：<https://kissmeml.github.io/MKPatch-site/>

## Introduction

MKPatch patches an Xposed loader and the [Vector](https://github.com/Nk-Be/Vector) core directly into the target APK, allowing Xposed modules to run seamlessly without Root privileges or system modifications. The patched APK carries its own loader and native core, with no extra extraction required at runtime.

### Patching Modes

- **Local Mode (`--manager`)**: Patches apps without embedding modules. Modules and scope are managed dynamically by MKPatch Manager, so changing or updating modules requires no re-patching.
- **Integrated Mode (`--embed`)**: Embeds modules directly into the patched APK, running standalone without requiring MKPatch Manager.

Recent hook-stack stability improvements:

- **LSPlt:** avoids a transient unmapped GOT/PLT region while installing hooks. This prevents dex2oat/zygote crashes on affected 32-bit Android 10 devices.
- **LSPlant:** initializes `CloseGuard` for synthetic `DexFile` objects on Android Nougat and below, and aligns hook trampolines correctly for improved ART hook compatibility.

## Supported Versions

- **Minimum:** Android 9 (API 28)
- **Maximum:** **Android 17 (SDK 37)**

## Download

Releases use SemVer for `versionName`; `versionCode` is derived as `major*10000 + minor*100 + patch` (for example `1.2.0` -> `10200`).

Stable builds are published on [GitHub Releases](https://github.com/KissMeml/MKPatch-site/releases/latest). CI builds are available as workflow artifacts on the [Actions](https://github.com/KissMeml/MKPatch/actions) page.

## Usage

### Through Manager (Recommended)

1. Download `MKPatch-v<verName>-<verCode>-release.apk` from Releases and install it.
2. Select the target application and patch it on-device with the GUI guidance.

### Through CLI (Jar)

```bash
java -jar MKPatch-v<verName>-<verCode>-release.jar --manager target.apk
```

Run the jar with `--help` for the full argument list.

Built-in signing keys: `-mkp` / `--mkpatch-keystore` (MKPatch, default), `-npa` / `--npatch-keystore` (NPatch), `-fpa` / `--fpa-keystore` (FPA) and `-xp` / `--xpatch-keystore` (XPatch). Use `-k` to load your own BKS keystore. The same choices are available in **Settings → Signature keystore**.

## Star History

[![Star History Chart](https://api.star-history.com/svg?repos=KissMeml/MKPatch&type=Date)](https://star-history.com/#KissMeml/MKPatch&Date)

## Credits

- [Vector](https://github.com/Nk-Be/Vector): Core runtime
- [Xpatch](https://github.com/WindySha/Xpatch): Fork source
- [Apkzlib](https://android.googlesource.com/platform/tools/apkzlib): Repacking tool

## License

MKPatch is licensed under the **GNU General Public License v3 (GPL-3)** (http://www.gnu.org/copyleft/gpl.html).
