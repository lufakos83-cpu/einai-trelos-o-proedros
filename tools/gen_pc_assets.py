"""Εικονογραφήσεις και μουσική για την έκδοση PC (δικά μας, χωρίς τρίτες άδειες)."""
import math, os, random, wave
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.join(os.path.dirname(__file__), "..")
IMG = os.path.join(ROOT, "assets", "img"); SFX = os.path.join(ROOT, "assets", "sfx")
F_BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
SS = 2  # υπερδειγματοληψία για ομαλές γραμμές
W, H = 1600 * SS, 900 * SS
BLUE = (42, 91, 215); RED = (200, 16, 46); GOLD = (242, 194, 0); NAVY = (15, 24, 48)

def grad(w, h, top, bot):
    a = np.linspace(0, 1, h)[:, None, None]
    arr = np.array(top)[None, None, :] * (1 - a) + np.array(bot)[None, None, :] * a
    return Image.fromarray(np.repeat(arr, w, axis=1).astype(np.uint8), "RGB").convert("RGBA")

def finish(im, name, size=(1600, 900)):
    im.convert("RGB").resize(size, Image.LANCZOS).save(os.path.join(IMG, name), optimize=True)

def soft_shadow(base, box, radius=30, off=(0, 18), alpha=110):
    sh = Image.new("RGBA", base.size, (0, 0, 0, 0)); d = ImageDraw.Draw(sh)
    x0, y0, x1, y1 = box
    d.rounded_rectangle((x0 + off[0], y0 + off[1], x1 + off[0], y1 + off[1]), 20, fill=(0, 0, 0, alpha))
    base.alpha_composite(sh.filter(ImageFilter.GaussianBlur(radius)))

def sky(w, h, evening=True):
    return grad(w, h, (38, 52, 110), (240, 150, 90)) if evening else grad(w, h, (110, 170, 235), (205, 230, 250))

def fields(d, w, y0, h, rng):
    # λωρίδες χωραφιών του κάμπου
    cols = [(120, 150, 60), (150, 170, 70), (170, 150, 80), (110, 140, 55), (190, 170, 90)]
    y = y0
    while y < y0 + h:
        hh = rng.randint(30, 70) * SS
        d.rectangle((0, y, w, y + hh), fill=cols[rng.randrange(len(cols))])
        y += hh
    for _ in range(40):
        x = rng.randrange(w); yy = rng.randrange(y0, y0 + h)
        d.ellipse((x, yy, x + 14 * SS, yy + 8 * SS), fill=(250, 250, 245))  # βαμβάκια

def tractor(d, x, y, s, col=(200, 40, 40)):
    d.rectangle((x, y - 30 * s, x + 60 * s, y), fill=col)
    d.rectangle((x + 34 * s, y - 60 * s, x + 60 * s, y - 30 * s), fill=col)
    d.rectangle((x + 38 * s, y - 55 * s, x + 56 * s, y - 36 * s), fill=(170, 210, 240))
    d.ellipse((x + 30 * s, y - 20 * s, x + 66 * s, y + 16 * s), fill=(30, 30, 30)); d.ellipse((x + 40 * s, y - 10 * s, x + 56 * s, y + 6 * s), fill=(120, 120, 120))
    d.ellipse((x - 6 * s, y - 8 * s, x + 18 * s, y + 16 * s), fill=(30, 30, 30))

# ---------------- Γραφείο προέδρου ----------------
def office():
    rng = random.Random(2)
    im = grad(W, H, (92, 62, 48), (60, 40, 32))
    d = ImageDraw.Draw(im)
    # ταπετσαρία με ρίγες
    for x in range(0, W, 46 * SS):
        d.rectangle((x, 0, x + 6 * SS, H), fill=(102, 70, 54))
    # παράθυρο στον κάμπο
    wx0, wy0, wx1, wy1 = 980 * SS, 90 * SS, 1480 * SS, 470 * SS
    win = sky(wx1 - wx0, wy1 - wy0, evening=True)
    wd = ImageDraw.Draw(win)
    fields(wd, wx1 - wx0, int((wy1 - wy0) * 0.55), int((wy1 - wy0) * 0.45), rng)
    wd.ellipse((330 * SS, 60 * SS, 400 * SS, 130 * SS), fill=(255, 220, 150))
    tractor(wd, 120 * SS, int((wy1 - wy0) * 0.78), SS)
    # προβολείς του γηπέδου στο βάθος
    for px in (40 * SS, 440 * SS):
        wd.rectangle((px, 70 * SS, px + 6 * SS, 210 * SS), fill=(60, 60, 70))
        wd.rectangle((px - 18 * SS, 60 * SS, px + 24 * SS, 80 * SS), fill=(250, 250, 220))
    im.paste(win, (wx0, wy0))
    d.rectangle((wx0 - 14 * SS, wy0 - 14 * SS, wx1 + 14 * SS, wy1 + 14 * SS), outline=(240, 235, 225), width=14 * SS)
    d.line((wx0 + (wx1 - wx0) // 2, wy0, wx0 + (wx1 - wx0) // 2, wy1), fill=(240, 235, 225), width=10 * SS)
    d.line((wx0, wy0 + (wy1 - wy0) // 2, wx1, wy0 + (wy1 - wy0) // 2), fill=(240, 235, 225), width=10 * SS)
    # κουρτίνες κυανέρυθρες
    for i, x in enumerate((wx0 - 90 * SS, wx1 + 10 * SS)):
        for k in range(4):
            d.rectangle((x + k * 20 * SS, 60 * SS, x + (k + 1) * 20 * SS, 520 * SS), fill=BLUE if k % 2 == 0 else RED)
    # σήμα σε κάδρο
    badge = Image.open(os.path.join(IMG, "badge.png")).convert("RGBA").resize((300 * SS, 300 * SS), Image.LANCZOS)
    soft_shadow(im, (300 * SS, 90 * SS, 640 * SS, 430 * SS), 24)
    d.rectangle((300 * SS, 90 * SS, 640 * SS, 430 * SS), fill=(70, 45, 28)); d.rectangle((318 * SS, 108 * SS, 622 * SS, 412 * SS), fill=(235, 228, 210))
    im.alpha_composite(badge, (320 * SS, 110 * SS))
    # ράφι με κύπελλα
    d.rectangle((60 * SS, 470 * SS, 260 * SS, 486 * SS), fill=(70, 45, 28))
    for i, x in enumerate((80, 150, 205)):
        cx = x * SS; base = 470 * SS; hgt = (70 + i * 10) * SS
        d.polygon([(cx, base - hgt), (cx + 40 * SS, base - hgt), (cx + 30 * SS, base - hgt + 50 * SS), (cx + 10 * SS, base - hgt + 50 * SS)], fill=GOLD)
        d.rectangle((cx + 16 * SS, base - hgt + 50 * SS, cx + 24 * SS, base - 14 * SS), fill=GOLD)
        d.rectangle((cx + 6 * SS, base - 14 * SS, cx + 34 * SS, base), fill=(180, 140, 20))
    # ρολόι
    d.ellipse((760 * SS, 110 * SS, 880 * SS, 230 * SS), fill=(245, 240, 230), outline=(60, 40, 30), width=6 * SS)
    d.line((820 * SS, 170 * SS, 820 * SS, 130 * SS), fill=(30, 30, 30), width=6 * SS); d.line((820 * SS, 170 * SS, 850 * SS, 180 * SS), fill=(30, 30, 30), width=5 * SS)
    # γραφείο
    soft_shadow(im, (0, 600 * SS, W, H), 40, (0, -10))
    desk = grad(W, H - 640 * SS, (120, 74, 42), (80, 48, 28))
    im.alpha_composite(desk, (0, 640 * SS))
    d.rectangle((0, 630 * SS, W, 650 * SS), fill=(140, 90, 52))
    # τηλέφωνο
    d.rounded_rectangle((180 * SS, 690 * SS, 360 * SS, 780 * SS), 18 * SS, fill=(25, 25, 28))
    d.rounded_rectangle((170 * SS, 668 * SS, 370 * SS, 700 * SS), 14 * SS, fill=(40, 40, 44))
    for r in range(3):
        for k in range(3):
            d.ellipse((215 * SS + k * 40 * SS, 712 * SS + r * 20 * SS, 230 * SS + k * 40 * SS, 724 * SS + r * 20 * SS), fill=(200, 200, 200))
    # στοίβα φακέλων και σακούλα σούπερ μάρκετ
    for k in range(5):
        d.rectangle((520 * SS + k * 6 * SS, 720 * SS - k * 10 * SS, 700 * SS + k * 6 * SS, 800 * SS - k * 10 * SS), fill=(235, 215, 160), outline=(180, 160, 110), width=2 * SS)
    d.polygon([(1250 * SS, 820 * SS), (1430 * SS, 820 * SS), (1410 * SS, 650 * SS), (1270 * SS, 650 * SS)], fill=(245, 245, 245))
    d.arc((1300 * SS, 600 * SS, 1380 * SS, 680 * SS), 180, 360, fill=(220, 220, 220), width=8 * SS)
    d.text((1290 * SS, 700 * SS), "€€€", font=ImageFont.truetype(F_BOLD, 50 * SS), fill=(40, 140, 60))
    # κομπολόι
    for k in range(16):
        ang = k / 16 * math.tau
        d.ellipse((900 * SS + 50 * SS * math.cos(ang) - 8 * SS, 760 * SS + 26 * SS * math.sin(ang) - 8 * SS, 900 * SS + 50 * SS * math.cos(ang) + 8 * SS, 760 * SS + 26 * SS * math.sin(ang) + 8 * SS), fill=(200, 120, 30))
    finish(im, "office.png")

# ---------------- Γήπεδο σε 5 επίπεδα ----------------
def stadium(level):
    rng = random.Random(10 + level)
    night = level >= 2
    im = grad(W, H, (16, 22, 52), (60, 40, 70)) if night else sky(W, H, True)
    d = ImageDraw.Draw(im)
    if night:
        for _ in range(160):
            x, y = rng.randrange(W), rng.randrange(int(H * 0.4)); d.point((x, y), fill=(255, 255, 255))
    horizon = int(H * 0.42)
    fields(d, W, horizon, int(H * 0.08), rng)
    # αγωνιστικός χώρος σε προοπτική
    top_y = int(H * 0.5); bot_y = H
    pts = [(int(W * 0.2), top_y), (int(W * 0.8), top_y), (W + 200 * SS, bot_y), (-200 * SS, bot_y)]
    if level == 0:
        d.polygon(pts, fill=(170, 150, 120))
        for _ in range(4000):
            x = rng.randrange(W); y = rng.randrange(top_y, H); g = rng.randrange(120, 200)
            d.point((x, y), fill=(g, g - 15, g - 40))
    else:
        d.polygon(pts, fill=(52, 140, 60))
        for k in range(10):
            t0 = k / 10; t1 = (k + 1) / 10
            def lerp(a, b, t): return a + (b - a) * t
            if k % 2 == 0:
                y0 = lerp(top_y, bot_y, t0 ** 1.4); y1 = lerp(top_y, bot_y, t1 ** 1.4)
                x0a = lerp(W * 0.2, -200 * SS, (y0 - top_y) / (bot_y - top_y)); x0b = lerp(W * 0.8, W + 200 * SS, (y0 - top_y) / (bot_y - top_y))
                x1a = lerp(W * 0.2, -200 * SS, (y1 - top_y) / (bot_y - top_y)); x1b = lerp(W * 0.8, W + 200 * SS, (y1 - top_y) / (bot_y - top_y))
                d.polygon([(x0a, y0), (x0b, y0), (x1b, y1), (x1a, y1)], fill=(62, 155, 70))
    lc = (240, 240, 240)
    d.line(pts + [pts[0]], fill=lc, width=5 * SS)
    d.line((W // 2, top_y, W // 2, bot_y), fill=lc, width=4 * SS)
    d.ellipse((W // 2 - 220 * SS, int(H * 0.68), W // 2 + 220 * SS, int(H * 0.86)), outline=lc, width=4 * SS)
    # κερκίδα πίσω
    sy0 = int(H * 0.5)
    stand_h = [40, 110, 190, 230, 300][level] * SS
    if level == 0:
        for k in range(3):
            d.rectangle((int(W * 0.3), sy0 - (k + 1) * 14 * SS, int(W * 0.7), sy0 - k * 14 * SS - 4 * SS), fill=(130, 90, 50))
        d.line((0, sy0 - 6 * SS, W, sy0 - 6 * SS), fill=(110, 110, 110), width=3 * SS)
        for x in range(0, W, 30 * SS): d.line((x, sy0 - 40 * SS, x, sy0), fill=(110, 110, 110), width=2 * SS)
        tractor(d, int(W * 0.8), sy0 - 6 * SS, SS * 2)
    else:
        x0, x1 = int(W * (0.12 if level >= 3 else 0.22)), int(W * (0.88 if level >= 3 else 0.78))
        if level >= 4: x0, x1 = -40 * SS, W + 40 * SS
        d.rectangle((x0, sy0 - stand_h, x1, sy0), fill=(70, 74, 86))
        rows = stand_h // (14 * SS)
        for r in range(rows):
            y = sy0 - r * 14 * SS - 10 * SS
            for x in range(x0 + 6 * SS, x1 - 6 * SS, 12 * SS):
                if level >= 2:
                    col = BLUE if ((x // (12 * SS)) // 6 + r // 3) % 2 == 0 else RED
                else:
                    col = (150, 150, 155)
                if rng.random() < 0.55: col = (rng.randrange(150, 255), rng.randrange(80, 200), rng.randrange(60, 160))  # κόσμος
                d.rectangle((x, y, x + 8 * SS, y + 8 * SS), fill=col)
        if level >= 3:
            d.polygon([(x0 - 30 * SS, sy0 - stand_h - 30 * SS), (x1 + 30 * SS, sy0 - stand_h - 30 * SS), (x1, sy0 - stand_h), (x0, sy0 - stand_h)], fill=(200, 205, 215))
        if level >= 4:
            for k in range(12):
                bx = int(W * 0.08) + k * int(W * 0.075)
                d.rectangle((bx, sy0 - stand_h + 50 * SS, bx + 90 * SS, sy0 - stand_h + 90 * SS), fill=(140, 200, 240))
            d.rectangle((int(W * 0.35), sy0 - stand_h - 120 * SS, int(W * 0.65), sy0 - stand_h - 40 * SS), fill=(20, 20, 30))
            d.text((int(W * 0.37), sy0 - stand_h - 110 * SS), "ΠΟΥΘΕΝΑ ΑΡΙΝΑ", font=ImageFont.truetype(F_BOLD, 50 * SS), fill=GOLD)
        # πανό
        ban = ["ΠΑΝΘΗΡΕΣ", "ΑΝΩ ΨΑΡΟΚΟΣΤΕΝΑ", "ΠΟΥΘΕΝΑΪΚΟΣ"]
        f = ImageFont.truetype(F_BOLD, 26 * SS)
        for k, t in enumerate(ban):
            tw = d.textlength(t, font=f)
            bx = int(W * 0.22) + k * int(W * 0.2)
            d.rectangle((bx, sy0 - 46 * SS, bx + tw + 24 * SS, sy0 - 10 * SS), fill=BLUE if k % 2 == 0 else RED)
            d.text((bx + 12 * SS, sy0 - 42 * SS), t, font=f, fill=(255, 255, 255))
    # προβολείς
    if level >= 2:
        glow = Image.new("RGBA", im.size, (0, 0, 0, 0)); gd = ImageDraw.Draw(glow)
        for px in (int(W * 0.06), int(W * 0.94)):
            d.rectangle((px - 6 * SS, int(H * 0.08), px + 6 * SS, sy0), fill=(50, 50, 60))
            d.rectangle((px - 60 * SS, int(H * 0.06), px + 60 * SS, int(H * 0.11)), fill=(255, 255, 230))
            gd.ellipse((px - 260 * SS, int(H * -0.05), px + 260 * SS, int(H * 0.25)), fill=(255, 250, 200, 90))
        im.alpha_composite(glow.filter(ImageFilter.GaussianBlur(60)))
    finish(im, f"stadium{level}.png")

# ---------------- Δικαστήριο ----------------
def courtroom():
    im = grad(W, H, (72, 50, 36), (40, 28, 22)); d = ImageDraw.Draw(im)
    for x in range(140 * SS, W, 260 * SS):
        d.rectangle((x, 60 * SS, x + 60 * SS, 600 * SS), fill=(205, 195, 170)); d.rectangle((x - 14 * SS, 40 * SS, x + 74 * SS, 70 * SS), fill=(220, 210, 185))
        d.rectangle((x - 14 * SS, 590 * SS, x + 74 * SS, 620 * SS), fill=(220, 210, 185))
    # ζυγαριά
    cx = W // 2; d.line((cx, 90 * SS, cx, 260 * SS), fill=GOLD, width=10 * SS); d.line((cx - 160 * SS, 120 * SS, cx + 160 * SS, 120 * SS), fill=GOLD, width=10 * SS)
    for sx in (-160, 160):
        d.line((cx + sx * SS, 120 * SS, cx + (sx - 50) * SS, 200 * SS), fill=GOLD, width=4 * SS); d.line((cx + sx * SS, 120 * SS, cx + (sx + 50) * SS, 200 * SS), fill=GOLD, width=4 * SS)
        d.chord((cx + (sx - 60) * SS, 170 * SS, cx + (sx + 60) * SS, 240 * SS), 0, 180, fill=GOLD)
    # έδρα
    soft_shadow(im, (300 * SS, 420 * SS, 1300 * SS, 700 * SS), 30)
    d.rectangle((300 * SS, 430 * SS, 1300 * SS, 700 * SS), fill=(110, 66, 36)); d.rectangle((280 * SS, 410 * SS, 1320 * SS, 440 * SS), fill=(140, 88, 48))
    for x in range(340 * SS, 1300 * SS, 120 * SS): d.rectangle((x, 470 * SS, x + 80 * SS, 660 * SS), outline=(90, 54, 30), width=5 * SS)
    # δικαστής (σιλουέτα)
    d.ellipse((cx - 50 * SS, 280 * SS, cx + 50 * SS, 380 * SS), fill=(220, 180, 150)); d.chord((cx - 52 * SS, 270 * SS, cx + 52 * SS, 340 * SS), 180, 360, fill=(200, 200, 200))
    d.pieslice((cx - 120 * SS, 360 * SS, cx + 120 * SS, 560 * SS), 180, 360, fill=(20, 20, 24))
    d.rectangle((cx - 40 * SS, 390 * SS, cx + 40 * SS, 412 * SS), fill=(255, 255, 255))
    # σφυρί
    d.rectangle((1100 * SS, 380 * SS, 1180 * SS, 410 * SS), fill=(90, 50, 25)); d.line((1140 * SS, 410 * SS, 1200 * SS, 400 * SS), fill=(90, 50, 25), width=8 * SS)
    d.rectangle((0, 760 * SS, W, H), fill=(60, 36, 24))
    finish(im, "court.png")

# ---------------- Τηλεοπτικό στούντιο ----------------
def studio_img():
    im = grad(W, H, (10, 20, 60), (5, 8, 25)); d = ImageDraw.Draw(im)
    glow = Image.new("RGBA", im.size, (0, 0, 0, 0)); gd = ImageDraw.Draw(glow)
    gd.ellipse((W * 0.2, -H * 0.3, W * 0.8, H * 0.6), fill=(60, 120, 255, 120)); im.alpha_composite(glow.filter(ImageFilter.GaussianBlur(80)))
    for k in range(3):
        x0 = 220 * SS + k * 400 * SS
        soft_shadow(im, (x0, 120 * SS, x0 + 360 * SS, 330 * SS), 20)
        d.rectangle((x0, 120 * SS, x0 + 360 * SS, 330 * SS), fill=(20, 40, 90), outline=(80, 140, 255), width=4 * SS)
        for r in range(6): d.line((x0 + 20 * SS, 150 * SS + r * 28 * SS, x0 + 340 * SS, 150 * SS + r * 28 * SS), fill=(40, 80, 160), width=8 * SS)
    d.text((620 * SS, 360 * SS), "LIVE", font=ImageFont.truetype(F_BOLD, 90 * SS), fill=RED)
    # τραπέζι
    d.polygon([(200 * SS, 640 * SS), (1400 * SS, 640 * SS), (1500 * SS, 900 * SS), (100 * SS, 900 * SS)], fill=(230, 235, 245))
    d.rectangle((200 * SS, 600 * SS, 1400 * SS, 650 * SS), fill=(40, 90, 200))
    for x in (420, 800, 1180):
        d.rectangle((x * SS, 560 * SS, (x + 12) * SS, 610 * SS), fill=(40, 40, 40)); d.ellipse(((x - 14) * SS, 540 * SS, (x + 26) * SS, 572 * SS), fill=(30, 30, 30))
    finish(im, "studio.png")

# ---------------- Γήπεδο από ψηλά ----------------
def pitch_top():
    w, h = 1050 * SS, 680 * SS
    im = Image.new("RGBA", (w, h), (46, 125, 50, 255)); d = ImageDraw.Draw(im)
    for k in range(14):
        if k % 2 == 0: d.rectangle((k * w // 14, 0, (k + 1) * w // 14, h), fill=(56, 142, 60))
    m = 30 * SS; lc = (240, 245, 240); lw = 4 * SS
    d.rectangle((m, m, w - m, h - m), outline=lc, width=lw)
    d.line((w // 2, m, w // 2, h - m), fill=lc, width=lw)
    d.ellipse((w // 2 - 92 * SS, h // 2 - 92 * SS, w // 2 + 92 * SS, h // 2 + 92 * SS), outline=lc, width=lw)
    d.ellipse((w // 2 - 6 * SS, h // 2 - 6 * SS, w // 2 + 6 * SS, h // 2 + 6 * SS), fill=lc)
    for side in (0, 1):
        x0 = m if side == 0 else w - m
        sgn = 1 if side == 0 else -1
        d.rectangle((min(x0, x0 + sgn * 165 * SS), h // 2 - 202 * SS, max(x0, x0 + sgn * 165 * SS), h // 2 + 202 * SS), outline=lc, width=lw)
        d.rectangle((min(x0, x0 + sgn * 55 * SS), h // 2 - 92 * SS, max(x0, x0 + sgn * 55 * SS), h // 2 + 92 * SS), outline=lc, width=lw)
        d.rectangle((min(x0, x0 - sgn * 18 * SS), h // 2 - 37 * SS, max(x0, x0 - sgn * 18 * SS), h // 2 + 37 * SS), fill=(255, 255, 255))
        d.ellipse((x0 + sgn * 110 * SS - 5 * SS, h // 2 - 5 * SS, x0 + sgn * 110 * SS + 5 * SS, h // 2 + 5 * SS), fill=lc)
    finish(im, "pitch_top.png", (1050, 680))

# ---------------- Εικονίδια παραθύρου ----------------
def icons():
    b = Image.open(os.path.join(IMG, "badge.png")).convert("RGBA")
    for s in (16, 32, 128):
        ic = Image.new("RGBA", (512, 512), (0, 0, 0, 0)); ImageDraw.Draw(ic).rounded_rectangle((0, 0, 511, 511), 110, fill=NAVY + (255,))
        ic.alpha_composite(b.resize((460, 460), Image.LANCZOS), (26, 26))
        ic.resize((s, s), Image.LANCZOS).save(os.path.join(IMG, f"icon{s}.png"))
    ic = Image.open(os.path.join(IMG, "icon128.png")); ic.save(os.path.join(ROOT, "tools", "icon.ico"), sizes=[(16, 16), (32, 32), (48, 48), (128, 128)])

# ---------------- Μουσική μενού ----------------
def theme():
    SR = 22050; bpm = 112; beat = 60 / bpm; bars = 8; L = int(SR * beat * 4 * bars)
    out = np.zeros(L)
    rng = np.random.default_rng(3)
    def pluck(freq, dur, amp):
        n = int(SR * dur); N = max(2, int(SR / freq))
        buf = rng.uniform(-1, 1, N); y = np.zeros(n)
        for i in range(n):
            y[i] = buf[i % N]; buf[i % N] = 0.996 * 0.5 * (buf[i % N] + buf[(i + 1) % N])
        return y * amp
    def put(sig, t):
        i = int(t * SR); j = min(L, i + len(sig)); out[i:j] += sig[: j - i]
    # κλίμακα χιτζάζ σε Ρε: D Eb F# G A Bb C D
    D = 293.66
    scale = [0, 1, 4, 5, 7, 8, 10, 12]
    f = lambda deg, octv=0: D * 2 ** ((scale[deg % 8] + 12 * (deg // 8) + 12 * octv) / 12)
    melody = [0, 2, 3, 4, 3, 2, 1, 0, 4, 5, 6, 7, 6, 5, 4, 3, 2, 3, 4, 2, 1, 2, 1, 0, 4, 4, 5, 4, 3, 2, 1, 0]
    for k, deg in enumerate(melody):
        t = k * beat
        put(pluck(f(deg, 0), beat * 1.6, 0.35), t)
        if k % 2 == 1: put(pluck(f(deg, 0) * 2, beat * 0.5, 0.12), t + beat / 2)
    # μπάσο και ρυθμός (τσιφτετέλι: ντουμ-τεκ-τεκ-ντουμ-τεκ)
    for bar in range(bars):
        for step, kind in enumerate(["D", "", "T", "T", "D", "", "T", ""]):
            t = (bar * 8 + step) * beat / 2
            if kind == "D":
                n = int(SR * 0.25); tt = np.arange(n) / SR
                put(np.sin(2 * np.pi * (90 * np.exp(-tt * 8) + 50) * tt) * np.exp(-tt * 12) * 0.5, t)
            elif kind == "T":
                n = int(SR * 0.08); put(rng.normal(0, 1, n) * np.exp(-np.arange(n) / SR * 60) * 0.15, t)
        root = f(0, -1) if bar % 4 != 3 else f(4, -1)
        put(pluck(root, beat * 4, 0.25), bar * beat * 4)
    out /= max(1e-6, np.abs(out).max()) * 1.15
    fade = int(SR * 0.05); out[:fade] *= np.linspace(0, 1, fade); out[-fade:] *= np.linspace(1, 0, fade)
    with wave.open(os.path.join(SFX, "theme.wav"), "wb") as wv:
        wv.setnchannels(1); wv.setsampwidth(2); wv.setframerate(SR); wv.writeframes((out * 30000).astype(np.int16).tobytes())

if __name__ == "__main__":
    office(); [stadium(i) for i in range(5)]; courtroom(); studio_img(); pitch_top(); icons(); theme()
    print("ok")
