# Electrónica
Matriz filas × columnas con un diodo 1N4148 por tecla (cátodo hacia la fila). Filas = salidas, columnas = entradas con pull-up interno.
Asignación automática de GPIO (`ROW_POOL`/`COL_POOL`), sobrescribible con `electronics.row_pins/col_pins`. Reglas validadas: sin repetidos, GPIO 6–11 prohibidos (flash), 34–39 solo entrada (error si es fila), 0/2/5/12/15 aviso (arranque).
Controladores en catálogo: ESP32 DevKit V1 (51.5 × 28.5), DevKitC V4 (54.4 × 27.9), S3-DevKitC-1 (69.6 × 25.4) y personalizado. **Las dimensiones son valores de referencia: mide tu placa** y usa `custom_length/custom_width`.
Extensión prevista: encoders, OLED/TFT, Pro Micro, Pico, PCB propia → nuevas entradas de catálogo + módulos en `generators/`.
