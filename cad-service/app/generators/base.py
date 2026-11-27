"""Base inferior: tapa desmontable, tornillos con cabeza avellanada y soportes para el controlador."""
from ..geometry.plan import Plan
from ..geometry.primitives import rounded_block, box, cyl, cut_all, fuse_all


def generate_base(pl: Plan):
    p, t = pl, pl.t_base
    body = rounded_block(pl.W, pl.D, t, p.p.dimensions.corner_radius)
    f = p.p.fabrication
    tools = []
    for (x, y) in pl.screws:
        tools.append(cyl(x, y, -0.1, pl.hole_d, t + 0.2))
        tools.append(cyl(x, y, -0.1, f.screw_head_diameter + f.tolerance, t * 0.6 + 0.1))  # cabeza
    base = cut_all(body, tools)
    ex, ey, el, ew = pl.esp
    h, ct = pl.standoff_h, pl.ctrl
    clr = p.p.electronics.clearance
    posts = []
    for sx in (ex - el / 2, ex + el / 2 - 4.0):            # apoyos centrales en los extremos cortos
        posts.append(box(sx + (0.5 if sx < ex else -0.0), ey - 4, t - 0.1, 3.5, 8, h + 0.1))
    corner_h = h + ct["pcb_t"] + 1.0                        # topes laterales anti-deslizamiento
    for sx in (ex - el / 2 - clr + 0.2, ex + el / 2 + clr - 1.0):
        for sy in (ey - ew / 2 - clr + 0.2, ey + ew / 2 + clr - 1.0):
            posts.append(box(sx, sy, t - 0.1, 0.8, 0.8, corner_h + 0.1))
    return fuse_all([base] + posts)
