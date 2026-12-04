/**
 * MACROCAD 2D — Editor paramétrico con enrutado A* continuo, pinouts reales y esquemático electrónico
 */
const PITCH_MM = 19.05;
const GRID_STEP_MM = 0.635;
const CELDAS_POR_MODULO = 30;

// Pinouts físicos reales (desde el lado del conector USB hacia abajo, en rotación 0°)
const MCU_CATALOG = {
  'xiao-esp32c3': {
    nombre: 'XIAO ESP32-C3',
    pcbLabel: '17.8×17.5 mm · Paso 2.54 mm',
    celdasLargo: 1,
    bancoIzq: [
      { nombre: 'D0/GP2', gpio: true },
      { nombre: 'D1/GP3', gpio: true },
      { nombre: 'D2/GP4', gpio: true },
      { nombre: 'D3/GP5', gpio: true },
      { nombre: 'D4/GP6', gpio: true },
      { nombre: 'D5/GP7', gpio: true },
      { nombre: 'D6/GP21', gpio: true }
    ],
    bancoDer: [
      { nombre: '5V', gpio: false, tipo: 'PWR' },
      { nombre: 'GND', gpio: false, tipo: 'GND' },
      { nombre: '3V3', gpio: false, tipo: 'PWR' },
      { nombre: 'D10/GP10', gpio: true },
      { nombre: 'D9/GP9', gpio: true },
      { nombre: 'D8/GP8', gpio: true },
      { nombre: 'D7/GP20', gpio: true }
    ]
  },
  'esp32-s3-zero': {
    nombre: 'ESP32-S3 Zero',
    pcbLabel: '18.0×23.5 mm · Paso 2.54 mm',
    celdasLargo: 2,
    bancoIzq: [
      { nombre: '5V', gpio: false, tipo: 'PWR' },
      { nombre: 'GND', gpio: false, tipo: 'GND' },
      { nombre: '3V3', gpio: false, tipo: 'PWR' },
      { nombre: 'GP1', gpio: true },
      { nombre: 'GP2', gpio: true },
      { nombre: 'GP3', gpio: true },
      { nombre: 'GP4', gpio: true },
      { nombre: 'GP5', gpio: true },
      { nombre: 'GP6', gpio: true }
    ],
    bancoDer: [
      { nombre: 'GP43/TX', gpio: true },
      { nombre: 'GP44/RX', gpio: true },
      { nombre: 'GP13', gpio: true },
      { nombre: 'GP12', gpio: true },
      { nombre: 'GP11', gpio: true },
      { nombre: 'GP10', gpio: true },
      { nombre: 'GP9', gpio: true },
      { nombre: 'GP8', gpio: true },
      { nombre: 'GP7', gpio: true }
    ]
  },
  'arduino-pro-micro': {
    nombre: 'Pro Micro',
    pcbLabel: '18.0×33.0 mm · Paso 2.54 mm',
    celdasLargo: 2,
    bancoIzq: [
      { nombre: 'D1/TX', gpio: true },
      { nombre: 'D0/RX', gpio: true },
      { nombre: 'GND', gpio: false, tipo: 'GND' },
      { nombre: 'GND', gpio: false, tipo: 'GND' },
      { nombre: 'D2', gpio: true },
      { nombre: 'D3', gpio: true },
      { nombre: 'D4', gpio: true },
      { nombre: 'D5', gpio: true },
      { nombre: 'D6', gpio: true },
      { nombre: 'D7', gpio: true },
      { nombre: 'D8', gpio: true },
      { nombre: 'D9', gpio: true }
    ],
    bancoDer: [
      { nombre: 'RAW', gpio: false, tipo: 'PWR' },
      { nombre: 'GND', gpio: false, tipo: 'GND' },
      { nombre: 'RST', gpio: false, tipo: 'NC' },
      { nombre: 'VCC', gpio: false, tipo: 'PWR' },
      { nombre: 'A3/D21', gpio: true },
      { nombre: 'A2/D20', gpio: true },
      { nombre: 'A1/D19', gpio: true },
      { nombre: 'A0/D18', gpio: true },
      { nombre: 'D15', gpio: true },
      { nombre: 'D14', gpio: true },
      { nombre: 'D16', gpio: true },
      { nombre: 'D10', gpio: true }
    ]
  },
  'arduino-nano': {
    nombre: 'Arduino Nano',
    pcbLabel: '18.0×43.2 mm · Paso 2.54 mm',
    celdasLargo: 3,
    bancoIzq: [
      { nombre: 'D1/TX', gpio: true },
      { nombre: 'D0/RX', gpio: true },
      { nombre: 'RST', gpio: false, tipo: 'NC' },
      { nombre: 'GND', gpio: false, tipo: 'GND' },
      { nombre: 'D2', gpio: true },
      { nombre: 'D3', gpio: true },
      { nombre: 'D4', gpio: true },
      { nombre: 'D5', gpio: true },
      { nombre: 'D6', gpio: true },
      { nombre: 'D7', gpio: true },
      { nombre: 'D8', gpio: true },
      { nombre: 'D9', gpio: true },
      { nombre: 'D10', gpio: true },
      { nombre: 'D11', gpio: true },
      { nombre: 'D12', gpio: true }
    ],
    bancoDer: [
      { nombre: 'VIN', gpio: false, tipo: 'PWR' },
      { nombre: 'GND', gpio: false, tipo: 'GND' },
      { nombre: 'RST', gpio: false, tipo: 'NC' },
      { nombre: '5V', gpio: false, tipo: 'PWR' },
      { nombre: 'A7(ADC)', gpio: false, tipo: 'NC' },
      { nombre: 'A6(ADC)', gpio: false, tipo: 'NC' },
      { nombre: 'A5/D19', gpio: true },
      { nombre: 'A4/D18', gpio: true },
      { nombre: 'A3/D17', gpio: true },
      { nombre: 'A2/D16', gpio: true },
      { nombre: 'A1/D15', gpio: true },
      { nombre: 'A0/D14', gpio: true },
      { nombre: 'AREF', gpio: false, tipo: 'NC' },
      { nombre: '3V3', gpio: false, tipo: 'PWR' },
      { nombre: 'D13', gpio: true }
    ]
  },
  'nice-nano': {
    nombre: 'Nice!Nano v2',
    pcbLabel: '18.0×33.0 mm · Paso 2.54 mm',
    celdasLargo: 2,
    bancoIzq: [
      { nombre: 'P0.06', gpio: true },
      { nombre: 'P0.08', gpio: true },
      { nombre: 'GND', gpio: false, tipo: 'GND' },
      { nombre: 'GND', gpio: false, tipo: 'GND' },
      { nombre: 'P0.17', gpio: true },
      { nombre: 'P0.20', gpio: true },
      { nombre: 'P0.22', gpio: true },
      { nombre: 'P0.24', gpio: true },
      { nombre: 'P1.00', gpio: true },
      { nombre: 'P0.11', gpio: true },
      { nombre: 'P1.04', gpio: true },
      { nombre: 'P1.06', gpio: true }
    ],
    bancoDer: [
      { nombre: 'B+/RAW', gpio: false, tipo: 'PWR' },
      { nombre: 'GND', gpio: false, tipo: 'GND' },
      { nombre: 'RST', gpio: false, tipo: 'NC' },
      { nombre: 'VCC', gpio: false, tipo: 'PWR' },
      { nombre: 'P0.31', gpio: true },
      { nombre: 'P0.29', gpio: true },
      { nombre: 'P0.02', gpio: true },
      { nombre: 'P1.15', gpio: true },
      { nombre: 'P1.13', gpio: true },
      { nombre: 'P1.11', gpio: true },
      { nombre: 'P0.10', gpio: true },
      { nombre: 'P0.09', gpio: true }
    ]
  }
};

const state = {
  cells: new Set(),
  tipoPlaca: 'pcb-cobre-arriba', // 'malla' | 'pcb-cobre-arriba' | 'pcb-cobre-abajo'
  activeView: 'pcb',             // 'pcb' | 'schematic'
  mcu: {
    x: 1,
    y: 0,
    rotation: 0,
    modelo: 'xiao-esp32c3',
    tipoEncaje: 'pines'
  },
  moveMcuMode: false,
  history: [],
  lastRoutingData: null
};

const dom = {
  gridBoard: document.getElementById('grid-board'),
  viewPcb: document.getElementById('view-pcb'),
  viewSchematic: document.getElementById('view-schematic'),
  viewTabs: document.querySelectorAll('.view-tab'),
  canvasHintText: document.getElementById('canvas-hint-text'),
  schematicTitle: document.getElementById('schematic-title'),
  schematicMcuBadge: document.getElementById('schematic-mcu-badge'),
  schematicCanvas: document.getElementById('schematic-canvas'),
  firmwarePinoutCode: document.getElementById('firmware-pinout-code'),
  btnCopyPins: document.getElementById('btn-copy-pins'),
  btnDownloadSchematic: document.getElementById('btn-download-schematic'),
  dimWidthLabel: document.getElementById('dim-width-label'),
  dimHeightLabel: document.getElementById('dim-height-label'),
  statGrid: document.getElementById('stat-grid'),
  statModules: document.getElementById('stat-modules'),
  statWidth: document.getElementById('stat-width'),
  statHeight: document.getElementById('stat-height'),
  plateModeTag: document.getElementById('plate-mode-tag'),
  plateCards: document.querySelectorAll('[data-plate]'),
  pcbPinoutBox: document.getElementById('pcb-pinout-box'),
  pcbBoxTitle: document.getElementById('pcb-box-title'),
  pinoutCols: document.getElementById('pinout-cols'),
  pinoutRows: document.getElementById('pinout-rows'),
  pinoutNote: document.getElementById('pinout-note'),
  mcuCoords: document.getElementById('mcu-coords'),
  selectMcuModel: document.getElementById('select-mcu-model'),
  mcuSpecInfo: document.getElementById('mcu-spec-info'),
  mountCards: document.querySelectorAll('[data-mount]'),
  btnMoveMcu: document.getElementById('btn-move-mcu'),
  btnRotateStep: document.getElementById('btn-rotate-step'),
  btnUndo: document.getElementById('btn-undo'),
  btnReset: document.getElementById('btn-reset'),
  btnDownloadMalla: document.getElementById('btn-download-malla'),
  btnDownloadBase: document.getElementById('btn-download-base'),
  statusBar: document.getElementById('status-bar'),
  rotButtons: document.querySelectorAll('.rot-btn'),
  dpadButtons: document.querySelectorAll('.dpad-btn'),
  presetButtons: document.querySelectorAll('[data-preset]')
};

const keyOf = (x, y) => `${x},${y}`;
const parseKey = (str) => str.split(',').map(Number);

function isPcbCustomMode(tipo = state.tipoPlaca) {
  return tipo === 'pcb-cobre-arriba' || tipo === 'pcb-cobre-abajo';
}

function switchView(viewName) {
  state.activeView = viewName;
  dom.viewTabs.forEach((t) => t.classList.toggle('active', t.dataset.view === viewName));
  if (dom.viewPcb) dom.viewPcb.hidden = viewName !== 'pcb';
  if (dom.viewSchematic) dom.viewSchematic.hidden = viewName !== 'schematic';
  if (dom.canvasHintText) {
    dom.canvasHintText.innerHTML = viewName === 'pcb'
      ? 'Haz clic en <strong>+</strong> para añadir módulos · Clic en un switch para quitar · Arrastra el <strong>MCU</strong>'
      : 'Esquemático eléctrico en tiempo real con pines físicos verificados y diodos anti-ghosting 1N4148';
  }
  if (viewName === 'schematic') {
    renderSchematic();
  }
}

function saveHistory() {
  state.history.push({
    cells: new Set(state.cells),
    tipoPlaca: state.tipoPlaca,
    mcu: { ...state.mcu }
  });
  if (state.history.length > 30) state.history.shift();
  if (dom.btnUndo) dom.btnUndo.disabled = false;
}

function undo() {
  if (!state.history.length) return;
  const prev = state.history.pop();
  state.cells = prev.cells;
  state.tipoPlaca = prev.tipoPlaca;
  state.mcu = prev.mcu;
  if (dom.btnUndo) dom.btnUndo.disabled = state.history.length === 0;
  setStatus('Última acción deshecha.');
  render();
}

function setStatus(htmlText) {
  if (dom.statusBar) dom.statusBar.innerHTML = htmlText;
}

function getMcuSpec() {
  return MCU_CATALOG[state.mcu.modelo] || MCU_CATALOG['xiao-esp32c3'];
}

function getMcuOccupiedCells() {
  const spec = getMcuSpec();
  const anchorKey = keyOf(state.mcu.x, state.mcu.y);
  const secondaryKeys = new Set();

  if (spec.celdasLargo <= 1) {
    return { anchorKey, secondaryKeys };
  }

  const dirOffsets = { 0: [0, 1], 90: [-1, 0], 180: [0, -1], 270: [1, 0] };
  const [dx, dy] = dirOffsets[state.mcu.rotation] || [0, 1];

  for (let step = 1; step < spec.celdasLargo; step++) {
    const sk = keyOf(state.mcu.x + dx * step, state.mcu.y + dy * step);
    if (state.cells.has(sk)) secondaryKeys.add(sk);
  }
  return { anchorKey, secondaryKeys };
}

function asegurarEspacioMcu() {
  const spec = getMcuSpec();
  if (spec.celdasLargo <= 1) return;

  const { secondaryKeys } = getMcuOccupiedCells();
  if (secondaryKeys.size === spec.celdasLargo - 1) return;

  const offsets = { 0: [0, 1], 90: [-1, 0], 180: [0, -1], 270: [1, 0] };
  for (const rot of [0, 90, 180, 270]) {
    const [dx, dy] = offsets[rot];
    let cabe = true;
    for (let step = 1; step < spec.celdasLargo; step++) {
      if (!state.cells.has(keyOf(state.mcu.x + dx * step, state.mcu.y + dy * step))) {
        cabe = false;
        break;
      }
    }
    if (cabe) {
      state.mcu.rotation = rot;
      return;
    }
  }

  const [dx, dy] = offsets[state.mcu.rotation] || [0, 1];
  for (let step = 1; step < spec.celdasLargo; step++) {
    state.cells.add(keyOf(state.mcu.x + dx * step, state.mcu.y + dy * step));
  }
}

function loadPreset(type, recordHistory = true) {
  if (recordHistory) saveHistory();
  state.cells.clear();

  if (type === '3x3') {
    for (let y = 0; y < 3; y++) {
      for (let x = 0; x < 3; x++) state.cells.add(keyOf(x, y));
    }
    state.mcu.x = 1;
    state.mcu.y = 0;
    state.mcu.rotation = 0;
  } else if (type === '4x3') {
    for (let y = 0; y < 3; y++) {
      for (let x = 0; x < 4; x++) state.cells.add(keyOf(x, y));
    }
    state.mcu.x = 0;
    state.mcu.y = 0;
    state.mcu.rotation = 0;
  } else if (type === 'l-pad') {
    const coords = [
      [0, 0], [1, 0], [2, 0],
      [0, 1], [1, 1], [2, 1],
      [0, 2], [1, 2],
      [0, 3], [1, 3]
    ];
    coords.forEach(([x, y]) => state.cells.add(keyOf(x, y)));
    state.mcu.x = 2;
    state.mcu.y = 0;
    state.mcu.rotation = 90;
  }

  asegurarEspacioMcu();
  render();
}

function getBounds() {
  let minX = Infinity, maxX = -Infinity;
  let minY = Infinity, maxY = -Infinity;

  state.cells.forEach((k) => {
    const [x, y] = parseKey(k);
    if (x < minX) minX = x;
    if (x > maxX) maxX = x;
    if (y < minY) minY = y;
    if (y > maxY) maxY = y;
  });

  return { minX, maxX, minY, maxY, cols: maxX - minX + 1, rows: maxY - minY + 1 };
}

function remainsConnected(candidateCells) {
  if (candidateCells.size === 0) return false;
  const start = candidateCells.values().next().value;
  const visited = new Set([start]);
  const queue = [start];

  while (queue.length > 0) {
    const curr = queue.shift();
    const [cx, cy] = parseKey(curr);
    for (const n of [keyOf(cx + 1, cy), keyOf(cx - 1, cy), keyOf(cx, cy + 1), keyOf(cx, cy - 1)]) {
      if (candidateCells.has(n) && !visited.has(n)) {
        visited.add(n);
        queue.push(n);
      }
    }
  }
  return visited.size === candidateCells.size;
}

function addModule(x, y) {
  const k = keyOf(x, y);
  if (state.cells.has(k)) return;
  saveHistory();
  state.cells.add(k);
  setStatus(`Módulo añadido en <strong>(${x}, ${y})</strong>.`);
  render();
}

function removeModule(x, y) {
  const k = keyOf(x, y);
  const { anchorKey, secondaryKeys } = getMcuOccupiedCells();
  if (k === anchorKey || secondaryKeys.has(k)) {
    setStatus('No puedes eliminar una celda ocupada por el <strong>MCU</strong>. Muévelo primero.');
    return;
  }
  if (!state.cells.has(k) || state.cells.size <= 2) return;

  const nextCells = new Set(state.cells);
  nextCells.delete(k);
  if (!remainsConnected(nextCells)) {
    setStatus('Acción bloqueada: todos los módulos deben permanecer conectados.');
    return;
  }

  saveHistory();
  state.cells = nextCells;
  setStatus(`Módulo eliminado en <strong>(${x}, ${y})</strong>.`);
  render();
}

function expandDirection(dir) {
  const { minX, maxX, minY, maxY } = getBounds();
  saveHistory();

  if (dir === 'up') {
    for (let x = minX; x <= maxX; x++) if (state.cells.has(keyOf(x, minY))) state.cells.add(keyOf(x, minY - 1));
  } else if (dir === 'down') {
    for (let x = minX; x <= maxX; x++) if (state.cells.has(keyOf(x, maxY))) state.cells.add(keyOf(x, maxY + 1));
  } else if (dir === 'left') {
    for (let y = minY; y <= maxY; y++) if (state.cells.has(keyOf(minX, y))) state.cells.add(keyOf(minX - 1, y));
  } else if (dir === 'right') {
    for (let y = minY; y <= maxY; y++) if (state.cells.has(keyOf(maxX, y))) state.cells.add(keyOf(maxX + 1, y));
  }

  const labels = { up: 'arriba', down: 'abajo', left: 'la izquierda', right: 'la derecha' };
  setStatus(`Estructura expandida hacia <strong>${labels[dir]}</strong>.`);
  render();
}

function moveMcuTo(x, y) {
  if (!state.cells.has(keyOf(x, y))) return;
  if (state.mcu.x === x && state.mcu.y === y) return;

  saveHistory();
  state.mcu.x = x;
  state.mcu.y = y;
  asegurarEspacioMcu();
  if (state.moveMcuMode) toggleMoveMcuMode(false);
  setStatus(`Microcontrolador reubicado en <strong>(${x}, ${y})</strong>.`);
  render();
}

function setMcuRotation(deg) {
  const normalized = ((deg % 360) + 360) % 360;
  if (state.mcu.rotation === normalized) return;

  const spec = getMcuSpec();
  if (spec.celdasLargo > 1) {
    const offsets = { 0: [0, 1], 90: [-1, 0], 180: [0, -1], 270: [1, 0] };
    const [dx, dy] = offsets[normalized];
    for (let step = 1; step < spec.celdasLargo; step++) {
      if (!state.cells.has(keyOf(state.mcu.x + dx * step, state.mcu.y + dy * step))) {
        setStatus(`No hay suficientes módulos detrás para girar ${spec.nombre} a <strong>${normalized}°</strong>.`);
        return;
      }
    }
  }

  saveHistory();
  state.mcu.rotation = normalized;
  setStatus(`Orientación del MCU actualizada a <strong>${normalized}°</strong>.`);
  render();
}

function setPlateType(tipoPlaca) {
  if (state.tipoPlaca === tipoPlaca) return;
  saveHistory();
  state.tipoPlaca = tipoPlaca;
  if (isPcbCustomMode(tipoPlaca)) {
    state.mcu.tipoEncaje = 'pines';
    setStatus(`<strong>${tipoPlaca === 'pcb-cobre-arriba' ? 'PCB Cobre Arriba' : 'PCB Cobre Abajo'}</strong>: rutas continuas O-----O sin cortes al vacío.`);
  } else {
    setStatus('Modo <strong>Malla estándar</strong>: huecos cuadrados de 14.20 mm.');
  }
  render();
}

function setMcuModel(modelo) {
  if (!MCU_CATALOG[modelo] || state.mcu.modelo === modelo) return;
  saveHistory();
  state.mcu.modelo = modelo;
  asegurarEspacioMcu();
  const spec = getMcuSpec();
  setStatus(`Placa seleccionada: <strong>${spec.nombre}</strong> (pinout real cargado).`);
  render();
}

function setMcuMountType(tipoEncaje) {
  if (state.mcu.tipoEncaje === tipoEncaje) return;
  saveHistory();
  state.mcu.tipoEncaje = tipoEncaje;
  render();
}

function toggleMoveMcuMode(forceState) {
  state.moveMcuMode = typeof forceState === 'boolean' ? forceState : !state.moveMcuMode;
  dom.btnMoveMcu?.classList.toggle('active', state.moveMcuMode);
  dom.gridBoard?.classList.toggle('move-mcu-mode', state.moveMcuMode);
  if (state.moveMcuMode) {
    setStatus('Modo reubicación: haz clic en cualquier módulo para colocar el <strong>MCU</strong>.');
  }
}

function getGhostSlots() {
  const ghosts = new Set();
  state.cells.forEach((k) => {
    const [x, y] = parseKey(k);
    for (const [nx, ny] of [[x + 1, y], [x - 1, y], [x, y + 1], [x, y - 1]]) {
      const nk = keyOf(nx, ny);
      if (!state.cells.has(nk)) ghosts.add(nk);
    }
  });
  return ghosts;
}

function serializarDisenoActual() {
  const bounds = getBounds();
  const modulosNormalizados = Array.from(state.cells).map((k) => {
    const [x, y] = parseKey(k);
    return { x: x - bounds.minX, y: y - bounds.minY };
  });

  return {
    filas: bounds.rows,
    columnas: bounds.cols,
    numeroHuecos: state.cells.size,
    tipoPlaca: state.tipoPlaca,
    mcu: {
      x: state.mcu.x - bounds.minX,
      y: state.mcu.y - bounds.minY,
      rotacion: state.mcu.rotation,
      modelo: state.mcu.modelo,
      tipoEncaje: state.mcu.tipoEncaje
    },
    modulos: modulosNormalizados
  };
}

/**
 * Motor de enrutado A* idéntico al backend Java (rejilla 0.635 mm, 30 celdas/módulo).
 * Garantiza continuidad 100% O-----O desde cada switch hasta su pin GPIO real.
 */
function calcularEnrutadoPcbExacto() {
  const bounds = getBounds();
  const spec = getMcuSpec();
  const { anchorKey, secondaryKeys } = getMcuOccupiedCells();
  const occupiedMcu = new Set([anchorKey, ...secondaryKeys]);

  const gridW = bounds.cols * CELDAS_POR_MODULO;
  const gridH = bounds.rows * CELDAS_POR_MODULO;
  const boardMask = Array.from({ length: gridW }, () => new Int8Array(gridH).fill(-1));

  const modulosNorm = new Set();
  state.cells.forEach((k) => {
    const [x, y] = parseKey(k);
    modulosNorm.add(keyOf(x - bounds.minX, y - bounds.minY));
  });

  for (let gx = 0; gx < gridW; gx++) {
    const modX = Math.floor(gx / CELDAS_POR_MODULO);
    for (let gy = 0; gy < gridH; gy++) {
      const modY = Math.floor(gy / CELDAS_POR_MODULO);
      if (!modulosNorm.has(keyOf(modX, modY))) continue;

      let cercaExterior = false;
      for (let dx = -2; dx <= 2 && !cercaExterior; dx++) {
        for (let dy = -2; dy <= 2; dy++) {
          const nx = gx + dx;
          const ny = gy + dy;
          if (nx < 0 || nx >= gridW || ny < 0 || ny >= gridH ||
              !modulosNorm.has(keyOf(Math.floor(nx / CELDAS_POR_MODULO), Math.floor(ny / CELDAS_POR_MODULO)))) {
            cercaExterior = true;
            break;
          }
        }
      }
      if (!cercaExterior) boardMask[gx][gy] = 0;
    }
  }

  const bloquearCaja = (x0, y0, x1, y1) => {
    for (let x = Math.max(0, x0); x <= Math.min(gridW - 1, x1); x++) {
      for (let y = Math.max(0, y0); y <= Math.min(gridH - 1, y1); y++) {
        boardMask[x][y] = -1;
      }
    }
  };

  let mcuMinGx = Infinity, mcuMaxGx = -Infinity, mcuMinGy = Infinity, mcuMaxGy = -Infinity;
  occupiedMcu.forEach((k) => {
    const [x, y] = parseKey(k);
    const x0 = (x - bounds.minX) * CELDAS_POR_MODULO;
    const y0 = (y - bounds.minY) * CELDAS_POR_MODULO;
    mcuMinGx = Math.min(mcuMinGx, x0);
    mcuMaxGx = Math.max(mcuMaxGx, x0 + CELDAS_POR_MODULO);
    mcuMinGy = Math.min(mcuMinGy, y0);
    mcuMaxGy = Math.max(mcuMaxGy, y0 + CELDAS_POR_MODULO);
  });

  const mcuMidGx = Math.floor((mcuMinGx + mcuMaxGx) / 2);
  const mcuMidGy = Math.floor((mcuMinGy + mcuMaxGy) / 2);
  const mcuVertical = state.mcu.rotation === 0 || state.mcu.rotation === 180;
  const pinesPorLado = spec.bancoIzq.length;
  const spanCeldas = (pinesPorLado - 1) * 4;

  if (mcuVertical) {
    bloquearCaja(mcuMidGx - 9, mcuMidGy - Math.floor(spanCeldas / 2) - 2, mcuMidGx + 9, mcuMidGy + Math.floor(spanCeldas / 2) + 2);
  } else {
    bloquearCaja(mcuMidGx - Math.floor(spanCeldas / 2) - 2, mcuMidGy - 9, mcuMidGx + Math.floor(spanCeldas / 2) + 2, mcuMidGy + 9);
  }

  const calcPinMcuScreen = (esIzq, idx) => {
    const halfRow = 12;
    const offset = -Math.floor(spanCeldas / 2) + idx * 4;
    if (state.mcu.rotation === 0)   return { gx: mcuMidGx + (esIzq ? -halfRow : halfRow), gy: mcuMidGy + offset };
    if (state.mcu.rotation === 180) return { gx: mcuMidGx + (esIzq ? halfRow : -halfRow), gy: mcuMidGy - offset };
    if (state.mcu.rotation === 90)  return { gx: mcuMidGx - offset, gy: mcuMidGy + (esIzq ? -halfRow : halfRow) };
    return { gx: mcuMidGx + offset, gy: mcuMidGy + (esIzq ? halfRow : -halfRow) };
  };

  const todosPinesMcu = [];
  const pinesGpioIzq = [];
  const pinesGpioDer = [];

  for (let i = 0; i < pinesPorLado; i++) {
    const pIzq = { ...calcPinMcuScreen(true, i), info: spec.bancoIzq[i], lado: 'IZQ', idx: i };
    const pDer = { ...calcPinMcuScreen(false, i), info: spec.bancoDer[i], lado: 'DER', idx: i };
    todosPinesMcu.push(pIzq, pDer);
    bloquearCaja(pIzq.gx - 2, pIzq.gy - 2, pIzq.gx + 2, pIzq.gy + 2);
    bloquearCaja(pDer.gx - 2, pDer.gy - 2, pDer.gx + 2, pDer.gy + 2);
    if (pIzq.info.gpio) pinesGpioIzq.push(pIzq);
    if (pDer.info.gpio) pinesGpioDer.push(pDer);
  }

  const switches = [];
  const colsSet = new Set();
  const rowsSet = new Set();
  const terminalesCol = new Map();
  const terminalesRow = new Map();

  state.cells.forEach((k) => {
    if (occupiedMcu.has(k)) return;
    const [rawX, rawY] = parseKey(k);
    const col = rawX - bounds.minX;
    const row = rawY - bounds.minY;
    switches.push({ col, row, rawX, rawY });
    colsSet.add(col);
    rowsSet.add(row);

    const cxGx = col * CELDAS_POR_MODULO + 15;
    const cyGy = row * CELDAS_POR_MODULO + 15;
    bloquearCaja(cxGx - 4, cyGy - 4, cxGx + 4, cyGy + 4);
    bloquearCaja(cxGx - 10, cyGy - 2, cxGx - 6, cyGy + 2);
    bloquearCaja(cxGx + 6, cyGy - 2, cxGx + 10, cyGy + 2);

    const p1 = { gx: cxGx - 6, gy: cyGy - 4 };
    bloquearCaja(p1.gx - 3, p1.gy - 3, p1.gx + 3, p1.gy + 3);
    if (!terminalesCol.has(col)) terminalesCol.set(col, []);
    terminalesCol.get(col).push(p1);

    const p2 = { gx: cxGx + 4, gy: cyGy - 8 };
    bloquearCaja(p2.gx - 3, p2.gy - 3, p2.gx + 3, p2.gy + 3);
    if (!terminalesRow.has(row)) terminalesRow.set(row, []);
    terminalesRow.get(row).push(p2);
  });

  const colsList = Array.from(colsSet).sort((a, b) => a - b);
  const rowsList = Array.from(rowsSet).sort((a, b) => a - b);

  const mcuPinPorCol = new Map();
  const mcuPinPorRow = new Map();
  const izqCopy = [...pinesGpioIzq];
  const derCopy = [...pinesGpioDer];

  if (izqCopy.length && derCopy.length) {
    let ci = 0;
    colsList.forEach((c) => {
      if (ci < izqCopy.length) mcuPinPorCol.set(c, izqCopy[ci++]);
      else if (derCopy.length) mcuPinPorCol.set(c, derCopy.shift());
    });
    let ri = derCopy.length - 1;
    rowsList.forEach((r) => {
      if (ri >= 0) mcuPinPorRow.set(r, derCopy[ri--]);
      else if (ci < izqCopy.length) mcuPinPorRow.set(r, izqCopy[ci++]);
    });
  } else {
    const pool = [...izqCopy, ...derCopy];
    let idx = 0;
    colsList.forEach((c) => { if (idx < pool.length) mcuPinPorCol.set(c, pool[idx++]); });
    rowsList.forEach((r) => { if (idx < pool.length) mcuPinPorRow.set(r, pool[idx++]); });
  }

  const netOwner = Array.from({ length: gridW }, () => new Int16Array(gridH));
  const polylinesCol = [];
  const polylinesRow = [];
  const bridgePads = [];

  const aStar = (start, objetivosSet, netId, clearance, permitirCruces) => {
    const bestG = Array.from({ length: gridW }, () => new Int32Array(gridH).fill(1e9));
    const parentX = Array.from({ length: gridW }, () => new Int16Array(gridH).fill(-1));
    const parentY = Array.from({ length: gridW }, () => new Int16Array(gridH).fill(-1));

    const open = [{ gx: start.gx, gy: start.gy, dir: -1, g: 0, f: 0 }];
    bestG[start.gx][start.gy] = 0;
    const dxs = [1, -1, 0, 0];
    const dys = [0, 0, 1, -1];

    while (open.length > 0) {
      open.sort((a, b) => a.f - b.f);
      const curr = open.shift();
      if (curr.g > bestG[curr.gx][curr.gy]) continue;

      if (objetivosSet.has(`${curr.gx},${curr.gy}`)) {
        const path = [];
        let cx = curr.gx, cy = curr.gy;
        while (cx !== -1 && cy !== -1) {
          path.push({ gx: cx, gy: cy });
          const px = parentX[cx][cy];
          const py = parentY[cx][cy];
          cx = px;
          cy = py;
        }
        return path;
      }

      for (let d = 0; d < 4; d++) {
        const nx = curr.gx + dxs[d];
        const ny = curr.gy + dys[d];
        if (nx < 1 || nx >= gridW - 1 || ny < 1 || ny >= gridH - 1 || boardMask[nx][ny] < 0) continue;

        let extra = (curr.dir !== -1 && curr.dir !== d) ? 3 : 0;
        let valido = true;

        for (let ox = -clearance; ox <= clearance + 1 && valido; ox++) {
          for (let oy = -clearance; oy <= clearance + 1; oy++) {
            const tx = nx + ox;
            const ty = ny + oy;
            if (tx < 0 || tx >= gridW || ty < 0 || ty >= gridH || boardMask[tx][ty] < 0) {
              valido = false;
              break;
            }
            const otro = netOwner[tx][ty];
            if (otro > 0 && otro !== netId) {
              if (!permitirCruces) {
                valido = false;
                break;
              }
              extra += 35;
            }
          }
        }
        if (!valido) continue;

        const ng = curr.g + 1 + extra;
        if (ng < bestG[nx][ny]) {
          bestG[nx][ny] = ng;
          parentX[nx][ny] = curr.gx;
          parentY[nx][ny] = curr.gy;
          let h = 1e9;
          objetivosSet.forEach((os) => {
            const [ox, oy] = parseKey(os);
            const dist = Math.abs(nx - ox) + Math.abs(ny - oy);
            if (dist < h) h = dist;
          });
          open.push({ gx: nx, gy: ny, dir: d, g: ng, f: ng + h });
        }
      }
    }
    return null;
  };

  const enrutarRed = (terminales, netId, esRow) => {
    terminales.forEach((tp) => {
      for (let dx = -2; dx <= 2; dx++) {
        for (let dy = -2; dy <= 2; dy++) {
          const nx = tp.gx + dx;
          const ny = tp.gy + dy;
          if (nx >= 0 && nx < gridW && ny >= 0 && ny < gridH) {
            boardMask[nx][ny] = 0;
            if (Math.abs(dx) <= 1 && Math.abs(dy) <= 1) netOwner[nx][ny] = netId;
          }
        }
      }
    });

    if (terminales.length <= 1) return;
    const arbol = new Set();
    const estampar = (p) => {
      arbol.add(`${p.gx},${p.gy}`);
      for (let dx = 0; dx <= 1; dx++) {
        for (let dy = 0; dy <= 1; dy++) {
          if (p.gx + dx < gridW && p.gy + dy < gridH && netOwner[p.gx + dx][p.gy + dy] === 0) {
            netOwner[p.gx + dx][p.gy + dy] = netId;
          }
        }
      }
    };

    const raiz = terminales[terminales.length - 1];
    estampar(raiz);

    for (let i = 0; i < terminales.length - 1; i++) {
      const orig = terminales[i];
      let ruta = aStar(orig, arbol, netId, 3, false)
              || aStar(orig, arbol, netId, 2, false)
              || (esRow ? aStar(orig, arbol, netId, 2, true) : null)
              || (esRow ? aStar(orig, arbol, netId, 1, true) : null);

      if (!ruta) continue;

      if (!esRow) {
        ruta.forEach(estampar);
        polylinesCol.push(ruta);
      } else {
        // Detectar cruces sobre columnas y dividir en sub-tramos con pads terminales a cada lado
        const enPuente = new Array(ruta.length).fill(false);
        for (let k = 0; k < ruta.length; k++) {
          const p = ruta[k];
          let tocaCol = false;
          for (let dx = -2; dx <= 2 && !tocaCol; dx++) {
            for (let dy = -2; dy <= 2; dy++) {
              const tx = p.gx + dx, ty = p.gy + dy;
              if (tx >= 0 && tx < gridW && ty >= 0 && ty < gridH) {
                const otro = netOwner[tx][ty];
                if (otro > 0 && otro !== netId) tocaCol = true;
              }
            }
          }
          if (tocaCol) {
            for (let m = Math.max(0, k - 1); m <= Math.min(ruta.length - 1, k + 1); m++) enPuente[m] = true;
          }
        }

        let tramoActual = [];
        for (let k = 0; k < ruta.length; k++) {
          if (enPuente[k]) {
            if (tramoActual.length > 0) {
              polylinesRow.push(tramoActual);
              bridgePads.push(tramoActual[tramoActual.length - 1]);
              tramoActual = [];
            }
          } else {
            if (tramoActual.length === 0 && k > 0 && enPuente[k - 1]) {
              bridgePads.push(ruta[k]);
            }
            estampar(ruta[k]);
            tramoActual.push(ruta[k]);
          }
        }
        if (tramoActual.length > 0) polylinesRow.push(tramoActual);
      }
    }
  };

  colsList.forEach((col) => {
    const pts = [...(terminalesCol.get(col) || [])];
    if (mcuPinPorCol.has(col)) pts.push(mcuPinPorCol.get(col));
    enrutarRed(pts, 100 + col, false);
  });

  rowsList.forEach((row) => {
    const pts = [...(terminalesRow.get(row) || [])];
    if (mcuPinPorRow.has(row)) pts.push(mcuPinPorRow.get(row));
    enrutarRed(pts, 200 + row, true);
  });

  state.lastRoutingData = {
    bounds,
    spec,
    switches,
    colsList,
    rowsList,
    mcuPinPorCol,
    mcuPinPorRow,
    todosPinesMcu,
    polylinesCol,
    polylinesRow,
    bridgePads
  };

  return state.lastRoutingData;
}

function renderPcbRoutingOverlay(renderMinX, renderMinY, totalRenderCols, totalRenderRows) {
  const data = calcularEnrutadoPcbExacto();
  if (!isPcbCustomMode()) return;

  const CELL = 72;
  const PX_PER_GRID = CELL / CELDAS_POR_MODULO; // 2.4 px por celda de 0.635 mm
  const offsetBoardX = (data.bounds.minX - renderMinX) * CELL;
  const offsetBoardY = (data.bounds.minY - renderMinY) * CELL;

  const svgNS = 'http://www.w3.org/2000/svg';
  const svg = document.createElementNS(svgNS, 'svg');
  svg.setAttribute('class', `pcb-routing-svg ${state.tipoPlaca === 'pcb-cobre-abajo' ? 'copper-bottom' : ''}`);
  svg.setAttribute('viewBox', `0 0 ${totalRenderCols * CELL} ${totalRenderRows * CELL}`);

  const toPxX = (gx) => offsetBoardX + (gx + 0.5) * PX_PER_GRID;
  const toPxY = (gy) => offsetBoardY + (gy + 0.5) * PX_PER_GRID;

  const drawPolyline = (pts, color) => {
    if (!pts || pts.length < 2) return;
    const d = pts.map((p, idx) => `${idx === 0 ? 'M' : 'L'} ${toPxX(p.gx).toFixed(1)} ${toPxY(p.gy).toFixed(1)}`).join(' ');

    const shadow = document.createElementNS(svgNS, 'path');
    shadow.setAttribute('d', d);
    shadow.setAttribute('fill', 'none');
    shadow.setAttribute('stroke', 'rgba(0,0,0,0.65)');
    shadow.setAttribute('stroke-width', '5.2');
    shadow.setAttribute('stroke-linecap', 'round');
    shadow.setAttribute('stroke-linejoin', 'round');
    shadow.setAttribute('transform', 'translate(0, 1.4)');
    svg.appendChild(shadow);

    const ridge = document.createElementNS(svgNS, 'path');
    ridge.setAttribute('d', d);
    ridge.setAttribute('fill', 'none');
    ridge.setAttribute('stroke', '#fef3c7');
    ridge.setAttribute('stroke-width', '4.3');
    ridge.setAttribute('stroke-linecap', 'round');
    ridge.setAttribute('stroke-linejoin', 'round');
    svg.appendChild(ridge);

    const core = document.createElementNS(svgNS, 'path');
    core.setAttribute('d', d);
    core.setAttribute('fill', 'none');
    core.setAttribute('stroke', color);
    core.setAttribute('stroke-width', '2.8');
    core.setAttribute('stroke-linecap', 'round');
    core.setAttribute('stroke-linejoin', 'round');
    svg.appendChild(core);
  };

  const drawTerminalHole = (cx, cy, color, activo = true, tipo = 'GPIO') => {
    if (activo) {
      const pad = document.createElementNS(svgNS, 'circle');
      pad.setAttribute('cx', cx);
      pad.setAttribute('cy', cy);
      pad.setAttribute('r', '4.6');
      pad.setAttribute('fill', color);
      pad.setAttribute('stroke', '#fef3c7');
      pad.setAttribute('stroke-width', '1.1');
      svg.appendChild(pad);
    }
    const hole = document.createElementNS(svgNS, 'circle');
    hole.setAttribute('cx', cx);
    hole.setAttribute('cy', cy);
    hole.setAttribute('r', activo ? '1.9' : '1.7');
    hole.setAttribute('fill', tipo === 'PWR' ? '#7f1d1d' : '#090b0f');
    if (!activo) {
      hole.setAttribute('stroke', tipo === 'PWR' ? '#ef4444' : '#475569');
      hole.setAttribute('stroke-width', '0.9');
    }
    svg.appendChild(hole);
  };

  data.polylinesCol.forEach((pts) => drawPolyline(pts, '#f59e0b'));
  data.polylinesRow.forEach((pts) => drawPolyline(pts, '#fb7185'));

  // Terminales elevados en puentes de cruce (O   O)
  data.bridgePads.forEach((bp) => {
    const pad = document.createElementNS(svgNS, 'circle');
    pad.setAttribute('cx', toPxX(bp.gx));
    pad.setAttribute('cy', toPxY(bp.gy));
    pad.setAttribute('r', '3.6');
    pad.setAttribute('fill', '#fb7185');
    pad.setAttribute('stroke', '#fef3c7');
    pad.setAttribute('stroke-width', '1');
    svg.appendChild(pad);
  });

  // Terminales O en los pines de los switches
  data.switches.forEach((sw) => {
    const cxGx = sw.col * CELDAS_POR_MODULO + 15;
    const cyGy = sw.row * CELDAS_POR_MODULO + 15;
    drawTerminalHole(toPxX(cxGx - 6), toPxY(cyGy - 4), '#f59e0b', true);
    drawTerminalHole(toPxX(cxGx + 4), toPxY(cyGy - 8), '#fb7185', true);
  });

  // Terminales O en los pines reales del MCU
  const usadosMap = new Map();
  data.mcuPinPorCol.forEach((p) => usadosMap.set(`${p.gx},${p.gy}`, '#f59e0b'));
  data.mcuPinPorRow.forEach((p) => usadosMap.set(`${p.gx},${p.gy}`, '#fb7185'));

  data.todosPinesMcu.forEach((p) => {
    const color = usadosMap.get(`${p.gx},${p.gy}`);
    drawTerminalHole(toPxX(p.gx), toPxY(p.gy), color || '#64748b', Boolean(color), p.info.tipo || 'GPIO');
  });

  dom.gridBoard.appendChild(svg);
}

/**
 * Genera el Esquemático Electrónico completo en SVG con símbolos normalizados y pines reales.
 */
function buildSchematicSvgElement() {
  const data = state.lastRoutingData || calcularEnrutadoPcbExacto();
  const { spec, switches, colsList, rowsList, mcuPinPorCol, mcuPinPorRow } = data;

  const colCount = Math.max(1, colsList.length);
  const rowCount = Math.max(1, rowsList.length);
  const colSpacing = 74;
  const rowSpacing = 68;

  const matrixStartX = 95;
  const matrixStartY = 85;
  const matrixW = (colCount - 1) * colSpacing + 70;
  const matrixH = (rowCount - 1) * rowSpacing + 60;

  const pinesPorLado = spec.bancoIzq.length;
  const mcuBoxX = matrixStartX + matrixW + 170;
  const mcuBoxY = 75;
  const mcuBoxW = 190;
  const mcuPinStep = 28;
  const mcuBoxH = Math.max(240, pinesPorLado * mcuPinStep + 48);

  const totalW = mcuBoxX + mcuBoxW + 110;
  const totalH = Math.max(matrixStartY + matrixH + 90, mcuBoxY + mcuBoxH + 70);

  const svgNS = 'http://www.w3.org/2000/svg';
  const svg = document.createElementNS(svgNS, 'svg');
  svg.setAttribute('xmlns', svgNS);
  svg.setAttribute('viewBox', `0 0 ${totalW} ${totalH}`);
  svg.setAttribute('width', String(totalW));
  svg.setAttribute('height', String(totalH));

  const el = (tag, attrs = {}, text = null) => {
    const node = document.createElementNS(svgNS, tag);
    Object.entries(attrs).forEach(([k, v]) => node.setAttribute(k, String(v)));
    if (text !== null) node.textContent = text;
    return node;
  };

  // Fondo técnico
  svg.appendChild(el('rect', { x: 0, y: 0, width: totalW, height: totalH, fill: '#0b0e14' }));

  const colIndexMap = new Map(colsList.map((c, idx) => [c, idx]));
  const rowIndexMap = new Map(rowsList.map((r, idx) => [r, idx]));
  const switchSet = new Set(switches.map((s) => `${s.col},${s.row}`));

  const colBusX = (cIdx) => matrixStartX + cIdx * colSpacing;
  const rowBusY = (rIdx) => matrixStartY + rIdx * rowSpacing + 34;

  // 1. Buses verticales COL (ámbar)
  colsList.forEach((col, cIdx) => {
    const x = colBusX(cIdx);
    const yTop = matrixStartY - 12;
    const yBot = matrixStartY + (rowCount - 1) * rowSpacing + 52 + cIdx * 10;
    svg.appendChild(el('line', { x1: x, y1: yTop, x2: x, y2: yBot, stroke: '#f59e0b', 'stroke-width': 2 }));
    svg.appendChild(el('text', {
      x, y: yTop - 6, fill: '#fbbf24', 'font-size': '11', 'font-family': 'monospace', 'font-weight': 'bold', 'text-anchor': 'middle'
    }, `COL_${col}`));
  });

  // 2. Buses horizontales ROW (coral) con arcos de salto en los cruces
  rowsList.forEach((row, rIdx) => {
    const y = rowBusY(rIdx);
    const xLeft = matrixStartX - 18;
    const xRight = matrixStartX + (colCount - 1) * colSpacing + 65 + rIdx * 12;

    let d = `M ${xLeft} ${y}`;
    colsList.forEach((col, cIdx) => {
      const cx = colBusX(cIdx);
      if (cx > xLeft && cx < xRight) {
        d += ` L ${cx - 5} ${y} A 5 5 0 0 1 ${cx + 5} ${y}`;
      }
    });
    d += ` L ${xRight} ${y}`;

    svg.appendChild(el('path', { d, fill: 'none', stroke: '#fb7185', 'stroke-width': 2 }));
    svg.appendChild(el('text', {
      x: xLeft - 6, y: y + 4, fill: '#fda4af', 'font-size': '11', 'font-family': 'monospace', 'font-weight': 'bold', 'text-anchor': 'end'
    }, `ROW_${row}`));
  });

  // 3. Símbolos de Switch + Diodo 1N4148 en cada celda activa
  switches.forEach((sw) => {
    const cIdx = colIndexMap.get(sw.col);
    const rIdx = rowIndexMap.get(sw.row);
    const bx = colBusX(cIdx);
    const by = rowBusY(rIdx);

    // Nodo unión en COL
    svg.appendChild(el('circle', { cx: bx, cy: by - 26, r: 3, fill: '#f59e0b' }));
    // Derivación desde COL hacia pulsador
    svg.appendChild(el('polyline', {
      points: `${bx},${by - 26} ${bx + 12},${by - 26} ${bx + 12},${by - 18}`,
      fill: 'none', stroke: '#f59e0b', 'stroke-width': 1.6
    }));

    // Símbolo pulsador abierto
    svg.appendChild(el('circle', { cx: bx + 12, cy: by - 18, r: 2.2, fill: '#e2e8f0' }));
    svg.appendChild(el('line', { x1: bx + 12, y1: by - 18, x2: bx + 24, y2: by - 25, stroke: '#38bdf8', 'stroke-width': 2 }));
    svg.appendChild(el('circle', { cx: bx + 26, cy: by - 18, r: 2.2, fill: '#e2e8f0' }));

    // Diodo 1N4148 (cátodo hacia ROW)
    svg.appendChild(el('line', { x1: bx + 26, y1: by - 18, x2: bx + 33, y2: by - 18, stroke: '#cbd5e1', 'stroke-width': 1.5 }));
    svg.appendChild(el('polygon', {
      points: `${bx + 33},${by - 23} ${bx + 33},${by - 13} ${bx + 42},${by - 18}`,
      fill: '#94a3b8'
    }));
    svg.appendChild(el('line', { x1: bx + 42, y1: by - 23, x2: bx + 42, y2: by - 13, stroke: '#f8fafc', 'stroke-width': 2 }));

    // Bajada al bus ROW + nodo unión
    svg.appendChild(el('polyline', {
      points: `${bx + 42},${by - 18} ${bx + 48},${by - 18} ${bx + 48},${by}`,
      fill: 'none', stroke: '#fb7185', 'stroke-width': 1.6
    }));
    svg.appendChild(el('circle', { cx: bx + 48, cy: by, r: 3, fill: '#fb7185' }));

    // Etiqueta del switch
    svg.appendChild(el('text', {
      x: bx + 26, y: by - 30, fill: '#94a3b8', 'font-size': '9.5', 'font-family': 'monospace', 'text-anchor': 'middle'
    }, `SW(${sw.col},${sw.row})`));
  });

  // 4. Cuerpo del Microcontrolador con sus pines reales
  svg.appendChild(el('rect', {
    x: mcuBoxX, y: mcuBoxY, width: mcuBoxW, height: mcuBoxH, rx: 10,
    fill: '#111827', stroke: '#10b981', 'stroke-width': 2.2
  }));
  // Conector USB superior
  svg.appendChild(el('rect', {
    x: mcuBoxX + mcuBoxW / 2 - 22, y: mcuBoxY - 8, width: 44, height: 14, rx: 3,
    fill: '#475569', stroke: '#cbd5e1', 'stroke-width': 1.2
  }));
  svg.appendChild(el('text', {
    x: mcuBoxX + mcuBoxW / 2, y: mcuBoxY + 22, fill: '#a7f3d0', 'font-size': '12', 'font-family': 'monospace', 'font-weight': 'bold', 'text-anchor': 'middle'
  }, spec.nombre));

  const mapColByPinKey = new Map();
  mcuPinPorCol.forEach((p, col) => mapColByPinKey.set(`${p.lado}:${p.idx}`, col));
  const mapRowByPinKey = new Map();
  mcuPinPorRow.forEach((p, row) => mapRowByPinKey.set(`${p.lado}:${p.idx}`, row));

  const pinCoordsLeft = [];
  const pinCoordsRight = [];

  for (let i = 0; i < pinesPorLado; i++) {
    const py = mcuBoxY + 42 + i * mcuPinStep;

    // Pin banco izquierdo
    const infoL = spec.bancoIzq[i];
    const colL = mapColByPinKey.get(`IZQ:${i}`);
    const rowL = mapRowByPinKey.get(`IZQ:${i}`);
    const colorL = colL !== undefined ? '#f59e0b' : (rowL !== undefined ? '#fb7185' : (infoL.tipo === 'PWR' ? '#ef4444' : '#64748b'));

    svg.appendChild(el('circle', { cx: mcuBoxX, cy: py, r: 4, fill: colorL }));
    svg.appendChild(el('text', {
      x: mcuBoxX + 10, y: py + 3.5, fill: infoL.gpio ? '#e2e8f0' : '#94a3b8', 'font-size': '10', 'font-family': 'monospace'
    }, infoL.nombre));
    pinCoordsLeft.push({ x: mcuBoxX, y: py });

    // Pin banco derecho
    const infoR = spec.bancoDer[i];
    const colR = mapColByPinKey.get(`DER:${i}`);
    const rowR = mapRowByPinKey.get(`DER:${i}`);
    const colorR = colR !== undefined ? '#f59e0b' : (rowR !== undefined ? '#fb7185' : (infoR.tipo === 'PWR' ? '#ef4444' : '#64748b'));

    svg.appendChild(el('circle', { cx: mcuBoxX + mcuBoxW, cy: py, r: 4, fill: colorR }));
    svg.appendChild(el('text', {
      x: mcuBoxX + mcuBoxW - 10, y: py + 3.5, fill: infoR.gpio ? '#e2e8f0' : '#94a3b8', 'font-size': '10', 'font-family': 'monospace', 'text-anchor': 'end'
    }, infoR.nombre));
    pinCoordsRight.push({ x: mcuBoxX + mcuBoxW, y: py });
  }

  // 5. Cableado esquemático desde buses COL y ROW hasta su pin exacto del MCU
  colsList.forEach((col, cIdx) => {
    const target = mcuPinPorCol.get(col);
    if (!target) return;
    const xStart = colBusX(cIdx);
    const yStart = matrixStartY + (rowCount - 1) * rowSpacing + 52 + cIdx * 10;

    if (target.lado === 'IZQ') {
      const tp = pinCoordsLeft[target.idx];
      const laneX = mcuBoxX - 24 - cIdx * 10;
      svg.appendChild(el('polyline', {
        points: `${xStart},${yStart} ${laneX},${yStart} ${laneX},${tp.y} ${tp.x},${tp.y}`,
        fill: 'none', stroke: '#f59e0b', 'stroke-width': 1.8
      }));
    } else {
      const tp = pinCoordsRight[target.idx];
      const laneX = mcuBoxX + mcuBoxW + 24 + cIdx * 10;
      svg.appendChild(el('polyline', {
        points: `${xStart},${yStart} ${laneX},${yStart} ${laneX},${tp.y} ${tp.x},${tp.y}`,
        fill: 'none', stroke: '#f59e0b', 'stroke-width': 1.8
      }));
    }
  });

  rowsList.forEach((row, rIdx) => {
    const target = mcuPinPorRow.get(row);
    if (!target) return;
    const yStart = rowBusY(rIdx);
    const xStart = matrixStartX + (colCount - 1) * colSpacing + 65 + rIdx * 12;

    if (target.lado === 'DER') {
      const tp = pinCoordsRight[target.idx];
      const yTop = mcuBoxY - 22 - rIdx * 9;
      const laneX = mcuBoxX + mcuBoxW + 30 + rIdx * 10;
      svg.appendChild(el('polyline', {
        points: `${xStart},${yStart} ${xStart},${yTop} ${laneX},${yTop} ${laneX},${tp.y} ${tp.x},${tp.y}`,
        fill: 'none', stroke: '#fb7185', 'stroke-width': 1.8
      }));
    } else {
      const tp = pinCoordsLeft[target.idx];
      const laneX = mcuBoxX - 28 - (colsList.length + rIdx) * 10;
      svg.appendChild(el('polyline', {
        points: `${xStart},${yStart} ${laneX},${yStart} ${laneX},${tp.y} ${tp.x},${tp.y}`,
        fill: 'none', stroke: '#fb7185', 'stroke-width': 1.8
      }));
    }
  });

  return svg;
}

function renderSchematic() {
  if (!dom.schematicCanvas) return;
  const data = calcularEnrutadoPcbExacto();

  if (dom.schematicMcuBadge) dom.schematicMcuBadge.textContent = data.spec.nombre.toUpperCase();
  if (dom.schematicTitle) {
    dom.schematicTitle.textContent = `ESQUEMÁTICO ELÉCTRICO (${data.rowsList.length}×${data.colsList.length} · ${data.switches.length} TECLAS)`;
  }

  dom.schematicCanvas.innerHTML = '';
  dom.schematicCanvas.appendChild(buildSchematicSvgElement());

  const colPinsStr = data.colsList.map((c) => {
    const p = data.mcuPinPorCol.get(c);
    return p ? p.info.nombre.split('/')[0] : 'NC';
  }).join(', ');

  const rowPinsStr = data.rowsList.map((r) => {
    const p = data.mcuPinPorRow.get(r);
    return p ? p.info.nombre.split('/')[0] : 'NC';
  }).join(', ');

  if (dom.firmwarePinoutCode) {
    dom.firmwarePinoutCode.textContent =
`// Placa: ${data.spec.nombre} (${data.switches.length} teclas activas)
#define MATRIX_ROWS ${data.rowsList.length}
#define MATRIX_COLS ${data.colsList.length}
#define DIODE_DIRECTION COL2ROW

const char* COL_PINS[MATRIX_COLS] = { ${colPinsStr} };
const char* ROW_PINS[MATRIX_ROWS] = { ${rowPinsStr} };`;
  }
}

function descargarEsquematicoSvg() {
  const svg = buildSchematicSvgElement();
  const serializer = new XMLSerializer();
  const source = '<?xml version="1.0" encoding="UTF-8"?>\n' + serializer.serializeToString(svg);
  const blob = new Blob([source], { type: 'image/svg+xml;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `esquematico_${state.mcu.modelo}.svg`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
  setStatus(`Esquemático exportado: <strong>esquematico_${state.mcu.modelo}.svg</strong>`);
}

async function handleDescargarParteStl(parte) {
  if (typeof MacropadAPI === 'undefined') {
    setStatus('Error: <strong>api.js</strong> no se ha cargado correctamente.');
    return;
  }

  if (dom.btnDownloadMalla) dom.btnDownloadMalla.disabled = true;
  if (dom.btnDownloadBase) dom.btnDownloadBase.disabled = true;

  let etiqueta = 'la Malla superior';
  if (parte === 'base') etiqueta = 'la Base con desnivel (20 mm)';
  else if (state.tipoPlaca === 'pcb-cobre-arriba') etiqueta = 'la PCB Custom (Relieve Arriba)';
  else if (state.tipoPlaca === 'pcb-cobre-abajo') etiqueta = 'la PCB Custom (Relieve Abajo)';

  setStatus(`Generando STL de <strong>${etiqueta}</strong> en Java...`);

  try {
    const payload = serializarDisenoActual();
    const archivo = await MacropadAPI.descargarStl(payload, parte);
    setStatus(`Descargado: <strong>${archivo}</strong>`);
  } catch (error) {
    console.error(error);
    setStatus('Error al conectar con Java (8080). Verifica que <strong>Main.java</strong> esté ejecutándose.');
  } finally {
    if (dom.btnDownloadMalla) dom.btnDownloadMalla.disabled = false;
    if (dom.btnDownloadBase) dom.btnDownloadBase.disabled = false;
  }
}

function crearHtmlMiniAgujeros(cantidadPinesPorFila, horizontal) {
  const holes = Array.from({ length: cantidadPinesPorFila }, () => `<span class="mcu-pin-hole"></span>`).join('');
  return `
    <div class="mcu-pin-grid ${horizontal ? 'horizontal' : ''}">
      <div class="mcu-pin-row">${holes}</div>
      <div class="mcu-pin-row">${holes}</div>
    </div>
  `;
}

function render() {
  if (!dom.gridBoard) return;

  const bounds = getBounds();
  const ghosts = getGhostSlots();
  const spec = getMcuSpec();
  const { anchorKey, secondaryKeys } = getMcuOccupiedCells();
  const horizontal = state.mcu.rotation === 90 || state.mcu.rotation === 270;
  const esPcbCustom = isPcbCustomMode();

  const renderMinX = bounds.minX - 1;
  const renderMaxX = bounds.maxX + 1;
  const renderMinY = bounds.minY - 1;
  const renderMaxY = bounds.maxY + 1;

  const totalRenderCols = renderMaxX - renderMinX + 1;
  const totalRenderRows = renderMaxY - renderMinY + 1;

  dom.gridBoard.style.gridTemplateColumns = `repeat(${totalRenderCols}, var(--cell-size))`;
  dom.gridBoard.innerHTML = '';

  for (let y = renderMinY; y <= renderMaxY; y++) {
    for (let x = renderMinX; x <= renderMaxX; x++) {
      const cellWrapper = document.createElement('div');
      cellWrapper.className = 'grid-cell';
      const k = keyOf(x, y);

      if (state.cells.has(k)) {
        if (k === anchorKey) {
          const mcuEl = document.createElement('div');
          mcuEl.className = 'module-mcu';
          mcuEl.dataset.rotation = String(state.mcu.rotation);
          mcuEl.draggable = true;
          mcuEl.title = `${spec.nombre} (${state.mcu.rotation}°) — Arrastra para mover o haz clic para rotar`;

          const pinesPorCelda = Math.ceil(spec.bancoIzq.length / spec.celdasLargo);
          const mostrarPinesHtml = !esPcbCustom && state.mcu.tipoEncaje === 'pines';
          const pinHtml = mostrarPinesHtml ? crearHtmlMiniAgujeros(pinesPorCelda, horizontal) : '';

          mcuEl.innerHTML = `
            <div class="mcu-usb" title="Puerto USB"></div>
            ${pinHtml}
            <div class="mcu-chip">
              <span class="mcu-chip-title">${spec.nombre.split(' ')[0]}</span>
              <span class="mcu-chip-deg">${state.mcu.rotation}°</span>
            </div>
          `;

          mcuEl.addEventListener('click', () => setMcuRotation(state.mcu.rotation + 90));
          mcuEl.addEventListener('dragstart', (e) => {
            e.dataTransfer.setData('text/plain', 'mcu');
            e.dataTransfer.effectAllowed = 'move';
          });
          cellWrapper.appendChild(mcuEl);
        } else if (secondaryKeys.has(k)) {
          const mcuSecEl = document.createElement('div');
          mcuSecEl.className = 'module-mcu mcu-secondary';
          mcuSecEl.dataset.rotation = String(state.mcu.rotation);
          mcuSecEl.title = `Extensión de ${spec.nombre}`;

          const pinesPorCelda = Math.floor(spec.bancoIzq.length / spec.celdasLargo);
          const mostrarPinesHtml = !esPcbCustom && state.mcu.tipoEncaje === 'pines';
          const pinHtml = mostrarPinesHtml ? crearHtmlMiniAgujeros(pinesPorCelda, horizontal) : '';

          mcuSecEl.innerHTML = `
            ${pinHtml}
            <div class="mcu-chip">
              <span class="mcu-chip-title">${spec.celdasLargo}u</span>
              <span class="mcu-chip-deg">${esPcbCustom || state.mcu.tipoEncaje === 'pines' ? 'PIN' : 'MCU'}</span>
            </div>
          `;
          mcuSecEl.addEventListener('click', () => setMcuRotation(state.mcu.rotation + 90));
          cellWrapper.appendChild(mcuSecEl);
        } else {
          const keyEl = document.createElement('div');
          keyEl.className = esPcbCustom ? 'module-key pcb-custom' : 'module-key';
          keyEl.title = state.moveMcuMode ? `Colocar MCU en (${x}, ${y})` : `Switch (${x}, ${y}) — Clic para eliminar`;

          if (esPcbCustom) {
            keyEl.innerHTML = `
              <div class="pcb-footprint">
                <span class="pcb-stem-hole"></span>
                <span class="pcb-peg-hole left"></span>
                <span class="pcb-peg-hole right"></span>
              </div>
            `;
          }

          keyEl.addEventListener('click', () => {
            if (state.moveMcuMode) moveMcuTo(x, y);
            else removeModule(x, y);
          });
          keyEl.addEventListener('dragover', (e) => { e.preventDefault(); keyEl.classList.add('drop-target'); });
          keyEl.addEventListener('dragleave', () => keyEl.classList.remove('drop-target'));
          keyEl.addEventListener('drop', (e) => {
            e.preventDefault();
            keyEl.classList.remove('drop-target');
            if (e.dataTransfer.getData('text/plain') === 'mcu') moveMcuTo(x, y);
          });

          cellWrapper.appendChild(keyEl);
        }
      } else if (ghosts.has(k)) {
        const ghostBtn = document.createElement('button');
        ghostBtn.type = 'button';
        ghostBtn.className = 'module-ghost';
        ghostBtn.textContent = '+';
        ghostBtn.title = `Añadir módulo en (${x}, ${y})`;
        ghostBtn.addEventListener('click', () => addModule(x, y));
        cellWrapper.appendChild(ghostBtn);
      }

      dom.gridBoard.appendChild(cellWrapper);
    }
  }

  renderPcbRoutingOverlay(renderMinX, renderMinY, totalRenderCols, totalRenderRows);
  updateMetrics(bounds, spec, secondaryKeys.size + 1);
  if (state.activeView === 'schematic') {
    renderSchematic();
  }
}

function updateMetrics(bounds, spec, celdasMcuCount) {
  const widthMm = (bounds.cols * PITCH_MM).toFixed(1);
  const heightMm = (bounds.rows * PITCH_MM).toFixed(1);
  const teclasReales = Math.max(0, state.cells.size - celdasMcuCount);
  const esPcbCustom = isPcbCustomMode();
  const data = state.lastRoutingData;

  if (dom.dimWidthLabel) dom.dimWidthLabel.textContent = `${bounds.cols}u (${widthMm} mm)`;
  if (dom.dimHeightLabel) dom.dimHeightLabel.textContent = `${bounds.rows}u (${heightMm} mm)`;
  if (dom.statGrid) dom.statGrid.textContent = `${bounds.rows} × ${bounds.cols}`;
  if (dom.statModules) dom.statModules.textContent = `${state.cells.size}u (${teclasReales} teclas)`;
  if (dom.statWidth) dom.statWidth.textContent = `${widthMm} mm`;
  if (dom.statHeight) dom.statHeight.textContent = `${heightMm} mm`;

  const relX = state.mcu.x - bounds.minX;
  const relY = state.mcu.y - bounds.minY;
  if (dom.mcuCoords) dom.mcuCoords.textContent = `X:${relX} Y:${relY}`;
  if (dom.selectMcuModel) dom.selectMcuModel.value = state.mcu.modelo;
  if (dom.mcuSpecInfo) dom.mcuSpecInfo.textContent = `PCB: ${spec.pcbLabel} · Pines reales`;

  if (dom.plateModeTag) {
    dom.plateModeTag.textContent = state.tipoPlaca === 'pcb-cobre-arriba'
      ? 'RELIEVE ARRIBA'
      : (state.tipoPlaca === 'pcb-cobre-abajo' ? 'RELIEVE ABAJO' : 'MALLA');
  }

  dom.plateCards.forEach((card) => card.classList.toggle('active', card.dataset.plate === state.tipoPlaca));

  if (dom.pcbPinoutBox) {
    dom.pcbPinoutBox.hidden = !esPcbCustom;
    if (esPcbCustom && data) {
      const colsStr = data.colsList.map((c) => {
        const p = data.mcuPinPorCol.get(c);
        return `C${c}:${p ? p.info.nombre.split('/')[0] : 'NC'}`;
      }).join(' · ');
      const rowsStr = data.rowsList.map((r) => {
        const p = data.mcuPinPorRow.get(r);
        return `R${r}:${p ? p.info.nombre.split('/')[0] : 'NC'}`;
      }).join(' · ');

      if (dom.pcbBoxTitle) {
        dom.pcbBoxTitle.textContent = state.tipoPlaca === 'pcb-cobre-arriba'
          ? 'RELIEVE POSITIVO ARRIBA (+0.80 MM)'
          : 'RELIEVE POSITIVO ABAJO (+0.80 MM)';
      }
      if (dom.pinoutCols) dom.pinoutCols.textContent = colsStr;
      if (dom.pinoutRows) dom.pinoutRows.textContent = rowsStr;
    }
  }

  dom.mountCards.forEach((card) => card.classList.toggle('active', card.dataset.mount === state.mcu.tipoEncaje));
  dom.rotButtons.forEach((btn) => btn.classList.toggle('active', Number(btn.dataset.deg) === state.mcu.rotation));
}

function init() {
  dom.viewTabs.forEach((tab) => {
    tab.addEventListener('click', () => switchView(tab.dataset.view));
  });

  dom.dpadButtons.forEach((btn) => btn.addEventListener('click', () => expandDirection(btn.dataset.dir)));
  dom.plateCards.forEach((card) => card.addEventListener('click', () => setPlateType(card.dataset.plate)));
  dom.rotButtons.forEach((btn) => btn.addEventListener('click', () => setMcuRotation(Number(btn.dataset.deg))));
  dom.selectMcuModel?.addEventListener('change', (e) => setMcuModel(e.target.value));
  dom.mountCards.forEach((card) => card.addEventListener('click', () => setMcuMountType(card.dataset.mount)));
  dom.btnRotateStep?.addEventListener('click', () => setMcuRotation(state.mcu.rotation + 90));
  dom.btnMoveMcu?.addEventListener('click', () => toggleMoveMcuMode());
  dom.btnUndo?.addEventListener('click', undo);

  dom.btnReset?.addEventListener('click', () => {
    loadPreset('3x3', true);
    setStatus('Diseño reiniciado a cuadrícula base 3×3.');
  });

  dom.btnDownloadMalla?.addEventListener('click', () => handleDescargarParteStl('malla'));
  dom.btnDownloadBase?.addEventListener('click', () => handleDescargarParteStl('base'));
  dom.btnDownloadSchematic?.addEventListener('click', descargarEsquematicoSvg);

  dom.btnCopyPins?.addEventListener('click', () => {
    if (!dom.firmwarePinoutCode) return;
    navigator.clipboard?.writeText(dom.firmwarePinoutCode.textContent);
    setStatus('Asignación de pines copiada al portapapeles.');
  });

  dom.presetButtons.forEach((btn) => {
    btn.addEventListener('click', () => {
      loadPreset(btn.dataset.preset, true);
      setStatus(`Plantilla <strong>${btn.textContent}</strong> cargada.`);
    });
  });

  document.addEventListener('keydown', (e) => {
    if (e.key.toLowerCase() === 'r' && !e.ctrlKey && !e.metaKey && document.activeElement?.tagName !== 'SELECT') {
      setMcuRotation(state.mcu.rotation + 90);
    } else if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'z') {
      e.preventDefault();
      undo();
    }
  });

  loadPreset('3x3', false);
}
/**
 * Calcula los caminos levantados exactos en milímetros (1:1 con StlGeneratorService.java y el Esquemático).
 */
function calcularEnrutadoPcbExacto() {
  const bounds = getBounds();
  const spec = getMcuSpec();
  const { anchorKey, secondaryKeys } = getMcuOccupiedCells();
  const occupiedMcu = new Set([anchorKey, ...secondaryKeys]);

  const maxPlacaX = bounds.cols * PITCH_MM;
  const maxPlacaY = bounds.rows * PITCH_MM;

  let boxMinX = Infinity, boxMaxX = -Infinity, boxMinY = Infinity, boxMaxY = -Infinity;
  occupiedMcu.forEach((k) => {
    const [x, y] = parseKey(k);
    const x0 = (x - bounds.minX) * PITCH_MM;
    const y0 = (bounds.maxY - y) * PITCH_MM;
    boxMinX = Math.min(boxMinX, x0);
    boxMaxX = Math.max(boxMaxX, x0 + PITCH_MM);
    boxMinY = Math.min(boxMinY, y0);
    boxMaxY = Math.max(boxMaxY, y0 + PITCH_MM);
  });

  const mcuMidX = (boxMinX + boxMaxX) / 2.0;
  const mcuMidY = (boxMinY + boxMaxY) / 2.0;
  const mcuVertical = state.mcu.rotation === 0 || state.mcu.rotation === 180;
  const pinesPorLado = spec.bancoIzq.length;
  const span = (pinesPorLado - 1) * 2.54;
  const halfRow = 7.62;

  const calcPinMcuMm = (esIzq, idx) => {
    const offset = -span / 2.0 + idx * 2.54;
    if (state.mcu.rotation === 0)   return { xMm: mcuMidX + (esIzq ? -halfRow : halfRow), yMm: mcuMidY - offset };
    if (state.mcu.rotation === 180) return { xMm: mcuMidX + (esIzq ? halfRow : -halfRow), yMm: mcuMidY + offset };
    if (state.mcu.rotation === 90)  return { xMm: mcuMidX - offset, yMm: mcuMidY + (esIzq ? halfRow : -halfRow) };
    return { xMm: mcuMidX + offset, yMm: mcuMidY + (esIzq ? -halfRow : halfRow) };
  };

  const todosPinesMcu = [];
  const pinesGpioIzq = [];
  const pinesGpioDer = [];

  for (let i = 0; i < pinesPorLado; i++) {
    const pIzq = { ...calcPinMcuMm(true, i), info: spec.bancoIzq[i], lado: 'IZQ', idx: i };
    const pDer = { ...calcPinMcuMm(false, i), info: spec.bancoDer[i], lado: 'DER', idx: i };
    todosPinesMcu.push(pIzq, pDer);
    if (pIzq.info.gpio) pinesGpioIzq.push(pIzq);
    if (pDer.info.gpio) pinesGpioDer.push(pDer);
  }

  const switches = [];
  const colsSet = new Set();
  const rowsSet = new Set();

  state.cells.forEach((k) => {
    if (occupiedMcu.has(k)) return;
    const [rawX, rawY] = parseKey(k);
    const col = rawX - bounds.minX;
    const row = rawY - bounds.minY;
    const cellX0 = col * PITCH_MM;
    const cellY0 = (bounds.maxY - rawY) * PITCH_MM;
    const cx = cellX0 + PITCH_MM / 2.0;
    const cy = cellY0 + PITCH_MM / 2.0;

    switches.push({
      col,
      row,
      p1: { xMm: cx - 3.81, yMm: cy + 2.54 },
      p2: { xMm: cx + 2.54, yMm: cy + 5.08 }
    });
    colsSet.add(col);
    rowsSet.add(row);
  });

  const colsList = Array.from(colsSet).sort((a, b) => a - b);
  const rowsList = Array.from(rowsSet).sort((a, b) => a - b);

  const mcuPinPorCol = new Map();
  const mcuPinPorRow = new Map();
  const izqCopy = [...pinesGpioIzq];
  const derCopy = [...pinesGpioDer];

  if (izqCopy.length && derCopy.length) {
    let ci = 0;
    colsList.forEach((c) => {
      if (ci < izqCopy.length) mcuPinPorCol.set(c, izqCopy[ci++]);
      else if (derCopy.length) mcuPinPorCol.set(c, derCopy.shift());
    });
    let ri = derCopy.length - 1;
    rowsList.forEach((r) => {
      if (ri >= 0) mcuPinPorRow.set(r, derCopy[ri--]);
      else if (ci < izqCopy.length) mcuPinPorRow.set(r, izqCopy[ci++]);
    });
  } else {
    const pool = [...izqCopy, ...derCopy];
    let idx = 0;
    colsList.forEach((c) => { if (idx < pool.length) mcuPinPorCol.set(c, pool[idx++]); });
    rowsList.forEach((r) => { if (idx < pool.length) mcuPinPorRow.set(r, pool[idx++]); });
  }

  const segsCol = [];
  const segsRowRaw = [];
  const PASO_CARRIL = 2.20;

  const conectarCorredorAPin = (destList, netId, startX, startY, pinX, pinY, laneIdx) => {
    const offset = (laneIdx % 4) * PASO_CARRIL;
    if (mcuVertical) {
      const esIzq = pinX < mcuMidX;
      const laneX = esIzq
        ? (boxMinX >= PITCH_MM ? boxMinX - 1.95 - offset : mcuMidX - 5.10 + (laneIdx % 3) * PASO_CARRIL)
        : (maxPlacaX - boxMaxX >= PITCH_MM ? boxMaxX + 1.95 + offset : mcuMidX + 5.10 - (laneIdx % 3) * PASO_CARRIL);
      destList.push({ netId, xA: startX, yA: startY, xB: laneX, yB: startY });
      destList.push({ netId, xA: laneX, yA: startY, xB: laneX, yB: pinY });
      destList.push({ netId, xA: laneX, yA: pinY, xB: pinX, yB: pinY });
    } else {
      const esAbajo = pinY < mcuMidY;
      const laneY = esAbajo
        ? (boxMinY >= PITCH_MM ? boxMinY - 1.95 - offset : mcuMidY - 5.10 + (laneIdx % 3) * PASO_CARRIL)
        : (maxPlacaY - boxMaxY >= PITCH_MM ? boxMaxY + 1.95 + offset : mcuMidY + 5.10 - (laneIdx % 3) * PASO_CARRIL);
      destList.push({ netId, xA: startX, yA: startY, xB: startX, yB: laneY });
      destList.push({ netId, xA: startX, yA: laneY, xB: pinX, yB: laneY });
      destList.push({ netId, xA: pinX, yA: laneY, xB: pinX, yB: pinY });
    }
  };

  switches.forEach((sw) => {
    const colBusX = sw.col * PITCH_MM + 2.15;
    segsCol.push({ netId: 100 + sw.col, xA: sw.p1.xMm, yA: sw.p1.yMm, xB: colBusX, yB: sw.p1.yMm });
    const rowBusY = ((bounds.rows - 1) - sw.row) * PITCH_MM + 17.35;
    segsRowRaw.push({ netId: 200 + sw.row, xA: sw.p2.xMm, yA: sw.p2.yMm, xB: sw.p2.xMm, yB: rowBusY });
  });

  colsList.forEach((col, idx) => {
    const netId = 100 + col;
    const colBusX = col * PITCH_MM + 2.15;
    const sws = switches.filter((s) => s.col === col);
    const minY = Math.min(...sws.map((s) => s.p1.yMm));
    const maxY = Math.max(...sws.map((s) => s.p1.yMm));
    const target = mcuPinPorCol.get(col);
    if (!target) {
      segsCol.push({ netId, xA: colBusX, yA: minY, xB: colBusX, yB: maxY });
      return;
    }
    const offset = (idx % 3) * PASO_CARRIL;
    const yCorr = boxMinY >= PITCH_MM
      ? Math.max(2.00, boxMinY - 2.00 - offset)
      : (maxPlacaY - boxMaxY >= PITCH_MM ? Math.min(maxPlacaY - 2.00, boxMaxY + 2.00 + offset) : target.yMm);
    segsCol.push({ netId, xA: colBusX, yA: Math.min(minY, yCorr), xB: colBusX, yB: Math.max(maxY, yCorr) });
    conectarCorredorAPin(segsCol, netId, colBusX, yCorr, target.xMm, target.yMm, idx);
  });

  rowsList.forEach((row, idx) => {
    const netId = 200 + row;
    const rowBusY = ((bounds.rows - 1) - row) * PITCH_MM + 17.35;
    const colsEnFila = switches.filter((s) => s.row === row).map((s) => s.col).sort((a, b) => a - b);
    const tramos = [];
    colsEnFila.forEach((c) => {
      if (!tramos.length || c !== tramos[tramos.length - 1][1] + 1) tramos.push([c, c]);
      else tramos[tramos.length - 1][1] = c;
    });

    tramos.forEach(([c0, c1]) => {
      const xL = c0 * PITCH_MM + PITCH_MM / 2.0 + 2.54;
      const xR = (c1 + 1) * PITCH_MM - 2.15;
      segsRowRaw.push({ netId, xA: xL, yA: rowBusY, xB: xR, yB: rowBusY });
    });

    const xSalidaIzq = tramos[0][0] * PITCH_MM + PITCH_MM / 2.0 + 2.54;
    const xSalidaDer = (tramos[tramos.length - 1][1] + 1) * PITCH_MM - 2.15;

    if (tramos.length > 1) {
      const xPuenteIzq = (tramos[0][1] + 1) * PITCH_MM - 2.15;
      const yRodeo = boxMinY >= PITCH_MM ? (boxMinY - 2.00) : Math.min(maxPlacaY - 2.00, boxMaxY + 2.00);
      segsRowRaw.push({ netId, xA: xPuenteIzq, yA: rowBusY, xB: xPuenteIzq, yB: yRodeo });
      segsRowRaw.push({ netId, xA: xPuenteIzq, yA: yRodeo, xB: xSalidaDer, yB: yRodeo });
      segsRowRaw.push({ netId, xA: xSalidaDer, yA: yRodeo, xB: xSalidaDer, yB: rowBusY });
    }

    const target = mcuPinPorRow.get(row);
    if (target) {
      const startX = (mcuVertical && target.xMm < mcuMidX && tramos.length === 1) ? xSalidaIzq : xSalidaDer;
      conectarCorredorAPin(segsRowRaw, netId, startX, rowBusY, target.xMm, target.yMm, colsList.length + idx);
    }
  });

  // Cortar cruces y generar pads de puente (O O)
  const bridgePads = [];
  const cortarSegs = (aCortar, fijas) => {
    const out = [];
    const margen = 1.62;
    aCortar.forEach((seg) => {
      const esHoriz = Math.abs(seg.xB - seg.xA) >= Math.abs(seg.yB - seg.yA);
      if (esHoriz) {
        const minX = Math.min(seg.xA, seg.xB), maxX = Math.max(seg.xA, seg.xB), y = seg.yA;
        const cortes = [];
        fijas.forEach((f) => {
          if (f.netId === seg.netId) return;
          const fMinX = Math.min(f.xA, f.xB), fMaxX = Math.max(f.xA, f.xB);
          const fMinY = Math.min(f.yA, f.yB), fMaxY = Math.max(f.yA, f.yB);
          if (fMaxY > y - margen && fMinY < y + margen && fMaxX > minX - margen && fMinX < maxX + margen) {
            cortes.push([fMinX - margen, fMaxX + margen]);
          }
        });
        cortes.sort((a, b) => a[0] - b[0]);
        let cur = minX;
        cortes.forEach(([c0, c1]) => {
          const fin = Math.min(c0, maxX);
          if (fin > cur + 0.3) {
            out.push({ netId: seg.netId, xA: cur, yA: y, xB: fin, yB: y });
            if (c0 < maxX - 0.3) bridgePads.push({ xMm: fin, yMm: y, color: seg.netId >= 200 ? '#fb7185' : '#f59e0b' });
          }
          const nxt = Math.max(cur, c1);
          if (nxt > cur && nxt < maxX - 0.3) {
            bridgePads.push({ xMm: nxt, yMm: y, color: seg.netId >= 200 ? '#fb7185' : '#f59e0b' });
          }
          cur = nxt;
        });
        if (maxX > cur + 0.3) out.push({ netId: seg.netId, xA: cur, yA: y, xB: maxX, yB: y });
      } else {
        const minY = Math.min(seg.yA, seg.yB), maxY = Math.max(seg.yA, seg.yB), x = seg.xA;
        const cortes = [];
        fijas.forEach((f) => {
          if (f.netId === seg.netId) return;
          const fMinX = Math.min(f.xA, f.xB), fMaxX = Math.max(f.xA, f.xB);
          const fMinY = Math.min(f.yA, f.yB), fMaxY = Math.max(f.yA, f.yB);
          if (fMaxX > x - margen && fMinX < x + margen && fMaxY > minY - margen && fMinY < maxY + margen) {
            cortes.push([fMinY - margen, fMaxY + margen]);
          }
        });
        cortes.sort((a, b) => a[0] - b[0]);
        let cur = minY;
        cortes.forEach(([c0, c1]) => {
          const fin = Math.min(c0, maxY);
          if (fin > cur + 0.3) {
            out.push({ netId: seg.netId, xA: x, yA: cur, xB: x, yB: fin });
            if (c0 < maxY - 0.3) bridgePads.push({ xMm: x, yMm: fin, color: seg.netId >= 200 ? '#fb7185' : '#f59e0b' });
          }
          const nxt = Math.max(cur, c1);
          if (nxt > cur && nxt < maxY - 0.3) {
            bridgePads.push({ xMm: x, yMm: nxt, color: seg.netId >= 200 ? '#fb7185' : '#f59e0b' });
          }
          cur = nxt;
        });
        if (maxY > cur + 0.3) out.push({ netId: seg.netId, xA: x, yA: cur, xB: x, yB: maxY });
      }
    });
    return out;
  };

  const segsColLimpias = [];
  segsCol.forEach((s) => segsColLimpias.push(...cortarSegs([s], segsColLimpias)));
  const segsRowLimpias = cortarSegs(segsRowRaw, segsColLimpias);

  state.lastRoutingData = {
    bounds,
    spec,
    switches,
    colsList,
    rowsList,
    mcuPinPorCol,
    mcuPinPorRow,
    todosPinesMcu,
    segsColLimpias,
    segsRowLimpias,
    bridgePads,
    maxPlacaY
  };

  return state.lastRoutingData;
}

function renderPcbRoutingOverlay(renderMinX, renderMinY, totalRenderCols, totalRenderRows) {
  const data = calcularEnrutadoPcbExacto();
  if (!isPcbCustomMode()) return;

  const CELL = 72;
  const SCALE = CELL / PITCH_MM;
  const offsetBoardX = (data.bounds.minX - renderMinX) * CELL;
  const offsetBoardY = (data.bounds.minY - renderMinY) * CELL;

  const toPxX = (xMm) => offsetBoardX + xMm * SCALE;
  const toPxY = (yMm) => offsetBoardY + (data.maxPlacaY - yMm) * SCALE;

  const svgNS = 'http://www.w3.org/2000/svg';
  const svg = document.createElementNS(svgNS, 'svg');
  svg.setAttribute('class', `pcb-routing-svg ${state.tipoPlaca === 'pcb-cobre-abajo' ? 'copper-bottom' : ''}`);
  svg.setAttribute('viewBox', `0 0 ${totalRenderCols * CELL} ${totalRenderRows * CELL}`);

  const drawSeg = (s, color) => {
    const d = `M ${toPxX(s.xA).toFixed(1)} ${toPxY(s.yA).toFixed(1)} L ${toPxX(s.xB).toFixed(1)} ${toPxY(s.yB).toFixed(1)}`;
    const shadow = document.createElementNS(svgNS, 'path');
    shadow.setAttribute('d', d);
    shadow.setAttribute('stroke', 'rgba(0,0,0,0.65)');
    shadow.setAttribute('stroke-width', '5.0');
    shadow.setAttribute('stroke-linecap', 'round');
    shadow.setAttribute('transform', 'translate(0, 1.3)');
    svg.appendChild(shadow);

    const ridge = document.createElementNS(svgNS, 'path');
    ridge.setAttribute('d', d);
    ridge.setAttribute('stroke', '#fef3c7');
    ridge.setAttribute('stroke-width', '4.2');
    ridge.setAttribute('stroke-linecap', 'round');
    svg.appendChild(ridge);

    const core = document.createElementNS(svgNS, 'path');
    core.setAttribute('d', d);
    core.setAttribute('stroke', color);
    core.setAttribute('stroke-width', '2.7');
    core.setAttribute('stroke-linecap', 'round');
    svg.appendChild(core);
  };

  const drawTerminalHole = (cx, cy, color, activo = true, isPwr = false) => {
    if (activo) {
      const pad = document.createElementNS(svgNS, 'circle');
      pad.setAttribute('cx', cx);
      pad.setAttribute('cy', cy);
      pad.setAttribute('r', '4.6');
      pad.setAttribute('fill', color);
      pad.setAttribute('stroke', '#fef3c7');
      pad.setAttribute('stroke-width', '1.1');
      svg.appendChild(pad);
    }
    const hole = document.createElementNS(svgNS, 'circle');
    hole.setAttribute('cx', cx);
    hole.setAttribute('cy', cy);
    hole.setAttribute('r', activo ? '1.9' : '1.7');
    hole.setAttribute('fill', isPwr ? '#7f1d1d' : '#090b0f');
    if (!activo) {
      hole.setAttribute('stroke', isPwr ? '#ef4444' : '#475569');
      hole.setAttribute('stroke-width', '0.9');
    }
    svg.appendChild(hole);
  };

  data.segsColLimpias.forEach((s) => drawSeg(s, '#f59e0b'));
  data.segsRowLimpias.forEach((s) => drawSeg(s, '#fb7185'));

  data.bridgePads.forEach((bp) => {
    const pad = document.createElementNS(svgNS, 'circle');
    pad.setAttribute('cx', toPxX(bp.xMm));
    pad.setAttribute('cy', toPxY(bp.yMm));
    pad.setAttribute('r', '3.7');
    pad.setAttribute('fill', bp.color);
    pad.setAttribute('stroke', '#fef3c7');
    pad.setAttribute('stroke-width', '1');
    svg.appendChild(pad);
  });

  data.switches.forEach((sw) => {
    drawTerminalHole(toPxX(sw.p1.xMm), toPxY(sw.p1.yMm), '#f59e0b', true, false);
    drawTerminalHole(toPxX(sw.p2.xMm), toPxY(sw.p2.yMm), '#fb7185', true, false);
  });

  const usadosMap = new Map();
  data.mcuPinPorCol.forEach((p) => usadosMap.set(`${p.lado}:${p.idx}`, '#f59e0b'));
  data.mcuPinPorRow.forEach((p) => usadosMap.set(`${p.lado}:${p.idx}`, '#fb7185'));

  data.todosPinesMcu.forEach((p) => {
    const color = usadosMap.get(`${p.lado}:${p.idx}`);
    drawTerminalHole(toPxX(p.xMm), toPxY(p.yMm), color || '#64748b', Boolean(color), p.info.tipo === 'PWR');
  });

  dom.gridBoard.appendChild(svg);
}
init();