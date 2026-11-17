#!/usr/bin/env bash
# Types the Nuvio email/password from .env into the app's sign-in screen on the TV over adb.
# Use after a fresh install (the login otherwise survives `adb install -r`).
# Usage (WSL): open the app's email sign-in screen on the TV, then run scripts/tv-login.sh
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
env_file="$root/.env"
[[ -f "$env_file" ]] || { echo "Missing $env_file. Copy .env.example to .env and fill it in." >&2; exit 1; }

# Read KEY=value literally (no `source`: passwords may contain $ or quotes); strip Windows CRs.
cfg() { grep -m1 "^$1=" "$env_file" | cut -d= -f2- | tr -d '\r' || true; }
email="$(cfg NUVIO_EMAIL)"; password="$(cfg NUVIO_PASSWORD)"
package="$(cfg NUVIO_PACKAGE)"; package="${package:-com.nuviodebug.com}"
serial="$(cfg NUVIO_TV_SERIAL)"; adb_bin="$(cfg ADB)"; adb_bin="${adb_bin:-adb}"
[[ -n "$email" && -n "$password" ]] || { echo "Set NUVIO_EMAIL and NUVIO_PASSWORD in .env" >&2; exit 1; }

adb() { if [[ -n "$serial" ]]; then "$adb_bin" -s "$serial" "$@"; else "$adb_bin" "$@"; fi; }
# `input text` runs through the TV's shell: backslash-escape all but letters/digits; %s means space.
escape() { printf '%s' "$1" | sed 's/[^A-Za-z0-9 ]/\\&/g; s/ /%s/g'; }
type_text() { adb shell input text "$(escape "$1")"; }

adb shell dumpsys window | grep -q "mCurrentFocus=.*$package" \
  || { echo "Open $package on the TV first (sign-in screen)." >&2; exit 1; }
bounds="$(adb exec-out uiautomator dump /dev/tty \
  | grep -o 'class="android.widget.EditText"[^>]*bounds="\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]"' \
  | head -1 | grep -o '\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]' || true)"
[[ -n "$bounds" ]] || { echo "No text field on screen. Open the email sign-in screen (or you are already signed in)." >&2; exit 1; }
read -r x1 y1 x2 y2 <<<"$(tr '[],' '   ' <<<"$bounds")"

adb shell input tap $(( (x1 + x2) / 2 )) $(( (y1 + y2) / 2 ))   # first field is email
sleep 0.5
type_text "$email"
adb shell input keyevent KEYCODE_ENTER   # ImeAction.Next -> password field
sleep 0.5
type_text "$password"
adb shell input keyevent KEYCODE_ENTER   # ImeAction.Done -> sign in
echo "Sent email and password. Check the TV."
