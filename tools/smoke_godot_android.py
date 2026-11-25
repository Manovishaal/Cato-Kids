"""Capture actual embedded Godot worlds on a test emulator (debug APK required)."""
from pathlib import Path
import argparse
import json
import subprocess
import time

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--adb", default="adb")
parser.add_argument("--serial", required=True)
parser.add_argument("--out", default="build/godot-previews")
parser.add_argument("--all", action="store_true", help="Capture all 16 interaction families")
args = parser.parse_args()
if not args.serial.startswith("emulator-"):
    raise SystemExit("Use a test emulator; this script restarts only the debug app.")
root = Path(__file__).resolve().parents[1]
lessons = json.loads((root / "game/lkg/dev/lessons.json").read_text(encoding="utf-8"))
samples = {}
for lesson in lessons:
    action = lesson["content"]["rounds"][0]["lkg"]["action"]
    samples.setdefault(action, lesson["id"])
chosen = list(samples) if args.all else ["MAKE_SET", "TENS", "CONNECT", "COLOUR", "CLOCK", "PATH", "TRACE", "MEMORY"]
out = Path(args.out).resolve()
out.mkdir(parents=True, exist_ok=True)
adb = [args.adb, "-s", args.serial]
for action in chosen:
    result = subprocess.run(adb + ["shell", "am", "start", "-S", "-W", "-n",
        "com.catokids.app.debug/com.catokids.app.MainActivity", "--es", "godot_lesson", samples[action]],
        capture_output=True, text=True, check=True)
    if "Error" in result.stdout:
        raise SystemExit(result.stdout)
    time.sleep(3.5)
    screenshot = b""
    for attempt in range(4):
        shot = subprocess.run(adb + ["exec-out", "screencap", "-p"], capture_output=True)
        if shot.returncode == 0 and shot.stdout.startswith(b"\x89PNG"):
            screenshot = shot.stdout
            break
        time.sleep(1)
    if action == "MAKE_SET" and screenshot:
        subprocess.run(adb + ["shell", "input", "tap", "1200", "850"], check=True)
        time.sleep(.7)
        shot = subprocess.run(adb + ["exec-out", "screencap", "-p"], capture_output=True)
        if shot.returncode == 0: screenshot = shot.stdout
    if not screenshot.startswith(b"\x89PNG"):
        raise SystemExit("The emulator did not return a valid screenshot")
    (out / (action.lower() + ".png")).write_bytes(screenshot)
    print("Captured", action, samples[action], flush=True)
print("Saved", len(chosen), "actual Android game screenshots to", out)
