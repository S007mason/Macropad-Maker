from ..geometry.plan import Plan
from ..geometry.primitives import fuse_all
from .plate import generate_plate
from .middle import generate_middle
from .base import generate_base
from .esp32_model import generate_controller_model


def generate_all(pl: Plan) -> dict:
    """Devuelve piezas en coordenadas locales (cada una apoyada en z=0 salvo el ensamblaje)."""
    plate, mid, base = generate_plate(pl), generate_middle(pl), generate_base(pl)
    esp = generate_controller_model(pl)
    assembly = fuse_all([
        base,
        mid.translate((0, 0, pl.z_mid)),
        plate.translate((0, 0, pl.z_plate)),
    ])
    return dict(plate=plate, middle=mid, base=base, esp=esp, assembly=assembly)
