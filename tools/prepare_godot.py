"""Refresh standalone fixtures and tracing points after changing the Kotlin curriculum.

Run ./gradlew testDebugUnitTest first. Requires Pillow for font geometry sampling.
"""
from pathlib import Path
import json
import shutil
from PIL import Image, ImageDraw, ImageFont

root = Path(__file__).resolve().parents[1]
game = root / "game/lkg"
fixtures = root / "app/build/reports/godot-lessons.json"
if not fixtures.exists():
    raise SystemExit("Run ./gradlew testDebugUnitTest to export the current LKG curriculum first.")
lessons = json.loads(fixtures.read_text(encoding="utf-8"))
(game / "dev").mkdir(exist_ok=True)
shutil.copy2(fixtures, game / "dev/lessons.json")
font = ImageFont.truetype(str(game / "art/nunito.ttf"), 220)
masks = {}
for lesson in lessons:
    for round_data in lesson["content"]["rounds"]:
        if round_data.get("lkg", {}).get("action") != "TRACE":
            continue
        glyph = round_data["glyph"]
        image = Image.new("L", (520, 300))
        draw = ImageDraw.Draw(image)
        box = draw.textbbox((0, 0), glyph, font=font)
        draw.text(((520 - box[2] + box[0]) / 2 - box[0], (300 - box[3] + box[1]) / 2 - box[1]),
                  glyph, font=font, fill=255)
        masks[glyph] = [[x - 260, y - 150] for y in range(8, 292, 10) for x in range(8, 512, 10)
                        if image.getpixel((x, y)) > 160]
(game / "trace_masks.json").write_text(json.dumps(masks), encoding="utf-8")
print(f"Prepared {len(lessons)} lesson fixtures and {len(masks)} tracing trails.")
