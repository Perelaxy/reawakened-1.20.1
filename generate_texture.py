"""
Run this script once from the project root to generate the Medusa's Wrath texture.
Usage: python generate_texture.py
"""
import base64, os

PNG_B64 = (
    "iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAAAQ0lEQVR42mNgGCggd8Lm"
    "/8BoNtoS8F8kReP/ENP838ho1Nl00dyTx/WfbM0nVsmRrznFRuQ/yAAQJsvPIANAmNy8"
    "AQCKpD2CYYIFDwAAAABJRU5ErkJggg=="
)

out_path = os.path.join(
    "src", "main", "resources", "assets", "reawakened", "textures", "item", "medusas_wrath.png"
)
os.makedirs(os.path.dirname(out_path), exist_ok=True)
with open(out_path, "wb") as f:
    f.write(base64.b64decode(PNG_B64))
print(f"Texture written to: {out_path}")
print("You can now replace it with your own 16x16 RGBA PNG art!")
