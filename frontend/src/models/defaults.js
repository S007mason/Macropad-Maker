// Espejo de cad-service/app/models/params.py (única definición paramétrica)
export const PITCH = 19.05;

export function defaultParams() {
  return {
    name: 'macropad',
    layout: { mode: 'grid', rows: 3, cols: 4, disabled: [], gap_x: 0, gap_y: 0, row_stagger: [], keys: [] },
    switch: { type: 'mx', tolerance: 0, notches: true },
    dimensions: { margin: 8, wall: 2.4, corner_radius: 3, plate_thickness: 1.5, middle_thickness: 10, base_thickness: 3 },
    fabrication: { tolerance: 0.2, screw_diameter: 2.5, screw_head_diameter: 4.8, layer_height: 0.2, nozzle: 0.4 },
    wiring: { system: 'internal', channel_width: 5, tape_width: 3, track_gap: 1.5, groove_depth: 0.6 },
    electronics: { controller: 'esp32_devkit_v1_30', usb_side: 'left', clearance: 0.8, custom_length: null, custom_width: null, row_pins: [], col_pins: [] },
  };
}

export const FIELDS = [
  { section: 'Teclas', path: 'layout.rows', label: 'Filas', type: 'number', min: 1, max: 12, step: 1, grid: true },
  { section: 'Teclas', path: 'layout.cols', label: 'Columnas', type: 'number', min: 1, max: 12, step: 1, grid: true },
  { section: 'Teclas', path: 'layout.gap_x', label: 'Separación horizontal extra (mm)', type: 'number', min: 0, max: 30, step: 0.5, grid: true },
  { section: 'Teclas', path: 'layout.gap_y', label: 'Separación vertical extra (mm)', type: 'number', min: 0, max: 30, step: 0.5, grid: true },
  { section: 'Switch', path: 'switch.type', label: 'Tipo', type: 'select', options: [['mx', 'MX (14 mm)']] },
  { section: 'Switch', path: 'switch.tolerance', label: 'Tolerancia del hueco (mm)', type: 'number', min: -0.3, max: 0.6, step: 0.05 },
  { section: 'Switch', path: 'switch.notches', label: 'Muescas de retención', type: 'checkbox' },
  { section: 'Dimensiones y capas', path: 'dimensions.margin', label: 'Margen exterior (mm)', type: 'number', min: 4, max: 40, step: 0.5 },
  { section: 'Dimensiones y capas', path: 'dimensions.wall', label: 'Pared (mm)', type: 'number', min: 1.2, max: 8, step: 0.2 },
  { section: 'Dimensiones y capas', path: 'dimensions.corner_radius', label: 'Radio de esquina (mm)', type: 'number', min: 0, max: 15, step: 0.5 },
  { section: 'Dimensiones y capas', path: 'dimensions.plate_thickness', label: 'Placa superior (mm)', type: 'number', min: 1.2, max: 4, step: 0.1 },
  { section: 'Dimensiones y capas', path: 'dimensions.middle_thickness', label: 'Capa intermedia (mm)', type: 'number', min: 5, max: 30, step: 0.5 },
  { section: 'Dimensiones y capas', path: 'dimensions.base_thickness', label: 'Base inferior (mm)', type: 'number', min: 2, max: 10, step: 0.5 },
  { section: 'Fabricación', path: 'fabrication.tolerance', label: 'Tolerancia de encaje (mm)', type: 'number', min: 0, max: 0.6, step: 0.05 },
  { section: 'Fabricación', path: 'fabrication.screw_diameter', label: 'Tornillo Ø (mm)', type: 'number', min: 1.6, max: 5, step: 0.1 },
  { section: 'Fabricación', path: 'fabrication.screw_head_diameter', label: 'Cabeza de tornillo Ø (mm)', type: 'number', min: 3, max: 9, step: 0.1 },
  { section: 'Fabricación', path: 'fabrication.layer_height', label: 'Altura de capa (mm)', type: 'number', min: 0.05, max: 0.4, step: 0.05 },
  { section: 'Fabricación', path: 'fabrication.nozzle', label: 'Boquilla (mm)', type: 'number', min: 0.2, max: 1, step: 0.05 },
  { section: 'Cableado', path: 'wiring.system', label: 'Sistema', type: 'select', options: [['internal', 'A · Cableado interno entre capas'], ['copper', 'B · Cinta de cobre adhesiva']] },
  { section: 'Cableado', path: 'wiring.channel_width', label: 'Ancho de canal (mm)', type: 'number', min: 3, max: 15, step: 0.5, only: 'internal' },
  { section: 'Cableado', path: 'wiring.tape_width', label: 'Ancho de cinta (mm)', type: 'number', min: 2, max: 10, step: 0.5, only: 'copper' },
  { section: 'Cableado', path: 'wiring.track_gap', label: 'Separación entre pistas (mm)', type: 'number', min: 0.8, max: 6, step: 0.1, only: 'copper' },
  { section: 'Cableado', path: 'wiring.groove_depth', label: 'Profundidad de guía (mm)', type: 'number', min: 0.2, max: 1.5, step: 0.1, only: 'copper' },
  { section: 'Electrónica', path: 'electronics.controller', label: 'Controlador', type: 'select', options: [] },
  { section: 'Electrónica', path: 'electronics.usb_side', label: 'Lado USB', type: 'select', options: [['left', 'Izquierda'], ['right', 'Derecha']] },
  { section: 'Electrónica', path: 'electronics.clearance', label: 'Holgura de montaje (mm)', type: 'number', min: 0.2, max: 3, step: 0.1 },
  { section: 'Electrónica', path: 'electronics.custom_length', label: 'Largo personalizado (mm)', type: 'number', min: 15, max: 100, step: 0.1, nullable: true, only: 'custom' },
  { section: 'Electrónica', path: 'electronics.custom_width', label: 'Ancho personalizado (mm)', type: 'number', min: 10, max: 60, step: 0.1, nullable: true, only: 'custom' },
];
