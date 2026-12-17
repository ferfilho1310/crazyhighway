"""Gera a música de fundo e os efeitos sonoros do Rodovia Maluca.

Uso: python3 tools/music/gerar_audio.py  (precisa de numpy e ffmpeg com libvorbis)
Saída: app/src/main/res/raw/*.ogg
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "res", "raw")


def note(n):
    """Frequência da nota MIDI n."""
    return 440.0 * 2 ** ((n - 69) / 12)


def env(length, a=0.005, d=0.1, s=0.6, r=0.08):
    """Envelope ADSR sem cliques (todas as pontas suaves)."""
    n = int(length * SR)
    e = np.ones(n) * s
    ai, di, ri = int(a * SR), int(d * SR), int(r * SR)
    ai = max(ai, 1)
    e[:ai] = np.linspace(0, 1, ai)
    if di > 0:
        e[ai:ai + di] = np.linspace(1, s, min(di, max(0, n - ai)))[: len(e[ai:ai + di])]
    if ri > 0 and n > ri:
        e[-ri:] *= np.linspace(1, 0, ri)
    return e


def osc(freq, length, kind="sine", detune=0.0):
    t = np.arange(int(length * SR)) / SR
    f = freq * (1 + detune)
    if kind == "sine":
        return np.sin(2 * np.pi * f * t)
    if kind == "tri":
        return 2 * np.abs(2 * ((f * t) % 1) - 1) - 1
    if kind == "saw":
        return 2 * ((f * t) % 1) - 1
    if kind == "square":
        return np.sign(np.sin(2 * np.pi * f * t)) * 0.7
    raise ValueError(kind)


def lowpass(x, cutoff):
    """Passa-baixa simples de um polo (suaviza o timbre)."""
    a = np.exp(-2 * np.pi * cutoff / SR)
    y = np.zeros_like(x)
    acc = 0.0
    for i in range(len(x)):
        acc = (1 - a) * x[i] + a * acc
        y[i] = acc
    return y


def lowpass_fast(x, cutoff):
    # versão vetorizada aproximada (média móvel) para trechos longos
    k = max(1, int(SR / cutoff / 2))
    return np.convolve(x, np.ones(k) / k, mode="same")


def add(buf, sig, start):
    i = int(start * SR)
    end = i + len(sig)
    if end <= len(buf):
        buf[i:end] += sig
    else:
        # dá a volta: a música é um loop perfeito
        first = len(buf) - i
        buf[i:] += sig[:first]
        buf[: len(sig) - first] += sig[first:]


def write_ogg(name, x, loop=False):
    x = x / max(1e-9, np.max(np.abs(x))) * 0.89
    pcm = (x * 32767).astype(np.int16)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        tmp = f.name
    with wave.open(tmp, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())
    os.makedirs(OUT, exist_ok=True)
    out = os.path.join(OUT, name + ".ogg")
    cmd = ["ffmpeg", "-y", "-loglevel", "error", "-i", tmp, "-c:a", "libvorbis", "-q:a", "3"]
    if loop:
        cmd += ["-metadata", "ANDROID_LOOP=true"]
    subprocess.run(cmd + [out], check=True)
    os.remove(tmp)
    print(out, os.path.getsize(out) // 1024, "KB")


def music():
    """Loop de 16 compassos, 112 BPM, clima de estrada ensolarada."""
    bpm = 112
    beat = 60 / bpm
    bars = 16
    length = bars * 4 * beat
    buf = np.zeros(int(length * SR))
    # I - V - vi - IV em Dó maior, 2 compassos cada, repetido
    chords = [[48, 52, 55], [43, 47, 50], [45, 48, 52], [41, 45, 48]]
    for bar in range(bars):
        root = chords[(bar // 2) % 4]
        t0 = bar * 4 * beat
        # pad suave
        if bar % 2 == 0:
            pad = sum(osc(note(n + 12), 8 * beat, "tri") for n in root) / 3
            pad *= env(8 * beat, a=0.4, d=0.5, s=0.7, r=0.6)
            add(buf, pad * 0.16, t0)
        # baixo pulsado em colcheias
        for k in range(8):
            n = root[0] - 12 + (7 if k in (3, 7) else 0)
            b = osc(note(n), beat / 2 * 0.9, "tri") * env(beat / 2 * 0.9, a=0.004, d=0.08, s=0.5, r=0.03)
            add(buf, b * 0.32, t0 + k * beat / 2)
        # arpejo leve
        for k in range(8):
            n = root[k % 3] + 24
            if bar >= 4:
                a = osc(note(n), beat / 2 * 0.8, "sine") * env(beat / 2 * 0.8, a=0.003, d=0.12, s=0.2, r=0.05)
                add(buf, a * 0.12, t0 + k * beat / 2)
        # bateria: bumbo nos tempos, chimbal nas colcheias, palma no 2 e 4
        for k in range(4):
            kick_t = np.arange(int(0.18 * SR)) / SR
            kick = np.sin(2 * np.pi * (55 + 90 * np.exp(-kick_t * 30)) * kick_t) * np.exp(-kick_t * 18)
            add(buf, kick * 0.5, t0 + k * beat)
            if k in (1, 3):
                cl = np.random.default_rng(bar * 10 + k).normal(size=int(0.12 * SR)) * np.exp(-np.arange(int(0.12 * SR)) / SR * 35)
                add(buf, lowpass_fast(cl, 3000) * 0.18, t0 + k * beat)
        for k in range(8):
            hat = np.random.default_rng(bar * 100 + k).normal(size=int(0.04 * SR))
            hat = (hat - lowpass_fast(hat, 6000)) * np.exp(-np.arange(len(hat)) / SR * 90)
            add(buf, hat * (0.06 if k % 2 else 0.035), t0 + k * beat / 2)
    write_ogg("music_drive", buf, loop=True)


def sfx():
    rng = np.random.default_rng(7)

    # troca de faixa: "fuuu" curto (ruído filtrado subindo)
    n = int(0.16 * SR)
    noise = rng.normal(size=n)
    sweep = np.concatenate([lowpass_fast(noise[i:i + 400], 800 + i / n * 4000) for i in range(0, n, 400)])[:n]
    write_ogg("sfx_lane", sweep * np.hanning(n))

    # cone: "plim" de duas notas
    x = np.zeros(int(0.25 * SR))
    for i, (n_, t) in enumerate([(84, 0.0), (91, 0.06)]):
        s = osc(note(n_), 0.18, "sine") * env(0.18, a=0.002, d=0.1, s=0.15, r=0.06)
        x[int(t * SR):int(t * SR) + len(s)] += s
    write_ogg("sfx_cone", x)

    # por pouco: vento + bipe subindo
    n = int(0.35 * SR)
    t = np.arange(n) / SR
    blip = np.sin(2 * np.pi * (600 + 1400 * t / t[-1]) * t) * env(0.35, a=0.01, d=0.1, s=0.5, r=0.1)
    whoosh = lowpass_fast(rng.normal(size=n), 2500) * np.hanning(n)
    write_ogg("sfx_near_miss", blip * 0.6 + whoosh * 0.4)

    # batida: estouro de ruído + baque grave
    n = int(0.7 * SR)
    t = np.arange(n) / SR
    burst = lowpass_fast(rng.normal(size=n), 1800) * np.exp(-t * 7)
    thump = np.sin(2 * np.pi * (40 + 80 * np.exp(-t * 12)) * t) * np.exp(-t * 6)
    glass = rng.normal(size=n) * np.exp(-t * 20)
    glass = glass - lowpass_fast(glass, 5000)
    write_ogg("sfx_crash", burst * 0.6 + thump * 0.9 + glass * 0.25)

    # buzina de carreta: dois tons graves levemente desafinados
    n = int(0.8 * SR)
    horn = (osc(155, 0.8, "saw") + osc(185, 0.8, "saw") + osc(155, 0.8, "saw", detune=0.004)) / 3
    horn = lowpass_fast(horn, 1200) * env(0.8, a=0.03, d=0.1, s=0.85, r=0.15)
    write_ogg("sfx_horn", horn)

    # missão concluída: arpejo de três notas
    x = np.zeros(int(0.6 * SR))
    for i, n_ in enumerate([72, 76, 79, 84]):
        s = osc(note(n_), 0.25, "tri") * env(0.25, a=0.003, d=0.12, s=0.3, r=0.08)
        st = int(i * 0.08 * SR)
        x[st:st + len(s)] += s
    write_ogg("sfx_mission", x)

    # fim de jogo: três notas descendo
    x = np.zeros(int(0.9 * SR))
    for i, n_ in enumerate([67, 63, 60]):
        s = osc(note(n_), 0.35, "tri") * env(0.35, a=0.005, d=0.15, s=0.4, r=0.12)
        st = int(i * 0.18 * SR)
        x[st:st + len(s)] += s
    write_ogg("sfx_game_over", x)

    # novo recorde: fanfarra curta
    x = np.zeros(int(1.0 * SR))
    for i, (n_, d) in enumerate([(72, 0.12), (72, 0.12), (72, 0.12), (79, 0.45)]):
        s = (osc(note(n_), d, "square") * 0.5 + osc(note(n_ + 12), d, "sine") * 0.5) * env(d, a=0.004, d=0.05, s=0.6, r=0.05)
        st = int(i * 0.13 * SR)
        x[st:st + len(s)] += lowpass_fast(s, 3500)
    write_ogg("sfx_record", x)


if __name__ == "__main__":
    music()
    sfx()
