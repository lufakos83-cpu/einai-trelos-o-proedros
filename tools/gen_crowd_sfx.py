"""Ήχοι κερκίδας για την έκδοση PC: «ωωω» σε χαμένη ευκαιρία, βρυχηθμός στο γκολ, χειροκρότημα, τύμπανο αγωνίας, ρυθμικό σύνθημα."""
import numpy as np, wave, os
SR = 22050
OUT = os.path.join(os.path.dirname(__file__), "..", "assets", "sfx")
rng = np.random.default_rng(7)

def save(name, x):
    x = x / (np.max(np.abs(x)) + 1e-9) * 0.85
    d = (x * 32767).astype(np.int16)
    with wave.open(os.path.join(OUT, name), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(d.tobytes())

def noise(sec): return rng.standard_normal(int(SR * sec))

def lowpass(x, a):
    y = np.zeros_like(x); acc = 0.0
    for i in range(len(x)): acc += a * (x[i] - acc); y[i] = acc
    return y

def env(n, att, rel):
    t = np.linspace(0, 1, n); e = np.minimum(1, t / att) * np.minimum(1, (1 - t) / rel); return np.clip(e, 0, 1)

def voices(sec, base, spread, count, vowel_f):
    t = np.arange(int(SR * sec)) / SR
    s = np.zeros_like(t)
    for _ in range(count):
        f = base * (1 + rng.uniform(-spread, spread))
        vib = 1 + 0.01 * np.sin(2 * np.pi * rng.uniform(4, 7) * t)
        ph = np.cumsum(2 * np.pi * f * vib / SR)
        s += np.sin(ph) * 0.6 + 0.3 * np.sin(2 * ph) + 0.15 * np.sin(3 * ph)
    # ελαφρύ «φωνήεν» με ζωνοπερατό θόρυβο
    s += lowpass(noise(sec), vowel_f) * 4
    return s

# «Ωωωω» χαμένης ευκαιρίας: ανεβαίνει και πέφτει
n = int(SR * 1.6); t = np.arange(n) / SR
pitch = 1 + 0.25 * np.sin(np.pi * t / 1.6)
ooh = voices(1.6, 180, 0.25, 40, 0.08) * env(n, 0.15, 0.5) * pitch
save("ooh.wav", ooh + lowpass(noise(1.6), 0.05) * 3 * env(n, 0.2, 0.5))

# Βρυχηθμός γκολ
n = int(SR * 3.0)
roar = voices(3.0, 260, 0.35, 60, 0.15) * env(n, 0.05, 0.6) + lowpass(noise(3.0), 0.25) * 8 * env(n, 0.03, 0.7)
save("roar.wav", roar)

# Χειροκρότημα
n = int(SR * 2.2); clap = np.zeros(n)
for _ in range(900):
    p = rng.integers(0, n - 400); L = rng.integers(60, 200)
    clap[p:p + L] += rng.standard_normal(L) * np.exp(-np.arange(L) / 40)
save("applause.wav", clap * env(n, 0.1, 0.4))

# Τύμπανο αγωνίας: χτύποι καρδιάς
n = int(SR * 1.2); drum = np.zeros(n)
for start in (0.0, 0.28):
    p = int(start * SR); L = int(0.25 * SR); tt = np.arange(L) / SR
    drum[p:p + L] += np.sin(2 * np.pi * (60 + 40 * np.exp(-tt * 30)) * tt) * np.exp(-tt * 12)
save("drum.wav", drum)

# Ρυθμικό σύνθημα κερκίδας (τρία χτυπήματα και φωνή)
n = int(SR * 2.4); chant = np.zeros(n)
for k, st in enumerate((0.0, 0.4, 0.8)):
    p = int(st * SR); L = int(0.3 * SR)
    chant[p:p + L] += voices(0.3, 220 if k < 2 else 280, 0.3, 30, 0.12) * env(L, 0.05, 0.4)
p = int(1.3 * SR); L = int(0.9 * SR)
chant[p:p + L] += voices(0.9, 300, 0.3, 40, 0.12) * env(L, 0.1, 0.5)
save("chant.wav", chant)
print("ok")
