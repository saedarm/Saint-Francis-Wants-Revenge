"""Synthesizes every sound effect and both music loops for Holy Ghosted.
Writes 22050 Hz mono 16-bit WAVs into assets/sfx and assets/music.
Run from the project root: python tools/make_sfx.py
To replace a sound, drop in your own WAV with the same file name."""
import os
import numpy as np
from scipy.io import wavfile
from scipy.signal import lfilter

SR = 22050
rng = np.random.default_rng(7)
os.makedirs("assets/sfx", exist_ok=True)
os.makedirs("assets/music", exist_ok=True)


def t(d):
    return np.arange(int(SR * d)) / SR


def env(n, a=0.005, r=0.1):
    e = np.ones(n)
    na, nr = max(1, int(SR * a)), max(1, int(SR * r))
    e[:na] = np.linspace(0, 1, na)
    e[-nr:] *= np.linspace(1, 0, nr)
    return e


def sweep(f0, f1, d):
    f = np.linspace(f0, f1, int(SR * d))
    return np.sin(2 * np.pi * np.cumsum(f) / SR)


def lowpass(x, k=0.1):
    return lfilter([k], [1, k - 1], x)


def noise(d):
    return rng.uniform(-1, 1, int(SR * d))


def save(name, x, folder="sfx", gain=0.9):
    x = np.asarray(x, dtype=float)
    m = np.max(np.abs(x)) or 1
    x = x / m * gain
    wavfile.write(f"assets/{folder}/{name}.wav", SR, (x * 32767).astype(np.int16))


def voice(f0s, durs, vowels, vib=6, vibdepth=0.03, rough=0.0):
    """Very crude formant 'voice': a buzzy pulse train through two resonators per syllable."""
    out = []
    formants = {"i": (300, 2300), "u": (320, 800), "a": (750, 1200), "o": (450, 850), "e": (500, 1800), "uh": (600, 1100)}
    for f0, d, v in zip(f0s, durs, vowels):
        tt = t(d)
        f = f0 * (1 + vibdepth * np.sin(2 * np.pi * vib * tt))
        ph = np.cumsum(f) / SR
        src = 2 * (ph % 1) - 1  # saw
        if rough:
            src += rough * noise(d)
        y = np.zeros_like(src)
        for fc in formants[v]:
            r = 0.97
            w = 2 * np.pi * fc / SR
            y += lfilter([1 - r], [1, -2 * r * np.cos(w), r * r], src)
        out.append(y * env(len(y), 0.01, 0.04))
    return np.concatenate(out)


# --- effects ---
save("step", lowpass(noise(0.06), 0.25) * env(int(SR * 0.06), 0.001, 0.05), gain=0.4)
save("jump", sweep(220, 520, 0.16) * env(int(SR * 0.16), 0.002, 0.08), gain=0.5)
save("land", lowpass(noise(0.12), 0.08) * env(int(SR * 0.12), 0.001, 0.1), gain=0.7)
save("duck", lowpass(noise(0.18), 0.3) * np.linspace(0, 1, int(SR * 0.18)) ** 2, gain=0.4)
save("throw", lowpass(noise(0.25), 0.5) * np.sin(np.linspace(0, np.pi, int(SR * 0.25))), gain=0.6)
# shatter: bright noise + random glassy pings
sh = noise(0.55) * np.exp(-t(0.55) * 9)
for _ in range(14):
    s = int(rng.uniform(0, 0.3) * SR)
    f = rng.uniform(2500, 6000)
    ping = np.sin(2 * np.pi * f * t(0.2)) * np.exp(-t(0.2) * 25)
    sh[s:s + len(ping)] += ping * 0.6
save("shatter", sh, gain=0.8)
save("bonk", (np.sin(2 * np.pi * 180 * t(0.25)) + 0.5 * np.sin(2 * np.pi * 410 * t(0.25))) * np.exp(-t(0.25) * 14), gain=0.9)
save("dizzy", sum(np.sin(2 * np.pi * (900 + 200 * np.sin(2 * np.pi * 7 * t(0.8))) * t(0.8) + k) for k in range(2)) * env(int(SR * 0.8), 0.01, 0.3), gain=0.25)
save("pickup", np.concatenate([np.sin(2 * np.pi * f * t(0.07)) * env(int(SR * 0.07), 0.002, 0.04) for f in (880, 1320)]), gain=0.45)
# holy: rising major choir chord with shimmer
hd = 2.4
hh = sum(np.sin(2 * np.pi * f * t(hd) * (1 + 0.004 * np.sin(2 * np.pi * 5 * t(hd))))
         for f in (261.6, 329.6, 392.0, 523.3, 659.3, 784.0))
hh += 0.3 * np.sin(2 * np.pi * 2093 * t(hd)) * (np.sin(2 * np.pi * 9 * t(hd)) > 0)
save("holy", hh * env(int(SR * hd), 0.4, 1.0), gain=0.8)
save("glow", np.sin(2 * np.pi * 1568 * t(0.5)) * np.sin(2 * np.pi * 6 * t(0.5)) ** 2 * env(int(SR * 0.5), 0.05, 0.3), gain=0.25)
save("door", lowpass(np.sin(2 * np.pi * np.cumsum(220 + 90 * np.sin(2 * np.pi * 3 * t(0.55))) / SR) * (1 + 0.6 * noise(0.55)), 0.2) * env(int(SR * 0.55), 0.02, 0.2), gain=0.6)
save("slam", lowpass(noise(0.3), 0.05) * np.exp(-t(0.3) * 12), gain=0.9)
save("wardrobe", lowpass(np.sin(2 * np.pi * np.cumsum(140 + 60 * np.sin(2 * np.pi * 2 * t(0.4))) / SR) * (1 + 0.4 * noise(0.4)), 0.15) * env(int(SR * 0.4), 0.02, 0.15), gain=0.55)
save("book", lowpass(noise(0.3), 0.6) * (np.sin(2 * np.pi * 14 * t(0.3)) > 0) * env(int(SR * 0.3)), gain=0.5)
save("smack", noise(0.08) * np.exp(-t(0.08) * 40), gain=0.9)
save("faceplant", np.concatenate([lowpass(noise(0.25), 0.04) * np.exp(-t(0.25) * 10), 0.4 * sweep(500, 120, 0.4) * env(int(SR * 0.4))]), gain=0.9)
thunder = lowpass(noise(2.2), 0.02) * (np.exp(-t(2.2) * 2) + 0.5 * np.exp(-((t(2.2) - 0.4) ** 2) * 20))
save("thunder", thunder, gain=0.9)
save("caught", np.concatenate([sweep(600, 90, 0.6) * env(int(SR * 0.6)), lowpass(noise(0.3), 0.05) * np.exp(-t(0.3) * 8)]), gain=0.9)
# player scream: Scooby-style "AAAAHHH" with wild vibrato, then a falsetto break
scream = np.concatenate([voice([520], [0.7], ["a"], vib=11, vibdepth=0.06, rough=0.35),
                         voice([880], [0.45], ["a"], vib=13, vibdepth=0.08, rough=0.2)])
save("scream", scream * env(len(scream), 0.02, 0.25), gain=0.85)
# St Francis: "Did-dle did-dle, I want to did-dle you!" as wobbly gibberish syllables
fr = voice([150, 130, 150, 130, 0.1, 170, 190, 160, 160, 140, 200],
           [0.14, 0.14, 0.14, 0.2, 0.08, 0.16, 0.18, 0.12, 0.14, 0.14, 0.45],
           ["i", "uh", "i", "uh", "uh", "a", "a", "uh", "i", "uh", "u"], vib=7, vibdepth=0.05, rough=0.15)
save("francis", fr, gain=0.85)
save("francis_grunt", voice([110, 90], [0.15, 0.3], ["uh", "o"], rough=0.3), gain=0.7)
save("win", np.concatenate([np.sin(2 * np.pi * f * t(d)) * env(int(SR * d), 0.01, 0.08)
                            for f, d in ((523, 0.15), (659, 0.15), (784, 0.15), (1047, 0.6))]), gain=0.6)
save("lose", np.concatenate([np.sin(2 * np.pi * f * t(0.3)) * env(int(SR * 0.3), 0.01, 0.1)
                             for f in (392, 370, 349, 262)]), gain=0.6)
save("click", np.sin(2 * np.pi * 1200 * t(0.03)) * env(int(SR * 0.03), 0.001, 0.02), gain=0.3)


# --- music ---
def organ(f, d):
    tt = t(d)
    return sum(a * np.sin(2 * np.pi * f * m * tt) for m, a in ((1, 1), (2, 0.5), (3, 0.25), (4, 0.15))) * env(len(tt), 0.04, 0.08)


def place(buf, x, at):
    s = int(at * SR)
    e = min(len(buf), s + len(x))
    buf[s:e] += x[:e - s]


def note(n):  # midi -> Hz
    return 440 * 2 ** ((n - 69) / 12)


# menu: slow haunted organ, D minor, 8 bars at 70 bpm
beat = 60 / 70
L = beat * 32
menu = np.zeros(int(SR * L))
prog = [(50, 53, 57), (46, 50, 53), (48, 52, 55), (45, 49, 52)]  # Dm Bb C A
for i, ch in enumerate(prog * 2):
    for n in ch:
        place(menu, 0.25 * organ(note(n), beat * 4), i * beat * 4)
    place(menu, 0.3 * organ(note(ch[0] - 12), beat * 4), i * beat * 4)
mel = [74, 72, 69, 70, 69, 67, 65, 64, 62, 64, 65, 67, 69, 70, 73, 74]
for i, n in enumerate(mel):
    place(menu, 0.2 * organ(note(n), beat * 2 * 0.95) * np.sin(2 * np.pi * 5 * t(beat * 2 * 0.95)) ** 2, i * beat * 2)
save("menu", menu, folder="music", gain=0.6)

# chase: Scooby-style tiptoe-then-run, E minor, 150 bpm, 8 bars
beat = 60 / 150
L = beat * 32
chase = np.zeros(int(SR * L))
bass = [40, 40, 43, 40, 45, 43, 40, 38]
for bar in range(8):
    for k in range(8):
        n = bass[(bar * 8 + k) % 8] if k % 2 == 0 else bass[(bar * 8 + k) % 8] + 12
        tt = t(beat / 2 * 0.9)
        b = np.sign(np.sin(2 * np.pi * note(n) * tt)) * env(len(tt), 0.002, 0.05)
        place(chase, 0.22 * lowpass(b, 0.3), bar * beat * 4 + k * beat / 2)
    for k in range(4):  # hat
        place(chase, 0.08 * noise(0.04) * env(int(SR * 0.04), 0.001, 0.03), bar * beat * 4 + k * beat + beat / 2)
    for k in (0, 2):  # kick
        place(chase, 0.5 * sweep(120, 40, 0.15) * env(int(SR * 0.15), 0.001, 0.1), bar * beat * 4 + k * beat)
    place(chase, 0.3 * noise(0.12) * np.exp(-t(0.12) * 25), bar * beat * 4 + beat * 3)  # snare
stabs = [(0, (64, 67, 71)), (6, (63, 66, 70)), (16, (64, 67, 71)), (22, (66, 70, 73)), (28, (67, 71, 74))]
for b, ch in stabs:
    for n in ch:
        place(chase, 0.12 * organ(note(n), beat * 1.5), b * beat)
save("chase", chase, folder="music", gain=0.6)
print("sounds written")
