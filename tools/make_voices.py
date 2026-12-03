"""Generates every spoken line with espeak-ng, then runs it through a little effects chain
(pitch wobble, soft clipping for yelling, church echo) and writes 22050 Hz mono WAVs to assets/sfx.
Needs espeak-ng installed (apt install espeak-ng / brew install espeak-ng / Windows installer).
Run from the project root: python tools/make_voices.py
The line texts must match LINES in HolyGhosted.java. To use your own recording, drop a WAV with the same name."""
import os
import subprocess
import tempfile
import numpy as np
from scipy.io import wavfile
from scipy.signal import resample_poly, fftconvolve

SR = 22050
rng = np.random.default_rng(3)
os.makedirs("assets/sfx", exist_ok=True)

# St Francis: random barks while he chases you (index = file number)
YELLS = [
    "Diddle diddle, I want to diddle you!",
    "Fee, fi, fo, fum, I smell a lapsed Catholic!",
    "Repent! Repent! For your posture!",
    "Come back! I have pamphlets!",
    "Say three Hail Marys and hold still!",
    "The collection plate is coming for you!",
    "Thou shalt not run in my hallway!",
    "Who ate the communion wafers?",
    "Your soul is overdue!",
    "Sit down! This homily is ninety minutes!",
    "I can smell your sins from here!",
    "Bless you! Bless you! Bless youuuu!",
    "Peace be with you! Get back here!",
    "Kneel, sinner! Kneel!",
]
# St Francis: situational lines
BARKS = {
    "bark_bonk": "My halo!",
    "bark_faceplant": "Oof. Amen.",
    "bark_lasso": "The rosary has you now!",
    "bark_rage": "Put that vase down, my son!",
    "bark_escape": "This isn't over! I'll be at the eight o'clock mass!",
}
OTHERS = {
    "moat": ("moat", "And I would've gotten away with it too, if it weren't for you and your meddling vases!"),
    "hero_hello": ("hero", "Hello? My car died..."),
    "hero_unmask": ("hero", "Let's see who you really are..."),
}

VOICES = {
    # espeak voice, pitch, speed, amplitude, word gap
    "francis": ("en-us+m7", 28, 138, 200, 2),
    "moat": ("en-us+m3", 52, 160, 180, 0),
    "hero": ("en-us+m1", 58, 150, 170, 0),
}


def speak(text, who):
    v, p, s, a, g = VOICES[who]
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        path = f.name
    subprocess.run(["espeak-ng", "-v", v, "-p", str(p), "-s", str(s), "-a", str(a), "-g", str(g), "-w", path, text], check=True)
    sr, x = wavfile.read(path)
    os.unlink(path)
    x = x.astype(float)
    if x.ndim > 1:
        x = x.mean(axis=1)
    x /= (np.max(np.abs(x)) or 1)
    if sr != SR:
        x = resample_poly(x, SR, sr)
    return x


def wobble(x, depth, rate):
    """Pitch vibrato by reading the signal at a slowly wobbling speed."""
    n = len(x)
    t = np.arange(n) / SR
    speed = 1 + depth * np.sin(2 * np.pi * rate * t)
    pos = np.cumsum(speed)
    pos = pos[pos < n - 1]
    i = pos.astype(int)
    frac = pos - i
    return x[i] * (1 - frac) + x[i + 1] * frac


def echo(x, length, decay, mix):
    n = int(SR * length)
    ir = rng.normal(0, 1, n) * np.exp(-np.arange(n) / SR * decay)
    ir[0] = 0
    wet = fftconvolve(x, ir)[:len(x) + n]
    wet = np.pad(wet, (0, len(x) + n - len(wet)))
    wet /= (np.max(np.abs(wet)) or 1)
    dry = np.concatenate([x, np.zeros(n)])
    return dry * (1 - mix) + wet * mix


def save(name, x, gain=0.92):
    x = x / (np.max(np.abs(x)) or 1) * gain
    fade = int(SR * 0.05)
    x[-fade:] *= np.linspace(1, 0, fade)
    wavfile.write(f"assets/sfx/{name}.wav", SR, (x * 32767).astype(np.int16))


def francis(text):
    x = speak(text, "francis")
    x = wobble(x, 0.035, 5.5)              # quavery preacher vibrato
    x = np.tanh(x * 2.2) / np.tanh(2.2)    # a bit of shouty grit
    return echo(x, 1.1, 3.2, 0.32)          # stone-church echo


for i, line in enumerate(YELLS):
    save(f"yell{i}", francis(line))
save("francis", francis(YELLS[0]))          # the intro uses this one
for name, line in BARKS.items():
    save(name, francis(line))
for name, (who, line) in OTHERS.items():
    x = speak(line, who)
    if who == "moat":
        x = echo(wobble(x, 0.015, 4), 0.6, 5, 0.18)
    else:
        x = echo(x, 0.4, 8, 0.12)
    save(name, x)
print("voices written:", len(YELLS) + len(BARKS) + len(OTHERS) + 1)
