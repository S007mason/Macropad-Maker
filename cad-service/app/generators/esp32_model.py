"""Maqueta simplificada del controlador (para interferencias y visor). No se exporta para imprimir."""
from ..geometry.plan import Plan
from ..geometry.primitives import box, fuse_all


def generate_controller_model(pl: Plan):
    ex, ey, el, ew = pl.esp
    c = pl.ctrl
    z0 = pl.z_base + pl.t_base + pl.standoff_h
    pcb = box(ex - el / 2, ey - ew / 2, z0, el, ew, c["pcb_t"])
    mod = box(ex - el / 2 + 20 if True else 0, ey - ew / 2 + 2, z0 + c["pcb_t"], el * 0.45, ew - 4, 3.1)
    uw, uh = c["usb"]
    side = -1 if pl.p.electronics.usb_side == "left" else 1
    ux = ex - el / 2 - 1.5 if side < 0 else ex + el / 2 - 6.5
    usb = box(ux, ey - uw / 2 + 2.5, z0 + c["pcb_t"], 8.0, 7.5, 2.8)
    return fuse_all([pcb, mod, usb])
