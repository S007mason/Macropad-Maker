package com.service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

public class StlGeneratorService {

    // Dimensiones estándar y tolerancias para impresión 3D FDM
    public static final double PASO_MODULO_MM = 19.05;             // Estándar 1u
    public static final double HUECO_SWITCH_NOMINAL_MM = 14.00;    // Estándar Cherry MX / Gateron / Kailh
    public static final double TOLERANCIA_SWITCH_FDM_MM = 0.20;    // Holgura interior del switch -> 14.20 mm
    public static final double HUECO_SWITCH_REAL_MM = HUECO_SWITCH_NOMINAL_MM + TOLERANCIA_SWITCH_FDM_MM;

    // Dimensiones de la MALLA / PCB CUSTOM (placa superior)
    public static final double ALTURA_MALLA_MM = 5.00;             // Altura total máxima (base + relieve pista)
    public static final double ALTURA_BASE_USB_MALLA_MM = 1.60;    // Hueco plano: base bajo USB
    public static final double ALTURA_CAMA_PINES_MM = 1.80;        // Zócalo MCU: grosor suelo con mini agujeros
    public static final double ALTURA_RELIEVE_PISTA_MM = 0.80;     // Altura que sobresale el camino ("la subida")
    public static final double ALTURA_CUERPO_PCB_MM = ALTURA_MALLA_MM - ALTURA_RELIEVE_PISTA_MM; // 4.20 mm
    public static final double MARGEN_BORDE_PLACA_MM = 1.10;       // Margen exterior libre de relieve

    // Huella genérica de switches MX (3 y 5 pines) calibrada para FDM
    public static final double SWITCH_STEM_HOLE_MM = 4.20;         // Agujero central vástago
    public static final double SWITCH_PEG_OFFSET_X_MM = 5.08;      // Pines plásticos laterales (5-pin)
    public static final double SWITCH_PEG_HOLE_MM = 1.90;          // Agujero alineación
    public static final double SWITCH_PIN1_X_MM = -3.81;           // Patilla metálica 1 (Columna)
    public static final double SWITCH_PIN1_Y_MM = 2.54;
    public static final double SWITCH_PIN2_X_MM = 2.54;            // Patilla metálica 2 (Fila)
    public static final double SWITCH_PIN2_Y_MM = 5.08;
    public static final double SWITCH_PIN_HOLE_MM = 1.70;          // Agujero pasante patilla metálica
    public static final double PAD_COBRE_SWITCH_MM = 2.90;         // Terminal elevado alrededor del agujero switch
    public static final double PAD_PUENTE_MM = 2.30;               // Terminal elevado a cada lado de un puente (O O)
    public static final double ANCHO_PISTA_COBRE_MM = 1.15;        // Ancho del camino que sobresale
    public static final double SEPARACION_MIN_PISTAS_MM = 1.05;    // Valle plano aislante entre caminos distintos
    public static final double PASO_CARRIL_PISTA_MM = ANCHO_PISTA_COBRE_MM + SEPARACION_MIN_PISTAS_MM; // 2.20 mm

    // Cotas estándar de pines DIP y tolerancias FDM para el MCU
    public static final double PASO_PINES_MM = 2.54;               // 0.1" estándar
    public static final double SEPARACION_FILAS_PINES_MM = 15.24;  // 0.6" estándar entre hileras
    public static final double TAMANO_MINI_AGUJERO_MM = 1.30;      // Agujero pasante calibrado para pin 0.64 mm
    public static final double PAD_COBRE_MCU_MM = 1.95;            // Terminal elevado alrededor del pin MCU usado
    public static final double TOLERANCIA_PCB_FDM_MM = 0.25;
    public static final double ANCHO_CANAL_USB_MM = 9.60;

    // Dimensiones de la BASE (caja inferior de 2 cm con desnivel de encaje)
    public static final double ALTURA_BASE_TOTAL_MM = 20.00;
    public static final double GROSOR_SUELO_BASE_MM = 2.00;
    public static final double PARED_EXTERIOR_BASE_MM = 2.40;
    public static final double REPISA_DESNIVEL_MM = 1.60;
    public static final double TOLERANCIA_ENCAJE_MALLA_MM = 0.25;
    public static final double COTA_DESNIVEL_Z_MM = ALTURA_BASE_TOTAL_MM - ALTURA_MALLA_MM;

    public record ModuloCoord(int x, int y) {}

    public record DisenoMacropad(
            int filas,
            int columnas,
            int mcuX,
            int mcuY,
            int mcuRotacion,
            String mcuModelo,
            String tipoEncaje,
            String tipoPlaca,
            List<ModuloCoord> modulos
    ) {}

    private record PinSpec(String nombre, boolean esGpioUtil) {}

    private record SpecMcu(
            String id,
            double anchoPcbMm,
            double largoPcbMm,
            int celdasLargo,
            List<PinSpec> bancoIzq,
            List<PinSpec> bancoDer
    ) {
        int pinesPorLado() {
            return bancoIzq.size();
        }
    }

    private record Rect2D(double x0, double y0, double x1, double y1) {
        boolean contiene(double x, double y) {
            return x > x0 && x < x1 && y > y0 && y < y1;
        }
    }

    private record NetRect(int netId, double x0, double y0, double x1, double y1) {
        boolean contiene(double x, double y) {
            return x > x0 && x < x1 && y > y0 && y < y1;
        }
    }

    /**
     * Pinouts físicos reales (ordenados desde el conector USB hacia abajo en rotación 0°).
     */
    private static SpecMcu obtenerSpecMcu(String modelo) {
        if (modelo == null) return specXiaoEsp32();
        return switch (modelo.toLowerCase(Locale.ROOT)) {
            case "esp32-s3-zero", "rp2040-zero" -> new SpecMcu(
                    "esp32-s3-zero", 18.00, 23.50, 2,
                    List.of(
                            new PinSpec("5V", false),
                            new PinSpec("GND", false),
                            new PinSpec("3V3", false),
                            new PinSpec("GP1", true),
                            new PinSpec("GP2", true),
                            new PinSpec("GP3", true),
                            new PinSpec("GP4", true),
                            new PinSpec("GP5", true),
                            new PinSpec("GP6", true)
                    ),
                    List.of(
                            new PinSpec("GP43/TX", true),
                            new PinSpec("GP44/RX", true),
                            new PinSpec("GP13", true),
                            new PinSpec("GP12", true),
                            new PinSpec("GP11", true),
                            new PinSpec("GP10", true),
                            new PinSpec("GP9", true),
                            new PinSpec("GP8", true),
                            new PinSpec("GP7", true)
                    )
            );
            case "arduino-pro-micro", "pro-micro" -> new SpecMcu(
                    "arduino-pro-micro", 18.00, 33.00, 2,
                    List.of(
                            new PinSpec("D1/TX", true),
                            new PinSpec("D0/RX", true),
                            new PinSpec("GND", false),
                            new PinSpec("GND", false),
                            new PinSpec("D2", true),
                            new PinSpec("D3", true),
                            new PinSpec("D4", true),
                            new PinSpec("D5", true),
                            new PinSpec("D6", true),
                            new PinSpec("D7", true),
                            new PinSpec("D8", true),
                            new PinSpec("D9", true)
                    ),
                    List.of(
                            new PinSpec("RAW", false),
                            new PinSpec("GND", false),
                            new PinSpec("RST", false),
                            new PinSpec("VCC", false),
                            new PinSpec("A3/D21", true),
                            new PinSpec("A2/D20", true),
                            new PinSpec("A1/D19", true),
                            new PinSpec("A0/D18", true),
                            new PinSpec("D15", true),
                            new PinSpec("D14", true),
                            new PinSpec("D16", true),
                            new PinSpec("D10", true)
                    )
            );
            case "arduino-nano" -> new SpecMcu(
                    "arduino-nano", 18.00, 43.20, 3,
                    List.of(
                            new PinSpec("D1/TX", true),
                            new PinSpec("D0/RX", true),
                            new PinSpec("RST", false),
                            new PinSpec("GND", false),
                            new PinSpec("D2", true),
                            new PinSpec("D3", true),
                            new PinSpec("D4", true),
                            new PinSpec("D5", true),
                            new PinSpec("D6", true),
                            new PinSpec("D7", true),
                            new PinSpec("D8", true),
                            new PinSpec("D9", true),
                            new PinSpec("D10", true),
                            new PinSpec("D11", true),
                            new PinSpec("D12", true)
                    ),
                    List.of(
                            new PinSpec("VIN", false),
                            new PinSpec("GND", false),
                            new PinSpec("RST", false),
                            new PinSpec("5V", false),
                            new PinSpec("A7(ADC)", false),
                            new PinSpec("A6(ADC)", false),
                            new PinSpec("A5/D19", true),
                            new PinSpec("A4/D18", true),
                            new PinSpec("A3/D17", true),
                            new PinSpec("A2/D16", true),
                            new PinSpec("A1/D15", true),
                            new PinSpec("A0/D14", true),
                            new PinSpec("AREF", false),
                            new PinSpec("3V3", false),
                            new PinSpec("D13", true)
                    )
            );
            case "nice-nano" -> new SpecMcu(
                    "nice-nano", 18.00, 33.00, 2,
                    List.of(
                            new PinSpec("P0.06", true),
                            new PinSpec("P0.08", true),
                            new PinSpec("GND", false),
                            new PinSpec("GND", false),
                            new PinSpec("P0.17", true),
                            new PinSpec("P0.20", true),
                            new PinSpec("P0.22", true),
                            new PinSpec("P0.24", true),
                            new PinSpec("P1.00", true),
                            new PinSpec("P0.11", true),
                            new PinSpec("P1.04", true),
                            new PinSpec("P1.06", true)
                    ),
                    List.of(
                            new PinSpec("B+/RAW", false),
                            new PinSpec("GND", false),
                            new PinSpec("RST", false),
                            new PinSpec("VCC", false),
                            new PinSpec("P0.31", true),
                            new PinSpec("P0.29", true),
                            new PinSpec("P0.02", true),
                            new PinSpec("P1.15", true),
                            new PinSpec("P1.13", true),
                            new PinSpec("P1.11", true),
                            new PinSpec("P0.10", true),
                            new PinSpec("P0.09", true)
                    )
            );
            default -> specXiaoEsp32();
        };
    }

    private static SpecMcu specXiaoEsp32() {
        return new SpecMcu(
                "xiao-esp32c3", 17.78, 17.50, 1,
                List.of(
                        new PinSpec("D0/GP2", true),
                        new PinSpec("D1/GP3", true),
                        new PinSpec("D2/GP4", true),
                        new PinSpec("D3/GP5", true),
                        new PinSpec("D4/GP6", true),
                        new PinSpec("D5/GP7", true),
                        new PinSpec("D6/GP21", true)
                ),
                List.of(
                        new PinSpec("5V", false),
                        new PinSpec("GND", false),
                        new PinSpec("3V3", false),
                        new PinSpec("D10/GP10", true),
                        new PinSpec("D9/GP9", true),
                        new PinSpec("D8/GP8", true),
                        new PinSpec("D7/GP20", true)
                )
        );
    }

    public byte[] generarMallaStl(DisenoMacropad diseno) {
        DatosNormalizados norm = normalizarDiseno(diseno);
        String placa = norm.tipoPlaca.toLowerCase(Locale.ROOT);

        if ("pcb-cobre-arriba".equals(placa) || "pcb-custom".equals(placa)) {
            return generarPcbCustomStl(norm, true);
        }
        if ("pcb-cobre-abajo".equals(placa)) {
            return generarPcbCustomStl(norm, false);
        }
        return generarMallaEstandarStl(norm);
    }

    private byte[] generarMallaEstandarStl(DatosNormalizados norm) {
        SpecMcu spec = obtenerSpecMcu(norm.mcuModelo);
        boolean encajeConPines = "pines".equalsIgnoreCase(norm.tipoEncaje);

        Set<ModuloCoord> setModulos = new HashSet<>(norm.modulos);
        Set<ModuloCoord> celdasMcu = calcularCeldasOcupadasMcu(
                norm.mcuX, norm.mcuY, norm.rotacion, spec.celdasLargo, setModulos
        );

        StringBuilder stl = new StringBuilder();
        stl.append("solid macropad_malla\n");

        double[] coordX = construirEjeMalla(norm.cols, HUECO_SWITCH_REAL_MM);
        double[] coordY = construirEjeMalla(norm.rows, HUECO_SWITCH_REAL_MM);
        double[] coordZ = new double[]{0.0, ALTURA_BASE_USB_MALLA_MM, ALTURA_MALLA_MM};

        Set<SubBloque> solidosTeclas = new HashSet<>();
        for (ModuloCoord m : norm.modulos) {
            if (celdasMcu.contains(m)) continue;

            int cx = m.x();
            int cy = (norm.rows - 1) - m.y();
            int baseGx = cx * 3;
            int baseGy = cy * 3;

            for (int ix = 0; ix < 3; ix++) {
                for (int iy = 0; iy < 3; iy++) {
                    if (ix == 1 && iy == 1) continue;
                    solidosTeclas.add(new SubBloque(baseGx + ix, baseGy + iy, 0));
                    solidosTeclas.add(new SubBloque(baseGx + ix, baseGy + iy, 1));
                }
            }
        }
        volcarSolidosAStl(stl, solidosTeclas, coordX, coordY, coordZ);

        if (encajeConPines) {
            generarZocaloMcuConPines(stl, norm, celdasMcu, spec);
        } else {
            generarHuecoMcuPlano(stl, norm, celdasMcu);
        }

        stl.append("endsolid macropad_malla\n");
        return stl.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Genera la PCB CUSTOM geométrica con caminos levantados (+0.80 mm) desde cada agujero de pin
     * hasta su pin GPIO real del microcontrolador, 100% alineado con el esquemático electrónico.
     */
    private byte[] generarPcbCustomStl(DatosNormalizados norm, boolean cobreArriba) {
        SpecMcu spec = obtenerSpecMcu(norm.mcuModelo);
        Set<ModuloCoord> setModulos = new HashSet<>(norm.modulos);
        Set<ModuloCoord> celdasMcu = calcularCeldasOcupadasMcu(
                norm.mcuX, norm.mcuY, norm.rotacion, spec.celdasLargo, setModulos
        );

        List<Rect2D> agujerosPasantes = new ArrayList<>();
        List<NetRect> padsTerminales = new ArrayList<>();
        List<NetRect> pistasColumna = new ArrayList<>();
        List<NetRect> pistasFilaSinCortar = new ArrayList<>();

        // 1. Caja del MCU y coordenadas exactas de sus pines reales
        double boxMinX = Double.POSITIVE_INFINITY, boxMaxX = Double.NEGATIVE_INFINITY;
        double boxMinY = Double.POSITIVE_INFINITY, boxMaxY = Double.NEGATIVE_INFINITY;
        for (ModuloCoord m : celdasMcu) {
            double x0 = m.x() * PASO_MODULO_MM;
            double x1 = x0 + PASO_MODULO_MM;
            double y0 = ((norm.rows - 1) - m.y()) * PASO_MODULO_MM;
            double y1 = y0 + PASO_MODULO_MM;
            if (x0 < boxMinX) boxMinX = x0;
            if (x1 > boxMaxX) boxMaxX = x1;
            if (y0 < boxMinY) boxMinY = y0;
            if (y1 > boxMaxY) boxMaxY = y1;
        }

        double maxPlacaX = norm.cols * PASO_MODULO_MM;
        double maxPlacaY = norm.rows * PASO_MODULO_MM;

        McuGeometria mcuGeo = calcularGeometriaMcu(boxMinX, boxMaxX, boxMinY, boxMaxY, norm.rotacion, spec);

        // 2. Recopilar switches y redes eléctricas COL_x y ROW_y
        List<ModuloCoord> switches = new ArrayList<>();
        TreeSet<Integer> colsActivas = new TreeSet<>();
        TreeSet<Integer> rowsActivas = new TreeSet<>();

        for (ModuloCoord m : norm.modulos) {
            if (celdasMcu.contains(m)) continue;
            switches.add(m);
            colsActivas.add(m.x());
            rowsActivas.add(m.y());
        }

        Map<Integer, Integer> netPorCol = new HashMap<>();
        Map<Integer, Integer> netPorRow = new HashMap<>();
        for (int col : colsActivas) netPorCol.put(col, 100 + col);
        for (int row : rowsActivas) netPorRow.put(row, 200 + row);

        // Asignación idéntica al esquemático: COL -> pines GPIO banco Izq, ROW -> pines GPIO banco Der
        List<Integer> colsOrdenadas = new ArrayList<>(colsActivas);
        List<Integer> rowsOrdenadas = new ArrayList<>(rowsActivas);

        Map<Integer, double[]> pinDestinoCol = new HashMap<>();
        Map<Integer, double[]> pinDestinoRow = new HashMap<>();

        List<double[]> izqCopy = new ArrayList<>(mcuGeo.pinesGpioIzq);
        List<double[]> derCopy = new ArrayList<>(mcuGeo.pinesGpioDer);

        if (!izqCopy.isEmpty() && !derCopy.isEmpty()) {
            int ci = 0;
            for (int col : colsOrdenadas) {
                if (ci < izqCopy.size()) pinDestinoCol.put(col, izqCopy.get(ci++));
                else if (!derCopy.isEmpty()) pinDestinoCol.put(col, derCopy.remove(0));
            }
            int ri = derCopy.size() - 1;
            for (int row : rowsOrdenadas) {
                if (ri >= 0) pinDestinoRow.put(row, derCopy.get(ri--));
                else if (ci < izqCopy.size()) pinDestinoRow.put(row, izqCopy.get(ci++));
            }
        } else {
            List<double[]> pool = new ArrayList<>();
            pool.addAll(izqCopy);
            pool.addAll(derCopy);
            int idx = 0;
            for (int col : colsOrdenadas) {
                if (idx < pool.size()) pinDestinoCol.put(col, pool.get(idx++));
            }
            for (int row : rowsOrdenadas) {
                if (idx < pool.size()) pinDestinoRow.put(row, pool.get(idx++));
            }
        }

        // 3. Pines del MCU: todos llevan agujero pasante; SOLO los conectados llevan terminal elevado (+0.80 mm)
        double halfPinHole = TAMANO_MINI_AGUJERO_MM / 2.0;
        double halfPinPad = PAD_COBRE_MCU_MM / 2.0;
        for (double[] pin : mcuGeo.todosLosPines) {
            agujerosPasantes.add(crearRectCentrado(pin[0], pin[1], halfPinHole, halfPinHole));
            int netDelPin = buscarNetDePinMcu(pin, pinDestinoCol, netPorCol, pinDestinoRow, netPorRow);
            if (netDelPin > 0) {
                padsTerminales.add(new NetRect(
                        netDelPin,
                        pin[0] - halfPinPad, pin[1] - halfPinPad,
                        pin[0] + halfPinPad, pin[1] + halfPinPad
                ));
            }
        }

        double halfTrace = ANCHO_PISTA_COBRE_MM / 2.0;
        double halfSwitchPad = PAD_COBRE_SWITCH_MM / 2.0;

        // 4. Huella MX de cada switch: agujero de pin + terminal elevado + camino hacia su bus
        for (ModuloCoord sw : switches) {
            int netCol = netPorCol.get(sw.x());
            int netRow = netPorRow.get(sw.y());

            double cellX0 = sw.x() * PASO_MODULO_MM;
            double cellY0 = ((norm.rows - 1) - sw.y()) * PASO_MODULO_MM;
            double cx = cellX0 + PASO_MODULO_MM / 2.0;
            double cy = cellY0 + PASO_MODULO_MM / 2.0;

            agujerosPasantes.add(crearRectCentrado(cx, cy, SWITCH_STEM_HOLE_MM / 2.0, SWITCH_STEM_HOLE_MM / 2.0));
            agujerosPasantes.add(crearRectCentrado(cx - SWITCH_PEG_OFFSET_X_MM, cy, SWITCH_PEG_HOLE_MM / 2.0, SWITCH_PEG_HOLE_MM / 2.0));
            agujerosPasantes.add(crearRectCentrado(cx + SWITCH_PEG_OFFSET_X_MM, cy, SWITCH_PEG_HOLE_MM / 2.0, SWITCH_PEG_HOLE_MM / 2.0));

            // Patilla 1 -> Red COL_x: terminal elevado + camino horizontal recto al bus vertical de columna
            double p1x = cx + SWITCH_PIN1_X_MM;
            double p1y = cy + SWITCH_PIN1_Y_MM;
            agujerosPasantes.add(crearRectCentrado(p1x, p1y, SWITCH_PIN_HOLE_MM / 2.0, SWITCH_PIN_HOLE_MM / 2.0));
            padsTerminales.add(new NetRect(netCol, p1x - halfSwitchPad, p1y - halfSwitchPad, p1x + halfSwitchPad, p1y + halfSwitchPad));

            double colBusX = cellX0 + 2.15;
            agregarSegmentoNet(pistasColumna, netCol, p1x, p1y, colBusX, p1y, halfTrace);

            // Patilla 2 -> Red ROW_y: terminal elevado + camino vertical recto al bus horizontal de fila
            double p2x = cx + SWITCH_PIN2_X_MM;
            double p2y = cy + SWITCH_PIN2_Y_MM;
            agujerosPasantes.add(crearRectCentrado(p2x, p2y, SWITCH_PIN_HOLE_MM / 2.0, SWITCH_PIN_HOLE_MM / 2.0));
            padsTerminales.add(new NetRect(netRow, p2x - halfSwitchPad, p2y - halfSwitchPad, p2x + halfSwitchPad, p2y + halfSwitchPad));

            double rowBusY = cellY0 + 17.35;
            agregarSegmentoNet(pistasFilaSinCortar, netRow, p2x, p2y, p2x, rowBusY, halfTrace);
        }

        double mcuMidX = (boxMinX + boxMaxX) / 2.0;
        double mcuMidY = (boxMinY + boxMaxY) / 2.0;
        boolean mcuVertical = (norm.rotacion == 0 || norm.rotacion == 180);

        // 5. Enrutar buses de Columna (COL_x) desde los switches hasta su pin GPIO en el MCU
        for (int idx = 0; idx < colsOrdenadas.size(); idx++) {
            int col = colsOrdenadas.get(idx);
            int netCol = netPorCol.get(col);
            double colBusX = col * PASO_MODULO_MM + 2.15;

            double minSwitchPinY = Double.POSITIVE_INFINITY;
            double maxSwitchPinY = Double.NEGATIVE_INFINITY;
            for (ModuloCoord sw : switches) {
                if (sw.x() == col) {
                    double py = ((norm.rows - 1) - sw.y()) * PASO_MODULO_MM + PASO_MODULO_MM / 2.0 + SWITCH_PIN1_Y_MM;
                    minSwitchPinY = Math.min(minSwitchPinY, py);
                    maxSwitchPinY = Math.max(maxSwitchPinY, py);
                }
            }

            double[] targetPin = pinDestinoCol.get(col);
            if (targetPin == null) {
                agregarSegmentoNet(pistasColumna, netCol, colBusX, minSwitchPinY, colBusX, maxSwitchPinY, halfTrace);
                continue;
            }

            // Corredor horizontal libre de agujeros en la parte baja o alta de la placa
            double yCorredor = seleccionarCorredorHorizontalLibre(
                    boxMinY, boxMaxY, maxPlacaY, idx, mcuVertical ? targetPin[1] : (boxMinY > 0 ? boxMinY - 2.0 : boxMaxY + 2.0)
            );
            double yBusMin = Math.min(minSwitchPinY, yCorredor);
            double yBusMax = Math.max(maxSwitchPinY, yCorredor);
            agregarSegmentoNet(pistasColumna, netCol, colBusX, yBusMin, colBusX, yBusMax, halfTrace);

            conectarDesdeCorredorAPinMcu(
                    pistasColumna, netCol, colBusX, yCorredor,
                    targetPin[0], targetPin[1],
                    boxMinX, boxMaxX, boxMinY, boxMaxY,
                    mcuMidX, mcuMidY, maxPlacaX, maxPlacaY,
                    mcuVertical, idx, halfTrace
            );
        }

        // 6. Enrutar buses de Fila (ROW_y) desde los switches hasta su pin GPIO en el MCU
        for (int idx = 0; idx < rowsOrdenadas.size(); idx++) {
            int row = rowsOrdenadas.get(idx);
            int netRow = netPorRow.get(row);
            double rowBusY = ((norm.rows - 1) - row) * PASO_MODULO_MM + 17.35;

            List<Integer> colsEnFila = new ArrayList<>();
            for (ModuloCoord sw : switches) {
                if (sw.y() == row) colsEnFila.add(sw.x());
            }
            colsEnFila.sort(Integer::compareTo);

            List<int[]> tramos = agruparTramosContiguos(colsEnFila);
            for (int[] t : tramos) {
                double xLeft = t[0] * PASO_MODULO_MM + PASO_MODULO_MM / 2.0 + SWITCH_PIN2_X_MM;
                double xRight = (t[1] + 1) * PASO_MODULO_MM - 2.15;
                agregarSegmentoNet(pistasFilaSinCortar, netRow, xLeft, rowBusY, xRight, rowBusY, halfTrace);
            }

            double xSalidaIzq = tramos.get(0)[0] * PASO_MODULO_MM + PASO_MODULO_MM / 2.0 + SWITCH_PIN2_X_MM;
            double xSalidaDer = (tramos.get(tramos.size() - 1)[1] + 1) * PASO_MODULO_MM - 2.15;

            // Si la fila queda dividida en dos tramos por el MCU en medio, unirlos rodeando el MCU
            if (tramos.size() > 1) {
                double xPuenteIzq = (tramos.get(0)[1] + 1) * PASO_MODULO_MM - 2.15;
                double yRodeo = (boxMinY >= PASO_MODULO_MM)
                        ? (boxMinY - 2.00)
                        : Math.min(maxPlacaY - 2.00, boxMaxY + 2.00);
                agregarSegmentoNet(pistasFilaSinCortar, netRow, xPuenteIzq, rowBusY, xPuenteIzq, yRodeo, halfTrace);
                agregarSegmentoNet(pistasFilaSinCortar, netRow, xPuenteIzq, yRodeo, xSalidaDer, yRodeo, halfTrace);
                agregarSegmentoNet(pistasFilaSinCortar, netRow, xSalidaDer, yRodeo, xSalidaDer, rowBusY, halfTrace);
            }

            double[] targetPin = pinDestinoRow.get(row);
            if (targetPin != null) {
                double startX = (mcuVertical && targetPin[0] < mcuMidX && tramos.size() == 1)
                        ? xSalidaIzq
                        : xSalidaDer;
                int laneIdx = colsOrdenadas.size() + idx;
                conectarDesdeCorredorAPinMcu(
                        pistasFilaSinCortar, netRow, startX, rowBusY,
                        targetPin[0], targetPin[1],
                        boxMinX, boxMaxX, boxMinY, boxMaxY,
                        mcuMidX, mcuMidY, maxPlacaX, maxPlacaY,
                        mcuVertical, laneIdx, halfTrace
                );
            }
        }

        // 7. Resolver cruces entre redes distintas dejando valle aislante + pads terminales elevados (O O)
        List<NetRect> pistasColumnaLimpias = aplicarPuentesAislantesEntreMismaCapa(pistasColumna, SEPARACION_MIN_PISTAS_MM, padsTerminales);
        List<NetRect> pistasFilaConPuentes = aplicarPuentesAislantesEnCruces(pistasFilaSinCortar, pistasColumnaLimpias, SEPARACION_MIN_PISTAS_MM, padsTerminales);

        List<NetRect> todosLosRelieves = new ArrayList<>();
        todosLosRelieves.addAll(padsTerminales);
        todosLosRelieves.addAll(pistasColumnaLimpias);
        todosLosRelieves.addAll(pistasFilaConPuentes);

        // 8. Discretizar ejes X, Y y capas Z
        TreeSet<Double> setX = new TreeSet<>();
        TreeSet<Double> setY = new TreeSet<>();
        for (int c = 0; c <= norm.cols; c++) {
            double base = c * PASO_MODULO_MM;
            agregarCoordUnica(setX, base);
            if (c < norm.cols) {
                agregarCoordUnica(setX, base + MARGEN_BORDE_PLACA_MM);
                agregarCoordUnica(setX, base + PASO_MODULO_MM - MARGEN_BORDE_PLACA_MM);
            }
        }
        for (int r = 0; r <= norm.rows; r++) {
            double base = r * PASO_MODULO_MM;
            agregarCoordUnica(setY, base);
            if (r < norm.rows) {
                agregarCoordUnica(setY, base + MARGEN_BORDE_PLACA_MM);
                agregarCoordUnica(setY, base + PASO_MODULO_MM - MARGEN_BORDE_PLACA_MM);
            }
        }

        registrarRectsEnEjes(setX, setY, agujerosPasantes, maxPlacaX, maxPlacaY);
        registrarNetRectsEnEjes(setX, setY, todosLosRelieves, maxPlacaX, maxPlacaY);

        double[] xs = setX.stream().mapToDouble(Double::doubleValue).toArray();
        double[] ys = setY.stream().mapToDouble(Double::doubleValue).toArray();
        double[] zs = cobreArriba
                ? new double[]{0.0, ALTURA_CUERPO_PCB_MM, ALTURA_MALLA_MM}
                : new double[]{0.0, ALTURA_RELIEVE_PISTA_MM, ALTURA_MALLA_MM};

        int nx = xs.length - 1;
        int ny = ys.length - 1;
        Set<SubBloque> solidos = new HashSet<>();

        for (int ix = 0; ix < nx; ix++) {
            double cx = (xs[ix] + xs[ix + 1]) / 2.0;
            int gridCol = (int) Math.floor(cx / PASO_MODULO_MM);

            for (int iy = 0; iy < ny; iy++) {
                double cy = (ys[iy] + ys[iy + 1]) / 2.0;
                int gridRow = (norm.rows - 1) - (int) Math.floor(cy / PASO_MODULO_MM);

                if (!setModulos.contains(new ModuloCoord(gridCol, gridRow))) continue;
                if (contieneEnLista(agujerosPasantes, cx, cy)) continue;

                boolean enBordeExterior = esPuntoEnBordeExterior(cx, cy, gridCol, gridRow, norm.rows, setModulos);
                boolean esCaminoLevantado = !enBordeExterior && contieneEnNetList(todosLosRelieves, cx, cy);

                if (cobreArriba) {
                    solidos.add(new SubBloque(ix, iy, 0));
                    if (esCaminoLevantado) {
                        solidos.add(new SubBloque(ix, iy, 1));
                    }
                } else {
                    if (esCaminoLevantado) {
                        solidos.add(new SubBloque(ix, iy, 0));
                    }
                    solidos.add(new SubBloque(ix, iy, 1));
                }
            }
        }

        StringBuilder stl = new StringBuilder();
        stl.append(cobreArriba ? "solid macropad_pcb_relieve_arriba\n" : "solid macropad_pcb_relieve_abajo\n");
        volcarSolidosAStl(stl, solidos, xs, ys, zs);
        stl.append(cobreArriba ? "endsolid macropad_pcb_relieve_arriba\n" : "endsolid macropad_pcb_relieve_abajo\n");
        return stl.toString().getBytes(StandardCharsets.UTF_8);
    }

    private double seleccionarCorredorHorizontalLibre(double boxMinY, double boxMaxY, double maxPlacaY,
                                                      int laneIdx, double preferY) {
        double offset = (laneIdx % 3) * PASO_CARRIL_PISTA_MM;
        // Elegir un pasillo libre debajo o encima del MCU (nunca sobre las filas de agujeros de los switches)
        if (boxMinY >= PASO_MODULO_MM) {
            return Math.max(2.00, boxMinY - 2.00 - offset);
        }
        if (maxPlacaY - boxMaxY >= PASO_MODULO_MM) {
            return Math.min(maxPlacaY - 2.00, boxMaxY + 2.00 + offset);
        }
        return clamp(preferY, 2.00, maxPlacaY - 2.00);
    }

    /**
     * Conecta desde un punto de corredor (startX, startY) hasta el pin GPIO (pinX, pinY) del MCU
     * utilizando el lado libre (exterior si hay módulo adyacente, o interior bajo el MCU si está en un borde).
     */
    private void conectarDesdeCorredorAPinMcu(List<NetRect> lista, int netId,
                                             double startX, double startY,
                                             double pinX, double pinY,
                                             double boxMinX, double boxMaxX,
                                             double boxMinY, double boxMaxY,
                                             double mcuMidX, double mcuMidY,
                                             double maxPlacaX, double maxPlacaY,
                                             boolean mcuVertical, int laneIdx,
                                             double halfTrace) {
        double offset = (laneIdx % 4) * PASO_CARRIL_PISTA_MM;

        if (mcuVertical) {
            boolean esBancoIzq = pinX < mcuMidX;
            double laneX;
            if (esBancoIzq) {
                laneX = (boxMinX >= PASO_MODULO_MM)
                        ? (boxMinX - 1.95 - offset)
                        : (mcuMidX - 5.10 + (laneIdx % 3) * PASO_CARRIL_PISTA_MM);
            } else {
                laneX = (maxPlacaX - boxMaxX >= PASO_MODULO_MM)
                        ? (boxMaxX + 1.95 + offset)
                        : (mcuMidX + 5.10 - (laneIdx % 3) * PASO_CARRIL_PISTA_MM);
            }

            agregarSegmentoNet(lista, netId, startX, startY, laneX, startY, halfTrace);
            agregarSegmentoNet(lista, netId, laneX, startY, laneX, pinY, halfTrace);
            agregarSegmentoNet(lista, netId, laneX, pinY, pinX, pinY, halfTrace);
        } else {
            boolean esBancoAbajo = pinY < mcuMidY;
            double laneY;
            if (esBancoAbajo) {
                laneY = (boxMinY >= PASO_MODULO_MM)
                        ? (boxMinY - 1.95 - offset)
                        : (mcuMidY - 5.10 + (laneIdx % 3) * PASO_CARRIL_PISTA_MM);
            } else {
                laneY = (maxPlacaY - boxMaxY >= PASO_MODULO_MM)
                        ? (boxMaxY + 1.95 + offset)
                        : (mcuMidY + 5.10 - (laneIdx % 3) * PASO_CARRIL_PISTA_MM);
            }

            agregarSegmentoNet(lista, netId, startX, startY, startX, laneY, halfTrace);
            agregarSegmentoNet(lista, netId, startX, laneY, pinX, laneY, halfTrace);
            agregarSegmentoNet(lista, netId, pinX, laneY, pinX, pinY, halfTrace);
        }
    }

    private List<NetRect> aplicarPuentesAislantesEntreMismaCapa(List<NetRect> segmentos,
                                                                double margenAislamiento,
                                                                List<NetRect> padsOut) {
        List<NetRect> aceptados = new ArrayList<>();
        for (NetRect seg : segmentos) {
            List<NetRect> fragmentos = aplicarPuentesAislantesEnCruces(List.of(seg), aceptados, margenAislamiento, padsOut);
            aceptados.addAll(fragmentos);
        }
        return aceptados;
    }

    private List<NetRect> aplicarPuentesAislantesEnCruces(List<NetRect> pistasACortar,
                                                          List<NetRect> pistasFijas,
                                                          double margenAislamiento,
                                                          List<NetRect> padsOut) {
        List<NetRect> resultado = new ArrayList<>();
        double halfBridge = PAD_PUENTE_MM / 2.0;

        for (NetRect seg : pistasACortar) {
            boolean esHorizontal = (seg.x1 - seg.x0) >= (seg.y1 - seg.y0);
            double midY = (seg.y0 + seg.y1) / 2.0;
            double midX = (seg.x0 + seg.x1) / 2.0;

            if (esHorizontal) {
                List<double[]> cortes = new ArrayList<>();
                for (NetRect fija : pistasFijas) {
                    if (fija.netId == seg.netId) continue;
                    boolean solapaY = fija.y1 > (seg.y0 - margenAislamiento) && fija.y0 < (seg.y1 + margenAislamiento);
                    boolean solapaX = fija.x1 > (seg.x0 - margenAislamiento) && fija.x0 < (seg.x1 + margenAislamiento);
                    if (solapaX && solapaY) {
                        cortes.add(new double[]{fija.x0 - margenAislamiento, fija.x1 + margenAislamiento});
                    }
                }
                cortes.sort(Comparator.comparingDouble(a -> a[0]));
                double cursorX = seg.x0;
                for (double[] corte : cortes) {
                    double finTramo = Math.min(corte[0], seg.x1);
                    if (finTramo > cursorX + 0.25) {
                        resultado.add(new NetRect(seg.netId, cursorX, seg.y0, finTramo, seg.y1));
                        if (corte[0] < seg.x1 - 0.25) {
                            padsOut.add(new NetRect(seg.netId, finTramo - halfBridge, midY - halfBridge, finTramo + halfBridge, midY + halfBridge));
                        }
                    }
                    double nuevoCursor = Math.max(cursorX, corte[1]);
                    if (nuevoCursor > cursorX && nuevoCursor < seg.x1 - 0.25) {
                        padsOut.add(new NetRect(seg.netId, nuevoCursor - halfBridge, midY - halfBridge, nuevoCursor + halfBridge, midY + halfBridge));
                    }
                    cursorX = nuevoCursor;
                }
                if (seg.x1 > cursorX + 0.25) {
                    resultado.add(new NetRect(seg.netId, cursorX, seg.y0, seg.x1, seg.y1));
                }
            } else {
                List<double[]> cortes = new ArrayList<>();
                for (NetRect fija : pistasFijas) {
                    if (fija.netId == seg.netId) continue;
                    boolean solapaX = fija.x1 > (seg.x0 - margenAislamiento) && fija.x0 < (seg.x1 + margenAislamiento);
                    boolean solapaY = fija.y1 > (seg.y0 - margenAislamiento) && fija.y0 < (seg.y1 + margenAislamiento);
                    if (solapaX && solapaY) {
                        cortes.add(new double[]{fija.y0 - margenAislamiento, fija.y1 + margenAislamiento});
                    }
                }
                cortes.sort(Comparator.comparingDouble(a -> a[0]));
                double cursorY = seg.y0;
                for (double[] corte : cortes) {
                    double finTramo = Math.min(corte[0], seg.y1);
                    if (finTramo > cursorY + 0.25) {
                        resultado.add(new NetRect(seg.netId, seg.x0, cursorY, seg.x1, finTramo));
                        if (corte[0] < seg.y1 - 0.25) {
                            padsOut.add(new NetRect(seg.netId, midX - halfBridge, finTramo - halfBridge, midX + halfBridge, finTramo + halfBridge));
                        }
                    }
                    double nuevoCursor = Math.max(cursorY, corte[1]);
                    if (nuevoCursor > cursorY && nuevoCursor < seg.y1 - 0.25) {
                        padsOut.add(new NetRect(seg.netId, midX - halfBridge, nuevoCursor - halfBridge, midX + halfBridge, nuevoCursor + halfBridge));
                    }
                    cursorY = nuevoCursor;
                }
                if (seg.y1 > cursorY + 0.25) {
                    resultado.add(new NetRect(seg.netId, seg.x0, cursorY, seg.x1, seg.y1));
                }
            }
        }
        return resultado;
    }

    private boolean esPuntoEnBordeExterior(double cx, double cy, int gridCol, int gridRow,
                                           int totalRows, Set<ModuloCoord> setModulos) {
        double cellX0 = gridCol * PASO_MODULO_MM;
        double cellY0 = ((totalRows - 1) - gridRow) * PASO_MODULO_MM;
        double lx = cx - cellX0;
        double ly = cy - cellY0;
        double w = MARGEN_BORDE_PLACA_MM;

        boolean cercaIzq = lx < w;
        boolean cercaDer = lx > (PASO_MODULO_MM - w);
        boolean cercaAbajo = ly < w;
        boolean cercaArriba = ly > (PASO_MODULO_MM - w);

        if (cercaIzq && !setModulos.contains(new ModuloCoord(gridCol - 1, gridRow))) return true;
        if (cercaDer && !setModulos.contains(new ModuloCoord(gridCol + 1, gridRow))) return true;
        if (cercaArriba && !setModulos.contains(new ModuloCoord(gridCol, gridRow - 1))) return true;
        if (cercaAbajo && !setModulos.contains(new ModuloCoord(gridCol, gridRow + 1))) return true;

        if (cercaIzq && cercaArriba && !setModulos.contains(new ModuloCoord(gridCol - 1, gridRow - 1))) return true;
        if (cercaDer && cercaArriba && !setModulos.contains(new ModuloCoord(gridCol + 1, gridRow - 1))) return true;
        if (cercaIzq && cercaAbajo && !setModulos.contains(new ModuloCoord(gridCol - 1, gridRow + 1))) return true;
        if (cercaDer && cercaAbajo && !setModulos.contains(new ModuloCoord(gridCol + 1, gridRow + 1))) return true;

        return false;
    }

    private int buscarNetDePinMcu(double[] pin,
                                  Map<Integer, double[]> pinDestinoCol, Map<Integer, Integer> netPorCol,
                                  Map<Integer, double[]> pinDestinoRow, Map<Integer, Integer> netPorRow) {
        for (var entry : pinDestinoCol.entrySet()) {
            double[] p = entry.getValue();
            if (Math.abs(p[0] - pin[0]) < 1e-3 && Math.abs(p[1] - pin[1]) < 1e-3) {
                return netPorCol.get(entry.getKey());
            }
        }
        for (var entry : pinDestinoRow.entrySet()) {
            double[] p = entry.getValue();
            if (Math.abs(p[0] - pin[0]) < 1e-3 && Math.abs(p[1] - pin[1]) < 1e-3) {
                return netPorRow.get(entry.getKey());
            }
        }
        return 0;
    }

    private List<int[]> agruparTramosContiguos(List<Integer> colsOrdenadas) {
        List<int[]> tramos = new ArrayList<>();
        if (colsOrdenadas.isEmpty()) return tramos;
        int inicio = colsOrdenadas.get(0);
        int fin = inicio;
        for (int i = 1; i < colsOrdenadas.size(); i++) {
            int c = colsOrdenadas.get(i);
            if (c == fin + 1) {
                fin = c;
            } else {
                tramos.add(new int[]{inicio, fin});
                inicio = fin = c;
            }
        }
        tramos.add(new int[]{inicio, fin});
        return tramos;
    }

    private void agregarSegmentoNet(List<NetRect> lista, int netId,
                                    double xA, double yA, double xB, double yB,
                                    double halfW) {
        double minX = Math.min(xA, xB) - halfW;
        double maxX = Math.max(xA, xB) + halfW;
        double minY = Math.min(yA, yB) - halfW;
        double maxY = Math.max(yA, yB) + halfW;
        lista.add(new NetRect(netId, minX, minY, maxX, maxY));
    }

    private Rect2D crearRectCentrado(double cx, double cy, double halfW, double halfH) {
        return new Rect2D(cx - halfW, cy - halfH, cx + halfW, cy + halfH);
    }

    private boolean contieneEnLista(List<Rect2D> rects, double x, double y) {
        for (Rect2D r : rects) {
            if (r.contiene(x, y)) return true;
        }
        return false;
    }

    private boolean contieneEnNetList(List<NetRect> rects, double x, double y) {
        for (NetRect r : rects) {
            if (r.contiene(x, y)) return true;
        }
        return false;
    }

    private void registrarRectsEnEjes(TreeSet<Double> setX, TreeSet<Double> setY,
                                      List<Rect2D> rects, double maxX, double maxY) {
        for (Rect2D r : rects) {
            agregarCoordUnica(setX, clamp(r.x0, 0.0, maxX));
            agregarCoordUnica(setX, clamp(r.x1, 0.0, maxX));
            agregarCoordUnica(setY, clamp(r.y0, 0.0, maxY));
            agregarCoordUnica(setY, clamp(r.y1, 0.0, maxY));
        }
    }

    private void registrarNetRectsEnEjes(TreeSet<Double> setX, TreeSet<Double> setY,
                                         List<NetRect> rects, double maxX, double maxY) {
        for (NetRect r : rects) {
            agregarCoordUnica(setX, clamp(r.x0, 0.0, maxX));
            agregarCoordUnica(setX, clamp(r.x1, 0.0, maxX));
            agregarCoordUnica(setY, clamp(r.y0, 0.0, maxY));
            agregarCoordUnica(setY, clamp(r.y1, 0.0, maxY));
        }
    }

    private double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }

    private record McuGeometria(
            double pcbMinX, double pcbMaxX, double pcbMinY, double pcbMaxY,
            double usbMinX, double usbMaxX, double usbMinY, double usbMaxY,
            Rect2D rectPcb, Rect2D rectUsb,
            List<double[]> todosLosPines,
            List<double[]> pinesGpioIzq,
            List<double[]> pinesGpioDer
    ) {}

    private McuGeometria calcularGeometriaMcu(double boxMinX, double boxMaxX,
                                              double boxMinY, double boxMaxY,
                                              int rotacion, SpecMcu spec) {
        double centroX = (boxMinX + boxMaxX) / 2.0;
        double centroY = (boxMinY + boxMaxY) / 2.0;

        double anchoCavidad = spec.anchoPcbMm + TOLERANCIA_PCB_FDM_MM;
        double largoCavidad = spec.largoPcbMm + TOLERANCIA_PCB_FDM_MM;
        double paredFrontalUsb = 0.80;

        double pcbMinX, pcbMaxX, pcbMinY, pcbMaxY;
        double usbMinX, usbMaxX, usbMinY, usbMaxY;

        if (rotacion == 0) {
            pcbMinX = centroX - anchoCavidad / 2.0;
            pcbMaxX = centroX + anchoCavidad / 2.0;
            pcbMaxY = boxMaxY - paredFrontalUsb;
            pcbMinY = pcbMaxY - largoCavidad;

            usbMinX = centroX - ANCHO_CANAL_USB_MM / 2.0;
            usbMaxX = centroX + ANCHO_CANAL_USB_MM / 2.0;
            usbMinY = pcbMaxY;
            usbMaxY = boxMaxY;
        } else if (rotacion == 180) {
            pcbMinX = centroX - anchoCavidad / 2.0;
            pcbMaxX = centroX + anchoCavidad / 2.0;
            pcbMinY = boxMinY + paredFrontalUsb;
            pcbMaxY = pcbMinY + largoCavidad;

            usbMinX = centroX - ANCHO_CANAL_USB_MM / 2.0;
            usbMaxX = centroX + ANCHO_CANAL_USB_MM / 2.0;
            usbMinY = boxMinY;
            usbMaxY = pcbMinY;
        } else if (rotacion == 90) {
            pcbMinY = centroY - anchoCavidad / 2.0;
            pcbMaxY = centroY + anchoCavidad / 2.0;
            pcbMaxX = boxMaxX - paredFrontalUsb;
            pcbMinX = pcbMaxX - largoCavidad;

            usbMinY = centroY - ANCHO_CANAL_USB_MM / 2.0;
            usbMaxY = centroY + ANCHO_CANAL_USB_MM / 2.0;
            usbMinX = pcbMaxX;
            usbMaxX = boxMaxX;
        } else {
            pcbMinY = centroY - anchoCavidad / 2.0;
            pcbMaxY = centroY + anchoCavidad / 2.0;
            pcbMinX = boxMinX + paredFrontalUsb;
            pcbMaxX = pcbMinX + largoCavidad;

            usbMinY = centroY - ANCHO_CANAL_USB_MM / 2.0;
            usbMaxY = centroY + ANCHO_CANAL_USB_MM / 2.0;
            usbMinX = boxMinX;
            usbMaxX = pcbMinX;
        }

        double pcbMidX = (pcbMinX + pcbMaxX) / 2.0;
        double pcbMidY = (pcbMinY + pcbMaxY) / 2.0;

        List<double[]> todos = new ArrayList<>();
        List<double[]> gpioIzq = new ArrayList<>();
        List<double[]> gpioDer = new ArrayList<>();

        int pinesPorLado = spec.pinesPorLado();
        for (int i = 0; i < pinesPorLado; i++) {
            double[] pIzq = calcularCoordPinMcu(pcbMidX, pcbMidY, rotacion, pinesPorLado, true, i);
            double[] pDer = calcularCoordPinMcu(pcbMidX, pcbMidY, rotacion, pinesPorLado, false, i);
            todos.add(pIzq);
            todos.add(pDer);
            if (spec.bancoIzq.get(i).esGpioUtil()) gpioIzq.add(pIzq);
            if (spec.bancoDer.get(i).esGpioUtil()) gpioDer.add(pDer);
        }

        return new McuGeometria(
                pcbMinX, pcbMaxX, pcbMinY, pcbMaxY,
                usbMinX, usbMaxX, usbMinY, usbMaxY,
                new Rect2D(pcbMinX, pcbMinY, pcbMaxX, pcbMaxY),
                new Rect2D(usbMinX, usbMinY, usbMaxX, usbMaxY),
                todos, gpioIzq, gpioDer
        );
    }

    private double[] calcularCoordPinMcu(double pcbMidX, double pcbMidY, int rotacion,
                                         int pinesPorLado, boolean esBancoIzq, int indiceDesdeUsb) {
        double span = (pinesPorLado - 1) * PASO_PINES_MM;
        double halfRow = SEPARACION_FILAS_PINES_MM / 2.0;
        double offset = -span / 2.0 + indiceDesdeUsb * PASO_PINES_MM;

        return switch (rotacion) {
            case 0   -> new double[]{pcbMidX + (esBancoIzq ? -halfRow : halfRow), pcbMidY - offset};
            case 180 -> new double[]{pcbMidX + (esBancoIzq ? halfRow : -halfRow), pcbMidY + offset};
            case 90  -> new double[]{pcbMidX - offset, pcbMidY + (esBancoIzq ? halfRow : -halfRow)};
            default  -> new double[]{pcbMidX + offset, pcbMidY + (esBancoIzq ? -halfRow : halfRow)};
        };
    }

    private void generarHuecoMcuPlano(StringBuilder stl, DatosNormalizados norm, Set<ModuloCoord> celdasMcu) {
        double[] coordX = construirEjeMalla(norm.cols, HUECO_SWITCH_REAL_MM);
        double[] coordY = construirEjeMalla(norm.rows, HUECO_SWITCH_REAL_MM);
        double[] coordZ = new double[]{0.0, ALTURA_BASE_USB_MALLA_MM, ALTURA_MALLA_MM};

        Set<SubBloque> solidosMcu = new HashSet<>();
        for (ModuloCoord m : celdasMcu) {
            int cx = m.x();
            int cy = (norm.rows - 1) - m.y();
            boolean esAnclaUsb = (m.x() == norm.mcuX && m.y() == norm.mcuY);

            int baseGx = cx * 3;
            int baseGy = cy * 3;
            for (int ix = 0; ix < 3; ix++) {
                for (int iy = 0; iy < 3; iy++) {
                    if (ix == 1 && iy == 1) continue;
                    if (celdasMcu.size() > 1 && esParedInternaEntreCeldasMcu(ix, iy, norm.rotacion, esAnclaUsb)) {
                        continue;
                    }
                    solidosMcu.add(new SubBloque(baseGx + ix, baseGy + iy, 0));
                    if (esAnclaUsb && esAperturaUsbMalla(ix, iy, norm.rotacion)) {
                        continue;
                    }
                    solidosMcu.add(new SubBloque(baseGx + ix, baseGy + iy, 1));
                }
            }
        }
        volcarSolidosAStl(stl, solidosMcu, coordX, coordY, coordZ);
    }

    private boolean esParedInternaEntreCeldasMcu(int ix, int iy, int rotacion, boolean esAncla) {
        return switch (rotacion) {
            case 0   -> esAncla ? (ix == 1 && iy == 0) : (ix == 1 && iy == 2);
            case 180 -> esAncla ? (ix == 1 && iy == 2) : (ix == 1 && iy == 0);
            case 90  -> esAncla ? (ix == 0 && iy == 1) : (ix == 2 && iy == 1);
            case 270 -> esAncla ? (ix == 2 && iy == 1) : (ix == 0 && iy == 1);
            default  -> false;
        };
    }

    private void generarZocaloMcuConPines(StringBuilder stl, DatosNormalizados norm,
                                          Set<ModuloCoord> celdasMcu, SpecMcu spec) {
        double boxMinX = Double.POSITIVE_INFINITY, boxMaxX = Double.NEGATIVE_INFINITY;
        double boxMinY = Double.POSITIVE_INFINITY, boxMaxY = Double.NEGATIVE_INFINITY;

        for (ModuloCoord m : celdasMcu) {
            double x0 = m.x() * PASO_MODULO_MM;
            double x1 = x0 + PASO_MODULO_MM;
            double y0 = ((norm.rows - 1) - m.y()) * PASO_MODULO_MM;
            double y1 = y0 + PASO_MODULO_MM;

            if (x0 < boxMinX) boxMinX = x0;
            if (x1 > boxMaxX) boxMaxX = x1;
            if (y0 < boxMinY) boxMinY = y0;
            if (y1 > boxMaxY) boxMaxY = y1;
        }

        McuGeometria geo = calcularGeometriaMcu(boxMinX, boxMaxX, boxMinY, boxMaxY, norm.rotacion, spec);
        double halfHole = TAMANO_MINI_AGUJERO_MM / 2.0;

        TreeSet<Double> setX = new TreeSet<>();
        TreeSet<Double> setY = new TreeSet<>();
        agregarCoordUnica(setX, boxMinX);
        agregarCoordUnica(setX, boxMaxX);
        agregarCoordUnica(setX, geo.pcbMinX);
        agregarCoordUnica(setX, geo.pcbMaxX);
        agregarCoordUnica(setX, geo.usbMinX);
        agregarCoordUnica(setX, geo.usbMaxX);

        agregarCoordUnica(setY, boxMinY);
        agregarCoordUnica(setY, boxMaxY);
        agregarCoordUnica(setY, geo.pcbMinY);
        agregarCoordUnica(setY, geo.pcbMaxY);
        agregarCoordUnica(setY, geo.usbMinY);
        agregarCoordUnica(setY, geo.usbMaxY);

        for (double[] pin : geo.todosLosPines) {
            agregarCoordUnica(setX, pin[0] - halfHole);
            agregarCoordUnica(setX, pin[0] + halfHole);
            agregarCoordUnica(setY, pin[1] - halfHole);
            agregarCoordUnica(setY, pin[1] + halfHole);
        }

        double[] xs = setX.stream().mapToDouble(Double::doubleValue).toArray();
        double[] ys = setY.stream().mapToDouble(Double::doubleValue).toArray();
        double[] zs = new double[]{0.0, ALTURA_CAMA_PINES_MM, ALTURA_MALLA_MM};

        Set<SubBloque> solidosZocalo = new HashSet<>();
        for (int ix = 0; ix < xs.length - 1; ix++) {
            double cx = (xs[ix] + xs[ix + 1]) / 2.0;
            for (int iy = 0; iy < ys.length - 1; iy++) {
                double cy = (ys[iy] + ys[iy + 1]) / 2.0;

                boolean dentroDePin = false;
                for (double[] pin : geo.todosLosPines) {
                    if (Math.abs(cx - pin[0]) < halfHole && Math.abs(cy - pin[1]) < halfHole) {
                        dentroDePin = true;
                        break;
                    }
                }
                if (!dentroDePin) {
                    solidosZocalo.add(new SubBloque(ix, iy, 0));
                }

                if (!geo.rectPcb.contiene(cx, cy) && !geo.rectUsb.contiene(cx, cy)) {
                    solidosZocalo.add(new SubBloque(ix, iy, 1));
                }
            }
        }

        volcarSolidosAStl(stl, solidosZocalo, xs, ys, zs);
    }

    private void agregarCoordUnica(TreeSet<Double> set, double valor) {
        double redondeado = Math.round(valor * 10000.0) / 10000.0;
        for (Double existente : set) {
            if (Math.abs(existente - redondeado) < 1e-4) return;
        }
        set.add(redondeado);
    }

    private Set<ModuloCoord> calcularCeldasOcupadasMcu(int mcuX, int mcuY, int rotacion,
                                                       int celdasLargo, Set<ModuloCoord> modulosActivos) {
        Set<ModuloCoord> ocupadas = new HashSet<>();
        ocupadas.add(new ModuloCoord(mcuX, mcuY));

        if (celdasLargo <= 1) return ocupadas;

        int dx = switch (rotacion) {
            case 90  -> -1;
            case 270 -> 1;
            default  -> 0;
        };
        int dy = switch (rotacion) {
            case 0   -> 1;
            case 180 -> -1;
            default  -> 0;
        };

        for (int step = 1; step < celdasLargo; step++) {
            ModuloCoord siguiente = new ModuloCoord(mcuX + dx * step, mcuY + dy * step);
            if (modulosActivos.contains(siguiente)) {
                ocupadas.add(siguiente);
            }
        }
        return ocupadas;
    }

    public byte[] generarBaseStl(DisenoMacropad diseno) {
        DatosNormalizados norm = normalizarDiseno(diseno);

        double[] coordX = construirEjeBaseFino(norm.cols);
        double[] coordY = construirEjeBaseFino(norm.rows);
        double[] coordZ = new double[]{
                0.0,
                GROSOR_SUELO_BASE_MM,
                COTA_DESNIVEL_Z_MM - 1.0,
                COTA_DESNIVEL_Z_MM,
                ALTURA_BASE_TOTAL_MM
        };

        int maxFx = norm.cols * 7 + 6;
        int maxFy = norm.rows * 7 + 6;

        Set<Celda2D> huellaMalla = new HashSet<>();
        for (ModuloCoord m : norm.modulos) {
            int cx = m.x();
            int cy = (norm.rows - 1) - m.y();
            int startFx = cx * 7 + 3;
            int startFy = cy * 7 + 3;

            for (int dx = 0; dx < 7; dx++) {
                for (int dy = 0; dy < 7; dy++) {
                    huellaMalla.add(new Celda2D(startFx + dx, startFy + dy));
                }
            }
        }

        Set<Celda2D> contornoExterior = dilatar2D(huellaMalla, 3, maxFx, maxFy);
        Set<Celda2D> huecoDesnivel = dilatar2D(huellaMalla, 1, maxFx, maxFy);
        Set<Celda2D> cavidadInterna = erosionar2D(huellaMalla, 2);

        int mcuCx = norm.mcuX;
        int mcuCy = (norm.rows - 1) - norm.mcuY;
        Set<Celda2D> ranuraUsb = calcularRanuraUsbBase(mcuCx, mcuCy, norm.rotacion, huecoDesnivel, contornoExterior);

        Set<SubBloque> solidos = new HashSet<>();
        for (Celda2D c : contornoExterior) {
            solidos.add(new SubBloque(c.fx, c.fy, 0));
            if (!cavidadInterna.contains(c)) {
                solidos.add(new SubBloque(c.fx, c.fy, 1));
            }
            if (!cavidadInterna.contains(c) && !ranuraUsb.contains(c)) {
                solidos.add(new SubBloque(c.fx, c.fy, 2));
            }
            if (!huecoDesnivel.contains(c) && !ranuraUsb.contains(c)) {
                solidos.add(new SubBloque(c.fx, c.fy, 3));
            }
        }

        StringBuilder stl = new StringBuilder();
        stl.append("solid macropad_base_con_desnivel\n");
        volcarSolidosAStl(stl, solidos, coordX, coordY, coordZ);
        stl.append("endsolid macropad_base_con_desnivel\n");
        return stl.toString().getBytes(StandardCharsets.UTF_8);
    }

    private Set<Celda2D> calcularRanuraUsbBase(int mcuCx, int mcuCy, int rotacion,
                                               Set<Celda2D> huecoDesnivel,
                                               Set<Celda2D> contornoExterior) {
        Set<Celda2D> usb = new HashSet<>();
        int startFx = mcuCx * 7 + 3;
        int startFy = mcuCy * 7 + 3;

        if (rotacion == 0) {
            for (int dx = 2; dx <= 4; dx++) {
                int fx = startFx + dx;
                for (int fy = startFy + 7; fy <= startFy + 10; fy++) {
                    Celda2D c = new Celda2D(fx, fy);
                    if (contornoExterior.contains(c) && !huecoDesnivel.contains(c)) usb.add(c);
                }
            }
        } else if (rotacion == 180) {
            for (int dx = 2; dx <= 4; dx++) {
                int fx = startFx + dx;
                for (int fy = startFy - 4; fy <= startFy - 1; fy++) {
                    Celda2D c = new Celda2D(fx, fy);
                    if (contornoExterior.contains(c) && !huecoDesnivel.contains(c)) usb.add(c);
                }
            }
        } else if (rotacion == 90) {
            for (int dy = 2; dy <= 4; dy++) {
                int fy = startFy + dy;
                for (int fx = startFx + 7; fx <= startFx + 10; fx++) {
                    Celda2D c = new Celda2D(fx, fy);
                    if (contornoExterior.contains(c) && !huecoDesnivel.contains(c)) usb.add(c);
                }
            }
        } else if (rotacion == 270) {
            for (int dy = 2; dy <= 4; dy++) {
                int fy = startFy + dy;
                for (int fx = startFx - 4; fx <= startFx - 1; fx++) {
                    Celda2D c = new Celda2D(fx, fy);
                    if (contornoExterior.contains(c) && !huecoDesnivel.contains(c)) usb.add(c);
                }
            }
        }
        return usb;
    }

    private Set<Celda2D> dilatar2D(Set<Celda2D> origen, int radio, int maxFx, int maxFy) {
        Set<Celda2D> resultado = new HashSet<>();
        for (Celda2D c : origen) {
            for (int dx = -radio; dx <= radio; dx++) {
                for (int dy = -radio; dy <= radio; dy++) {
                    int nx = c.fx + dx;
                    int ny = c.fy + dy;
                    if (nx >= 0 && nx < maxFx && ny >= 0 && ny < maxFy) {
                        resultado.add(new Celda2D(nx, ny));
                    }
                }
            }
        }
        return resultado;
    }

    private Set<Celda2D> erosionar2D(Set<Celda2D> origen, int radio) {
        Set<Celda2D> resultado = new HashSet<>();
        for (Celda2D c : origen) {
            boolean interior = true;
            for (int dx = -radio; dx <= radio && interior; dx++) {
                for (int dy = -radio; dy <= radio; dy++) {
                    if (!origen.contains(new Celda2D(c.fx + dx, c.fy + dy))) {
                        interior = false;
                        break;
                    }
                }
            }
            if (interior) {
                resultado.add(c);
            }
        }
        return resultado;
    }

    private double[] construirEjeMalla(int cantidadCeldas, double tamanoHuecoMm) {
        double margenBorde = (PASO_MODULO_MM - tamanoHuecoMm) / 2.0;
        double[] coords = new double[cantidadCeldas * 3 + 1];

        for (int i = 0; i < cantidadCeldas; i++) {
            double inicio = i * PASO_MODULO_MM;
            coords[i * 3]     = inicio;
            coords[i * 3 + 1] = inicio + margenBorde;
            coords[i * 3 + 2] = inicio + margenBorde + tamanoHuecoMm;
        }
        coords[cantidadCeldas * 3] = cantidadCeldas * PASO_MODULO_MM;
        return coords;
    }

    private double[] construirEjeBaseFino(int cantidadCeldas) {
        double offsetExt = TOLERANCIA_ENCAJE_MALLA_MM + PARED_EXTERIOR_BASE_MM;
        double[] coords = new double[(cantidadCeldas + 1) * 7];

        for (int i = 0; i <= cantidadCeldas; i++) {
            double x = i * PASO_MODULO_MM;
            int base = i * 7;
            coords[base]     = x - offsetExt;
            coords[base + 1] = x - REPISA_DESNIVEL_MM;
            coords[base + 2] = x - TOLERANCIA_ENCAJE_MALLA_MM;
            coords[base + 3] = x;
            coords[base + 4] = x + TOLERANCIA_ENCAJE_MALLA_MM;
            coords[base + 5] = x + REPISA_DESNIVEL_MM;
            coords[base + 6] = x + offsetExt;
        }
        return coords;
    }

    private void volcarSolidosAStl(StringBuilder stl, Set<SubBloque> solidos,
                                   double[] coordX, double[] coordY, double[] coordZ) {
        for (SubBloque b : solidos) {
            double x0 = coordX[b.gx];
            double x1 = coordX[b.gx + 1];
            double y0 = coordY[b.gy];
            double y1 = coordY[b.gy + 1];
            double z0 = coordZ[b.gz];
            double z1 = coordZ[b.gz + 1];

            if (!solidos.contains(new SubBloque(b.gx, b.gy, b.gz - 1))) {
                agregarQuad(stl, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
            }
            if (!solidos.contains(new SubBloque(b.gx, b.gy, b.gz + 1))) {
                agregarQuad(stl, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
            }
            if (!solidos.contains(new SubBloque(b.gx - 1, b.gy, b.gz))) {
                agregarQuad(stl, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
            }
            if (!solidos.contains(new SubBloque(b.gx + 1, b.gy, b.gz))) {
                agregarQuad(stl, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
            }
            if (!solidos.contains(new SubBloque(b.gx, b.gy - 1, b.gz))) {
                agregarQuad(stl, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
            }
            if (!solidos.contains(new SubBloque(b.gx, b.gy + 1, b.gz))) {
                agregarQuad(stl, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
            }
        }
    }

    private boolean esAperturaUsbMalla(int ix, int iy, int rotacion) {
        return switch (rotacion) {
            case 0   -> (ix == 1 && iy == 2);
            case 90  -> (ix == 2 && iy == 1);
            case 180 -> (ix == 1 && iy == 0);
            case 270 -> (ix == 0 && iy == 1);
            default  -> false;
        };
    }

    private DatosNormalizados normalizarDiseno(DisenoMacropad diseno) {
        if (diseno.modulos() == null || diseno.modulos().isEmpty()) {
            throw new IllegalArgumentException("El diseño debe contener al menos un módulo.");
        }

        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        for (ModuloCoord m : diseno.modulos()) {
            if (m.x() < minX) minX = m.x();
            if (m.x() > maxX) maxX = m.x();
            if (m.y() < minY) minY = m.y();
            if (m.y() > maxY) maxY = m.y();
        }

        final int offsetX = minX;
        final int offsetY = minY;
        List<ModuloCoord> normalizados = diseno.modulos().stream()
                .map(m -> new ModuloCoord(m.x() - offsetX, m.y() - offsetY))
                .toList();

        int cols = maxX - minX + 1;
        int rows = maxY - minY + 1;
        int mcuX = diseno.mcuX() - minX;
        int mcuY = diseno.mcuY() - minY;
        int rot = ((diseno.mcuRotacion() % 360) + 360) % 360;

        String modelo = (diseno.mcuModelo() == null || diseno.mcuModelo().isBlank())
                ? "xiao-esp32c3" : diseno.mcuModelo();
        String encaje = (diseno.tipoEncaje() == null || diseno.tipoEncaje().isBlank())
                ? "plano" : diseno.tipoEncaje();
        String placa = (diseno.tipoPlaca() == null || diseno.tipoPlaca().isBlank())
                ? "malla" : diseno.tipoPlaca();

        return new DatosNormalizados(rows, cols, mcuX, mcuY, rot, modelo, encaje, placa, normalizados);
    }

    private void agregarQuad(StringBuilder sb,
                             double nx, double ny, double nz,
                             double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             double x3, double y3, double z3,
                             double x4, double y4, double z4) {
        agregarTriangulo(sb, nx, ny, nz, x1, y1, z1, x2, y2, z2, x3, y3, z3);
        agregarTriangulo(sb, nx, ny, nz, x1, y1, z1, x3, y3, z3, x4, y4, z4);
    }

    private void agregarTriangulo(StringBuilder sb,
                                  double nx, double ny, double nz,
                                  double x1, double y1, double z1,
                                  double x2, double y2, double z2,
                                  double x3, double y3, double z3) {
        sb.append(String.format(Locale.US, "  facet normal %.6f %.6f %.6f\n", nx, ny, nz));
        sb.append("    outer loop\n");
        sb.append(String.format(Locale.US, "      vertex %.6f %.6f %.6f\n", x1, y1, z1));
        sb.append(String.format(Locale.US, "      vertex %.6f %.6f %.6f\n", x2, y2, z2));
        sb.append(String.format(Locale.US, "      vertex %.6f %.6f %.6f\n", x3, y3, z3));
        sb.append("    endloop\n");
        sb.append("  endfacet\n");
    }

    private record DatosNormalizados(
            int rows, int cols, int mcuX, int mcuY, int rotacion,
            String mcuModelo, String tipoEncaje, String tipoPlaca, List<ModuloCoord> modulos
    ) {}

    private static final class Celda2D {
        final int fx;
        final int fy;

        Celda2D(int fx, int fy) {
            this.fx = fx;
            this.fy = fy;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Celda2D that)) return false;
            return fx == that.fx && fy == that.fy;
        }

        @Override
        public int hashCode() {
            return Objects.hash(fx, fy);
        }
    }

    private static final class SubBloque {
        final int gx;
        final int gy;
        final int gz;

        SubBloque(int gx, int gy, int gz) {
            this.gx = gx;
            this.gy = gy;
            this.gz = gz;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof SubBloque that)) return false;
            return gx == that.gx && gy == that.gy && gz == that.gz;
        }

        @Override
        public int hashCode() {
            return Objects.hash(gx, gy, gz);
        }
    }
}