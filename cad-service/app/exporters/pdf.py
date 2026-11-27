from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import getSampleStyleSheet
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, Image, ListFlowable
from PIL import Image as PILImage
from ..geometry.plan import Plan


def render_instructions(pl: Plan, png_path, path, checks):
    st = getSampleStyleSheet()
    p = pl.p
    story = [Paragraph(f"Instrucciones de montaje — {p.name}", st["Title"]),
             Paragraph(f"{len(pl.keys)} teclas · {pl.W:.1f} × {pl.D:.1f} × {pl.total_height:.1f} mm · "
                       f"cableado: {p.wiring.system} · controlador: {pl.ctrl['name']}", st["Normal"]), Spacer(1, 10)]
    if p.wiring.system == "internal":
        steps = ["Imprime placa_superior, capa_intermedia y base_inferior (PLA/PETG, 0.2 mm, sin soportes).",
                 "Encaja los switches MX en la placa superior hasta oír el clic.",
                 "Suelda diodos/resistencias en las cavidades de cada tecla.",
                 "Pasa los cables por los canales (abiertos por la cara inferior) hasta el compartimento del controlador.",
                 "Coloca el ESP32 sobre los soportes y suelda filas y columnas según el esquema.",
                 "Cierra con la base y atornilla las cuatro esquinas."]
    else:
        steps = ["Imprime las tres piezas (PLA/PETG, 0.2 mm).",
                 "Pega cinta de cobre en las guías: columnas en la cara superior, filas en la cara inferior.",
                 "Pasa los pines de cada switch por los agujeros y suéldalos a la cinta en las zonas marcadas.",
                 "Comprueba con polímetro que no hay continuidad entre pistas distintas.",
                 "Suelda cables desde cada pista al ESP32 siguiendo el esquema.",
                 "Cierra con la base y atornilla las cuatro esquinas."]
    story.append(ListFlowable([Paragraph(s, st["Normal"]) for s in steps], bulletType="1"))
    story += [Spacer(1, 10), _fit_image(png_path), Spacer(1, 8),
              Paragraph("Comprobaciones", st["Heading3"])]
    for c in checks:
        story.append(Paragraph(f"[{c['level']}] {c['message']}", st["Normal"]))
    SimpleDocTemplate(str(path), pagesize=A4, title="Instrucciones de montaje").build(story)


def _fit_image(path, max_w=440, max_h=460):
    """Escala la imagen conservando proporción para que quepa en la página."""
    with PILImage.open(path) as im:
        w, h = im.size
    k = min(max_w / w, max_h / h)
    return Image(str(path), width=w * k, height=h * k)
