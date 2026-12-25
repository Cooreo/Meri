#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

if [[ $# -ne 1 || ! "$1" =~ ^[0-9]+$ ]]; then
  echo "Usage: ./release.sh VERSION_CODE" >&2
  exit 2
fi
VERSION="$1"
: "${MERIDIAN_KEYSTORE:?Set MERIDIAN_KEYSTORE to the permanent release keystore}"
: "${MERIDIAN_STORE_PASSWORD:?Set MERIDIAN_STORE_PASSWORD}"
: "${MERIDIAN_KEY_PASSWORD:?Set MERIDIAN_KEY_PASSWORD}"
: "${MERIDIAN_KEY_ALIAS:?Set MERIDIAN_KEY_ALIAS}"

export MERIDIAN_KEYSTORE MERIDIAN_STORE_PASSWORD MERIDIAN_KEY_PASSWORD MERIDIAN_KEY_ALIAS
GRADLE="${GRADLE_BIN:-$ROOT/gradlew}"
ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$ANDROID_HOME" ]]; then
  echo "Set ANDROID_HOME or ANDROID_SDK_ROOT" >&2
  exit 2
fi
APKSIGNER="$(find "$ANDROID_HOME/build-tools" -type f -name apksigner 2>/dev/null | sort -V | tail -1)"
AAPT="$(find "$ANDROID_HOME/build-tools" -type f -name aapt 2>/dev/null | sort -V | tail -1)"
if [[ -z "$APKSIGNER" || -z "$AAPT" ]]; then
  echo "Android build-tools with apksigner and aapt are required" >&2
  exit 2
fi

mkdir -p app/release docs/downloads
for old in app/release/meridian-v*.apk; do
  [[ -e "$old" ]] || continue
  old_version="$(basename "$old" | sed -E 's/^meridian-v([0-9]+)\.apk$/\1/')"
  if [[ "$old_version" =~ ^[0-9]+$ ]] && (( VERSION <= old_version )); then
    echo "Refusing version $VERSION; version $old_version already exists" >&2
    exit 1
  fi
done

"$GRADLE" :app:testDebugUnitTest :app:assembleRelease -PmeridianVersion="$VERSION" --stacktrace
UNSIGNED_OR_SIGNED="app/build/outputs/apk/release/app-release.apk"
[[ -f "$UNSIGNED_OR_SIGNED" ]] || { echo "Release APK was not produced" >&2; exit 1; }
"$APKSIGNER" verify --print-certs "$UNSIGNED_OR_SIGNED" >/dev/null
BADging="$($AAPT dump badging "$UNSIGNED_OR_SIGNED")"
grep -q "package: name='app.meridian'" <<<"$BADging"
grep -q "versionCode='$VERSION'" <<<"$BADging"
SIZE="$(stat -c %s "$UNSIGNED_OR_SIGNED")"
if (( SIZE >= 50 * 1024 * 1024 )); then
  echo "APK exceeds 50 MB" >&2
  exit 1
fi

fingerprint() {
  "$APKSIGNER" verify --print-certs "$1" | awk '/certificate SHA-256 digest:/{print $NF; exit}'
}
NEW_FINGERPRINT="$(fingerprint "$UNSIGNED_OR_SIGNED")"
if [[ ! "$NEW_FINGERPRINT" =~ ^[0-9a-fA-F]{64}$ ]]; then
  echo "Could not read a valid SHA-256 release certificate fingerprint" >&2
  exit 1
fi
for old in app/release/meridian-v*.apk; do
  [[ -e "$old" ]] || continue
  if [[ "$(fingerprint "$old")" != "$NEW_FINGERPRINT" ]]; then
    echo "Refusing to publish: release signature changed" >&2
    exit 1
  fi
done

DEST="app/release/meridian-v$VERSION.apk"
cp "$UNSIGNED_OR_SIGNED" "$DEST"
cp "$DEST" "docs/downloads/meridian-v$VERSION.apk"
SHA="$(sha256sum "$DEST" | awk '{print $1}')"
python3 - "$VERSION" "$SHA" <<'PY'
import json
import pathlib
import sys
version = int(sys.argv[1])
sha = sys.argv[2]
path = pathlib.Path("docs/version.json")
data = {
    "versionCode": version,
    "versionName": str(version),
    "apk": f"downloads/meridian-v{version}.apk",
    "sha256": sha,
}
path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
PY

printf 'Published files:\n  %s\n  docs/downloads/meridian-v%s.apk\n  docs/version.json\n' "$DEST" "$VERSION"
