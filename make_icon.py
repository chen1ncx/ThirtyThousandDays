#!/usr/bin/env python3
"""Launcher icon: a round navy badge with a calendar and 3万 on it."""
import os
from PIL import Image, ImageDraw, ImageFont

BASE = 192
SS = 4
FONT = "/system/fonts/NotoSansCJK-Regular.ttc"
SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 288, "xxxhdpi": 384}

CIRCLE = "#1B2C4F"
BODY = "#F4F7FF"
BAND = "#A8C7FA"
HOOK = "#FFFFFF"
INK = "#16233D"

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "res")


def render(size):
    s = size * SS
    k = s / BASE
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([0, 0, 192 * k, 192 * k], fill=CIRCLE)
    d.rounded_rectangle([38 * k, 46 * k, 154 * k, 160 * k], radius=20 * k, fill=BODY)
    d.rounded_rectangle([38 * k, 46 * k, 154 * k, 78 * k], radius=20 * k, fill=BAND)
    d.rectangle([39 * k, 66 * k, 153 * k, 78 * k], fill=BAND)
    d.rounded_rectangle([66 * k, 32 * k, 80 * k, 58 * k], radius=7 * k, fill=HOOK)
    d.rounded_rectangle([112 * k, 32 * k, 126 * k, 58 * k], radius=7 * k, fill=HOOK)


    f = ImageFont.truetype(FONT, int(54 * k), index=2)
    f.set_variation_by_name("Bold")
    text = "3万"
    box = d.textbbox((0, 0), text, font=f)
    tw, th = box[2] - box[0], box[3] - box[1]
    d.text(((192 * k - tw) / 2 - box[0], 122 * k - th / 2 - box[1]), text, font=f, fill=INK)

    return img.resize((size, size), Image.LANCZOS)




def render_foreground(size):
    """自适应图标前景：透明底，只画日历+3万，缩到安全区 66%。"""
    s = size * 3
    k = s / BASE
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # 画布放大后整体缩到 66%，留出安全区
    scale = 0.66 * (s / (192 * k))
    layer = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    ld = ImageDraw.Draw(layer)
    kk = k
    ld.rounded_rectangle([38 * kk, 46 * kk, 154 * kk, 160 * kk], radius=20 * kk, fill=BODY)
    ld.rounded_rectangle([38 * kk, 46 * kk, 154 * kk, 78 * kk], radius=20 * kk, fill=BAND)
    ld.rectangle([39 * kk, 66 * kk, 153 * kk, 78 * kk], fill=BAND)
    ld.rounded_rectangle([66 * kk, 32 * kk, 80 * kk, 58 * kk], radius=7 * kk, fill=HOOK)
    ld.rounded_rectangle([112 * kk, 32 * kk, 126 * kk, 58 * kk], radius=7 * kk, fill=HOOK)

    f = ImageFont.truetype(FONT, int(54 * kk), index=2)
    f.set_variation_by_name("Bold")
    tb = ld.textbbox((0, 0), "3万", font=f)
    tw, th = tb[2] - tb[0], tb[3] - tb[1]
    ld.text(((192 * kk - tw) / 2 - tb[0], 122 * kk - th / 2 - tb[1]), "3万", font=f, fill=INK)

    new = layer.resize((int(s * scale), int(s * scale)), Image.LANCZOS)
    img.alpha_composite(new, ((s - new.width) // 2, (s - new.height) // 2))
    return img.resize((size, size), Image.LANCZOS)

def main():
    for folder, size in SIZES.items():
        path = os.path.join(OUT, "mipmap-" + folder)
        os.makedirs(path, exist_ok=True)
        render(size).save(os.path.join(path, "ic_launcher.png"))
    render(432).save(os.path.join(os.path.dirname(OUT), "icon_preview.png"))
    fg = os.path.join(OUT, "drawable-nodpi", "ic_launcher_fg.png")
    os.makedirs(os.path.dirname(fg), exist_ok=True)
    render_foreground(432).save(fg)
    print("icons written")


if __name__ == "__main__":
    main()
