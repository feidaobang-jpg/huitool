from PIL import Image
from pathlib import Path

src = Path(r"d:\AndroidStudioProjects\huitool\docs\playstore\out\icon.png")
img = Image.open(src).convert("RGBA")
res = Path(r"d:\AndroidStudioProjects\huitool\picdoc\src\main\res")

launcher_sizes = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}
fg_sizes = {
    "mipmap-mdpi": 108,
    "mipmap-hdpi": 162,
    "mipmap-xhdpi": 216,
    "mipmap-xxhdpi": 324,
    "mipmap-xxxhdpi": 432,
}

for folder, size in launcher_sizes.items():
    out_dir = res / folder
    for name in ["ic_launcher.webp", "ic_launcher_round.webp", "ic_launcher_foreground.webp"]:
        old = out_dir / name
        if old.exists():
            old.unlink()
    resized = img.resize((size, size), Image.Resampling.LANCZOS)
    resized.save(out_dir / "ic_launcher.png")
    resized.save(out_dir / "ic_launcher_round.png")

for folder, size in fg_sizes.items():
    out_dir = res / folder
    resized = img.resize((size, size), Image.Resampling.LANCZOS)
    resized.save(out_dir / "ic_launcher_foreground.png")

print("done")
