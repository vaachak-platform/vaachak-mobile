#!/usr/bin/env bash
# Screenshots for the README, user guide and GitHub release page, following docs/screens.txt.
#
#   tools/screenshots/leisure_screenshots.sh check            Fail if any screen, dialog, sheet, overlay,
#                                                              navigation route or Settings category in
#                                                              :leisure is missing from docs/screens.txt.
#                                                              Runs in CI; no device needed.
#   tools/screenshots/leisure_screenshots.sh device [OUT]     Walk the tour on a phone/tablet over USB: open
#                                                              each screen, press Enter, and it is pulled with
#                                                              `adb exec-out screencap`. Type s to skip one.
#                                                              Default OUT: screenshots/release
#   tools/screenshots/leisure_screenshots.sh only NAME... [-o OUT]  Retake just the named screens.
#   tools/screenshots/leisure_screenshots.sh shot NAME [OUT]  One screenshot of whatever is on screen now.
#   tools/screenshots/leisure_screenshots.sh list             Print the tour.
#   tools/screenshots/leisure_screenshots.sh prep             Turn on Do Not Disturb and demo mode-friendly
#                                                              settings on the connected device.
#   tools/screenshots/leisure_screenshots.sh gallery [DIR]    Write DIR/README.md from the PNGs captured for
#                                                              each device profile (default docs/images/v3.0.0).
#
# Release devices (v3.0.0): --profile s25-ultra (Samsung Galaxy S25 Ultra, LCD phone) and
# --profile boox-leaf3c (BOOX Leaf 3C, colour e-ink; set App-wide Theme to E-ink first).
# With a profile, `device` and `only` write to docs/images/v3.0.0/<profile>/ and record device.txt
# (model, Android version, screen size, density) next to the PNGs. Use --serial SERIAL (or ANDROID_SERIAL)
# when more than one device is attached, e.g. to walk the phone and the BOOX one after the other.
#
# Device mode needs adb and a device with USB debugging on. Install the release build, use sample
# public-domain content, and turn on Do Not Disturb so no notification lands in a shot.
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd -P)"
tour="$repo_root/docs/screens.txt"
src="$repo_root/leisure/src/main"
release_images="$repo_root/docs/images/v3.0.0"

# Global options, accepted anywhere: --profile NAME, --serial SERIAL.
profile="${VAACHAK_SHOT_PROFILE:-}"; args=()
while [[ $# -gt 0 ]]; do
  case "$1" in
    --profile) [[ $# -ge 2 ]] || { echo "ERROR: --profile needs a value" >&2; exit 2; }; profile="$2"; shift 2 ;;
    --serial)  [[ $# -ge 2 ]] || { echo "ERROR: --serial needs a value" >&2; exit 2; }; export ANDROID_SERIAL="$2"; shift 2 ;;
    *) args+=("$1"); shift ;;
  esac
done
set -- ${args[@]+"${args[@]}"}
mode="${1:-help}"

# Per-profile settings. settle = seconds to wait before screencap (e-ink needs a full refresh).
settle=1; expect_maker=""
case "$profile" in
  "") ;;
  s25-ultra)   expect_maker="samsung"; settle=1 ;;
  boox-leaf3c) expect_maker="onyx";    settle=3 ;;
  *) echo "ERROR: unknown profile '$profile' (use s25-ultra or boox-leaf3c)" >&2; exit 2 ;;
esac
default_out() { if [[ -n "$profile" ]]; then echo "$release_images/$profile"; else echo "$repo_root/screenshots/release"; fi; }

trim() { sed -E 's/^[[:space:]]+//; s/[[:space:]]+$//'; }
entries() { grep -vE '^[[:space:]]*(#|$)' "$tour"; }
shots() { entries | while IFS='|' read -r name covers what; do
  name="$(trim <<<"$name")"; [[ "$name" == - ]] && continue
  printf '%s|%s\n' "$name" "$(trim <<<"$what")"; done; }

# Everything in the app that should have a screenshot, one token per line.
expected() {
  # Composables named *Screen / *Dialog / *Sheet / *Overlay. TidScreen is a test-tag wrapper.
  grep -rhoE '^[[:space:]]*((internal|private|public)[[:space:]]+)?fun [A-Z][A-Za-z0-9]*(Screen|Dialog|Sheet|Overlay)\(' \
    "$src" --include='*.kt' | sed -E 's/.*fun //; s/\($//' | grep -vx 'TidScreen'
  # Navigation routes.
  grep -rhoE 'data object [A-Za-z0-9]+ : Screen\(' "$src" --include='*.kt' | sed -E 's/data object ([A-Za-z0-9]+).*/route:\1/'
  # Settings categories.
  local settings="$src/java/org/vaachak/reader/leisure/ui/settings/SettingsScreen.kt"
  sed -n '/enum class SettingsCategory/,/^}/p' "$settings" | grep -oE '^[[:space:]]+[A-Z_]+\(' | sed -E 's/[[:space:]]*([A-Z_]+)\(/settings:\1/'
}

covered() { entries | cut -d'|' -f2 | tr ',' '\n' | trim | grep -v '^$'; }

check() {
  [[ -f "$tour" ]] || { echo "ERROR: $tour not found" >&2; exit 1; }
  local status=0 missing stale dupes
  missing="$(comm -23 <(expected | sort -u) <(covered | sort -u))"
  stale="$(comm -13 <(expected | sort -u) <(covered | sort -u))"
  dupes="$(shots | cut -d'|' -f1 | sort | uniq -d)"
  if [[ -n "$missing" ]]; then
    echo "These screens have no line in docs/screens.txt. Add a screenshot line, or a '-' line saying why not:" >&2
    sed 's/^/  /' <<<"$missing" >&2; status=1
  fi
  if [[ -n "$stale" ]]; then
    echo "docs/screens.txt names screens that no longer exist in :leisure (rename or remove them):" >&2
    sed 's/^/  /' <<<"$stale" >&2; status=1
  fi
  if [[ -n "$dupes" ]]; then
    echo "Duplicate screenshot names in docs/screens.txt:" >&2; sed 's/^/  /' <<<"$dupes" >&2; status=1
  fi
  if entries | awk -F'|' '{gsub(/^[ \t]+|[ \t]+$/, "", $1); gsub(/^[ \t]+|[ \t]+$/, "", $3); if ($1 == "-" && $3 == "") bad=1} END {exit !bad}'; then
    echo "Every '-' line in docs/screens.txt needs a reason in its last column." >&2; status=1
  fi
  [[ $status -eq 0 ]] && echo "docs/screens.txt covers all $(expected | sort -u | wc -l | tr -d ' ') screens, routes and Settings categories ($(shots | wc -l | tr -d ' ') shots)."
  return $status
}

need_device() {
  command -v adb >/dev/null || { echo "ERROR: adb not found. Install Android platform-tools." >&2; exit 1; }
  adb get-state >/dev/null 2>&1 || { echo "ERROR: no device. Plug it in and allow USB debugging." >&2; exit 1; }
}

adbp() { adb shell getprop "$1" | tr -d '\r'; }

# Writes OUT/device.txt and warns if the attached device is not the one the profile names.
record_device() { # OUT
  local maker model size dens
  maker="$(adbp ro.product.manufacturer)"; model="$(adbp ro.product.model)"
  size="$(adb shell wm size | tr -d '\r' | tail -1 | sed 's/.*: //')"
  dens="$(adb shell wm density | tr -d '\r' | tail -1 | sed 's/.*: //')"
  if [[ -n "$expect_maker" && "$(tr '[:upper:]' '[:lower:]' <<<"$maker")" != *"$expect_maker"* ]]; then
    echo "WARNING: profile $profile expects a $expect_maker device but this is $maker $model." >&2
    echo "         Wrong phone attached? Use --serial SERIAL (adb devices -l)." >&2
  fi
  {
    echo "profile: ${profile:-none}"
    echo "device: $maker $model"
    echo "android: $(adbp ro.build.version.release) (API $(adbp ro.build.version.sdk))"
    echo "screen: $size at ${dens}dpi"
    echo "app: $(adb shell dumpsys package org.vaachak.reader.leisure 2>/dev/null | tr -d '\r' | sed -n 's/^ *versionName=//p' | head -1)"
  } > "$1/device.txt"
  echo "recorded $1/device.txt"
}

capture() { # NAME OUT
  local file="$2/$1.png"
  if ! adb exec-out screencap -p > "$file.part" || [[ ! -s "$file.part" ]]; then
    rm -f "$file.part"; echo "ERROR: screencap failed for $1" >&2; return 1
  fi
  mv "$file.part" "$file"; echo "saved $file"
}

walk() { # OUT [NAME...]
  local out="$1"; shift
  local wanted=" $* " name what answer
  mkdir -p "$out"; need_device; record_device "$out"
  while IFS='|' read -r name what; do
    [[ $# -gt 0 && "$wanted" != *" $name "* ]] && continue
    printf '%s: open "%s", then press Enter (s to skip) ' "$name" "$what"
    read -r answer < /dev/tty
    [[ "$answer" == s ]] && continue
    sleep "$settle" # let animations or an e-ink refresh settle
    capture "$name" "$out"
  done < <(shots)
  local gaps=0
  while IFS='|' read -r name _; do
    [[ $# -gt 0 && "$wanted" != *" $name "* ]] && continue
    [[ -f "$out/$name.png" ]] || { echo "not captured: $name" >&2; gaps=1; }
  done < <(shots)
  return $gaps
}

prep() {
  need_device
  adb shell cmd notification set_dnd on >/dev/null 2>&1 || echo "note: could not enable Do Not Disturb; turn it on by hand." >&2
  adb shell settings put system screen_off_timeout 600000
  echo "Do Not Disturb on, screen timeout 10 minutes. Install the release APK, use sample public-domain content,"
  echo "and on the BOOX set App-wide Theme to E-ink and run a full refresh before each shot."
}

# README for docs/images/v3.0.0 from whatever PNGs exist; a screen with no file is simply not listed.
gallery() { # DIR
  local dir="$1" prof name what f any
  mkdir -p "$dir"
  {
    echo "# Vaachak Leisure v3.0.0 screenshots"
    echo
    echo "Captured on the release APK with \`tools/screenshots/leisure_screenshots.sh --profile <profile> device\` from the tour in [docs/screens.txt](../../screens.txt). Sample public-domain content only. Regenerate this page with \`tools/screenshots/leisure_screenshots.sh gallery\`."
    for prof in s25-ultra boox-leaf3c; do
      echo
      case "$prof" in
        s25-ultra) echo "## Samsung Galaxy S25 Ultra (phone, LCD)" ;;
        boox-leaf3c) echo "## BOOX Leaf 3C (colour e-ink)" ;;
      esac
      echo
      if [[ ! -d "$dir/$prof" ]] || ! compgen -G "$dir/$prof/*.png" >/dev/null; then
        echo "_Not captured yet. Run \`tools/screenshots/leisure_screenshots.sh --profile $prof device\`._"; continue
      fi
      [[ -f "$dir/$prof/device.txt" ]] && { echo '```'; cat "$dir/$prof/device.txt"; echo '```'; echo; }
      any=0
      while IFS='|' read -r name what; do
        f="$dir/$prof/$name.png"; [[ -f "$f" ]] || continue
        echo "### $name"; echo; echo "$what"; echo
        echo "<img src=\"$prof/$name.png\" alt=\"$name on $prof, Vaachak Leisure v3.0.0\" width=\"320\">"; echo
        any=1
      done < <(shots)
    done
  } > "$dir/README.md"
  echo "wrote $dir/README.md"
}

case "$mode" in
  prep) prep ;;
  gallery) gallery "${2:-$release_images}" ;;
  check) check ;;
  list) shots | awk -F'|' '{ printf "%-22s %s\n", $1, $2 }' ;;
  device) check; walk "${2:-$(default_out)}" ;;
  only)
    shift; names=(); out="$(default_out)"
    while [[ $# -gt 0 ]]; do
      if [[ "$1" == -o ]]; then out="$2"; shift 2; else names+=("$1"); shift; fi
    done
    [[ ${#names[@]} -gt 0 ]] || { echo "usage: $0 only NAME... [-o OUT]" >&2; exit 2; }
    for n in "${names[@]}"; do shots | cut -d'|' -f1 | grep -qx "$n" || { echo "ERROR: $n is not in docs/screens.txt" >&2; exit 2; }; done
    walk "$out" "${names[@]}"
    ;;
  shot)
    [[ $# -ge 2 ]] || { echo "usage: $0 shot NAME [OUT]" >&2; exit 2; }
    out="${3:-.}"; mkdir -p "$out"; need_device; capture "$2" "$out"
    ;;
  *) sed -n '2,26p' "$0" | sed 's/^# \{0,1\}//'; [[ "$mode" == help ]] || exit 2 ;;
esac
