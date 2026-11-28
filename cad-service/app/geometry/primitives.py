"""Primitivas CAD reutilizables (CadQuery)."""
import math
import cadquery as cq


def box(x0, y0, z0, dx, dy, dz) -> cq.Workplane:
    return cq.Workplane("XY").box(dx, dy, dz, centered=False).translate((x0, y0, z0))


def rounded_block(w, d, h, r) -> cq.Workplane:
    b = cq.Workplane("XY").box(w, d, h, centered=False)
    r = min(r, w / 2 - 0.01, d / 2 - 0.01)
    return b.edges("|Z").fillet(r) if r > 0.05 else b


def cyl(x, y, z0, dia, h) -> cq.Workplane:
    return cq.Workplane("XY").workplane(offset=z0).center(x, y).circle(dia / 2).extrude(h)


def segment(p1, p2, w, z0, h) -> cq.Workplane:
    """Prisma rectangular de ancho w entre dos puntos (extremos redondeados por solape de w/2)."""
    (x1, y1), (x2, y2) = p1, p2
    length = math.hypot(x2 - x1, y2 - y1) + w
    ang = math.degrees(math.atan2(y2 - y1, x2 - x1))
    s = cq.Workplane("XY").box(length, w, h)
    return s.rotate((0, 0, 0), (0, 0, 1), ang).translate(((x1 + x2) / 2, (y1 + y2) / 2, z0 + h / 2))


def polyline(points, w, z0, h) -> list[cq.Workplane]:
    return [segment(points[i], points[i + 1], w, z0, h) for i in range(len(points) - 1)]


def cut_all(base: cq.Workplane, tools: list[cq.Workplane]) -> cq.Workplane:
    if not tools:
        return base
    res = base.val().cut(*[t.val() for t in tools])
    return cq.Workplane("XY").newObject([res]).clean()


def fuse_all(shapes: list[cq.Workplane]) -> cq.Workplane:
    first = shapes[0].val()
    res = first.fuse(*[s.val() for s in shapes[1:]]) if len(shapes) > 1 else first
    return cq.Workplane("XY").newObject([res]).clean()
