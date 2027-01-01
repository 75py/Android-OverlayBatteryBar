#!/usr/bin/env bash
# Fails when the given APK of the F-Droid version has code from Google Play or Google Play services.
# Usage: check-foss-apk.sh <apk>   (needs ANDROID_HOME)
set -euo pipefail

aapt2=$(find "$ANDROID_HOME/build-tools" -name aapt2 | sort -V | tail -1)
"$aapt2" dump badging "$1" | grep "^package: name='com.nagopy.android.overlaybatterybar.foss'"
code=$(mktemp)
trap 'rm "$code"' EXIT
unzip -p "$1" '*.dex' > "$code"
# Without this line, the code was not read.
grep -qa 'Lcom/nagopy/android/overlaybatterybar/MainActivity;' "$code"
if grep -aoE 'Lcom/google/android/(gms|play)/[A-Za-z0-9_/$]*;' "$code" | sort -u | grep .; then
  echo "The F-Droid version must not have these: $1" >&2
  exit 1
fi
if "$aapt2" dump xmltree --file AndroidManifest.xml "$1" | grep -E 'com\.google\.android\.(gms|play)'; then
  echo "The F-Droid version must not have these in its manifest: $1" >&2
  exit 1
fi
echo "Nothing from Google Play in $1"
