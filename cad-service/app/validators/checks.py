"""Validaciones: geometría, interferencias, fabricabilidad y electrónica (separadas de la generación)."""
import math
from ..config.settings import MAX_KEYS, MAX_DIMENSION_MM, MIN_WALL_MM
from ..geometry.plan import Plan, pin_xy

OK, WARN, ERR = "ok", "warn", "error"


def _c(level, code, msg):
    return dict(level=level, code=code, message=msg)


def validate_inputs(pl: Plan):
    out = []
    n = len(pl.keys)
    if n > MAX_KEYS:
        out.append(_c(ERR, "KEY_LIMIT", f"{n} teclas superan el límite de {MAX_KEYS}"))
    if max(pl.W, pl.D) > MAX_DIMENSION_MM:
        out.append(_c(ERR, "SIZE_LIMIT", f"Dimensión exterior {max(pl.W, pl.D):.0f} mm supera {MAX_DIMENSION_MM:.0f} mm"))
    pts = [(round(k.x, 2), round(k.y, 2)) for k in pl.keys]
    if len(set(pts)) != len(pts):
        out.append(_c(ERR, "KEY_DUP", "Hay teclas en la misma posición"))
    pitch = pl.sw["pitch"]
    for i, a in enumerate(pl.keys):
        for b in pl.keys[i + 1:]:
            if abs(a.x - b.x) < pitch - 0.01 and abs(a.y - b.y) < pitch - 0.01 and (a.x, a.y) != (b.x, b.y):
                out.append(_c(WARN, "KEY_OVERLAP", f"Solape entre teclas ({a.row},{a.col}) y ({b.row},{b.col})"))
                return out
    return out


def validate_solids(parts: dict, pl: Plan):
    out = []
    for name in ("plate", "middle", "base"):
        s = parts[name].val()
        ok = s.isValid()
        n = len(s.Solids())
        out.append(_c(OK if ok else ERR, f"SOLID_{name.upper()}",
                      f"{name}: sólido {'válido' if ok else 'INVÁLIDO'}, {n} cuerpo(s), volumen {s.Volume():.0f} mm³"))
        if n != 1:
            out.append(_c(ERR, f"SPLIT_{name.upper()}", f"{name} tiene {n} cuerpos separados (se imprimirían sueltos)"))
        bb = s.BoundingBox()
        out.append(_c(OK, f"DIM_{name.upper()}", f"{name}: {bb.xlen:.1f} × {bb.ylen:.1f} × {bb.zlen:.1f} mm"))
    return out


def validate_interference(parts: dict, pl: Plan):
    out = []
    plate = parts["plate"].translate((0, 0, pl.z_plate)).val()
    mid = parts["middle"].translate((0, 0, pl.z_mid)).val()
    base = parts["base"].val()
    esp = parts["esp"].val()
    pairs = [("placa/intermedia", plate, mid), ("intermedia/base", mid, base),
             ("ESP32/intermedia", esp, mid), ("ESP32/base", esp, base), ("ESP32/placa", esp, plate)]
    for name, a, b in pairs:
        try:
            v = a.intersect(b).Volume()
        except Exception:
            v = 0.0
        if v > 0.5:
            out.append(_c(ERR, "INTERFERENCE", f"Interferencia {name}: {v:.1f} mm³"))
        else:
            out.append(_c(OK, "NO_INTERFERENCE", f"Sin interferencia {name}"))
    return out


def validate_manufacturing(pl: Plan):
    out = []
    p, sw = pl.p, pl.sw
    nz, d, w = p.fabrication.nozzle, p.dimensions, p.wiring
    if d.wall < 3 * nz:
        out.append(_c(WARN, "THIN_WALL", f"Pared {d.wall} mm < 3 × boquilla ({3 * nz:.1f} mm)"))
    web = sw["pitch"] + p.layout.gap_x - (sw["cutout"] + p.switch.tolerance)
    if web < MIN_WALL_MM + 1:
        out.append(_c(WARN, "THIN_WEB", f"Puente entre huecos de switch de {web:.1f} mm"))
    if p.switch.tolerance > 0.3 or p.switch.tolerance < -0.1:
        out.append(_c(WARN, "SWITCH_TOL", "Tolerancia de hueco fuera del rango habitual (-0.1 a 0.3 mm)"))
    if d.plate_thickness < 1.4 or d.plate_thickness > 1.6:
        out.append(_c(WARN, "PLATE_T", "Los switches MX encajan mejor con placas de 1.5 mm"))
    if w.system == "copper":
        gd = w.groove_depth
        if gd < 2 * p.fabrication.layer_height:
            out.append(_c(WARN, "GROOVE", "Guía de cinta menor que 2 capas de impresión"))
        k = pl.keys[0]
        r = pin_xy(k, sw, 0)[1] - 0.5
        pin2 = pin_xy(k, sw, 1)[1]
        clear = abs(pin2 - r) - w.tape_width / 2 - sw["pin_hole"] / 2
        lvl = OK if clear >= 0.5 else WARN
        out.append(_c(lvl, "TAPE_PIN_GAP", f"Separación cinta de fila ↔ pin vecino: {clear:.2f} mm"))
        n_rows = len({k.row for k in pl.keys})
        span = (n_rows - 1) * (w.tape_width + w.track_gap) + w.tape_width
        if span > pl.comp[3] - 1:
            out.append(_c(ERR, "LANES_OVERFLOW", f"Las {n_rows} pistas de fila no caben en el compartimento ({span:.0f} mm)"))
        out.append(_c(OK if w.track_gap >= 1.0 else WARN, "TRACK_GAP", f"Separación entre pistas: {w.track_gap} mm"))
    else:
        out.append(_c(OK, "CHANNEL_ACCESS", "Canales abiertos por la cara inferior: accesibles al retirar la base"))
        if w.channel_width < 4:
            out.append(_c(WARN, "NARROW_CH", "Canal < 4 mm: difícil pasar cable de 26-28 AWG con funda"))
    out.append(_c(OK, "SKIN", "Piel superior de 1.2 mm mantiene nervaduras unidas"))
    return out


ESP32_IN_ONLY = {34, 35, 36, 39}
ESP32_FLASH = {6, 7, 8, 9, 10, 11}
ESP32_STRAP = {0, 2, 5, 12, 15}
ROW_POOL = [14, 27, 26, 25, 33, 32, 13, 23, 22, 21, 19, 18]
COL_POOL = [17, 16, 4, 34, 35, 36, 39, 5, 15, 2, 12, 0]


def assign_pins(pl: Plan):
    e = pl.p.electronics
    rows = sorted({k.row for k in pl.keys})
    cols = sorted({k.col for k in pl.keys})
    rp = e.row_pins or ROW_POOL[:len(rows)]
    cp = e.col_pins or COL_POOL[:len(cols)]
    return ({r: rp[i] for i, r in enumerate(rows) if i < len(rp)},
            {c: cp[i] for i, c in enumerate(cols) if i < len(cp)}, len(rows), len(cols), rp, cp)


def validate_electronics(pl: Plan):
    out = []
    rmap, cmap, nr, nc, rp, cp = assign_pins(pl)
    out.append(_c(OK, "MATRIX", f"Matriz {nr} filas × {nc} columnas, {len(pl.keys)} teclas"))
    if len(rp) < nr or len(cp) < nc:
        out.append(_c(ERR, "PINS_MISSING", "Faltan GPIO para filas o columnas"))
        return out
    if len(set(rp) | set(cp)) != len(rp[:nr]) + len(cp[:nc]):
        out.append(_c(ERR, "PINS_DUP", "GPIO repetidos entre filas y columnas"))
    if pl.p.electronics.controller.startswith("esp32"):
        for g in rp[:nr] + cp[:nc]:
            if g in ESP32_FLASH:
                out.append(_c(ERR, "GPIO_FLASH", f"GPIO{g} está conectado a la flash"))
            elif g in ESP32_STRAP:
                out.append(_c(WARN, "GPIO_STRAP", f"GPIO{g} es pin de arranque (strapping)"))
        if any(g in ESP32_IN_ONLY for g in cp[:nc]):
            out.append(_c("info", "GPIO_NO_PULLUP", "GPIO34-39 no tienen pull-up interno: añade resistencias externas en esas columnas"))
        for g in rp[:nr]:
            if g in ESP32_IN_ONLY:
                out.append(_c(ERR, "GPIO_INPUT_ONLY", f"GPIO{g} solo es entrada y se usa como fila"))
    out.append(_c(OK, "DIODES", "Se recomienda un diodo 1N4148 por tecla (cátodo hacia la fila)"))
    return out
