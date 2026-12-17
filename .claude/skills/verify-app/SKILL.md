---
name: verify-app
description: Run the Viajeros Ligeros traveler app for real (dev flavor on the phone or an emulator, against local Supabase) and drive the changed screens to confirm a UI or data change works before saying it is done. Use after any change to screens, ViewModels, the repository, models or navigation, before offering a push or PR, and when reproducing a bug report.
---

# Verify the traveler app on a device

Closes the loop: **never report a change as working until you drove it on a device or emulator and saw it.** Unit tests, Compose UI tests and previews do not count as that check: they run with fake data, no network and no real theme. Static checks come first (step 0), then the device.

UI changes start earlier: the screen's artboard in the design artifact "Viajeros Ligeros Viajero (app) — Diseños" is updated first, the user approves it, then the code is written. Verify against that approved design.

## Hard rules

- **Dev flavor, local Supabase only** (`com.viajerosligeros.viajeros.dev`, `supabase.dev.url` = `http://127.0.0.1:54321`). Production (`prod` flavor, Supabase `mkosbzhagjbyfvizafta`) has real travelers: never install or open the prod flavor to verify. The `qa` flavor (stage, `wfmpttxmztlniiqvkrcl`) only read-only and only when the user asks.
- **Never touch the remote Supabase projects** and never write to the DB by hand without asking (no `update` to fake coordinator marks or revoke a code unless the user says yes, and undo it afterwards). Supabase local lives in the CRM repo (`../viajeros-ligeros-bun`); if it is down, ask the user (`! cd ../viajeros-ligeros-bun && bun run db:start`). Never `db:reset` without asking: it deletes the trip codes and test data.
- **Trip codes and traveler phones are the user's.** Never store, print or repeat them (not in files, commits, memory or the report). If the app is on Acceso with empty fields, ask the user to enter them on the device (or to give them for this session only). `screen.sh` hides what fields hold; keep it that way.
- **Ask before driving the user's phone.** It is their personal phone: a tap that lands outside the app goes into their apps. Run `screen.sh` before every tap; it fails when the app is not in front.
- Do not edit source files while verifying: report the failure, go back to the change, then verify again.

## Steps

0. **Static checks** (run them yourself): `./gradlew -q :app:testDevDebugUnitTest :app:assembleDevDebug`. Fix failures first. Compose UI tests (`connectedDevDebugAndroidTest`) **uninstall the app and lose the saved trip**: run them **after** the device check, or add `-Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true` and expect to enter the code again.
1. **Preflight** (read-only, prints no secrets): `bash .claude/skills/verify-app/preflight.sh`. Fix what it says; stop on `STOP`. No device: ask the user to plug in the phone, or start an emulator with `android emulator start Pixel_10a` (list: `android emulator list`).
2. **Install and launch**:
   ```bash
   adb reverse tcp:54321 tcp:54321          # needed on phone AND emulator, lost on every reconnect
   ./gradlew -q :app:installDevDebug
   adb shell monkey -p com.viajerosligeros.viajeros.dev -c android.intent.category.LAUNCHER 1
   ```
   (`am start` may only deliver the intent to a running instance and leave the launcher in front: use `monkey`.)
   "Sin conexión." on Acceso, or a refresh that never updates = missing `adb reverse` (or Supabase down).
3. **Read the screen and act**:
   - `bash .claude/skills/verify-app/screen.sh` lists the app's elements with their tap centers (`[x,y]`), clickable and editable flags.
   - Tap: `adb shell input tap X Y`. Type (no spaces): `adb shell input text 'abc'`; a space is `%s`. Back: `adb shell input keyevent KEYCODE_BACK`. Scroll down: `adb shell input swipe 540 1800 540 600 300`. Pull to refresh: `adb shell input swipe 540 600 540 1600 400`.
   - Screenshot as evidence, then Read the png: `android screen capture -o /path/in/scratchpad/shot.png`. Look at it: layout, cut text, overlaps, colors.
   - Elements change after every navigation: run `screen.sh` again before the next tap; wait ~1-2 s after a tap that loads data.
4. **Find the screen** in [feature-map.md](feature-map.md) (how to reach it, which trip has the data). Exercise the changed behavior **and** the neighboring one most likely to regress (back navigation, reopen the app, reload after rotation, empty state, offline).
5. **Both themes and rotation** for UI changes: `adb shell cmd uimode night no` / `yes` (restore the value preflight printed), and rotate with `adb shell settings put system user_rotation 1` after `adb shell settings put system accelerometer_rotation 0` (restore both: `user_rotation 0`, `accelerometer_rotation 1`).
6. **Check the logs, not just the UI**: `adb logcat -d -t 300 --pid=$(adb shell pidof com.viajerosligeros.viajeros.dev) '*:E'` for crashes, Supabase 4xx/5xx, RPC errors and serialization errors. Clear before a flow with `adb logcat -c` so old errors do not mislead. On the Samsung phone `VibratorInfo` and `perfctl` lines are noise: ignore them.
7. **Report evidence** (in Spanish): flows driven, what you saw (attach what the screenshots showed), log errors, and anything you could not reach (data the local DB lacks, a state you could not produce). Restore theme, rotation, `adb reverse` and any DB change you made. Say plainly what was not verified.

## Gotchas

- All user-visible text is Spanish; code and docs are English.
- The trip is saved on the phone (`shared_prefs/trip.xml`): once a code is redeemed the app opens on Mi viaje and there is no sign-out. Getting back to Acceso means the trip ended, or `adb shell pm clear com.viajerosligeros.viajeros.dev`, which loses the saved trip: ask first, the user has to enter the code again.
- On Acceso the keyboard covers the code field: Teléfono has "Next", the code field's "Done" submits (`KEYCODE_ENTER`). `KEYCODE_BACK` with no keyboard open leaves the app (or goes back a screen): to close the keyboard tap "Ver mi viaje" or use `KEYCODE_ENTER`.
- Offline check: `adb reverse --remove tcp:54321` shows the saved trip without network; set it again afterwards.
- Long CRM names (trip label, destination, activities, traveler names) are the usual layout breakers: test with the real data, not short placeholder names.
- `android layout` needs the screen on and unlocked; if `screen.sh` says the app is not in front, launch it again (step 2).

## Verified

2026-12-17: preflight, launch with `monkey` and `screen.sh` on the phone (RFGYC1NL9NN): window title "VL Viajero DEV" confirmed, Mi viaje of Sierra Chincua listed. 2026-12-17 (Avisos, PR feat/announcements): full flow on the phone with dev + local Supabase (notices inserted and deleted, permission screen and Android prompt, Avisos, urgent banner, itinerary link, light/dark, rotation, logcat) and with `qa` + stage for real pushes sent by the CRM session (notification, tag, tap opens Avisos). The notification shade shows the user's other notifications: never screenshot it, read it with `dumpsys notification` (see feature-map.md).

## Not covered yet

Release builds and signing, the `prod` flavor, the 1-minute refresh while a trip is in progress.
