"""Gera o ícone do Rodovia Maluca a partir de uma única lista de formas.

Saídas:
- app/src/main/res/drawable/ic_launcher_background.xml, ic_launcher_foreground.xml, ic_launcher_monochrome.xml
- app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml e ic_launcher_round.xml
- app/src/main/res/mipmap-*/ic_launcher*.webp (Android 7.x, que não usa ícone adaptativo)
- store/play_icon_512.png e tools/logo/logo.svg

Uso: python3 tools/logo/gerar_logo.py  (precisa de pillow e cairocffi)
"""
import math
import os

import cairocffi as cairo
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
RES = os.path.join(ROOT, "app", "src", "main", "res")

# Escala do desenho da frente para caber na zona segura do ícone adaptativo.
FG_SCALE = 0.84


def circle(cx, cy, r, n=40):
    return [(cx + r * math.cos(2 * math.pi * i / n), cy + r * math.sin(2 * math.pi * i / n)) for i in range(n)]


def rect(x0, y0, x1, y1, c=0.0):
    """Retângulo com cantos chanfrados em c."""
    if c <= 0:
        return [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]
    return [(x0 + c, y0), (x1 - c, y0), (x1, y0 + c), (x1, y1 - c), (x1 - c, y1), (x0 + c, y1), (x0, y1 - c), (x0, y0 + c)]


# Fundo: céu, sol, areia, pista em perspectiva com faixas.
BACKGROUND = [
    ("#F6C66B", 1.0, rect(0, 0, 108, 108)),
    ("#FFE9A8", 1.0, circle(80, 26, 9)),
    ("#EBD49A", 1.0, rect(0, 46, 108, 108)),
    ("#CFE3EC", 1.0, [(44, 46), (64, 46), (114, 108), (-6, 108)]),
    ("#3A3F47", 1.0, [(47, 46), (61, 46), (104, 108), (4, 108)]),
    ("#F2F2F2", 1.0, [(47.6, 46), (48.4, 46), (10, 108), (7, 108)]),
    ("#F2F2F2", 1.0, [(59.6, 46), (60.4, 46), (101, 108), (98, 108)]),
    ("#F2F2F2", 1.0, [(53.6, 48), (54.4, 48), (54.6, 52), (53.4, 52)]),
    ("#F2F2F2", 1.0, [(53.3, 57), (54.7, 57), (55.0, 63), (53.0, 63)]),
    ("#F2F2F2", 1.0, [(52.9, 70), (55.1, 70), (55.6, 80), (52.4, 80)]),
    ("#F2F2F2", 1.0, [(52.2, 90), (55.8, 90), (56.6, 106), (51.4, 106)]),
]

# Frente: o carrinho vermelho visto de trás, em falso 3D.
CAR = [
    ("#000000", 0.25, [(30, 74), (80, 74), (84, 80), (34, 80)]),               # sombra
    ("#1A1A1A", 1.0, rect(34, 64, 41, 76, 1.5)),                                 # roda esq.
    ("#1A1A1A", 1.0, rect(67, 64, 74, 76, 1.5)),                                 # roda dir.
    ("#E24B4A", 1.0, [(41, 38), (67, 38), (72, 52), (36, 52)]),                  # cabine
    ("#F2726F", 1.0, [(43, 36), (65, 36), (67, 39), (41, 39)]),                  # teto
    ("#2B3A4A", 1.0, [(43.5, 40), (64.5, 40), (68.5, 51), (39.5, 51)]),          # vidro traseiro
    ("#E24B4A", 1.0, rect(31, 51, 77, 70, 3)),                                   # carroceria
    ("#A32D2D", 1.0, rect(31, 66, 77, 72, 2)),                                   # para-choque
    ("#FFD166", 1.0, rect(33.5, 55, 42.5, 60, 1)),                               # lanterna esq.
    ("#FFD166", 1.0, rect(65.5, 55, 74.5, 60, 1)),                               # lanterna dir.
    ("#FFFFFF", 1.0, rect(48.5, 60, 59.5, 65, 0.8)),                             # placa
]

# Monocromático (ícones temáticos do Android 13+): só a silhueta, sem detalhes.
MONO = [
    ("#000000", 1.0, rect(34, 64, 41, 76, 1.5)),
    ("#000000", 1.0, rect(67, 64, 74, 76, 1.5)),
    ("#000000", 1.0, [(41, 36), (67, 36), (72, 52), (36, 52)]),
    ("#000000", 1.0, rect(31, 51, 77, 72, 3)),
]


def path_data(points):
    d = "M%.2f,%.2f" % points[0]
    for p in points[1:]:
        d += " L%.2f,%.2f" % p
    return d + " Z"


def vector_xml(shapes, scale=1.0):
    body = []
    for color, alpha, pts in shapes:
        attrs = f'android:fillColor="{color}" android:pathData="{path_data(pts)}"'
        if alpha < 1:
            attrs += f' android:fillAlpha="{alpha}"'
        body.append(f"        <path {attrs} />")
    inner = "\n".join(body)
    if scale != 1.0:
        inner = (
            f'    <group android:scaleX="{scale}" android:scaleY="{scale}" android:pivotX="54" android:pivotY="54">\n'
            + inner + "\n    </group>"
        )
    else:
        inner = inner.replace("        <path", "    <path")
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<!-- Gerado por tools/logo/gerar_logo.py: edite lá, não aqui. -->\n'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="108dp"\n    android:height="108dp"\n'
        '    android:viewportWidth="108"\n    android:viewportHeight="108">\n'
        + inner + "\n</vector>\n"
    )


def svg(shapes_groups, size=108):
    parts = []
    for shapes, scale in shapes_groups:
        t = f' transform="translate({54 - 54 * scale} {54 - 54 * scale}) scale({scale})"' if scale != 1 else ""
        parts.append(f"<g{t}>")
        for color, alpha, pts in shapes:
            parts.append(f'<path d="{path_data(pts)}" fill="{color}" fill-opacity="{alpha}"/>')
        parts.append("</g>")
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {size} {size}">' + "".join(parts) + "</svg>\n"


def render_png(path, px, mask=None):
    surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, px, px)
    ctx = cairo.Context(surf)
    k = px / 108.0
    if mask == "circle":
        ctx.arc(px / 2, px / 2, px / 2, 0, 2 * math.pi)
        ctx.clip()
    elif mask == "rounded":
        r = px * 0.18
        ctx.new_sub_path()
        ctx.arc(px - r, r, r, -math.pi / 2, 0)
        ctx.arc(px - r, px - r, r, 0, math.pi / 2)
        ctx.arc(r, px - r, r, math.pi / 2, math.pi)
        ctx.arc(r, r, r, math.pi, 3 * math.pi / 2)
        ctx.close_path()
        ctx.clip()
    for shapes, scale in [(BACKGROUND, 1.0), (CAR, FG_SCALE)]:
        ctx.save()
        ctx.translate(px / 2, px / 2)
        ctx.scale(k * scale, k * scale)
        ctx.translate(-54, -54)
        for color, alpha, pts in shapes:
            r_, g_, b_ = (int(color[i:i + 2], 16) / 255 for i in (1, 3, 5))
            ctx.set_source_rgba(r_, g_, b_, alpha)
            ctx.move_to(*pts[0])
            for p in pts[1:]:
                ctx.line_to(*p)
            ctx.close_path()
            ctx.fill()
        ctx.restore()
    surf.write_to_png(path)


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)


ADAPTIVE = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
"""


def main():
    write(os.path.join(RES, "drawable", "ic_launcher_background.xml"), vector_xml(BACKGROUND))
    write(os.path.join(RES, "drawable", "ic_launcher_foreground.xml"), vector_xml(CAR, FG_SCALE))
    write(os.path.join(RES, "drawable", "ic_launcher_monochrome.xml"), vector_xml(MONO, FG_SCALE))
    write(os.path.join(RES, "mipmap-anydpi-v26", "ic_launcher.xml"), ADAPTIVE)
    write(os.path.join(RES, "mipmap-anydpi-v26", "ic_launcher_round.xml"), ADAPTIVE)
    write(os.path.join(os.path.dirname(__file__), "logo.svg"), svg([(BACKGROUND, 1.0), (CAR, FG_SCALE)]))

    tmp = "/tmp/icon_tmp.png"
    for folder, px in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
        for name, mask in [("ic_launcher", "rounded"), ("ic_launcher_round", "circle")]:
            render_png(tmp, px * 4, mask)
            img = Image.open(tmp).resize((px, px), Image.LANCZOS)
            out = os.path.join(RES, f"mipmap-{folder}", name + ".webp")
            os.makedirs(os.path.dirname(out), exist_ok=True)
            img.save(out, "WEBP", lossless=True)

    # Ícone da Play Store: 512x512, sem transparência (a loja arredonda sozinha).
    store = os.path.join(ROOT, "store")
    os.makedirs(store, exist_ok=True)
    render_png(tmp, 512)
    Image.open(tmp).convert("RGB").save(os.path.join(store, "play_icon_512.png"))
    print("ícones gerados")


if __name__ == "__main__":
    main()
