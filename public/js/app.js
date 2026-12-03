/**
 * MACROCAD 2D — Lógica del editor paramétrico de teclado macro
 */
const PITCH_MM = 19.05; // Estándar Cherry MX 1u en milímetros

const MCU_CATALOG = {
  'xiao-esp32c3': {
    nombre: 'XIAO ESP32-C3',
    pcbLabel: '17.8×17.5 mm · Paso 2.54 mm',
    pinesPorLado: 7,
    celdasLargo: 1,
    colLabels: ['D0', 'D1', 'D2', 'D3', 'D4', 'D5', 'D6'],
    rowLabels: ['D10', 'D9', 'D8', 'D7']
  },
  'esp32-s3-zero': {
    nombre: 'ESP32-S3 Zero',
    pcbLabel: '18.0×23.5 mm · Paso 2.54 mm',
    pinesPorLado: 9,
    celdasLargo: 2,
    colLabels: ['GP29', 'GP28', 'GP27', 'GP26', 'GP15', 'GP14'],
    rowLabels: ['GP0', 'GP1', 'GP2', 'GP3', 'GP4', 'GP5', 'GP6', 'GP7', 'GP8']
  },
  'arduino-pro-micro': {
    nombre: 'Pro Micro',
    pcbLabel: '18.0×33.0 mm · Paso 2.54 mm',
    pinesPorLado: 12,
    celdasLargo: 2,
    colLabels: ['D2', 'D3', 'D4', 'D5', 'D6', 'D7', 'D8', 'D9'],
    rowLabels: ['A3', 'A2', 'A1', 'A0', 'D15', 'D14', 'D16', 'D10']
  },
  'arduino-nano': {
    nombre: 'Arduino Nano',
    pcbLabel: '18.0×43.2 mm · Paso 2.54 mm',
    pinesPorLado: 15,
    celdasLargo: 3,
    colLabels: ['D2', 'D3', 'D4', 'D5', 'D6', 'D7', 'D8', 'D9', 'D10', 'D11', 'D12'],
    rowLabels: ['A5', 'A4', 'A3', 'A2', 'A1', 'A0', 'D13']
  },
  'nice-nano': {
    nombre: 'Nice!Nano v2',
    pcbLabel: '18.0×33.0 mm · Paso 2.54 mm',
    pinesPorLado: 12,
    celdasLargo: 2,
    colLabels: ['P0.17', 'P0.20', 'P0.22', 'P0.24', 'P1.00', 'P0.11', 'P1.04', 'P1.06'],
    rowLabels: ['P0.02', 'P1.15', 'P1.13', 'P1.11', 'P0.10', 'P0.09', 'P1.06', 'P0.31']
  }
};

const state = {
  cells: new Set(),
  tipoPlaca: 'malla', // 'malla' | 'pcb-cobre-arriba' | 'pcb-cobre-abajo'
  mcu: {
    x: 1,
    y: 0,
    rotation: 0,
    modelo: 'xiao-esp32c3',
    tipoEncaje: 'plano'
  },
  moveMcuMode: false,
  history: []
};

const dom = {
  gridBoard: document.getElementById('grid-board'),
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

  const dirOffsets = {
    0:   [0, 1],
    90:  [-1, 0],
    180: [0, -1],
    270: [1, 0]
  };
  const [dx, dy] = dirOffsets[state.mcu.rotation] || [0, 1];

  for (let step = 1; step < spec.celdasLargo; step++) {
    const sk = keyOf(state.mcu.x + dx * step, state.mcu.y + dy * step);
    if (state.cells.has(sk)) {
      secondaryKeys.add(sk);
    }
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

  return {
    minX,
    maxX,
    minY,
    maxY,
    cols: maxX - minX + 1,
    rows: maxY - minY + 1
  };
}

function remainsConnected(candidateCells) {
  if (candidateCells.size === 0) return false;
  const start = candidateCells.values().next().value;
  const visited = new Set([start]);
  const queue = [start];

  while (queue.length > 0) {
    const curr = queue.shift();
    const [cx, cy] = parseKey(curr);
    const neighbors = [
      keyOf(cx + 1, cy),
      keyOf(cx - 1, cy),
      keyOf(cx, cy + 1),
      keyOf(cx, cy - 1)
    ];

    for (const n of neighbors) {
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
    for (let x = minX; x <= maxX; x++) {
      if (state.cells.has(keyOf(x, minY))) state.cells.add(keyOf(x, minY - 1));
    }
  } else if (dir === 'down') {
    for (let x = minX; x <= maxX; x++) {
      if (state.cells.has(keyOf(x, maxY))) state.cells.add(keyOf(x, maxY + 1));
    }
  } else if (dir === 'left') {
    for (let y = minY; y <= maxY; y++) {
      if (state.cells.has(keyOf(minX, y))) state.cells.add(keyOf(minX - 1, y));
    }
  } else if (dir === 'right') {
    for (let y = minY; y <= maxY; y++) {
      if (state.cells.has(keyOf(maxX, y))) state.cells.add(keyOf(maxX + 1, y));
    }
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

  if (state.moveMcuMode) {
    toggleMoveMcuMode(false);
  }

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

  if (tipoPlaca === 'pcb-cobre-arriba') {
    state.mcu.tipoEncaje = 'pines';
    setStatus('<strong>PCB Cobre Arriba</strong>: rebaje de -0.80 mm en cara superior con pistas aisladas por red.');
  } else if (tipoPlaca === 'pcb-cobre-abajo') {
    state.mcu.tipoEncaje = 'pines';
    setStatus('<strong>PCB Cobre Abajo</strong>: rebaje de -0.80 mm en cara inferior con pistas aisladas por red.');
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
  setStatus(`Placa seleccionada: <strong>${spec.nombre}</strong> (${spec.pinesPorLado * 2} pines).`);
  render();
}

function setMcuMountType(tipoEncaje) {
  if (state.mcu.tipoEncaje === tipoEncaje) return;
  saveHistory();
  state.mcu.tipoEncaje = tipoEncaje;
  const desc = tipoEncaje === 'pines'
    ? 'Encaje a medida con cuna PCB y mini agujeros de 1.30 mm'
    : 'Hueco plano estándar';
  setStatus(`Tipo de encaje: <strong>${desc}</strong>.`);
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
    const neighbors = [
      [x + 1, y],
      [x - 1, y],
      [x, y + 1],
      [x, y - 1]
    ];
    for (const [nx, ny] of neighbors) {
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
    return {
      x: x - bounds.minX,
      y: y - bounds.minY
    };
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

async function handleDescargarParteStl(parte) {
  if (typeof MacropadAPI === 'undefined') {
    setStatus('Error: <strong>api.js</strong> no se ha cargado correctamente.');
    return;
  }

  if (dom.btnDownloadMalla) dom.btnDownloadMalla.disabled = true;
  if (dom.btnDownloadBase) dom.btnDownloadBase.disabled = true;

  let etiqueta = 'la Malla superior';
  if (parte === 'base') {
    etiqueta = 'la Base con desnivel (20 mm)';
  } else if (state.tipoPlaca === 'pcb-cobre-arriba') {
    etiqueta = 'la PCB Custom (Cobre Arriba)';
  } else if (state.tipoPlaca === 'pcb-cobre-abajo') {
    etiqueta = 'la PCB Custom (Cobre Abajo)';
  }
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

function crearHtmlMiniAgujeros(cantidadPinesPorFila, horizontal, resaltarGpio = false) {
  const cls = resaltarGpio ? 'mcu-pin-hole active-gpio' : 'mcu-pin-hole';
  const holes = Array.from({ length: cantidadPinesPorFila }, () => `<span class="${cls}"></span>`).join('');
  return `
    <div class="mcu-pin-grid ${horizontal ? 'horizontal' : ''}">
      <div class="mcu-pin-row">${holes}</div>
      <div class="mcu-pin-row">${holes}</div>
    </div>
  `;
}

function renderPcbRoutingOverlay(bounds, renderMinX, renderMinY, totalRenderCols, totalRenderRows, anchorKey, secondaryKeys) {
  if (!isPcbCustomMode()) return;

  const CELL = 72; // Debe coincidir con --cell-size en CSS
  const svgNS = 'http://www.w3.org/2000/svg';
  const svg = document.createElementNS(svgNS, 'svg');
  svg.setAttribute('class', `pcb-routing-svg ${state.tipoPlaca === 'pcb-cobre-abajo' ? 'copper-bottom' : ''}`);
  svg.setAttribute('viewBox', `0 0 ${totalRenderCols * CELL} ${totalRenderRows * CELL}`);

  const occupiedMcu = new Set([anchorKey, ...secondaryKeys]);
  const switches = [];
  const colsSet = new Set();
  const rowsSet = new Set();

  state.cells.forEach((k) => {
    if (occupiedMcu.has(k)) return;
    const [x, y] = parseKey(k);
    switches.push({ x, y });
    colsSet.add(x);
    rowsSet.add(y);
  });

  const cols = Array.from(colsSet).sort((a, b) => a - b);
  const rows = Array.from(rowsSet).sort((a, b) => a - b);

  // Coordenadas píxel de la caja del MCU
  const mcuCells = Array.from(occupiedMcu).map(parseKey);
  const mcuMinX = Math.min(...mcuCells.map(([x]) => (x - renderMinX) * CELL));
  const mcuMaxX = Math.max(...mcuCells.map(([x]) => (x - renderMinX + 1) * CELL));
  const mcuMinY = Math.min(...mcuCells.map(([, y]) => (y - renderMinY) * CELL));
  const mcuMaxY = Math.max(...mcuCells.map(([, y]) => (y - renderMinY + 1) * CELL));
  const mcuSpanY = Math.max(14, (mcuMaxY - mcuMinY) - 24);

  const addPath = (d, color, dashed = false) => {
    const path = document.createElementNS(svgNS, 'path');
    path.setAttribute('d', d);
    path.setAttribute('fill', 'none');
    path.setAttribute('stroke', color);
    path.setAttribute('stroke-width', '2.6');
    path.setAttribute('stroke-linecap', 'round');
    path.setAttribute('stroke-linejoin', 'round');
    if (dashed) path.setAttribute('stroke-dasharray', '4 3');
    svg.appendChild(path);
  };

  const addBridge = (bx, by) => {
    const bridge = document.createElementNS(svgNS, 'rect');
    bridge.setAttribute('x', bx - 4.5);
    bridge.setAttribute('y', by - 3.5);
    bridge.setAttribute('width', '9');
    bridge.setAttribute('height', '7');
    bridge.setAttribute('rx', '1.5');
    bridge.setAttribute('fill', '#151922');
    bridge.setAttribute('stroke', '#38bdf8');
    bridge.setAttribute('stroke-width', '1');
    svg.appendChild(bridge);
  };

  // 1. Trazar redes COL (ámbar) escalonadas por abajo hasta los pines izquierdos del MCU
  cols.forEach((col, idx) => {
    const colSw = switches.filter((s) => s.x === col).sort((a, b) => a.y - b.y);
    if (!colSw.length) return;

    const busX = (col - renderMinX) * CELL + 7;
    const topY = (colSw[0].y - renderMinY) * CELL + 24;
    const botRow = colSw[colSw.length - 1].y;
    const laneBottomY = (botRow - renderMinY + 1) * CELL - 5 - (idx % 3) * 5;

    // Bus vertical y acometidas de cada switch de la columna
    addPath(`M ${busX} ${topY} L ${busX} ${laneBottomY}`, '#f59e0b');
    colSw.forEach((s) => {
      const py = (s.y - renderMinY) * CELL + 24;
      const padX = (s.x - renderMinX) * CELL + 23;
      addPath(`M ${padX} ${py} L ${busX} ${py}`, '#f59e0b');
    });

    // Fan-out escalonado hacia su pin GPIO en el banco izquierdo del MCU
    const pinY = mcuMinY + 12 + (cols.length > 1 ? (idx / (cols.length - 1)) * mcuSpanY : mcuSpanY / 2);
    const entrarIzq = mcuMinX >= (bounds.minX - renderMinX) * CELL + 12;
    const laneX = entrarIzq
      ? mcuMinX - 5 - idx * 5
      : mcuMaxX + 5 + idx * 5;
    const pinX = entrarIzq ? mcuMinX + 9 : mcuMaxX - 9;

    addPath(`M ${busX} ${laneBottomY} L ${laneX} ${laneBottomY} L ${laneX} ${pinY} L ${pinX} ${pinY}`, '#f59e0b');
  });

  // 2. Trazar redes ROW (coral/cobre) rodeando el MCU y con puentes sobre las pistas COL
  rows.forEach((row, idx) => {
    const rowSw = switches.filter((s) => s.y === row).sort((a, b) => a.x - b.x);
    if (!rowSw.length) return;

    const busY = (row - renderMinY) * CELL + 7;

    // Agrupar tramos contiguos para no atravesar el MCU
    const tramos = [];
    let actual = [rowSw[0]];
    for (let i = 1; i < rowSw.length; i++) {
      if (rowSw[i].x === rowSw[i - 1].x + 1) {
        actual.push(rowSw[i]);
      } else {
        tramos.push(actual);
        actual = [rowSw[i]];
      }
    }
    tramos.push(actual);

    tramos.forEach((tramo) => {
      const xStart = (tramo[0].x - renderMinX) * CELL + 46;
      const xEnd = (tramo[tramo.length - 1].x - renderMinX + 1) * CELL - 5;
      addPath(`M ${xStart} ${busY} L ${xEnd} ${busY}`, '#fb7185');

      tramo.forEach((s) => {
        const padX = (s.x - renderMinX) * CELL + 46;
        const padY = (s.y - renderMinY) * CELL + 18;
        addPath(`M ${padX} ${padY} L ${padX} ${busY}`, '#fb7185');
      });

      // Marcar puentes aislantes donde esta fila cruza una columna
      cols.forEach((col) => {
        const colBusX = (col - renderMinX) * CELL + 7;
        if (colBusX > xStart && colBusX < xEnd) {
          addBridge(colBusX, busY);
        }
      });
    });

    // Si el MCU dividió la fila en 2 tramos, rodear por arriba
    let xSalidaDer = (tramos[tramos.length - 1][tramos[tramos.length - 1].length - 1].x - renderMinX + 1) * CELL - 5;
    if (tramos.length > 1) {
      const xIzq = (tramos[0][tramos[0].length - 1].x - renderMinX + 1) * CELL - 5;
      const yRodeo = Math.max(4, mcuMinY - 5);
      addPath(`M ${xIzq} ${busY} L ${xIzq} ${yRodeo} L ${xSalidaDer} ${yRodeo} L ${xSalidaDer} ${busY}`, '#fb7185');
    }

    // Fan-out escalonado hacia su pin GPIO en el banco derecho del MCU
    const pinY = mcuMinY + 12 + (rows.length > 1 ? (idx / (rows.length - 1)) * mcuSpanY : mcuSpanY / 2);
    const laneX = Math.max(mcuMaxX + 5 + idx * 5, xSalidaDer - idx * 5);
    const pinX = mcuMaxX - 9;

    addPath(`M ${xSalidaDer} ${busY} L ${laneX} ${busY} L ${laneX} ${pinY} L ${pinX} ${pinY}`, '#fb7185');
  });

  dom.gridBoard.appendChild(svg);
}

function render() {
  if (!dom.gridBoard) return;

  const bounds = getBounds();
  const ghosts = getGhostSlots();
  const spec = getMcuSpec();
  const { anchorKey, secondaryKeys } = getMcuOccupiedCells();
  const horizontal = state.mcu.rotation === 90 || state.mcu.rotation === 270;
  const esPcbCustom = isPcbCustomMode();
  const esCobreAbajo = state.tipoPlaca === 'pcb-cobre-abajo';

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

          const pinesPorCelda = Math.ceil(spec.pinesPorLado / spec.celdasLargo);
          const mostrarPines = state.mcu.tipoEncaje === 'pines' || esPcbCustom;
          const pinHtml = mostrarPines
            ? crearHtmlMiniAgujeros(pinesPorCelda, horizontal, esPcbCustom)
            : '';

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

          const pinesPorCelda = Math.floor(spec.pinesPorLado / spec.celdasLargo);
          const mostrarPines = state.mcu.tipoEncaje === 'pines' || esPcbCustom;
          const pinHtml = mostrarPines
            ? crearHtmlMiniAgujeros(pinesPorCelda, horizontal, esPcbCustom)
            : '';

          mcuSecEl.innerHTML = `
            ${pinHtml}
            <div class="mcu-chip">
              <span class="mcu-chip-title">${spec.celdasLargo}u</span>
              <span class="mcu-chip-deg">${mostrarPines ? 'PIN' : 'MCU'}</span>
            </div>
          `;
          mcuSecEl.addEventListener('click', () => setMcuRotation(state.mcu.rotation + 90));
          cellWrapper.appendChild(mcuSecEl);
        } else {
          const keyEl = document.createElement('div');
          if (esPcbCustom) {
            keyEl.className = esCobreAbajo
              ? 'module-key pcb-custom copper-bottom'
              : 'module-key pcb-custom copper-top';
          } else {
            keyEl.className = 'module-key';
          }

          keyEl.title = state.moveMcuMode
            ? `Colocar MCU en (${x}, ${y})`
            : `Switch (${x}, ${y}) — Clic para eliminar`;

          if (esPcbCustom) {
            keyEl.innerHTML = `
              <div class="pcb-footprint">
                <span class="pcb-stem-hole"></span>
                <span class="pcb-peg-hole left"></span>
                <span class="pcb-peg-hole right"></span>
                <span class="pcb-pad pin1"></span>
                <span class="pcb-pad pin2"></span>
              </div>
            `;
          }

          keyEl.addEventListener('click', () => {
            if (state.moveMcuMode) {
              moveMcuTo(x, y);
            } else {
              removeModule(x, y);
            }
          });

          keyEl.addEventListener('dragover', (e) => {
            e.preventDefault();
            keyEl.classList.add('drop-target');
          });

          keyEl.addEventListener('dragleave', () => {
            keyEl.classList.remove('drop-target');
          });

          keyEl.addEventListener('drop', (e) => {
            e.preventDefault();
            keyEl.classList.remove('drop-target');
            if (e.dataTransfer.getData('text/plain') === 'mcu') {
              moveMcuTo(x, y);
            }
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

  renderPcbRoutingOverlay(bounds, renderMinX, renderMinY, totalRenderCols, totalRenderRows, anchorKey, secondaryKeys);
  updateMetrics(bounds, spec, secondaryKeys.size + 1);
}

function updateMetrics(bounds, spec, celdasMcuCount) {
  const widthMm = (bounds.cols * PITCH_MM).toFixed(1);
  const heightMm = (bounds.rows * PITCH_MM).toFixed(1);
  const teclasReales = Math.max(0, state.cells.size - celdasMcuCount);
  const esPcbCustom = isPcbCustomMode();
  const esCobreArriba = state.tipoPlaca === 'pcb-cobre-arriba';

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
  if (dom.mcuSpecInfo) dom.mcuSpecInfo.textContent = `PCB: ${spec.pcbLabel}`;

  if (dom.plateModeTag) {
    if (state.tipoPlaca === 'pcb-cobre-arriba') {
      dom.plateModeTag.textContent = 'COBRE ARRIBA';
    } else if (state.tipoPlaca === 'pcb-cobre-abajo') {
      dom.plateModeTag.textContent = 'COBRE ABAJO';
    } else {
      dom.plateModeTag.textContent = 'MALLA';
    }
  }

  dom.plateCards.forEach((card) => {
    card.classList.toggle('active', card.dataset.plate === state.tipoPlaca);
  });

  if (dom.pcbPinoutBox) {
    dom.pcbPinoutBox.hidden = !esPcbCustom;
    if (esPcbCustom) {
      const colsUsadas = spec.colLabels.slice(0, Math.min(bounds.cols, spec.colLabels.length)).join(', ');
      const rowsUsadas = spec.rowLabels.slice(0, Math.min(bounds.rows, spec.rowLabels.length)).join(', ');
      if (dom.pcbBoxTitle) {
        dom.pcbBoxTitle.textContent = esCobreArriba
          ? 'COBRE EN CARA SUPERIOR (Z = 4.20 → 5.00 mm)'
          : 'COBRE EN CARA INFERIOR (Z = 0.00 → 0.80 mm)';
      }
      if (dom.pinoutCols) dom.pinoutCols.textContent = `COL → ${colsUsadas}`;
      if (dom.pinoutRows) dom.pinoutRows.textContent = `ROW → ${rowsUsadas}`;
      if (dom.pinoutNote) {
        dom.pinoutNote.textContent = esCobreArriba
          ? 'Pega el cobre en los canales superiores, aísla los cruces con cinta Kapton y apoya los switches encima.'
          : 'Pega el cobre en los canales inferiores, aísla los cruces con cinta Kapton y suelda las patillas por debajo.';
      }
    }
  }

  dom.mountCards.forEach((card) => {
    card.classList.toggle('active', card.dataset.mount === state.mcu.tipoEncaje);
  });

  dom.rotButtons.forEach((btn) => {
    const deg = Number(btn.dataset.deg);
    btn.classList.toggle('active', deg === state.mcu.rotation);
  });
}

function init() {
  dom.dpadButtons.forEach((btn) => {
    btn.addEventListener('click', () => expandDirection(btn.dataset.dir));
  });

  dom.plateCards.forEach((card) => {
    card.addEventListener('click', () => setPlateType(card.dataset.plate));
  });

  dom.rotButtons.forEach((btn) => {
    btn.addEventListener('click', () => setMcuRotation(Number(btn.dataset.deg)));
  });

  dom.selectMcuModel?.addEventListener('change', (e) => {
    setMcuModel(e.target.value);
  });

  dom.mountCards.forEach((card) => {
    card.addEventListener('click', () => setMcuMountType(card.dataset.mount));
  });

  dom.btnRotateStep?.addEventListener('click', () => {
    setMcuRotation(state.mcu.rotation + 90);
  });

  dom.btnMoveMcu?.addEventListener('click', () => toggleMoveMcuMode());
  dom.btnUndo?.addEventListener('click', undo);
  dom.btnReset?.addEventListener('click', () => {
    loadPreset('3x3', true);
    setStatus('Diseño reiniciado a cuadrícula base 3×3.');
  });

  dom.btnDownloadMalla?.addEventListener('click', () => handleDescargarParteStl('malla'));
  dom.btnDownloadBase?.addEventListener('click', () => handleDescargarParteStl('base'));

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

init();