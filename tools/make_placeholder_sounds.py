#!/usr/bin/env python3
"""Writes the placeholder combat sounds to src/main/resources/audio/sfx.

Each is a short mono 16-bit 22050 Hz .wav made from tones and noise. They stand in until
real sound effects are added: replace the files (any .wav the JDK can read) and keep the
names, or point the "sounds" block of config/items.yaml at new ones.

    python3 tools/make_placeholder_sounds.py
"""
import math
import os
import random
import struct
import wave

RATE = 22050
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "audio", "sfx")


def envelope(i, n, attack=0.005, decay=None):
    t = i / RATE
    a = min(1.0, t / attack) if attack > 0 else 1.0
    d = math.exp(-t / decay) if decay else 1.0 - i / n
    return a * d


def write(name, samples):
    peak = max(1e-9, max(abs(s) for s in samples))
    frames = b"".join(struct.pack("<h", int(max(-1.0, min(1.0, s / peak * 0.9)) * 32767)) for s in samples)
    with wave.open(os.path.join(OUT, name), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(frames)


def sweep(seconds, start_hz, end_hz, decay, shape=math.sin):
    n = int(RATE * seconds)
    out, phase = [], 0.0
    for i in range(n):
        f = start_hz + (end_hz - start_hz) * i / n
        phase += 2 * math.pi * f / RATE
        out.append(shape(phase) * envelope(i, n, decay=decay))
    return out


def noise(seconds, decay, rng, smooth=0.0):
    n = int(RATE * seconds)
    out, last = [], 0.0
    for i in range(n):
        last = last * smooth + rng.uniform(-1, 1) * (1 - smooth)
        out.append(last * envelope(i, n, decay=decay))
    return out


def mix(*parts):
    n = max(len(p) for p in parts)
    return [sum(p[i] for p in parts if i < len(p)) for i in range(n)]


def scale(samples, k):
    return [s * k for s in samples]


def main():
    os.makedirs(OUT, exist_ok=True)
    rng = random.Random(7)
    square = lambda p: 1.0 if math.sin(p) >= 0 else -1.0
    write("laser.wav", sweep(0.18, 1800, 500, 0.06, square))
    write("cannon.wav", mix(noise(0.16, 0.035, rng, 0.6), scale(sweep(0.16, 140, 60, 0.05), 0.8)))
    write("railgun.wav", mix(sweep(0.45, 2600, 300, 0.12), scale(noise(0.45, 0.08, rng, 0.2), 0.4)))
    write("missile.wav", mix(noise(0.6, 0.3, rng, 0.85), scale(sweep(0.6, 200, 420, 0.4), 0.3)))
    write("shield_hit.wav", mix(sweep(0.25, 900, 1300, 0.08), scale(sweep(0.25, 1350, 1950, 0.06), 0.5)))
    write("hull_hit.wav", mix(noise(0.2, 0.05, rng, 0.5), scale(sweep(0.2, 320, 180, 0.06, square), 0.4)))
    write("explosion.wav", mix(noise(1.4, 0.35, rng, 0.93), scale(sweep(1.4, 70, 30, 0.4), 0.7)))
    write("intercept.wav", mix(sweep(0.12, 2400, 2400, 0.03, square), scale(noise(0.12, 0.03, rng), 0.5)))
    alarm = []
    for _ in range(2):
        alarm += sweep(0.22, 880, 880, 0.5, square) + [0.0] * int(RATE * 0.08)
    write("alarm.wav", alarm)


if __name__ == "__main__":
    main()
