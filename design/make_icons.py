# -*- coding: utf-8 -*-
"""阳光TV 图标设计稿生成器：每个方案输出 icon（圆角方形）、banner（电视横幅）、logo（透明底标）。"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "options")
os.makedirs(OUT, exist_ok=True)
S = 4  # 超采样倍数

WHITE = (255, 255, 255, 255)
AMBER = (255, 179, 0)
ORANGE = (245, 124, 0)
DEEP = (230, 81, 0)


def font(size):
    for p in (r"C:\Windows\Fonts\msyhbd.ttc", r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"):
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()


def vgrad(w, h, stops):
    ys = np.linspace(0, 1, h)
    arr = np.zeros((h, 3), np.float32)
    for i in range(len(stops) - 1):
        p0, c0 = stops[i]
        p1, c1 = stops[i + 1]
        m = (ys >= p0) & (ys <= p1)
        t = ((ys[m] - p0) / max(p1 - p0, 1e-6))[:, None]
        arr[m] = np.array(c0, np.float32) * (1 - t) + np.array(c1, np.float32) * t
    return np.repeat(arr[:, None, :], w, axis=1)


def dgrad(w, h, c1, c2):
    y, x = np.mgrid[0:h, 0:w].astype(np.float32)
    t = ((x / max(w - 1, 1)) + (y / max(h - 1, 1))) / 2
    return np.array(c1, np.float32)[None, None, :] * (1 - t[..., None]) + np.array(c2, np.float32)[None, None, :] * t[..., None]


def radial(w, h, cx, cy, r, inner, outer):
    y, x = np.mgrid[0:h, 0:w].astype(np.float32)
    d = np.sqrt((x - cx) ** 2 + (y - cy) ** 2) / r
    t = np.clip(d, 0, 1)[..., None]
    return np.array(inner, np.float32)[None, None, :] * (1 - t) + np.array(outer, np.float32)[None, None, :] * t


def to_img(arr):
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8)).convert("RGBA")


def play_pts(cx, cy, s):
    return [(cx - 0.38 * s, cy - 0.62 * s), (cx - 0.38 * s, cy + 0.62 * s), (cx + 0.66 * s, cy)]


def rounded_poly_mask(size, pts, radius):
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).polygon(pts, fill=255)
    m = m.filter(ImageFilter.GaussianBlur(radius))
    return m.point(lambda v: 255 if v >= 128 else 0)


def rays(d, cx, cy, r_in, r_out, width, color, n=8, offset=-90):
    for i in range(n):
        a = math.radians(offset + i * 360 / n)
        x1, y1 = cx + math.cos(a) * r_in, cy + math.sin(a) * r_in
        x2, y2 = cx + math.cos(a) * r_out, cy + math.sin(a) * r_out
        d.line([(x1, y1), (x2, y2)], fill=color, width=int(width))
        rr = width / 2
        for (x, y) in ((x1, y1), (x2, y2)):
            d.ellipse([x - rr, y - rr, x + rr, y + rr], fill=color)


def cut(layer, mask):
    """在图层上按 mask 挖洞（透明）。"""
    layer.paste(Image.new("RGBA", layer.size, (0, 0, 0, 0)), (0, 0), mask)
    return layer


# ---------------- 方案 A：经典暖阳 ----------------
def bg_a(w, h):
    return to_img(dgrad(w, h, (255, 193, 7), (244, 81, 30)))


def mark_a(u):
    layer = Image.new("RGBA", (u, u), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    c, r = u / 2, u * 0.293
    rays(d, c, c, r * 1.42, r * 1.95, r * 0.26, WHITE)
    d.ellipse([c - r, c - r, c + r, c + r], fill=WHITE)
    return cut(layer, rounded_poly_mask((u, u), play_pts(c, c, r), u * 0.02))


# ---------------- 方案 B：半日地平线（扁平） ----------------
def bg_b(w, h):
    return to_img(vgrad(w, h, [(0, (255, 167, 38)), (1, (255, 112, 67))]))


def mark_b(u):
    layer = Image.new("RGBA", (u, u), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    cx, cy, r = u / 2, u * 0.52, u * 0.27
    d.pieslice([cx - r, cy - r, cx + r, cy + r], 180, 360, fill=WHITE)
    for yy, half in ((cy + r * 0.24, r * 1.55), (cy + r * 0.60, r * 1.15), (cy + r * 0.96, r * 0.75)):
        t = r * 0.085
        d.rounded_rectangle([cx - half, yy - t, cx + half, yy + t], radius=t, fill=WHITE)
    return cut(layer, rounded_poly_mask((u, u), play_pts(cx + r * 0.03, cy - r * 0.44, r * 0.40), u * 0.012))


# ---------------- 方案 C：深色霓虹 ----------------
def bg_c(w, h):
    return to_img(radial(w, h, w / 2, h / 2, max(w, h) * 0.75, (18, 27, 54), (5, 7, 13)))


def mark_c(u):
    c, r, rw = u / 2, u * 0.225, u * 0.055
    glow = Image.new("RGBA", (u, u), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([c - r, c - r, c + r, c + r], outline=(255, 160, 0, 255), width=int(rw))
    rays(gd, c, c, r * 1.36, r * 1.72, rw * 0.9, (255, 170, 0, 255))
    glow = glow.filter(ImageFilter.GaussianBlur(u * 0.045))
    glow.putalpha(glow.getchannel("A").point(lambda v: int(v * 0.6)))
    ring = Image.new("L", (u, u), 0)
    ImageDraw.Draw(ring).ellipse([c - r, c - r, c + r, c + r], outline=255, width=int(rw))
    rr = Image.new("L", (u, u), 0)
    rays(ImageDraw.Draw(rr), c, c, r * 1.36, r * 1.72, rw * 0.9, 255)
    grad = to_img(dgrad(u, u, (255, 213, 79), (255, 87, 34)))
    layer = Image.new("RGBA", (u, u), (0, 0, 0, 0))
    layer.paste(grad, (0, 0), ring)
    layer.paste(grad, (0, 0), rr)
    layer = Image.alpha_composite(glow, layer)
    layer.paste(Image.new("RGBA", (u, u), WHITE), (0, 0), rounded_poly_mask((u, u), play_pts(c, c, r * 0.62), u * 0.014))
    return layer


# ---------------- 方案 D：日出天空 ----------------
def bg_d(w, h):
    stops = [(0.0, (26, 35, 126)), (0.34, (123, 31, 162)), (0.60, (230, 81, 0)), (0.80, (255, 179, 0)), (1.0, (255, 213, 79))]
    base = to_img(vgrad(w, h, stops))
    hills = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    hd = ImageDraw.Draw(hills)
    hd.ellipse([-w * 0.35, h * 0.80, w * 0.55, h * 1.45], fill=(13, 15, 26, 255))
    hd.ellipse([w * 0.30, h * 0.86, w * 1.35, h * 1.55], fill=(22, 18, 36, 255))
    hd.rectangle([0, h * 0.94, w, h], fill=(13, 15, 26, 255))
    return Image.alpha_composite(base, hills)


def mark_d(u):
    c, r = u / 2, u * 0.27
    glow = Image.new("RGBA", (u, u), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse([c - r * 1.5, c - r * 1.5, c + r * 1.5, c + r * 1.5], fill=(255, 236, 179, 95))
    glow = glow.filter(ImageFilter.GaussianBlur(u * 0.055))
    sun = to_img(vgrad(u, u, [(0, (255, 252, 235)), (1, (255, 202, 40))]))
    mask = Image.new("L", (u, u), 0)
    ImageDraw.Draw(mask).ellipse([c - r, c - r, c + r, c + r], fill=255)
    layer = Image.new("RGBA", (u, u), (0, 0, 0, 0))
    layer.paste(sun, (0, 0), mask)
    layer = Image.alpha_composite(glow, layer)
    layer.paste(Image.new("RGBA", (u, u), DEEP + (255,)), (0, 0), rounded_poly_mask((u, u), play_pts(c, c, r * 0.55), u * 0.014))
    return layer


# ---------------- 方案 E：玻璃光晕 ----------------
def bg_e(w, h):
    base = to_img(dgrad(w, h, (255, 202, 40), (245, 124, 0)))
    deco = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    dd = ImageDraw.Draw(deco)
    dd.ellipse([w * 0.04, -h * 0.06, w * 0.60, h * 0.56], fill=(255, 255, 255, 28))
    dd.ellipse([w * 0.55, h * 0.60, w * 1.02, h * 1.07], fill=(255, 255, 255, 22))
    return Image.alpha_composite(base, deco)


def mark_e(u):
    c, r = u / 2, u * 0.30
    shadow = Image.new("RGBA", (u, u), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).ellipse([c - r, c - r + u * 0.035, c + r, c + r + u * 0.035], fill=(120, 50, 0, 115))
    shadow = shadow.filter(ImageFilter.GaussianBlur(u * 0.03))
    orb = to_img(radial(u, u, c - r * 0.35, c - r * 0.40, r * 1.5, (255, 255, 255), (255, 183, 77)))
    mask = Image.new("L", (u, u), 0)
    ImageDraw.Draw(mask).ellipse([c - r, c - r, c + r, c + r], fill=255)
    layer = Image.new("RGBA", (u, u), (0, 0, 0, 0))
    layer.paste(orb, (0, 0), mask)
    hl = Image.new("RGBA", (u, u), (0, 0, 0, 0))
    ImageDraw.Draw(hl).ellipse([c - r * 0.78, c - r * 0.86, c + r * 0.78, c + r * 0.10], fill=(255, 255, 255, 72))
    hl = hl.filter(ImageFilter.GaussianBlur(u * 0.012))
    hl.putalpha(Image.composite(hl.getchannel("A"), Image.new("L", (u, u), 0), mask))
    layer = Image.alpha_composite(layer, hl)
    tri = rounded_poly_mask((u, u), play_pts(c + r * 0.03, c, r * 0.60), u * 0.016)
    sh = Image.new("RGBA", (u, u), (0, 0, 0, 0))
    sh.paste(Image.new("RGBA", (u, u), (160, 70, 0, 120)), (int(u * 0.012), int(u * 0.018)), tri)
    sh = sh.filter(ImageFilter.GaussianBlur(u * 0.012))
    layer = Image.alpha_composite(shadow, Image.alpha_composite(layer, sh))
    layer.paste(Image.new("RGBA", (u, u), WHITE), (0, 0), tri)
    return layer


# ---------------- 方案 F：汉字“阳” ----------------
def bg_f(w, h):
    return to_img(dgrad(w, h, (255, 138, 0), (216, 67, 21)))


def mark_f(u):
    layer = Image.new("RGBA", (u, u), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    f = font(int(u * 0.50))
    bbox = d.textbbox((0, 0), "阳", font=f)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    d.text(((u - tw) / 2 - bbox[0], (u - th) / 2 - bbox[1] - u * 0.03), "阳", font=f, fill=WHITE)
    bx, by, br = u * 0.735, u * 0.735, u * 0.125
    d.ellipse([bx - br * 1.16, by - br * 1.16, bx + br * 1.16, by + br * 1.16], fill=(226, 78, 12, 255))
    d.ellipse([bx - br, by - br, bx + br, by + br], fill=WHITE)
    layer.paste(Image.new("RGBA", (u, u), DEEP + (255,)), (0, 0), rounded_poly_mask((u, u), play_pts(bx + br * 0.04, by, br * 0.56), u * 0.008))
    return layer


CONCEPTS = [
    ("A", "经典暖阳", bg_a, mark_a, (255, 255, 255, 255), (255, 243, 224, 255)),
    ("B", "半日地平线", bg_b, mark_b, (255, 255, 255, 255), (255, 243, 224, 255)),
    ("C", "深色霓虹", bg_c, mark_c, (255, 255, 255, 255), (255, 213, 79, 255)),
    ("D", "日出天空", bg_d, mark_d, (255, 255, 255, 255), (255, 248, 225, 255)),
    ("E", "玻璃光晕", bg_e, mark_e, (255, 255, 255, 255), (255, 248, 225, 255)),
    ("F", "汉字“阳”", bg_f, mark_f, (255, 255, 255, 255), (255, 236, 179, 255)),
]


def rounded_mask(size, radius):
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size[0] - 1, size[1] - 1], radius=radius, fill=255)
    return m


def make_icon(bg, mark):
    w = 512 * S
    img = bg(w, w)
    img.alpha_composite(mark(w))
    icon = img.resize((512, 512), Image.LANCZOS)
    icon.putalpha(rounded_mask((512, 512), 112))
    return icon


def make_banner(bg, mark, title_color, sub_color):
    wb, hb = 320 * S, 180 * S
    img = bg(wb, hb)
    m = mark(int(hb * 0.66))
    img.alpha_composite(m, (int(hb * 0.40 - m.size[0] / 2), int(hb / 2 - m.size[1] / 2)))
    d = ImageDraw.Draw(img)
    f1 = font(int(hb * 0.33))
    d.text((hb * 0.78, hb * 0.22), "阳光TV", font=f1, fill=title_color)
    f2 = font(int(hb * 0.085))
    d.text((hb * 0.80, hb * 0.66), "SUNNY TV  ·  电视 / 手机", font=f2, fill=sub_color)
    return img.resize((320, 180), Image.LANCZOS)


def make_logo(mark):
    u = 192 * S
    return mark(u).resize((192, 192), Image.LANCZOS)


def label(draw, xy, text, size, fill):
    draw.text(xy, text, font=font(size), fill=fill)


def main():
    icons, banners = [], []
    for key, name, bg, mark, tc, sc in CONCEPTS:
        icon = make_icon(bg, mark)
        banner = make_banner(bg, mark, tc, sc)
        logo = make_logo(mark)
        icon.save(os.path.join(OUT, "icon_%s.png" % key))
        banner.save(os.path.join(OUT, "banner_%s.png" % key))
        logo.save(os.path.join(OUT, "logo_%s.png" % key))
        icons.append((key, name, icon))
        banners.append((key, name, banner))
        print("generated", key, name)

    # 图标总览
    cell, pad, lab = 256, 36, 56
    cols = 3
    rows = 2
    sw = cols * cell + (cols + 1) * pad
    sh = rows * (cell + lab) + (rows + 1) * pad + 70
    sheet = Image.new("RGBA", (sw, sh), (18, 21, 28, 255))
    d = ImageDraw.Draw(sheet)
    label(d, (pad, 18), "阳光TV 图标方案", 30, (255, 255, 255, 255))
    for i, (key, name, icon) in enumerate(icons):
        x = pad + (i % cols) * (cell + pad)
        y = 70 + pad + (i // cols) * (cell + lab + pad)
        sheet.alpha_composite(icon.resize((cell, cell), Image.LANCZOS), (x, y))
        tw = d.textlength("%s  %s" % (key, name), font=font(24))
        label(d, (x + (cell - tw) / 2, y + cell + 10), "%s  %s" % (key, name), 24, (255, 213, 79, 255))
    sheet.save(os.path.join(OUT, "_icons_sheet.png"))

    # 横幅总览
    bw, bh = 320, 180
    cols = 2
    rows = 3
    pad2, lab2 = 30, 40
    sw2 = cols * bw + (cols + 1) * pad2
    sh2 = rows * (bh + lab2) + (rows + 1) * pad2 + 70
    sheet2 = Image.new("RGBA", (sw2, sh2), (18, 21, 28, 255))
    d2 = ImageDraw.Draw(sheet2)
    label(d2, (pad2, 18), "阳光TV 电视横幅方案", 30, (255, 255, 255, 255))
    for i, (key, name, banner) in enumerate(banners):
        x = pad2 + (i % cols) * (bw + pad2)
        y = 70 + pad2 + (i // cols) * (bh + lab2 + pad2)
        sheet2.alpha_composite(banner.convert("RGBA"), (x, y))
        label(d2, (x, y + bh + 6), "%s  %s" % (key, name), 22, (255, 213, 79, 255))
    sheet2.save(os.path.join(OUT, "_banners_sheet.png"))
    print("sheets saved to", OUT)


if __name__ == "__main__":
    main()
