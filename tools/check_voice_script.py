#!/usr/bin/env python3
"""Checks that every voiced line is in the recording script and has its audio.

Collects the vo_ line ids from the game config (src/main/resources/config/**/*.yaml), the recording
script (docs/voice-script.md) and its spreadsheet copy (docs/voice-script.csv), and reports:

- ids in the config that are missing from the script or the csv;
- ids in the script or the csv that the config no longer uses;
- ids in the config with no mp3 at src/main/resources/audio/voice/<speaker>/<id>.mp3.

Exits with 1 if anything is missing or left over, and 0 if all agree.

    python3 tools/check_voice_script.py
"""
import glob
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
CONFIG = os.path.join(ROOT, "src", "main", "resources", "config")
VOICE = os.path.join(ROOT, "src", "main", "resources", "audio", "voice")
SCRIPT = os.path.join(ROOT, "docs", "voice-script.md")
SHEET = os.path.join(ROOT, "docs", "voice-script.csv")

LINE_ID = re.compile(r"vo_[a-z0-9_]+")


def ids_in(path):
    with open(path, encoding="utf-8") as f:
        return set(LINE_ID.findall(f.read()))


def config_ids():
    found = set()
    for path in glob.glob(os.path.join(CONFIG, "**", "*.yaml"), recursive=True):
        found |= ids_in(path)
    return found


def audio_path(line_id):
    speaker = line_id.split("_")[1]
    return os.path.join(VOICE, speaker, line_id + ".mp3")


def report(title, ids):
    if ids:
        print(f"{title} ({len(ids)}):")
        for line_id in sorted(ids):
            print(f"  {line_id}")
    return len(ids)


def main():
    config = config_ids()
    script = ids_in(SCRIPT)
    sheet = ids_in(SHEET)
    print(f"config {len(config)} ids, voice-script.md {len(script)}, voice-script.csv {len(sheet)}")

    gaps = 0
    gaps += report("In config, missing from voice-script.md", config - script)
    gaps += report("In config, missing from voice-script.csv", config - sheet)
    gaps += report("In voice-script.md, not in config", script - config)
    gaps += report("In voice-script.csv, not in config", sheet - config)
    gaps += report("In config, no mp3 under audio/voice/<speaker>/",
                   {i for i in config if not os.path.isfile(audio_path(i))})

    if gaps:
        print(f"FAILED: {gaps} gap(s)")
        return 1
    print("OK: config, script, csv and audio all agree")
    return 0


if __name__ == "__main__":
    sys.exit(main())
