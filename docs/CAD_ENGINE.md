# Motor CAD
Unidades: mm. Origen en la esquina frontal-izquierda de la caja; Y+ es la parte trasera (donde va el controlador).

**Placa superior** (`plate.py`): huecos 14.0 mm + `switch.tolerance` (el cuerpo del switch mide 15.6 mm: son medidas distintas), muescas de retención, taladros piloto para tornillo autorroscante.
**Capa intermedia** (`middle.py`): compartimento del controlador, ventana USB lateral, ventana GPIO trasera, pilares de tornillo. Interno: cavidades de soldadura 14 × 10 mm por tecla y canales abiertos por abajo con piel superior de 1.2 mm (mantiene la pieza en un solo cuerpo). Cobre: agujeros de pin, guías y zonas de soldadura.
**Base inferior** (`base.py`): tapa desmontable con tornillos avellanados, apoyos y topes del controlador.
**Ensamblaje**: base + intermedia + placa apiladas (la maqueta ESP32 solo se usa para validar y visualizar).

## Validaciones (`validators/checks.py`)
Límites (teclas, tamaño) · solapes de teclas · sólidos válidos y de un solo cuerpo · dimensiones por pieza · interferencias entre pares (volumen de intersección) · paredes/puentes/tolerancias · separación cinta↔pin · accesibilidad de canales · matriz y GPIO.
Límites de recursos: `CAD_MAX_KEYS`, `CAD_MAX_DIMENSION_MM`, 2 generaciones simultáneas, timeout 90 s.

## Añadir un switch o un controlador
Añade una entrada en `geometry/catalog.py` (`SWITCHES`, `CONTROLLERS`) y su opción en `defaults.js`.
