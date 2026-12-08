#!/usr/bin/env bash
set -euo pipefail

REPO="${1:-Nirikshak01/burnos-android}"
KEYSTORE_DIR="${HOME}/.android/burnos-signing"
KEYSTORE_PATH="${KEYSTORE_DIR}/burnos-release.jks"
KEY_ALIAS="burnos-release"

if ! command -v keytool >/dev/null 2>&1; then
  echo "Error: keytool not found. Install a JDK (e.g. Temurin 17) first." >&2
  exit 1
fi

if ! command -v gh >/dev/null 2>&1; then
  echo "Error: gh CLI not found. Install GitHub CLI and run 'gh auth login' first." >&2
  exit 1
fi

if ! gh auth status >/dev/null 2>&1; then
  echo "Error: gh is not authenticated. Run 'gh auth login' first." >&2
  exit 1
fi

mkdir -p "$KEYSTORE_DIR"
chmod 700 "$KEYSTORE_DIR"

if [ -f "$KEYSTORE_PATH" ]; then
  echo "Keystore already exists at: $KEYSTORE_PATH"
  read -r -p "Reuse existing keystore and update GitHub secrets? [y/N]: " reuse
  if [[ ! "$reuse" =~ ^[Yy]$ ]]; then
    echo "Aborted without modifying keystore or secrets."
    exit 1
  fi
fi

echo "Configuring release signing for GitHub repo: $REPO"
read -r -s -p "Enter keystore password (min 6 chars): " KEYSTORE_PASSWORD
echo
if [ "${#KEYSTORE_PASSWORD}" -lt 6 ]; then
  echo "Error: Password must be at least 6 characters." >&2
  exit 1
fi

read -r -s -p "Confirm keystore password: " KEYSTORE_PASSWORD_CONFIRM
echo
if [ "$KEYSTORE_PASSWORD" != "$KEYSTORE_PASSWORD_CONFIRM" ]; then
  echo "Error: Passwords do not match." >&2
  exit 1
fi

if [ ! -f "$KEYSTORE_PATH" ]; then
  keytool -genkeypair \
    -keystore "$KEYSTORE_PATH" \
    -storepass "$KEYSTORE_PASSWORD" \
    -alias "$KEY_ALIAS" \
    -keypass "$KEYSTORE_PASSWORD" \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=BurnOS Release, OU=Mobile, O=BurnOS, L=Unknown, S=Unknown, C=US" >/dev/null 2>&1
  chmod 600 "$KEYSTORE_PATH"
  echo "Created keystore outside repo at: $KEYSTORE_PATH"
fi

if command -v base64 >/dev/null 2>&1; then
  KEYSTORE_B64="$(base64 -w 0 "$KEYSTORE_PATH" 2>/dev/null || base64 "$KEYSTORE_PATH" | tr -d '\n')"
else
  echo "Error: base64 utility not found." >&2
  exit 1
fi

printf '%s' "$KEYSTORE_B64" | gh secret set RELEASE_KEYSTORE_BASE64 --repo "$REPO"
printf '%s' "$KEYSTORE_PASSWORD" | gh secret set RELEASE_KEYSTORE_PASSWORD --repo "$REPO"
printf '%s' "$KEY_ALIAS" | gh secret set RELEASE_KEY_ALIAS --repo "$REPO"
printf '%s' "$KEYSTORE_PASSWORD" | gh secret set RELEASE_KEY_PASSWORD --repo "$REPO"

unset KEYSTORE_B64 KEYSTORE_PASSWORD KEYSTORE_PASSWORD_CONFIRM

echo "Uploaded RELEASE_KEYSTORE_BASE64, RELEASE_KEYSTORE_PASSWORD, RELEASE_KEY_ALIAS, and RELEASE_KEY_PASSWORD to $REPO."
echo "Keep $KEYSTORE_PATH backed up safely outside the repository."
