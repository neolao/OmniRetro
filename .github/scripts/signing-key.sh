#!/bin/sh
# Turns the four signing secrets of one key into the keystore file and the variables Gradle reads.
# Usage: signing-key.sh <PREFIX> <required|optional>; secrets come from KEYSTORE_BASE64, STORE_PASSWORD,
# KEY_ALIAS and KEY_PASSWORD. An optional key with no secret at all is skipped.
set -eu

prefix="$1"
mode="$2"

missing=""
given=0
for pair in "KEYSTORE_BASE64:${KEYSTORE_BASE64:-}" "STORE_PASSWORD:${STORE_PASSWORD:-}" \
  "KEY_ALIAS:${KEY_ALIAS:-}" "KEY_PASSWORD:${KEY_PASSWORD:-}"; do
  name="${pair%%:*}"
  value="${pair#*:}"
  if [ -z "$value" ]; then
    missing="$missing ${prefix}_$name"
  else
    given=$((given + 1))
  fi
done

if [ "$given" -eq 0 ] && [ "$mode" = "optional" ]; then
  echo "No ${prefix} secrets: the default key is used."
  exit 0
fi
if [ -n "$missing" ]; then
  echo "::error::Signing secrets missing:$missing. Nothing is built or published."
  exit 1
fi

keystore="$RUNNER_TEMP/$prefix.jks"
if ! printf '%s' "$KEYSTORE_BASE64" | base64 --decode > "$keystore"; then
  echo "::error::${prefix}_KEYSTORE_BASE64 is not valid base64."
  exit 1
fi
{
  echo "${prefix}_STORE_FILE=$keystore"
  echo "${prefix}_STORE_PASSWORD=$STORE_PASSWORD"
  echo "${prefix}_KEY_ALIAS=$KEY_ALIAS"
  echo "${prefix}_KEY_PASSWORD=$KEY_PASSWORD"
} >> "$GITHUB_ENV"
echo "${prefix} key ready."
