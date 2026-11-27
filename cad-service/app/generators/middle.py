"""Capa intermedia: compartimento ESP32, canales/ranuras de cableado, cavidades de soldadura, pilares."""
from ..geometry.plan import Plan, pin_xy
from ..geometry.primitives import rounded_block, box, cyl, segment, cut_all, fuse_all


SKIN = 1.2


def generate_middle(pl: Plan):
    p, sw, t = pl.p, pl.sw, pl.t_mid
    w = p.wiring
    body = rounded_block(pl.W, pl.D, t, p.dimensions.corner_radius)
    tools = []
    cx, cy, cdx, cdy = pl.comp
    tools.append(box(cx, cy, -0.1, cdx, cdy, t + 0.2))                      # compartimento del controlador

    if w.system == "internal":
        skin = SKIN  # piel superior: mantiene unidas las nervaduras y apoya la placa
        for k in pl.keys:  # cavidad de soldadura + resistencia/diodo por tecla (abierta por abajo)
            mx = k.x + (sw["pins"][0][0] + sw["pins"][1][0]) / 2
            my = k.y + (sw["pins"][0][1] + sw["pins"][1][1]) / 2
            tools.append(box(mx - 7, my - 5, -0.1, 14, 10, t - skin + 0.1))
            for i in (0, 1):  # los pines atraviesan la piel
                x, y = pin_xy(k, sw, i)
                tools.append(cyl(x, y, -0.1, sw["pin_hole"] + 0.4, t + 0.2))
        for tr in pl.tracks:  # canales abiertos por la cara inferior (accesibles al retirar la base)
            for a, b in zip(tr.pts, tr.pts[1:]):
                tools.append(segment(a, b, tr.width, -0.1, t - skin + 0.1))
    else:
        hd = sw["pin_hole"]
        for k in pl.keys:  # agujeros de pin pasantes
            for i in (0, 1):
                x, y = pin_xy(k, sw, i)
                tools.append(cyl(x, y, -0.1, hd, t + 0.2))
        gd = w.groove_depth
        for tr in pl.tracks:  # guías de cinta: columnas en cara superior, filas en cara inferior
            z0 = t - gd if tr.face == "top" else -0.1
            h = gd + 0.1
            for a, b in zip(tr.pts, tr.pts[1:]):
                tools.append(segment(a, b, tr.width, z0, h))
        for k in pl.keys:  # zona de conexión/soldadura por pin
            for i in (0, 1):
                x, y = pin_xy(k, sw, i)
                z0 = t - gd if i == 1 else -0.1
                tools.append(box(x - 2.0, y - 2.0, z0, 4.0, 4.0, gd + 0.1))
    mid = cut_all(body, tools)

    # Pilares de tornillo (se restituyen tras vaciar) y taladros
    bosses = [cyl(x, y, 0, pl.boss_d, t) for (x, y) in pl.screws]
    mid = fuse_all([mid] + bosses)
    holes = [cyl(x, y, -0.1, pl.hole_d, t + 0.2) for (x, y) in pl.screws]

    # Acceso USB (pared lateral) y ventana GPIO (pared trasera)
    ctrl, e = pl.ctrl, p.electronics
    uw, uh = ctrl["usb"]
    zc = pl.standoff_h + ctrl["pcb_t"] + 1.5
    ex0 = cx if e.usb_side == "left" else cx + cdx
    if e.usb_side == "left":
        holes.append(box(-0.1, pl.esp[1] - uw / 2, zc - uh / 2 + 0.5, cx + 0.2, uw, uh))
    else:
        holes.append(box(ex0 - 0.2, pl.esp[1] - uw / 2, zc - uh / 2 + 0.5, pl.W - ex0 + 0.3, uw, uh))
    gl = max(ctrl["length"] - 12, 10)
    holes.append(box(pl.W / 2 - gl / 2, pl.D - p.dimensions.wall - 0.2, pl.standoff_h + ctrl["pcb_t"] - 0.5,
                     gl, p.dimensions.wall + 0.4, 5.0))
    return cut_all(mid, holes)
