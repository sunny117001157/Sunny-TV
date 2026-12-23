# -*- coding: utf-8 -*-
"""把选定的图标（design/source_icon.jpg）加工成各尺寸图标、启动页标志和电视横幅。"""
import os

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = r"E:\工作\claw\DSH\YangguangTV"
RES = os.path.join(ROOT, "app", "src", "main", "res")
SRC = os.path.join(ROOT, "design", "source_icon.jpg")


def font(size):
    for p in (r"C:\Windows\Fonts\msyhbd.ttc", r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"):
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()


def rounded(im, radius_ratio=0.225):
    w, h = im.size
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, w - 1, h - 1], radius=int(w * radius_ratio), fill=255)
    out = im.convert("RGBA")
    out.putalpha(mask)
    return out


def make_banner(icon_master):
    """320x180 电视横幅，4 倍超采样。"""
    S = 4
    w, h = 320 * S, 180 * S
    # 深色渐变底
    bg = Image.new("RGB", (w, h))
    px = bg.load()
    for y in range(h):
        t = y / (h - 1)
        r = int(13 + (20 - 13) * t)
        g = int(18 + (16 - 18) * t)
        b = int(32 + (22 - 32) * t)
        for x in range(w):
            # 右侧一点暖色光晕
            dx = max(0.0, (x / w - 0.55) / 0.45)
            dy = max(0.0, (y / h - 0.35) / 0.65)
            glow = max(0.0, 1.0 - (dx * dx + dy * dy) ** 0.5)
            px[x, y] = (min(255, r + int(70 * glow * glow)), min(255, g + int(38 * glow * glow)), min(255, b + int(8 * glow * glow)))
    img = bg.convert("RGBA")

    # 左侧图标
    size = int(h * 0.70)
    icon = rounded(icon_master.resize((size, size), Image.LANCZOS)).resize((size, size), Image.LANCZOS)
    icon_cx = int(w * 0.175)
    # 图标周围柔光
    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse([icon_cx - size * 0.55, h * 0.5 - size * 0.5, icon_cx + size * 0.55, h * 0.5 + size * 0.55], fill=(255, 140, 20, 70))
    glow = glow.filter(ImageFilter.GaussianBlur(int(h * 0.08)))
    img = Image.alpha_composite(img, glow)
    img.alpha_composite(icon, (icon_cx - size // 2, int(h * 0.5 - size / 2)))

    d = ImageDraw.Draw(img)
    f1 = font(int(h * 0.235))
    d.text((int(w * 0.355), int(h * 0.185)), "阳光TV", font=f1, fill=(255, 255, 255, 255))
    f2 = font(int(h * 0.062))
    d.text((int(w * 0.365), int(h * 0.60)), "SUNNY TV · 电视 / 手机", font=f2, fill=(255, 200, 87, 255))
    return img.resize((320, 180), Image.LANCZOS).convert("RGB")


def main():
    src = Image.open(SRC).convert("RGB")
    print("source", src.size)
    master = src.resize((1024, 1024), Image.LANCZOS)

    # 各密度图标（圆角方形）
    for folder, size in (("drawable-hdpi", 72), ("drawable-xhdpi", 96), ("drawable-xxhdpi", 144), ("drawable-xxxhdpi", 192)):
        icon = rounded(src.resize((size * 4, size * 4), Image.LANCZOS)).resize((size, size), Image.LANCZOS)
        icon.save(os.path.join(RES, folder, "app_icon.png"))

    # 圆形图标
    rnd = src.resize((512, 512), Image.LANCZOS).convert("RGBA")
    m = Image.new("L", (512, 512), 0)
    ImageDraw.Draw(m).ellipse([0, 0, 511, 511], fill=255)
    rnd.putalpha(m)
    rnd.save(os.path.join(RES, "drawable", "app_icon_round.png"))

    # 启动页 / 关于页标志（透明底圆角图标）
    rounded(src.resize((768, 768), Image.LANCZOS)).resize((192, 192), Image.LANCZOS).save(os.path.join(RES, "drawable", "logo_sun.png"))

    # 新增 drawable/app_icon.png（部分场景直接引用 drawable 资源时也有图）
    rounded(src.resize((512, 512), Image.LANCZOS)).save(os.path.join(RES, "drawable", "app_icon.png"))

    # 电视横幅
    make_banner(master).save(os.path.join(RES, "drawable", "app_banner.png"))

    # 设计稿留档
    rounded(src.resize((512, 512), Image.LANCZOS)).save(os.path.join(ROOT, "design", "chosen_icon.png"))
    print("icons + banner updated")


if __name__ == "__main__":
    main()
