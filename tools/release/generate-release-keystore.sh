#!/usr/bin/env bash
# Generate a new Vaachak Leisure production signing keystore on the maintainer's machine.
# The private key never leaves this machine. Never commit the keystore or its password,
# and never run this in CI.
set -euo pipefail
umask 077
if [[ ! -t 0 ]]; then
  echo 'ERROR: run this script in a terminal so the password prompts remain private.' >&2
  exit 1
fi
if ! command -v keytool >/dev/null 2>&1; then
  echo 'ERROR: keytool not found. Install a JDK (17 or newer) or use the one bundled with Android Studio.' >&2
  exit 1
fi

DEFAULT_KEYSTORE="$HOME/.config/vaachak/signing/vaachak-release-2026.p12"
DEFAULT_ALIAS="vaachak-release-2026"
DEFAULT_DNAME="CN=Vaachak Leisure, O=Vaachak Platform"

printf 'New keystore path [%s]: ' "$DEFAULT_KEYSTORE"
IFS= read -r key_path
key_path="${key_path:-$DEFAULT_KEYSTORE}"
case "$key_path" in
  '~') key_path="$HOME" ;;
  '~/'*) key_path="$HOME/${key_path#\~/}" ;;
esac
case "$key_path" in
  *.p12|*.pfx|*.pkcs12) ;;
  *) echo 'ERROR: use a .p12 file name (PKCS#12).' >&2; exit 1 ;;
esac
if [[ -e "$key_path" ]]; then
  echo "ERROR: $key_path already exists. Refusing to overwrite a keystore." >&2
  exit 1
fi
repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd -P)"
mkdir -p "$(dirname "$key_path")"
key_parent="$(cd "$(dirname "$key_path")" && pwd -P)"
key_path="$key_parent/$(basename "$key_path")"
case "$key_path" in
  "$repo_root"/*) echo 'ERROR: do not create the keystore inside the repository.' >&2; exit 1 ;;
esac

printf 'Key alias [%s]: ' "$DEFAULT_ALIAS"
IFS= read -r key_alias
key_alias="${key_alias:-$DEFAULT_ALIAS}"
printf 'Certificate subject [%s]: ' "$DEFAULT_DNAME"
IFS= read -r dname
dname="${dname:-$DEFAULT_DNAME}"

printf '\nPick a password you will remember and save it in your password manager BEFORE continuing.\n'
printf 'It cannot be recovered if forgotten. PKCS#12 uses one password for the keystore and the key.\n\n'
IFS= read -r -s -p 'New keystore password (at least 6 characters): ' store_password
printf '\n'
if [[ ${#store_password} -lt 6 ]]; then
  echo 'ERROR: keytool needs at least 6 characters.' >&2
  exit 1
fi
IFS= read -r -s -p 'Repeat password: ' store_password_again
printf '\n'
if [[ "$store_password" != "$store_password_again" ]]; then
  echo 'ERROR: passwords do not match. Nothing was created.' >&2
  exit 1
fi
unset store_password_again

# Pass the password through the child environment, never through command-line arguments.
(
  export VAACHAK_NEW_STOREPASS="$store_password"
  keytool -genkeypair -v \
    -keystore "$key_path" -storetype PKCS12 \
    -alias "$key_alias" -keyalg RSA -keysize 3072 -sigalg SHA256withRSA \
    -validity 10950 -dname "$dname" \
    -storepass:env VAACHAK_NEW_STOREPASS -keypass:env VAACHAK_NEW_STOREPASS >/dev/null

  # Confirm the password you saved actually opens the new keystore.
  keytool -list -keystore "$key_path" -storetype PKCS12 -alias "$key_alias" \
    -storepass:env VAACHAK_NEW_STOREPASS >/dev/null

  cert_path="${key_path%.*}.cer"
  keytool -exportcert -rfc -keystore "$key_path" -storetype PKCS12 -alias "$key_alias" \
    -storepass:env VAACHAK_NEW_STOREPASS -file "$cert_path" >/dev/null
  chmod 644 "$cert_path"

  printf '\nCreated: %s\nPublic certificate: %s\n\n' "$key_path" "$cert_path"
  keytool -list -v -keystore "$key_path" -storetype PKCS12 -alias "$key_alias" \
    -storepass:env VAACHAK_NEW_STOREPASS | grep -E 'SHA256:|Valid from'
)
unset store_password

cat <<'EOF'

Next steps:
1. Copy the SHA256 fingerprint above into docs/RELEASE_SIGNING.md (it is public, not a secret).
2. Back up the .p12 file now to at least two offline places (for example an encrypted USB drive
   and your password manager's file attachment). The password alone cannot recreate the key.
3. On a Mac, store the password in your login Keychain so the build script can read it
   (the last -w with no value makes macOS prompt for it, keeping it out of shell history):
     security add-generic-password -a "$USER" -s vaachak-release-2026 -l "Vaachak release keystore" -w
4. Build with: bash tools/release/build-interactive-release.sh
EOF
