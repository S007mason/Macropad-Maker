"""Placa superior: huecos MX reales, muescas de retención y agujeros de tornillo."""
from ..geometry.plan import Plan
from ..geometry.primitives import rounded_block, box, cyl, cut_all


def generate_plate(pl: Plan):
    p, sw = pl.p, pl.sw
    t = pl.t_plate
    body = rounded_block(pl.W, pl.D, t, p.dimensions.corner_radius)
    hole = sw["cutout"] + p.switch.tolerance
    tools = []
    for k in pl.keys:
        tools.append(box(k.x - hole / 2, k.y - hole / 2, -0.1, hole, hole, t + 0.2))
        if p.switch.notches:  # muescas laterales para las pestañas del switch
            nw = sw["notch_w"]
            tools.append(box(k.x - hole / 2 - 0.8, k.y - nw / 2, -0.1, hole + 1.6, nw, t + 0.2))
    pilot = max(pl.hole_d - 0.4 - p.fabrication.tolerance, 1.2)  # taladro piloto para tornillo autorroscante
    for (sx, sy) in pl.screws:
        tools.append(cyl(sx, sy, -0.1, pilot, t + 0.2))
    return cut_all(body, tools)
