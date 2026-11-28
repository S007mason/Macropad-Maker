"""Definición paramétrica del macropad (única fuente de verdad para visor y exportación)."""
from typing import Literal, Optional
from pydantic import BaseModel, Field, model_validator


class CustomKey(BaseModel):
    row: int = Field(ge=0, le=31)
    col: int = Field(ge=0, le=31)
    x: float = Field(ge=-400, le=400, description="Centro X en mm")
    y: float = Field(ge=-400, le=400, description="Centro Y en mm (Y+ = parte trasera)")


class Layout(BaseModel):
    mode: Literal["grid", "custom"] = "grid"
    rows: int = Field(3, ge=1, le=12)
    cols: int = Field(4, ge=1, le=12)
    disabled: list[tuple[int, int]] = Field(default_factory=list, description="Posiciones vacías (fila, col)")
    gap_x: float = Field(0.0, ge=0, le=30, description="Separación extra horizontal sobre 19.05 mm")
    gap_y: float = Field(0.0, ge=0, le=30)
    row_stagger: list[float] = Field(default_factory=list, description="Desplazamiento X por fila (mm)")
    keys: list[CustomKey] = Field(default_factory=list)


class Switch(BaseModel):
    type: str = "mx"
    tolerance: float = Field(0.0, ge=-0.3, le=0.6, description="Holgura añadida al hueco 14.0 mm")
    notches: bool = True


class Dimensions(BaseModel):
    margin: float = Field(8.0, ge=4, le=40, description="Borde alrededor de las teclas")
    wall: float = Field(2.4, ge=1.2, le=8)
    corner_radius: float = Field(3.0, ge=0, le=15)
    plate_thickness: float = Field(1.5, ge=1.2, le=4)
    middle_thickness: float = Field(10.0, ge=5, le=30)
    base_thickness: float = Field(3.0, ge=2, le=10)


class Fabrication(BaseModel):
    tolerance: float = Field(0.2, ge=0, le=0.6, description="Holgura general de encaje")
    screw_diameter: float = Field(2.5, ge=1.6, le=5)
    screw_head_diameter: float = Field(4.8, ge=3, le=9)
    layer_height: float = Field(0.2, ge=0.05, le=0.4)
    nozzle: float = Field(0.4, ge=0.2, le=1.0)


class Wiring(BaseModel):
    system: Literal["internal", "copper"] = "internal"
    channel_width: float = Field(5.0, ge=3, le=15)
    tape_width: float = Field(3.0, ge=2, le=10)
    track_gap: float = Field(1.5, ge=0.8, le=6)
    groove_depth: float = Field(0.6, ge=0.2, le=1.5)


class Electronics(BaseModel):
    controller: str = "esp32_devkit_v1_30"
    usb_side: Literal["left", "right"] = "left"
    clearance: float = Field(0.8, ge=0.2, le=3)
    custom_length: Optional[float] = Field(None, ge=15, le=100)
    custom_width: Optional[float] = Field(None, ge=10, le=60)
    row_pins: list[int] = Field(default_factory=list)
    col_pins: list[int] = Field(default_factory=list)


class MacropadParams(BaseModel):
    name: str = Field("macropad", max_length=60)
    layout: Layout = Layout()
    switch: Switch = Switch()
    dimensions: Dimensions = Dimensions()
    fabrication: Fabrication = Fabrication()
    wiring: Wiring = Wiring()
    electronics: Electronics = Electronics()

    @model_validator(mode="after")
    def _check(self):
        if self.layout.mode == "custom" and not self.layout.keys:
            raise ValueError("layout.mode=custom requiere layout.keys")
        return self
