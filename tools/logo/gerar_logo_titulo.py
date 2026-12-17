"""Gera o logo do nome do jogo ("RODOVIA / MALUCA") usado na tela inicial.

Estilo escolhido (opção A): "MALUCA" grande em amarelo com volume laranja e
contorno escuro, "RODOVIA" menor em branco por cima, tudo levemente inclinado.

Saída: app/src/main/res/drawable-nodpi/logo_title.webp (fundo transparente,
desenhado a 4x para ficar nítido em qualquer tela; a home mostra com 260 dp
de largura).

Fonte: Luckiest Guy (Apache 2.0), em tools/logo/fonts.
Uso: python3 tools/logo/gerar_logo_titulo.py  (precisa de pillow)
"""
import os

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
FONT = os.path.join(os.path.dirname(__file__), "fonts", "LuckiestGuy-Regular.ttf")
OUT = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi", "logo_title.webp")

S = 4  # pixels por dp
W, H = 320 * S, 150 * S
INK = (31, 35, 40, 255)
WHITE = (255, 255, 255, 255)
YELLOW = (250, 199, 40, 255)
ORANGE = (239, 140, 30, 255)
TILT_DEGREES = 4


def centered(draw, cy, text, font, offset_y=0, **kw):
    box = draw.textbbox((0, 0), text, font=font, stroke_width=kw.get("stroke_width", 0))
    w, h = box[2] - box[0], box[3] - box[1]
    draw.text(((W - w) / 2 - box[0], cy - h / 2 - box[1] + offset_y), text, font=font, **kw)


def main():
    small = ImageFont.truetype(FONT, 26 * S)
    big = ImageFont.truetype(FONT, 54 * S)
    cy = H / 2
    art = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(art)
    centered(d, cy - 26 * S, "RODOVIA", small, fill=WHITE, stroke_width=5 * S, stroke_fill=INK)
    # volume: cópias laranja deslocadas para baixo
    for k in range(6, 0, -1):
        centered(d, cy + 18 * S, "MALUCA", big, offset_y=k * S, fill=ORANGE, stroke_width=6 * S, stroke_fill=INK)
    centered(d, cy + 18 * S, "MALUCA", big, fill=YELLOW, stroke_width=6 * S, stroke_fill=INK)
    art = art.rotate(TILT_DEGREES, resample=Image.BICUBIC, center=(W / 2, cy))

    # sombra suave embaixo, para ler bem sobre qualquer terreno
    alpha = art.split()[3].filter(ImageFilter.GaussianBlur(10 * S / 2)).point(lambda v: v * 150 // 255)
    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    shadow.putalpha(alpha)
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    out.paste(shadow, (0, 6 * S), shadow)
    out = Image.alpha_composite(out, art)
    out = out.crop(out.getbbox())

    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    out.save(OUT, "WEBP", lossless=True)
    print(OUT, out.size)


if __name__ == "__main__":
    main()
