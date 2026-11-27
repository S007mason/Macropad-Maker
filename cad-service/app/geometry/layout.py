"""Layout → posiciones de teclas. Separado de la mecánica y de la electrónica."""
from dataclasses import dataclass
from ..models.params import MacropadParams
from .catalog import SWITCHES


@dataclass
class Key:
    row: int
    col: int
    x: float
    y: float


def compute_keys(p: MacropadParams) -> list[Key]:
    pitch = SWITCHES[p.switch.type]["pitch"]
    L = p.layout
    if L.mode == "custom":
        return [Key(k.row, k.col, k.x, k.y) for k in L.keys]
    px, py = pitch + L.gap_x, pitch + L.gap_y
    off = set(map(tuple, L.disabled))
    keys = []
    for r in range(L.rows):
        st = L.row_stagger[r] if r < len(L.row_stagger) else 0.0
        for c in range(L.cols):
            if (r, c) in off:
                continue
            keys.append(Key(r, c, c * px + st, -r * py))
    return keys


def bounds(keys: list[Key], pitch: float):
    h = pitch / 2
    return (min(k.x for k in keys) - h, max(k.x for k in keys) + h,
            min(k.y for k in keys) - h, max(k.y for k in keys) + h)
