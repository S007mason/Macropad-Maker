"""Plan paramétrico: calcula TODA la geometría 2D/3D derivada (cajas, compartimento, tornillos, pistas).
Es la única fuente de verdad que consumen los generadores CAD, el visor y las validaciones."""
from dataclasses import dataclass, field
from ..models.params import MacropadParams
from .catalog import SWITCHES, CONTROLLERS
from .layout import compute_keys, bounds, Key

SCREW_INSET = 4.0
BOSS_ZONE = 6.0  # espacio libre entre compartimento y pilares de tornillo


@dataclass
class Track:
    id: str
    kind: str                 # row | col | bus
    face: str                 # top | bottom
    pts: list
    width: float


@dataclass
class Plan:
    p: MacropadParams
    sw: dict
    ctrl: dict
    keys: list
    W: float
    D: float
    t_plate: float
    t_mid: float
    t_base: float
    z_base: float
    z_mid: float
    z_plate: float
    comp: tuple               # x0, y0, dx, dy (cavidad del controlador)
    esp: tuple                # cx, cy, length, width
    screws: list
    boss_d: float
    hole_d: float
    tracks: list = field(default_factory=list)
    notes: list = field(default_factory=list)
    standoff_h: float = 3.5

    @property
    def total_height(self):
        return self.t_base + self.t_mid + self.t_plate


def pin_xy(k: Key, sw: dict, idx: int):
    px, py = sw["pins"][idx]
    return (k.x + px, k.y + py)


def build_plan(p: MacropadParams) -> Plan:
    sw = SWITCHES[p.switch.type]
    ctrl = dict(CONTROLLERS.get(p.electronics.controller, CONTROLLERS["custom"]))
    if p.electronics.custom_length:
        ctrl["length"] = p.electronics.custom_length
    if p.electronics.custom_width:
        ctrl["width"] = p.electronics.custom_width
    keys = compute_keys(p)
    if not keys:
        raise ValueError("El layout no tiene ninguna tecla activa")
    d, w, f, e = p.dimensions, p.wiring, p.fabrication, p.electronics
    notes = []

    xmin, xmax, ymin, ymax = bounds(keys, sw["pitch"])
    key_w, key_d = xmax - xmin, ymax - ymin
    rows = sorted({k.row for k in keys}, key=lambda r: min(k.y for k in keys if k.row == r))
    lane_zone = len(rows) * (w.tape_width + w.track_gap) if w.system == "copper" else w.channel_width
    left_margin = max(d.margin, d.wall + lane_zone + 1.2)

    ce_l, ce_w = ctrl["length"] + 2 * e.clearance, ctrl["width"] + 2 * e.clearance
    W_keys = left_margin + key_w + d.margin
    W_esp = ce_l + 2 * (d.wall + BOSS_ZONE)
    W = max(W_keys, W_esp)
    if W_esp > W_keys:
        notes.append("Ancho aumentado para alojar el controlador y los pilares de tornillo.")
    y_keys0 = d.margin
    D = y_keys0 + key_d + d.wall + ce_w + d.wall
    x_off = left_margin + (W - W_keys) / 2

    shifted = [Key(k.row, k.col, k.x - xmin + x_off, k.y - ymin + y_keys0) for k in keys]
    comp = ((W - ce_l) / 2, y_keys0 + key_d + d.wall, ce_l, ce_w)
    esp = (W / 2, comp[1] + ce_w / 2, ctrl["length"], ctrl["width"])

    screw_d = f.screw_diameter
    screws = [(SCREW_INSET, SCREW_INSET), (W - SCREW_INSET, SCREW_INSET),
              (SCREW_INSET, D - SCREW_INSET), (W - SCREW_INSET, D - SCREW_INSET)]
    standoff = ctrl["bottom_h"] + 1.0
    need = standoff + ctrl["pcb_t"] + ctrl["top_h"] + 0.5
    t_mid = d.middle_thickness
    if t_mid < need:
        notes.append(f"Capa intermedia aumentada de {t_mid} a {need:.1f} mm para alojar el controlador.")
        t_mid = need
    plan = Plan(p=p, sw=sw, ctrl=ctrl, keys=shifted, W=W, D=D, t_plate=d.plate_thickness,
                t_mid=t_mid, t_base=d.base_thickness, z_base=0.0, z_mid=d.base_thickness,
                z_plate=d.base_thickness + t_mid, comp=comp, esp=esp, screws=screws,
                boss_d=screw_d + 2 * 1.6, hole_d=screw_d + f.tolerance, notes=notes, standoff_h=standoff)
    plan.tracks = build_tracks(plan, rows)
    return plan


def build_tracks(pl: Plan, rows: list) -> list[Track]:
    p, sw, keys = pl.p, pl.sw, pl.keys
    w, d = p.wiring, p.dimensions
    y_top = pl.comp[1] + 0.5          # las pistas terminan dentro del compartimento
    copper = w.system == "copper"
    tw = w.tape_width if copper else w.channel_width
    row_dy = -0.5 if copper else 0.0
    tracks: list[Track] = []
    # Columnas (cara superior de la capa intermedia): pin 2 de cada tecla, hacia el compartimento
    cols = sorted({k.col for k in keys})
    for c in cols:
        ks = sorted([k for k in keys if k.col == c], key=lambda k: k.y)
        pts = [pin_xy(k, sw, 1) for k in ks]
        pts.append((pts[-1][0], y_top))
        tracks.append(Track(f"C{c}", "col", "top", pts, tw))
    # Filas (cara inferior): pin 1 de cada tecla, de izquierda a derecha y luego carril lateral hacia arriba
    for i, r in enumerate(rows):  # rows ordenadas de abajo (y menor) a arriba
        ks = sorted([k for k in keys if k.row == r], key=lambda k: k.x)
        pts = [(pin_xy(k, sw, 0)[0], pin_xy(k, sw, 0)[1] + row_dy) for k in ks]
        if copper:
            lane_x = d.wall + tw / 2 + i * (tw + w.track_gap)
            pts = [(lane_x, pts[0][1])] + pts
            y_end = y_top + (len(rows) - 1 - i) * (tw + w.track_gap)   # extremos escalonados: sin cruces
            pts = pts + []
            lane = [(lane_x, pts[0][1]), (lane_x, y_end), (pl.comp[0] + 1.5, y_end)]
            tracks.append(Track(f"R{r}", "row", "bottom", pts, tw))
            tracks.append(Track(f"R{r}", "row", "bottom", lane, tw))
        else:
            lane_x = d.wall + tw / 2
            tracks.append(Track(f"R{r}", "row", "bottom", [(lane_x, pts[0][1])] + pts, tw))
    if not copper:
        lane_x = d.wall + tw / 2
        ys = [min(pt[1] for t in tracks if t.kind == "row" for pt in t.pts), y_top]
        tracks.append(Track("BUS", "bus", "bottom", [(lane_x, ys[0]), (lane_x, ys[1]), (pl.comp[0] + 1.5, ys[1])], tw))
    return tracks
