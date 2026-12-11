"""Draws the SPDF Reader icon (a white document with "SPDF" on SpaceBook blue #2563eb) for every size the app and Google Play need.

    python spdfreader/tools/make_icons.py [out_dir]

Writes the launcher mipmaps into spdfreader/src/main/res and, into out_dir (default out/spdf-reader),
icon-512.png (Play icon) and feature-1024x500.png (Play feature graphic). Needs Pillow and the Windows Segoe UI Bold font.
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "src", "main", "res")
ROOT = os.path.join(HERE, "..", "..")
OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "out", "spdf-reader")
FONT = "C:/Windows/Fonts/segoeuib.ttf"
FONT2 = "C:/Windows/Fonts/seguisb.ttf"

BLUE = (37, 99, 235)
BLUE_DARK = (29, 78, 216)
NAVY = (30, 58, 138)
PALE = (191, 219, 254)
LINE = (203, 213, 225)
SS = 4  # supersampling


def font_fit(text, max_w, path=FONT, start=400):
    size = start
    while size > 6:
        f = ImageFont.truetype(path, size)
        l, t, r, b = f.getbbox(text)
        if r - l <= max_w:
            return f
        size -= 2
    return ImageFont.truetype(path, size)


def doc_layer(size, h_frac, mono=False):
    """RGBA layer (size x size, supersampled) holding just the document."""
    S = size * SS
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    h = S * h_frac
    w = h * 0.78
    cx, cy = S / 2, S / 2
    x0, y0, x1, y1 = cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2
    fold = w * 0.30
    rad = h * 0.07
    white = (255, 255, 255, 255)
    d.rounded_rectangle([x0, y0, x1, y1], radius=rad, fill=white)
    # remove the top-right corner triangle
    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).polygon([(x1 - fold, y0 - 2), (x1 + 2, y0 - 2), (x1 + 2, y0 + fold)], fill=255)
    layer.paste((0, 0, 0, 0), (0, 0), mask)
    # the fold
    if mono:
        d.polygon([(x1 - fold, y0), (x1 - fold, y0 + fold), (x1, y0 + fold)], fill=white)
    else:
        d.polygon([(x1 - fold, y0), (x1 - fold, y0 + fold), (x1, y0 + fold)], fill=PALE + (255,))
    ink = (0, 0, 0, 0) if mono else None
    # two text lines near the top
    lw = h * 0.045
    for i, frac in enumerate((0.50, 0.66)):
        ly = y0 + h * (0.20 + i * 0.12)
        d.rounded_rectangle([x0 + w * 0.14, ly, x0 + w * (0.14 + frac), ly + lw], radius=lw / 2, fill=ink or LINE + (255,))
    # "SPDF" band
    band_y0, band_y1 = y0 + h * 0.50, y0 + h * 0.80
    if mono:
        f = font_fit("SPDF", w * 0.80)
        tb = d.textbbox((0, 0), "SPDF", font=f)
        tx = cx - (tb[2] + tb[0]) / 2
        ty = (band_y0 + band_y1) / 2 - (tb[3] + tb[1]) / 2
        tmask = Image.new("L", (S, S), 0)
        ImageDraw.Draw(tmask).text((tx, ty), "SPDF", font=f, fill=255)
        layer.paste((0, 0, 0, 0), (0, 0), tmask)
    else:
        d.rounded_rectangle([x0 + w * 0.08, band_y0, x1 - w * 0.08, band_y1], radius=h * 0.04, fill=BLUE + (255,))
        f = font_fit("SPDF", (w * 0.84) * 0.86)
        tb = d.textbbox((0, 0), "SPDF", font=f)
        tx = cx - (tb[2] + tb[0]) / 2
        ty = (band_y0 + band_y1) / 2 - (tb[3] + tb[1]) / 2
        d.text((tx, ty), "SPDF", font=f, fill=(255, 255, 255, 255))
    return layer


def shadow_of(layer, blur, alpha=70, dy=0):
    a = layer.getchannel("A").point(lambda v: v * alpha // 255)
    sh = Image.new("RGBA", layer.size, (15, 23, 42, 0))
    sh.putalpha(a)
    sh = sh.filter(ImageFilter.GaussianBlur(blur))
    out = Image.new("RGBA", layer.size, (0, 0, 0, 0))
    out.paste(sh, (0, int(dy)), sh)
    return out


def gradient(w, h, top, bottom):
    g = Image.new("RGBA", (w, h))
    px = g.load()
    for y in range(h):
        t = y / max(1, h - 1)
        c = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3)) + (255,)
        for x in range(w):
            px[x, y] = c
    return g


def full_icon(size, shape="square", h_frac=0.62):
    """A finished icon: blue background (square, rounded or circle) with the document on it."""
    S = size * SS
    bg = gradient(S, S, (59, 130, 246), BLUE_DARK) if size >= 128 else Image.new("RGBA", (S, S), BLUE + (255,))
    doc = doc_layer(size, h_frac)
    img = Image.alpha_composite(bg, shadow_of(doc, S * 0.02, 90, S * 0.012))
    img = Image.alpha_composite(img, doc)
    if shape != "square":
        m = Image.new("L", (S, S), 0)
        md = ImageDraw.Draw(m)
        if shape == "circle":
            md.ellipse([0, 0, S - 1, S - 1], fill=255)
        else:
            md.rounded_rectangle([0, 0, S - 1, S - 1], radius=S * 0.18, fill=255)
        img.putalpha(m)
    return img.resize((size, size), Image.LANCZOS)


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, optimize=True)
    print("wrote", os.path.relpath(path, ROOT))


def main():
    dens = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
    for name, k in dens.items():
        d = os.path.join(RES, "mipmap-" + name)
        save(full_icon(int(48 * k), "rounded", 0.66), os.path.join(d, "ic_launcher.png"))
        save(full_icon(int(48 * k), "circle", 0.60), os.path.join(d, "ic_launcher_round.png"))
        fg = int(108 * k)
        # adaptive foreground: the document fits the 66dp safe circle of the 108dp canvas
        lay = doc_layer(fg, 0.47)
        lay = Image.alpha_composite(shadow_of(lay, fg * SS * 0.012, 80, fg * SS * 0.008), lay)
        save(lay.resize((fg, fg), Image.LANCZOS), os.path.join(d, "ic_launcher_foreground.png"))
        save(doc_layer(fg, 0.47, mono=True).resize((fg, fg), Image.LANCZOS), os.path.join(d, "ic_launcher_monochrome.png"))

    # Google Play: 512 x 512 icon (Play rounds the corners itself) and the 1024 x 500 feature graphic
    save(full_icon(512, "square", 0.62).convert("RGB"), os.path.join(OUT, "icon-512.png"))

    W, H = 1024, 500
    fg = gradient(W * 2, H * 2, NAVY, BLUE)
    d = ImageDraw.Draw(fg)
    # soft circles for depth
    deco = Image.new("RGBA", fg.size, (0, 0, 0, 0))
    dd = ImageDraw.Draw(deco)
    dd.ellipse([1500, -300, 2400, 600], fill=(255, 255, 255, 18))
    dd.ellipse([1700, 600, 2300, 1200], fill=(255, 255, 255, 12))
    fg = Image.alpha_composite(fg, deco)
    ic = full_icon(320, "rounded", 0.64).resize((640, 640), Image.LANCZOS)
    ix, iy = 150, (H * 2 - 640) // 2
    shadow = Image.new("RGBA", fg.size, (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle([ix, iy + 24, ix + 640, iy + 664], radius=115, fill=(10, 20, 60, 120))
    fg = Image.alpha_composite(fg, shadow.filter(ImageFilter.GaussianBlur(30)))
    fg.paste(ic, (ix, iy), ic)
    d = ImageDraw.Draw(fg)
    tx = ix + 640 + 110
    f1 = ImageFont.truetype(FONT, 176)
    f2 = ImageFont.truetype(FONT2, 76)
    d.text((tx, 330), "SPDF Reader", font=f1, fill=(255, 255, 255))
    d.text((tx + 6, 570), "Open SpaceBook files offline", font=f2, fill=(219, 234, 254))
    save(fg.resize((W, H), Image.LANCZOS).convert("RGB"), os.path.join(OUT, "feature-1024x500.png"))


if __name__ == "__main__":
    main()
