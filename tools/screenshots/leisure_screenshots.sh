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
#
# Device mode needs adb and a device with USB debugging on. Install the release build, use sample
# public-domain content, and turn on Do Not Disturb so no notification lands in a shot.
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd -P)"
tour="$repo_root/docs/screens.txt"
src="$repo_root/leisure/src/main"
mode="${1:-help}"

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
  mkdir -p "$out"; need_device
  while IFS='|' read -r name what; do
    [[ $# -gt 0 && "$wanted" != *" $name "* ]] && continue
    printf '%s: open "%s", then press Enter (s to skip) ' "$name" "$what"
    read -r answer < /dev/tty
    [[ "$answer" == s ]] && continue
    sleep 1 # let animations or an e-ink refresh settle
    capture "$name" "$out"
  done < <(shots)
  local gaps=0
  while IFS='|' read -r name _; do
    [[ $# -gt 0 && "$wanted" != *" $name "* ]] && continue
    [[ -f "$out/$name.png" ]] || { echo "not captured: $name" >&2; gaps=1; }
  done < <(shots)
  return $gaps
}

case "$mode" in
  check) check ;;
  list) shots | awk -F'|' '{ printf "%-22s %s\n", $1, $2 }' ;;
  device) check; walk "${2:-$repo_root/screenshots/release}" ;;
  only)
    shift; names=(); out="$repo_root/screenshots/release"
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
  *) sed -n '2,17p' "$0" | sed 's/^# \{0,1\}//'; [[ "$mode" == help ]] || exit 2 ;;
esac
