from pathlib import Path
from PIL import Image, ImageDraw

SRC = Path(r"C:\Users\USER\.gemini\antigravity\brain\23ce942e-91fc-4331-87f7-62297fbb412c\.user_uploaded\media_1797183941061_3d0d7c6c.jpg")
RES = Path(r"e:\android auto radyo\app\src\main\res")

SIZES = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}

def make_round(img: Image.Image) -> Image.Image:
    size = img.size[0]
    mask = Image.new("L", (size, size), 0)
    draw = ImageDraw.Draw(mask)
    draw.ellipse((0, 0, size - 1, size - 1), fill=255)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(img.convert("RGBA"), (0, 0), mask)
    return out

def main():
    img = Image.open(SRC).convert("RGBA")

    # 1. Legacy & fallback mipmaps
    for folder, px in SIZES.items():
        d = RES / folder
        d.mkdir(parents=True, exist_ok=True)
        resized = img.resize((px, px), Image.Resampling.LANCZOS)
        resized.save(d / "ic_launcher.png", "PNG")
        make_round(resized).save(d / "ic_launcher_round.png", "PNG")

    # 2. Adaptive icon foreground (432x432 with safe-zone padding on deep blue #02143B)
    fg_size = 432
    inner_size = 330
    canvas = Image.new("RGBA", (fg_size, fg_size), (2, 20, 59, 255))
    inner = img.resize((inner_size, inner_size), Image.Resampling.LANCZOS)
    offset = (fg_size - inner_size) // 2
    canvas.paste(inner, (offset, offset))

    nodpi = RES / "drawable-nodpi"
    nodpi.mkdir(parents=True, exist_ok=True)
    canvas.save(nodpi / "ic_launcher_portrait.png", "PNG")
    print("Generated all mipmap icons and adaptive foreground!")

if __name__ == "__main__":
    main()
