#!/usr/bin/env bash
# Prints the app's on-screen elements: text or content-desc, tap center, and whether it is clickable/editable.
# Editable fields show only their length, so a traveler's phone and trip code never reach the transcript.
# Usage: bash .claude/skills/verify-app/screen.sh [package]   (default: the dev flavor)
pkg=${1:-com.viajerosligeros.viajeros.dev}
android layout --flat 2>/dev/null | python3 -c '
import json, sys
title = {"com.viajerosligeros.viajeros.dev": "VL Viajero DEV", "com.viajerosligeros.viajeros.qa": "VL Viajero QA"}.get(sys.argv[1], "VL Viajero")
wins = [w for w in json.load(sys.stdin) if w.get("type") == "APPLICATION"]
if not any(w.get("window-title") == title for w in wins):
    print("App not in front. Windows:", [w.get("window-title") for w in wins]); sys.exit(1)
for w in wins:
    if w.get("window-title") != title: continue
    for e in w["content"]:
        t = e.get("text") or e.get("content-desc")
        # Never print what a field holds: the access screen takes a traveler phone and the trip code.
        if t and "EDITABLE" in e.get("interactions", []): t = f"<{len(t)} chars hidden>"
        flags = ",".join(i for i in e.get("interactions", []) if i in ("CLICKABLE", "EDITABLE", "SCROLLABLE", "CHECKED", "SELECTED"))
        if t or flags: print(e["center"].rjust(12), repr(t or ""), flags)
' "$pkg"
