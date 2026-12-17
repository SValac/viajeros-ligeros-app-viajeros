#!/usr/bin/env bash
# Read-only checks before driving the traveler app on a device. Never prints secrets.
# Exit 0 = ready, 1 = something to fix (the message says what).
set -u
cd "$(dirname "$0")/../../.." || exit 1
fail=0
say() { printf '%s\n' "$*"; }
pkg=com.viajerosligeros.viajeros.dev

# 1. The dev flavor must point at LOCAL Supabase (qa is stage data, prod is real customers).
url=$(grep -E '^supabase\.dev\.url=' local.properties 2>/dev/null | cut -d= -f2-)
case "$url" in
  http://127.0.0.1:54321|http://localhost:54321) say "OK   dev flavor points to local Supabase ($url)";;
  *) say "STOP supabase.dev.url is '${url:-unset}', not local. Do not verify against it."; fail=1;;
esac

# 2. Supabase local (it lives in the CRM repo, viajeros-ligeros-bun).
if curl -fs -o /dev/null -m 3 http://127.0.0.1:54321/auth/v1/health; then say "OK   Supabase local answers on :54321"
else say "FIX  Supabase local is down: ask the user to run 'bun run db:start' in viajeros-ligeros-bun"; fail=1; fi

# 3. Exactly one device or emulator (adb commands below assume one).
devices=$(adb devices | awk 'NR>1 && $2=="device" {print $1}')
count=$(printf '%s' "$devices" | grep -c . || true)
case "$count" in
  1) say "OK   device connected: $devices";;
  0) say "FIX  no device: ask the user to plug in the phone (USB debugging) or run 'android emulator start Pixel_10a'"; fail=1;;
  *) say "FIX  $count devices connected ($(echo $devices)): ask which one, then export ANDROID_SERIAL=<serial>"; fail=1;;
esac

# 4. The app reaches 127.0.0.1:54321 on the device only through adb reverse (phone and emulator alike).
if [ "$count" = 1 ]; then
  if adb reverse --list 2>/dev/null | grep -q 'tcp:54321 tcp:54321'; then say "OK   adb reverse tcp:54321 is set"
  else say "INFO adb reverse missing: run 'adb reverse tcp:54321 tcp:54321' (lost on every reconnect)"; fi
  if adb shell pm path "$pkg" >/dev/null 2>&1; then say "OK   $pkg is installed"
  else say "INFO $pkg not installed: run './gradlew :app:installDevDebug'"; fi
  say "INFO theme on device: $(adb shell cmd uimode night 2>/dev/null | tr -d '\r')"
fi

exit $fail
