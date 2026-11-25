"""Rebuild the embedded pack with the same pinned Godot version as the Android AAR."""
from pathlib import Path
import argparse
import hashlib
import json
import os
import subprocess

ROOT = Path(__file__).resolve().parents[1]
GAME = ROOT / "game/lkg"
PACK = ROOT / "app/src/main/assets/lkg_game.pck"


def source_digest():
    digest = hashlib.sha256()
    files = sorted((p for p in GAME.rglob("*") if p.is_file()
                   and not any(x in {".godot", "dev", "tests"} for x in p.relative_to(GAME).parts)
                   and p.name not in {"pack_manifest.json", ".gitignore"}), key=lambda p: p.relative_to(GAME).as_posix())
    for path in files:
        digest.update(path.relative_to(GAME).as_posix().encode() + b"\0")
        data = path.read_bytes()
        if path.suffix in {".gd", ".tscn", ".godot", ".cfg", ".json", ".import", ".uid", ".txt"}:
            data = data.replace(b"\r\n", b"\n")
        digest.update(hashlib.sha256(data).hexdigest().encode() + b"\n")
    return digest.hexdigest()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--godot", default=os.environ.get("GODOT_EDITOR"))
    args = parser.parse_args()
    if not args.godot:
        parser.error("Pass --godot PATH or set GODOT_EDITOR to Godot 4.5.2.")
    version = subprocess.check_output([args.godot, "--version"], text=True).strip()
    if not version.startswith("4.5.2.stable"):
        raise SystemExit("The Android runtime requires Godot 4.5.2.stable; found " + version)
    for command in (["--headless", "--editor", "--path", str(GAME), "--import"],
                    ["--headless", "--path", str(GAME), "--export-pack", "Android pack", str(PACK)]):
        result = subprocess.run([args.godot, *command], capture_output=True, text=True)
        if result.returncode or "SCRIPT ERROR:" in result.stdout + result.stderr:
            raise SystemExit(result.stdout + result.stderr)
    manifest = {"godot": "4.5.2.stable", "source_sha256": source_digest(),
                "pack_sha256": hashlib.sha256(PACK.read_bytes()).hexdigest()}
    (GAME / "pack_manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    print(f"Built {PACK.name}: {PACK.stat().st_size:,} bytes")


if __name__ == "__main__":
    main()
