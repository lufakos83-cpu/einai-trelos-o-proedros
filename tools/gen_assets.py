"""Παράγει τα γραφικά και τους ήχους του παιχνιδιού (δικά μας, χωρίς τρίτες άδειες)."""
import math, os, random, wave, struct
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(__file__), "..")
IMG = os.path.join(ROOT, "assets", "img"); SFX = os.path.join(ROOT, "assets", "sfx"); RES = os.path.join(ROOT, "android", "src", "main", "res")
os.makedirs(IMG, exist_ok=True); os.makedirs(SFX, exist_ok=True)
BLUE = (42, 91, 215); RED = (200, 16, 46); GOLD = (242, 194, 0); NAVY = (15, 24, 48); WHITE = (255, 255, 255)

def save(im, name, size=None):
    if size: im = im.resize(size, Image.LANCZOS)
    im.save(os.path.join(IMG, name))

# Βασικά σχήματα
Image.new("RGBA", (4, 4), WHITE + (255,)).save(os.path.join(IMG, "white.png"))
im = Image.new("RGBA", (256, 256), (0, 0, 0, 0)); d = ImageDraw.Draw(im); d.rounded_rectangle((0, 0, 255, 255), 88, fill=WHITE)
save(im, "round.png", (64, 64))
im = Image.new("RGBA", (512, 512), (0, 0, 0, 0)); d = ImageDraw.Draw(im); d.ellipse((4, 4, 507, 507), fill=WHITE); save(im, "circle.png", (128, 128))

# Σήμα: ασπίδα με κυανέρυθρες ρίγες
def badge(S=1024):
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    mask = Image.new("L", (S, S), 0); md = ImageDraw.Draw(mask)
    shield = [(S*0.12, S*0.10), (S*0.88, S*0.10), (S*0.88, S*0.52), (S*0.5, S*0.94), (S*0.12, S*0.52)]
    md.polygon(shield, fill=255)
    stripes = Image.new("RGBA", (S, S)); sd = ImageDraw.Draw(stripes)
    w = S * 0.76 / 7
    for i in range(7):
        sd.rectangle((S*0.12 + i*w, 0, S*0.12 + (i+1)*w, S), fill=(BLUE if i % 2 == 0 else RED) + (255,))
    im.paste(stripes, (0, 0), mask)
    d = ImageDraw.Draw(im)
    d.line(shield + [shield[0]], fill=GOLD + (255,), width=int(S*0.03), joint="curve")
    # λωρίδα με το όνομα
    d.rectangle((S*0.12, S*0.10, S*0.88, S*0.27), fill=NAVY + (255,))
    d.line([(S*0.12, S*0.27), (S*0.88, S*0.27)], fill=GOLD + (255,), width=int(S*0.015))
    # στυλιζαρισμένο κεφάλι πάνθηρα (μαύρο) στο κέντρο
    cx, cy, r = S*0.5, S*0.55, S*0.17
    d.ellipse((cx-r, cy-r*0.9, cx+r, cy+r*0.9), fill=(20, 20, 20, 255))
    d.polygon([(cx-r*0.95, cy-r*0.35), (cx-r*0.75, cy-r*1.25), (cx-r*0.3, cy-r*0.75)], fill=(20, 20, 20, 255))
    d.polygon([(cx+r*0.95, cy-r*0.35), (cx+r*0.75, cy-r*1.25), (cx+r*0.3, cy-r*0.75)], fill=(20, 20, 20, 255))
    for sx in (-1, 1):
        d.polygon([(cx+sx*r*0.15, cy-r*0.05), (cx+sx*r*0.6, cy-r*0.25), (cx+sx*r*0.5, cy+r*0.05)], fill=GOLD + (255,))
        d.ellipse((cx+sx*r*0.33-r*0.06, cy-r*0.16, cx+sx*r*0.33+r*0.06, cy-r*0.02), fill=(20, 20, 20, 255))
    d.polygon([(cx-r*0.18, cy+r*0.3), (cx+r*0.18, cy+r*0.3), (cx, cy+r*0.48)], fill=(230, 120, 140, 255))
    # «Π» στη λωρίδα
    from PIL import ImageFont
    f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", int(S*0.12))
    tw = d.textlength("Π FC", font=f)
    d.text((S*0.5 - tw/2, S*0.115), "Π FC", font=f, fill=GOLD + (255,))
    return im
b = badge(); save(b, "badge.png", (512, 512))

# Γήπεδο με λωρίδες (και λίγο χαλίκι)
W, H = 720, 1280
pitch = Image.new("RGB", (W, H)); pd = ImageDraw.Draw(pitch)
for i in range(16):
    pd.rectangle((0, i*H/16, W, (i+1)*H/16), fill=(46, 125, 50) if i % 2 == 0 else (56, 142, 60))
rng = random.Random(3)
for _ in range(9000):
    x, y = rng.randrange(W), rng.randrange(H); g = rng.randrange(120, 190)
    if rng.random() < 0.25: pd.point((x, y), fill=(g, g-10, g-40))
pd.rectangle((40, 60, W-40, H-60), outline=(235, 235, 235), width=5)
pd.line((40, H/2, W-40, H/2), fill=(235, 235, 235), width=5)
pd.ellipse((W/2-110, H/2-110, W/2+110, H/2+110), outline=(235, 235, 235), width=5)
pd.rectangle((W/2-180, 60, W/2+180, 260), outline=(235, 235, 235), width=5)
pd.rectangle((W/2-180, H-260, W/2+180, H-60), outline=(235, 235, 235), width=5)
pitch.save(os.path.join(IMG, "pitch.png"))

# Χαρτί εφημερίδας
paper = np.full((400, 600, 3), (243, 234, 215), dtype=np.float32)
paper += np.random.default_rng(1).normal(0, 6, (400, 600, 1))
Image.fromarray(np.clip(paper, 0, 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(0.6)).save(os.path.join(IMG, "paper.png"))

# Πορτρέτα προέδρων (καρικατούρες)
SKIN = [(236, 188, 150), (224, 172, 130), (240, 200, 165), (230, 180, 140), (238, 192, 156), (226, 176, 136)]
def portrait(k):
    S = 512
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    bgc = [(120, 40, 40), (40, 30, 70), (150, 110, 30), (20, 60, 110), (70, 70, 80), (30, 90, 70)][k]
    d.ellipse((0, 0, S-1, S-1), fill=bgc + (255,))
    mask = Image.new("L", (S, S), 0); ImageDraw.Draw(mask).ellipse((0, 0, S-1, S-1), fill=255)
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(layer)
    skin = SKIN[k] + (255,)
    # σώμα
    body = [(60, 60, 60), (15, 15, 15), (240, 240, 240), (25, 40, 90), (40, 40, 45), (50, 60, 110)][k]
    d.ellipse((70, 360, 442, 700), fill=body + (255,))
    d.rectangle((215, 330, 297, 400), fill=skin)
    # κεφάλι
    d.ellipse((140, 110, 372, 370), fill=skin)
    d.ellipse((128, 220, 160, 280), fill=skin); d.ellipse((352, 220, 384, 280), fill=skin)
    # μάτια
    for ex in (205, 307):
        d.ellipse((ex-14, 225, ex+14, 247), fill=(255, 255, 255, 255)); d.ellipse((ex-7, 229, ex+7, 243), fill=(30, 30, 30, 255))
    d.line((180, 210, 228, 202), fill=(60, 40, 30, 255), width=8); d.line((284, 202, 332, 210), fill=(60, 40, 30, 255), width=8)
    d.polygon([(256, 245), (240, 295), (272, 295)], fill=tuple(max(0, c-25) for c in SKIN[k]) + (255,))
    if k == 0:  # λαθρέμπορος: φαλακρός, μουστάκι, χρυσή αλυσίδα
        d.ellipse((190, 300, 322, 335), fill=(40, 30, 25, 255))
        d.arc((200, 300, 312, 360), 20, 160, fill=(120, 40, 40, 255), width=6)
        d.polygon([(200, 400), (256, 470), (312, 400)], fill=skin)
        for i in range(9): d.ellipse((200 + i*13 - 7, 410 + abs(4-i)*-6 + 30 - 7, 200 + i*13 + 7, 410 + abs(4-i)*-6 + 30 + 7), fill=GOLD + (255,))
    if k == 1:  # νυχτερινό κέντρο: γυαλιά ηλίου, γυαλιστερά μαλλιά
        d.pieslice((140, 90, 372, 260), 180, 360, fill=(15, 15, 15, 255))
        d.rounded_rectangle((170, 215, 245, 255), 12, fill=(10, 10, 10, 255)); d.rounded_rectangle((267, 215, 342, 255), 12, fill=(10, 10, 10, 255))
        d.line((245, 228, 267, 228), fill=(10, 10, 10, 255), width=6)
        d.arc((215, 300, 297, 345), 20, 160, fill=(120, 40, 40, 255), width=6)
        for i in range(7): d.ellipse((215 + i*14 - 6, 420 - 6, 215 + i*14 + 6, 420 + 6), fill=GOLD + (255,))
    if k == 2:  # εργολάβος: κράνος, γκρίζο μουστάκι
        d.pieslice((130, 80, 382, 290), 180, 360, fill=(250, 200, 20, 255)); d.rectangle((115, 180, 397, 198), fill=(230, 180, 10, 255))
        d.ellipse((195, 298, 317, 335), fill=(150, 150, 150, 255))
        d.rectangle((150, 440, 362, 470), fill=(255, 140, 0, 255))
    if k == 3:  # εφοπλιστής: άσπρα μαλλιά, καπέλο καπετάνιου
        d.rectangle((150, 100, 362, 170), fill=(250, 250, 250, 255)); d.rectangle((140, 165, 372, 190), fill=(20, 20, 30, 255))
        d.ellipse((236, 115, 276, 150), fill=GOLD + (255,))
        d.arc((210, 290, 302, 345), 20, 160, fill=(120, 40, 40, 255), width=6)
        d.ellipse((140, 230, 175, 300), fill=(235, 235, 235, 255)); d.ellipse((337, 230, 372, 300), fill=(235, 235, 235, 255))
    if k == 4:  # δικηγόρος: γυαλιά, χωρίστρα, γραβάτα
        d.chord((140, 95, 372, 260), 180, 360, fill=(110, 110, 115, 255)); d.polygon([(150, 175), (300, 105), (362, 170)], fill=(110, 110, 115, 255))
        for ex in (205, 307): d.rectangle((ex-34, 218, ex+34, 256), outline=(30, 30, 30, 255), width=7)
        d.line((235, 236, 277, 236), fill=(30, 30, 30, 255), width=6)
        d.line((215, 315, 297, 315), fill=(120, 40, 40, 255), width=6)
        d.polygon([(236, 400), (276, 400), (266, 520), (246, 520)], fill=(160, 20, 30, 255))
        d.polygon([(200, 390), (256, 420), (312, 390), (256, 470)], fill=(250, 250, 250, 255)); d.polygon([(240, 410), (272, 410), (266, 520), (246, 520)], fill=(160, 20, 30, 255))
    if k == 5:  # βουλευτής: γκρίζα μαλλιά, μεγάλο χαμόγελο, γαλάζια γραβάτα
        d.chord((140, 100, 372, 250), 180, 360, fill=(160, 160, 165, 255))
        d.chord((200, 285, 312, 350), 0, 180, fill=(255, 255, 255, 255)); d.arc((200, 285, 312, 350), 0, 180, fill=(120, 40, 40, 255), width=5)
        d.polygon([(200, 390), (256, 420), (312, 390), (256, 470)], fill=(250, 250, 250, 255)); d.polygon([(242, 412), (270, 412), (264, 520), (248, 520)], fill=(60, 120, 220, 255))
        d.rectangle((330, 430, 350, 445), fill=BLUE + (255,)); d.line((330, 437, 350, 437), fill=WHITE + (255,), width=3)
    im.paste(layer, (0, 0), Image.composite(layer, Image.new("RGBA", (S, S), (0, 0, 0, 0)), mask).getchannel("A"))
    d = ImageDraw.Draw(im); d.ellipse((4, 4, S-5, S-5), outline=GOLD + (255,), width=10)
    return im
for k in range(6): save(portrait(k), f"portrait{k}.png", (384, 384))

# Εικονίδιο εφαρμογής
for name, px in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
    d = os.path.join(RES, f"mipmap-{name}"); os.makedirs(d, exist_ok=True)
    ic = Image.new("RGBA", (1024, 1024), NAVY + (255,)); m = Image.new("L", (1024, 1024), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, 1023, 1023), 220, fill=255)
    out = Image.new("RGBA", (1024, 1024), (0, 0, 0, 0)); out.paste(ic, (0, 0), m)
    bb = b.resize((900, 900), Image.LANCZOS); out.alpha_composite(bb, (62, 62))
    out.resize((px, px), Image.LANCZOS).save(os.path.join(d, "ic_launcher.png"))

# ---------- Ήχοι ----------
SR = 22050
def wav(name, x):
    x = np.clip(x, -1, 1); data = (x * 32000).astype(np.int16)
    with wave.open(os.path.join(SFX, name), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(data.tobytes())
def env(n, a=0.01, r=0.1):
    e = np.ones(n); ai = int(a*SR); ri = int(r*SR)
    if ai: e[:ai] = np.linspace(0, 1, ai)
    if ri: e[-ri:] = np.linspace(1, 0, ri)
    return e
t = lambda s: np.arange(int(s*SR)) / SR
rng = np.random.default_rng(7)
def lowpass(x, k):
    return np.convolve(x, np.ones(k)/k, mode="same")
# κλικ
tt = t(0.06); wav("click.wav", np.sin(2*np.pi*900*tt) * np.exp(-tt*80) * 0.5)
# σφύριγμα με τρέμολο
tt = t(0.9); f = 2900 + 120*np.sin(2*np.pi*28*tt); ph = 2*np.pi*np.cumsum(f)/SR
wav("whistle.wav", (np.sin(ph)*0.6 + rng.normal(0, 0.08, len(tt))) * env(len(tt), 0.02, 0.15) * 0.7)
# κόσμος (βρόχος)
tt = t(6.0); n = rng.normal(0, 1, len(tt)); crowd = lowpass(n, 18) * 3.0
crowd *= 0.6 + 0.4*np.sin(2*np.pi*0.25*tt)**2
fade = int(0.3*SR); crowd[:fade] *= np.linspace(0, 1, fade); crowd[-fade:] *= np.linspace(1, 0, fade)
wav("crowd.wav", crowd * 0.5)
# γκολ: έκρηξη κόσμου που ανεβαίνει
tt = t(2.2); n = lowpass(rng.normal(0, 1, len(tt)), 8) * 3.5
swell = np.minimum(1, tt*3) * np.exp(-np.maximum(0, tt-1.2)*1.8)
horn = np.sin(2*np.pi*(330 + 40*tt)*tt) * 0.25 * (tt < 1.4)
wav("goal.wav", (n*swell + horn) * 0.8)
# γιούχα: χαμηλό βουητό
tt = t(1.6); n = lowpass(rng.normal(0, 1, len(tt)), 40) * 6
boo = n * env(len(tt), 0.2, 0.5) + np.sin(2*np.pi*140*tt)*0.15*env(len(tt), 0.2, 0.5)
wav("boo.wav", boo * 0.7)
# ταμειακή
tt = t(0.5); wav("cash.wav", (np.sin(2*np.pi*1320*tt) + np.sin(2*np.pi*1760*tt)) * 0.3 * np.exp(-tt*8))
# χαρτί που γυρίζει
tt = t(0.35); n = rng.normal(0, 1, len(tt)); n = n - lowpass(n, 6)
wav("paper.wav", n * env(len(tt), 0.02, 0.2) * 0.5)
print("ok")
