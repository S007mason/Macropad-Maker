# Arquitectura
- **Frontend**: JS vanilla + Vite. El formulario se genera desde `src/models/defaults.js` (espejo de `cad-service/app/models/params.py`). El visor carga los **mismos STL** que se exportan, más una capa de pistas/canales calculada por el motor (`meta.tracks`): visor y exportación comparten una sola definición paramétrica.
- **Backend (Java)**: autenticación JWT stateless (el *logout* incrementa `token_version` e invalida los tokens), proyectos por propietario, validación previa, llamada HTTP interna al CAD, escritura de archivos en `storage/`, metadatos en SQL.
- **CAD (Python)**: `params → plan → piezas → validación → archivos`. Módulos: `geometry/` (layout, plan, primitivas), `generators/` (placa, intermedia, base, maqueta ESP32, ensamblaje), `validators/`, `exporters/`.
- **Separaciones**: layout (`geometry/layout.py`) ≠ mecánica (`generators/`) ≠ eléctrica (`validators/checks.py: assign_pins`, `validate_electronics`). Catálogos de switches y controladores en `geometry/catalog.py`.

## Flujo "Generar"
`POST /api/generate {projectId?, params}` → validación Java → `POST cad-service/generate` → JSON con archivos en base64 + `meta` + `checks` → Java guarda en `storage/(projects|temporary)/{userId}/{generationId}/`, registra `generations` y `generated_files`, añade `configuracion.json` y `macropad.zip`.

## API (todas bajo `/api`, Bearer token salvo health/auth)
`POST auth/register|login|logout` · `GET|POST projects` · `GET|PUT|DELETE projects/{id}` · `POST generate` · `GET generations/{id}/files/{name}` · `GET catalog` · `GET health`.
