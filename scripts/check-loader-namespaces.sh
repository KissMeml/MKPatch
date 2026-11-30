#!/usr/bin/env bash
# Fail the build if R8 leaves loader classes in the default package.
#
# AGP 9.1+ repackages renamed classes into the unnamed package by default.
# Target apps commonly define short names such as `d`, and the loader's
# parent-first classloader would then resolve the app's class instead of the
# loader's. Keep every renamed loader class inside the reserved namespaces.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

if [[ -n "${DEXDUMP:-}" ]]; then
  dex_dump="$DEXDUMP"
else
  sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  if [[ -z "$sdk" ]]; then
    echo "ANDROID_HOME/ANDROID_SDK_ROOT is not set" >&2
    exit 1
  fi
  dex_dump="$(find "$sdk/build-tools" \( -name dexdump -o -name dexdump.exe \) 2>/dev/null | sort -V | tail -1)"
fi

if [[ ! -x "$dex_dump" ]]; then
  echo "dexdump not found (set DEXDUMP or ANDROID_HOME)" >&2
  exit 1
fi

if [[ "$#" -gt 0 ]]; then
  dexes=("$@")
else
  dexes=(
    "out/assets/release/mkpatch/loader.bin"
    "out/assets/release/mkpatch/metaloader.dex"
  )
fi

status=0
for dex in "${dexes[@]}"; do
  if [[ ! -f "$dex" ]]; then
    echo "missing dex: $dex" >&2
    status=1
    continue
  fi

  classes="$("$dex_dump" -d "$dex" 2>/dev/null \
    | grep -oE "Class descriptor *: '[^']+'" \
    | sed "s/.*: '//;s/'//" || true)"

  default_package="$(printf '%s\n' "$classes" | grep -E '^L[^/;]+;$' || true)"
  if [[ -n "$default_package" ]]; then
    echo "default-package classes found in $dex:" >&2
    printf '%s\n' "$default_package" >&2
    status=1
  fi
done

if [[ "$status" -ne 0 ]]; then
  echo "Loader namespace isolation check failed." >&2
  exit 1
fi

echo "Loader namespace isolation check passed."
