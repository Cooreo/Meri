#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

LEGACY_ALIAS=0
ALLOW_NEW_KEY=0
POSITIONAL=()
for arg in "$@"; do
  case "$arg" in
    --legacy-alias) LEGACY_ALIAS=1 ;;
    --allow-new-key) ALLOW_NEW_KEY=1 ;;
    *) POSITIONAL+=("$arg") ;;
  esac
done

if [[ ${#POSITIONAL[@]} -ne 2 ]]; then
  echo "Usage: ./release.sh <VERSION_CODE> <VERSION_NAME> [--legacy-alias] [--allow-new-key]" >&2
  echo "Example: ./release.sh 4 2.0.0 --legacy-alias" >&2
  exit 2
fi

VERSION_CODE="${POSITIONAL[0]}"
VERSION_NAME="${POSITIONAL[1]}"

if [[ ! "$VERSION_CODE" =~ ^[0-9]+$ ]]; then
  echo "VERSION_CODE must be a whole number (got: $VERSION_CODE)" >&2
  exit 2
fi
if [[ ! "$VERSION_NAME" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "VERSION_NAME must use MAJOR.MINOR.PATCH format (got: $VERSION_NAME)" >&2
  exit 2
fi

: "${MERIDIAN_KEYSTORE:?Set MERIDIAN_KEYSTORE to your existing permanent release keystore (never commit or generate a new one)}"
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

# Verify versionCode strictly increases over all existing APKs
mkdir -p app/release docs/downloads
for old in app/release/meridian-v*.apk; do
  [[ -e "$old" ]] || continue
  old_code="$(basename "$old" | sed -E 's/^meridian-v([0-9]+)\.apk$/\1/')"
  if [[ "$old_code" =~ ^[0-9]+$ ]] && (( VERSION_CODE <= old_code )); then
    echo "Refusing versionCode $VERSION_CODE; $old_code already exists" >&2
    exit 1
  fi
done

"$GRADLE" :app:testDebugUnitTest :app:assembleRelease \
  -PmeridianVersionCode="$VERSION_CODE" \
  -PmeridianVersionName="$VERSION_NAME" \
  --stacktrace

RELEASE_APK="app/build/outputs/apk/release/app-release.apk"
[[ -f "$RELEASE_APK" ]] || { echo "Release APK was not produced" >&2; exit 1; }
"$APKSIGNER" verify --print-certs "$RELEASE_APK" >/dev/null
BADGING="$($AAPT dump badging "$RELEASE_APK")"
grep -q "package: name='app.meridian'" <<<"$BADGING"
grep -q "versionCode='$VERSION_CODE'" <<<"$BADGING"
grep -q "versionName='$VERSION_NAME'" <<<"$BADGING"

SIZE="$(stat -c %s "$RELEASE_APK")"
if (( SIZE >= 50 * 1024 * 1024 )); then
  echo "APK exceeds 50 MB" >&2
  exit 1
fi

fingerprint() {
  "$APKSIGNER" verify --print-certs "$1" | awk '/certificate SHA-256 digest:/{print $NF; exit}'
}
NEW_FINGERPRINT="$(fingerprint "$RELEASE_APK")"
if [[ ! "$NEW_FINGERPRINT" =~ ^[0-9a-fA-F]{64}$ ]]; then
  echo "Could not read a valid SHA-256 release certificate fingerprint" >&2
  exit 1
fi
if (( ALLOW_NEW_KEY == 1 )); then
  echo "NOTE: --allow-new-key specified by owner; skipping legacy APK signature comparison for key rotation."
else
  CHECK_APKS=()
  for f in app/release/meridian-[0-9]*.[0-9]*.[0-9]*.apk; do
    [[ -e "$f" ]] && CHECK_APKS+=("$f")
  done
  if (( ${#CHECK_APKS[@]} == 0 )); then
    for f in app/release/meridian-*.apk; do
      [[ -e "$f" ]] && CHECK_APKS+=("$f")
    done
  fi
  for old in "${CHECK_APKS[@]}"; do
    if [[ "$(fingerprint "$old")" != "$NEW_FINGERPRINT" ]]; then
      echo "Refusing to publish: release signature differs from $(basename "$old")" >&2
      exit 1
    fi
  done
fi

DEST="app/release/meridian-${VERSION_NAME}.apk"
DOCS_DEST="docs/downloads/meridian-${VERSION_NAME}.apk"
cp "$RELEASE_APK" "$DEST"
cp "$RELEASE_APK" "$DOCS_DEST"

LEGACY_LINE=""
if (( LEGACY_ALIAS == 1 )); then
  cp "$RELEASE_APK" "app/release/meridian-v${VERSION_CODE}.apk"
  cp "$RELEASE_APK" "docs/downloads/meridian-v${VERSION_CODE}.apk"
  LEGACY_LINE="  \"legacyApk\": \"downloads/meridian-v${VERSION_CODE}.apk\","
  echo "Also copied legacy updater alias meridian-v${VERSION_CODE}.apk"
fi

SHA256="$(sha256sum "$DEST" | awk '{print $1}')"
{
  echo "{"
  echo "  \"versionCode\": ${VERSION_CODE},"
  echo "  \"versionName\": \"${VERSION_NAME}\","
  echo "  \"apk\": \"downloads/meridian-${VERSION_NAME}.apk\","
  if [[ -n "$LEGACY_LINE" ]]; then echo "$LEGACY_LINE"; fi
  echo "  \"sizeBytes\": ${SIZE},"
  echo "  \"sha256\": \"${SHA256}\""
  echo "}"
} > docs/version.json

echo "Release verified: $DEST (versionCode=$VERSION_CODE, versionName=$VERSION_NAME, size=$SIZE, sha256=$SHA256)"
echo "Create git tag v${VERSION_NAME} after committing."
