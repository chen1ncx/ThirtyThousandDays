#!/usr/bin/env python3
"""Launcher icon: a round navy badge with a calendar and 3万 on it."""
import os
from PIL import Image, ImageDraw, ImageFont

BASE = 192
SS = 4
FONT = "/system/fonts/NotoSansCJK-Regular.ttc"
SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}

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


def main():
    for folder, size in SIZES.items():
        path = os.path.join(OUT, "mipmap-" + folder)
        os.makedirs(path, exist_ok=True)
        render(size).save(os.path.join(path, "ic_launcher.png"))
    render(432).save(os.path.join(os.path.dirname(OUT), "icon_preview.png"))
    print("icons written")


if __name__ == "__main__":
    main()
