"""Orquesta: parámetros → plan → piezas → validación → archivos + metadatos."""
import base64
import tempfile
from pathlib import Path
from ..models.params import MacropadParams
from ..geometry.plan import build_plan
from ..geometry.catalog import SWITCHES, CONTROLLERS
from ..validators import checks
from ..exporters.stl import export_stl
from ..exporters.schematic import render_schematic
from ..exporters.pdf import render_instructions
from .assembly import generate_all


def run(p: MacropadParams) -> dict:
    pl = build_plan(p)
    report = checks.validate_inputs(pl)
    if any(c["level"] == "error" for c in report):
        return dict(ok=False, checks=report, files={}, meta=None)
    parts = generate_all(pl)
    report += checks.validate_solids(parts, pl)
    report += checks.validate_interference(parts, pl)
    report += checks.validate_manufacturing(pl)
    report += checks.validate_electronics(pl)
    report += [dict(level="info", code="NOTE", message=n) for n in pl.notes]
    ok = not any(c["level"] == "error" for c in report)

    files: dict[str, bytes] = {}
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        for name, key in (("placa_superior.stl", "plate"), ("capa_intermedia.stl", "middle"),
                          ("base_inferior.stl", "base"), ("ensamblaje.stl", "assembly")):
            export_stl(parts[key], tmp / name)
        export_stl(parts["esp"], tmp / "_esp32.stl")
        render_schematic(pl, tmp / "esquema_cableado.png")
        render_instructions(pl, tmp / "esquema_cableado.png", tmp / "instrucciones_montaje.pdf", report)
        for f in tmp.iterdir():
            files[f.name] = f.read_bytes()

    rmap, cmap, *_ = checks.assign_pins(pl)
    meta = dict(
        outer=dict(w=pl.W, d=pl.D, h=pl.total_height),
        z=dict(base=pl.z_base, middle=pl.z_mid, plate=pl.z_plate),
        thickness=dict(base=pl.t_base, middle=pl.t_mid, plate=pl.t_plate),
        keys=[dict(row=k.row, col=k.col, x=k.x, y=k.y) for k in pl.keys],
        tracks=[dict(id=t.id, kind=t.kind, face=t.face, pts=t.pts, width=t.width) for t in pl.tracks],
        compartment=dict(x=pl.comp[0], y=pl.comp[1], dx=pl.comp[2], dy=pl.comp[3]),
        controller=dict(name=pl.ctrl["name"], cx=pl.esp[0], cy=pl.esp[1], length=pl.esp[2], width=pl.esp[3],
                        z=pl.z_base + pl.t_base + pl.standoff_h),
        screws=pl.screws, pins=dict(rows=rmap, cols=cmap), wiring=p.wiring.system,
    )
    return dict(ok=ok, checks=report, files=files, meta=meta)


def encode(result: dict) -> dict:
    return dict(ok=result["ok"], checks=result["checks"], meta=result["meta"],
                files={k: base64.b64encode(v).decode() for k, v in result["files"].items()})


def catalog() -> dict:
    return dict(
        switches={k: dict(name=v["name"], pitch=v["pitch"], cutout=v["cutout"]) for k, v in SWITCHES.items()},
        controllers={k: dict(name=v["name"], length=v["length"], width=v["width"]) for k, v in CONTROLLERS.items()},
    )
