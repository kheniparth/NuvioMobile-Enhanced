#!/usr/bin/env bash
# Puts the stalker project's Live TV sources into Nuvio Enhanced on the TV:
#   1. pulls portal URL, MAC, M3U and Xtream links from $STALKER_DIR/.env (default /mnt/d/stalker) into .env
#   2. writes them into the app's Live TV settings for the profile, if missing or changed.
# Run after a reinstall, or after the stalker credentials change:  bash scripts/tv-livetv.sh
# Step 2 force-stops the app briefly, and only when something actually changed.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
env_file="$root/.env"
touch "$env_file"

cfg() { grep -m1 "^$1=" "$env_file" | cut -d= -f2- | tr -d '\r' || true; }
upsert() {  # KEY VALUE: replace the line in .env, or append it
  if grep -q "^$1=" "$env_file"; then
    K="$1" V="$2" awk 'index($0, ENVIRON["K"] "=") == 1 { print ENVIRON["K"] "=" ENVIRON["V"]; next } { print }' \
      "$env_file" > "$env_file.tmp" && mv "$env_file.tmp" "$env_file"
  else
    printf '%s=%s\n' "$1" "$2" >> "$env_file"
  fi
}

stalker_dir="$(cfg STALKER_DIR)"; stalker_dir="${stalker_dir:-/mnt/d/stalker}"
if [[ -f "$stalker_dir/.env" ]]; then
  sv() { grep -m1 "^$1=" "$stalker_dir/.env" | cut -d= -f2- | tr -d '\r' || true; }
  host="$(sv STALKER_HOST)"; host="${host#http://}"; host="${host#https://}"; host="${host%/}"
  public="$(sv ADDON_PUBLIC_URL)"; public="${public%/}"; token="$(sv ADDON_TOKEN)"
  [[ -n "$host" && -n "$(sv STALKER_MAC)" && -n "$public" && -n "$token" ]] \
    || { echo "$stalker_dir/.env is missing STALKER_HOST, STALKER_MAC, ADDON_PUBLIC_URL or ADDON_TOKEN" >&2; exit 1; }
  # Same endpoint the stalker proxy talks to (proxy/stalker_client.py).
  upsert NUVIO_STALKER_PORTAL_URL "http://$host/stalker_portal/server/load.php"
  upsert NUVIO_STALKER_MAC "$(sv STALKER_MAC)"
  # Routes served by the stalker bridge (bridge/src/addon/routes.ts); Xtream accepts any user, so test/test.
  upsert NUVIO_M3U_URL "$public/$token/playlist.m3u"
  upsert NUVIO_XTREAM_URL "$public/$token"
  grep -q '^NUVIO_XTREAM_USERNAME=.' "$env_file" || upsert NUVIO_XTREAM_USERNAME test
  grep -q '^NUVIO_XTREAM_PASSWORD=.' "$env_file" || upsert NUVIO_XTREAM_PASSWORD test
  echo "Synced Live TV sources from $stalker_dir into .env"
else
  echo "No $stalker_dir/.env; using the values already in .env"
fi

package="$(cfg NUVIO_PACKAGE)"; package="${package:-com.nuviodebug.com}"
profile="$(cfg NUVIO_PROFILE_ID)"; profile="${profile:-1}"
serial="$(cfg NUVIO_TV_SERIAL)"; adb_bin="${ADB:-$(cfg ADB)}"; adb_bin="${adb_bin:-adb}"
adb() { if [[ -n "$serial" ]]; then "$adb_bin" -s "$serial" "$@"; else "$adb_bin" "$@"; fi; }
prefs="shared_prefs/nuvio_live_tv.xml"

current="$(adb shell "run-as $package cat $prefs 2>/dev/null" | tr -d '\r' || true)"
new="$(printf '%s' "$current" | PROFILE="$profile" \
  PORTAL="$(cfg NUVIO_STALKER_PORTAL_URL)" MAC="$(cfg NUVIO_STALKER_MAC)" M3U="$(cfg NUVIO_M3U_URL)" \
  XT_URL="$(cfg NUVIO_XTREAM_URL)" XT_USER="$(cfg NUVIO_XTREAM_USERNAME)" XT_PASS="$(cfg NUVIO_XTREAM_PASSWORD)" \
  python3 "$root/scripts/tv-livetv-prefs.py")" || rc=$?
case "${rc:-0}" in
  0) ;;
  3) echo "Live TV sources on the TV are already up to date."; exit 0 ;;
  *) echo "Could not build the Live TV settings" >&2; exit 1 ;;
esac

# The app keeps prefs in memory and would overwrite the file, so stop it before writing.
in_front=0; adb shell dumpsys activity activities | grep -q "topResumedActivity=.*$package/" && in_front=1
adb shell am force-stop "$package"
printf '%s' "$new" | adb shell "run-as $package sh -c 'cat > $prefs && rm -f $prefs.bak'"
# Reopen only if it was on screen, so we never jump in front of whatever else is playing.
if (( in_front )); then adb shell monkey -p "$package" -c android.intent.category.LAUNCHER 1 > /dev/null; fi
echo "Live TV sources written to profile $profile on the TV$( (( in_front )) && echo ' and the app reopened')."
