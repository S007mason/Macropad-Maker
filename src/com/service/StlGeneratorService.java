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
    public static final double ALTURA_MALLA_MM = 5.00;             // Grosor total de la placa superior
    public static final double ALTURA_BASE_USB_MALLA_MM = 1.60;    // Hueco plano: base bajo USB
    public static final double ALTURA_CAMA_PINES_MM = 1.80;        // Zócalo MCU: grosor suelo con mini agujeros
    public static final double PROFUNDIDAD_PISTA_COBRE_MM = 0.80;  // Rebaje (0.80 mm) para cinta de cobre adhesiva

    // Huella genérica de switches MX (3 y 5 pines) calibrada para FDM
    public static final double SWITCH_STEM_HOLE_MM = 4.20;         // Agujero central vástago (4.0 mm nominal)
    public static final double SWITCH_PEG_OFFSET_X_MM = 5.08;      // Pines plásticos laterales (5-pin)
    public static final double SWITCH_PEG_HOLE_MM = 1.90;          // Agujero alineación (1.7 mm nominal)
    public static final double SWITCH_PIN1_X_MM = -3.81;           // Patilla metálica 1 (Columna)
    public static final double SWITCH_PIN1_Y_MM = 2.54;
    public static final double SWITCH_PIN2_X_MM = 2.54;            // Patilla metálica 2 (Fila)
    public static final double SWITCH_PIN2_Y_MM = 5.08;
    public static final double SWITCH_PIN_HOLE_MM = 1.70;          // Agujero pasante patilla metálica
    public static final double PAD_COBRE_SWITCH_MM = 3.00;         // Pad rebajado para soldar/pegar cobre
    public static final double ANCHO_PISTA_COBRE_MM = 1.20;        // Ancho del canal de cinta de cobre
    public static final double PARED_AISLANTE_MIN_MM = 1.10;       // Pared sólida mínima entre pistas distintas
    public static final double PASO_CARRIL_PISTA_MM = ANCHO_PISTA_COBRE_MM + PARED_AISLANTE_MIN_MM; // 2.30 mm

    // Cotas estándar de pines DIP y tolerancias FDM para el zócalo del MCU
    public static final double PASO_PINES_MM = 2.54;               // 0.1" estándar
    public static final double SEPARACION_FILAS_PINES_MM = 15.24;  // 0.6" estándar entre hileras
    public static final double TAMANO_MINI_AGUJERO_MM = 1.30;      // Agujero pasante calibrado para pin 0.64 mm
    public static final double PAD_COBRE_MCU_MM = 2.10;            // Pad rebajado en cada pin del MCU
    public static final double TOLERANCIA_PCB_FDM_MM = 0.25;       // Holgura lateral para encajar la PCB
    public static final double ANCHO_CANAL_USB_MM = 9.60;          // Paso para conector USB-C / Micro-USB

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

    private record SpecMcu(
            String id,
            double anchoPcbMm,
            double largoPcbMm,
            int pinesPorLado,
            int celdasLargo,
            int[] pinesColIzq,
            int[] pinesRowDer
    ) {}

    private record Rect2D(double x0, double y0, double x1, double y1) {
        boolean contiene(double x, double y) {
            return x > x0 && x < x1 && y > y0 && y < y1;
        }
    }

    private record NetRect(int netId, double x0, double y0, double x1, double y1, boolean esColumna) {
        boolean contiene(double x, double y) {
            return x > x0 && x < x1 && y > y0 && y < y1;
        }
    }

    private static SpecMcu obtenerSpecMcu(String modelo) {
        if (modelo == null) {
            return specXiaoEsp32();
        }
        return switch (modelo.toLowerCase(Locale.ROOT)) {
            case "esp32-s3-zero", "rp2040-zero" -> new SpecMcu(
                    "esp32-s3-zero", 18.00, 23.50, 9, 2,
                    new int[]{3, 4, 5, 6, 7, 8},
                    new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8}
            );
            case "arduino-pro-micro", "pro-micro" -> new SpecMcu(
                    "arduino-pro-micro", 18.00, 33.00, 12, 2,
                    new int[]{4, 5, 6, 7, 8, 9, 10, 11},
                    new int[]{4, 5, 6, 7, 8, 9, 10, 11}
            );
            case "arduino-nano" -> new SpecMcu(
                    "arduino-nano", 18.00, 43.20, 15, 3,
                    new int[]{4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14},
                    new int[]{6, 7, 8, 9, 10, 11, 14}
            );
            case "nice-nano" -> new SpecMcu(
                    "nice-nano", 18.00, 33.00, 12, 2,
                    new int[]{4, 5, 6, 7, 8, 9, 10, 11},
                    new int[]{4, 5, 6, 7, 8, 9, 10, 11}
            );
            default -> specXiaoEsp32();
        };
    }

    private static SpecMcu specXiaoEsp32() {
        return new SpecMcu(
                "xiao-esp32c3", 17.78, 17.50, 7, 1,
                new int[]{0, 1, 2, 3, 4, 5, 6},
                new int[]{3, 4, 5, 6}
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
     * Genera la PCB CUSTOM con enrutado aislado por red eléctrica (netId):
     * - Cada columna y cada fila tienen netIds independientes.
     * - Las pistas hacia el MCU se escalonan en carriles paralelos con paredes aislantes >= 1.10 mm.
     * - En los cruces ortogonales COL x ROW, se crea un puente físico aislante para cinta Kapton.
     */
    private byte[] generarPcbCustomStl(DatosNormalizados norm, boolean cobreArriba) {
        SpecMcu spec = obtenerSpecMcu(norm.mcuModelo);
        Set<ModuloCoord> setModulos = new HashSet<>(norm.modulos);
        Set<ModuloCoord> celdasMcu = calcularCeldasOcupadasMcu(
                norm.mcuX, norm.mcuY, norm.rotacion, spec.celdasLargo, setModulos
        );

        List<Rect2D> agujerosPasantes = new ArrayList<>();
        List<NetRect> padsCobre = new ArrayList<>();
        List<NetRect> pistasColumna = new ArrayList<>();
        List<NetRect> pistasFilaSinCortar = new ArrayList<>();

        // 1. Geometría del zócalo del MCU y todos sus pines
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

        McuGeometria mcuGeo = calcularGeometriaMcu(boxMinX, boxMaxX, boxMinY, boxMaxY, norm.rotacion, spec);

        // 2. Recopilar switches activos y redes COL / ROW
        List<ModuloCoord> switches = new ArrayList<>();
        TreeSet<Integer> colsActivas = new TreeSet<>();
        TreeSet<Integer> rowsActivas = new TreeSet<>();

        for (ModuloCoord m : norm.modulos) {
            if (celdasMcu.contains(m)) continue;
            switches.add(m);
            colsActivas.add(m.x());
            rowsActivas.add(m.y());
        }

        // Asignar netId único a cada columna (100 + col) y a cada fila (200 + row)
        Map<Integer, Integer> netPorCol = new HashMap<>();
        Map<Integer, Integer> netPorRow = new HashMap<>();
        for (int col : colsActivas) netPorCol.put(col, 100 + col);
        for (int row : rowsActivas) netPorRow.put(row, 200 + row);

        // Asignar pines del MCU a cada COL y ROW, ordenados por Y para fan-out planar sin cruces
        List<Integer> colsOrdenadas = new ArrayList<>(colsActivas);
        List<double[]> pinesColElegidos = seleccionarPinesOrdenadosPorY(
                mcuGeo.pinesColDisponibles, colsOrdenadas.size(), false
        );
        Map<Integer, double[]> pinDestinoCol = new HashMap<>();
        for (int i = 0; i < colsOrdenadas.size() && i < pinesColElegidos.size(); i++) {
            pinDestinoCol.put(colsOrdenadas.get(i), pinesColElegidos.get(i));
        }

        List<Integer> rowsOrdenadas = new ArrayList<>(rowsActivas);
        List<double[]> pinesRowElegidos = seleccionarPinesOrdenadosPorY(
                mcuGeo.pinesRowDisponibles, rowsOrdenadas.size(), true
        );
        Map<Integer, double[]> pinDestinoRow = new HashMap<>();
        for (int i = 0; i < rowsOrdenadas.size() && i < pinesRowElegidos.size(); i++) {
            pinDestinoRow.put(rowsOrdenadas.get(i), pinesRowElegidos.get(i));
        }

        // Registrar todos los pines del MCU (los usados reciben el netId de su pista; los sin usar quedan aislados con netId negativo)
        double halfPinHole = TAMANO_MINI_AGUJERO_MM / 2.0;
        double halfPinPad = PAD_COBRE_MCU_MM / 2.0;
        int unusedPinNet = -10;
        for (double[] pin : mcuGeo.todosLosPines) {
            agujerosPasantes.add(crearRectCentrado(pin[0], pin[1], halfPinHole, halfPinHole));
            int netDelPin = buscarNetDePinMcu(pin, pinDestinoCol, netPorCol, pinDestinoRow, netPorRow);
            if (netDelPin == 0) {
                netDelPin = unusedPinNet--;
            }
            padsCobre.add(new NetRect(
                    netDelPin,
                    pin[0] - halfPinPad, pin[1] - halfPinPad,
                    pin[0] + halfPinPad, pin[1] + halfPinPad,
                    false
            ));
        }

        double halfTrace = ANCHO_PISTA_COBRE_MM / 2.0;
        double halfSwitchPad = PAD_COBRE_SWITCH_MM / 2.0;

        // 3. Huella MX de cada switch + conexión local a su bus COL y bus ROW
        for (ModuloCoord sw : switches) {
            int netCol = netPorCol.get(sw.x());
            int netRow = netPorRow.get(sw.y());

            double cellX0 = sw.x() * PASO_MODULO_MM;
            double cellY0 = ((norm.rows - 1) - sw.y()) * PASO_MODULO_MM;
            double cx = cellX0 + PASO_MODULO_MM / 2.0;
            double cy = cellY0 + PASO_MODULO_MM / 2.0;

            // Agujero vástago central + 2 agujeros laterales de alineación
            agujerosPasantes.add(crearRectCentrado(cx, cy, SWITCH_STEM_HOLE_MM / 2.0, SWITCH_STEM_HOLE_MM / 2.0));
            agujerosPasantes.add(crearRectCentrado(cx - SWITCH_PEG_OFFSET_X_MM, cy, SWITCH_PEG_HOLE_MM / 2.0, SWITCH_PEG_HOLE_MM / 2.0));
            agujerosPasantes.add(crearRectCentrado(cx + SWITCH_PEG_OFFSET_X_MM, cy, SWITCH_PEG_HOLE_MM / 2.0, SWITCH_PEG_HOLE_MM / 2.0));

            // Patilla 1 -> Red COL_x (aislada del vástago y de Patilla 2)
            double p1x = cx + SWITCH_PIN1_X_MM;
            double p1y = cy + SWITCH_PIN1_Y_MM;
            agujerosPasantes.add(crearRectCentrado(p1x, p1y, SWITCH_PIN_HOLE_MM / 2.0, SWITCH_PIN_HOLE_MM / 2.0));
            padsCobre.add(new NetRect(netCol, p1x - halfSwitchPad, p1y - halfSwitchPad, p1x + halfSwitchPad, p1y + halfSwitchPad, true));

            double colBusX = cellX0 + 1.80;
            double stubColY = cellY0 + 13.05; // Despejado > 0.8 mm sobre el agujero central
            agregarSegmentoNet(pistasColumna, netCol, p1x, p1y, p1x, stubColY, halfTrace, true);
            agregarSegmentoNet(pistasColumna, netCol, p1x, stubColY, colBusX, stubColY, halfTrace, true);

            // Patilla 2 -> Red ROW_y (aislada de Patilla 1)
            double p2x = cx + SWITCH_PIN2_X_MM;
            double p2y = cy + SWITCH_PIN2_Y_MM;
            agujerosPasantes.add(crearRectCentrado(p2x, p2y, SWITCH_PIN_HOLE_MM / 2.0, SWITCH_PIN_HOLE_MM / 2.0));
            padsCobre.add(new NetRect(netRow, p2x - halfSwitchPad, p2y - halfSwitchPad, p2x + halfSwitchPad, p2y + halfSwitchPad, false));

            double rowBusY = cellY0 + 17.35;
            agregarSegmentoNet(pistasFilaSinCortar, netRow, p2x, p2y, p2x, rowBusY, halfTrace, false);
        }

        // 4. Buses verticales de columna y enrutado planar escalonado hacia los pines COL del MCU
        double maxPlacaX = norm.cols * PASO_MODULO_MM;
        double maxPlacaY = norm.rows * PASO_MODULO_MM;

        // Ordenar columnas por altura de su pin destino (de menor Y a mayor Y) para que los carriles nunca se crucen
        List<Integer> colsPorPinY = new ArrayList<>(colsOrdenadas);
        colsPorPinY.sort(Comparator.comparingDouble(c -> {
            double[] p = pinDestinoCol.get(c);
            return p != null ? p[1] : 0.0;
        }));

        for (int idx = 0; idx < colsPorPinY.size(); idx++) {
            int col = colsPorPinY.get(idx);
            int netCol = netPorCol.get(col);
            double colBusX = col * PASO_MODULO_MM + 1.80;

            int topScreenY = Integer.MAX_VALUE;
            int botScreenY = Integer.MIN_VALUE;
            for (ModuloCoord sw : switches) {
                if (sw.x() == col) {
                    if (sw.y() < topScreenY) topScreenY = sw.y();
                    if (sw.y() > botScreenY) botScreenY = sw.y();
                }
            }

            double yTop3D = ((norm.rows - 1) - topScreenY) * PASO_MODULO_MM + 13.05;
            double[] targetPin = pinDestinoCol.get(col);

            // Carril horizontal inferior escalonado dentro del margen bajo de las teclas (1.30, 3.60, 5.90 mm)
            double yCorredorInferior = ((norm.rows - 1) - botScreenY) * PASO_MODULO_MM + 1.30 + (idx % 3) * PASO_CARRIL_PISTA_MM;
            double yInicioBus = (targetPin != null) ? Math.min(yCorredorInferior, targetPin[1]) : yCorredorInferior;

            // Bus vertical de la columna
            agregarSegmentoNet(pistasColumna, netCol, colBusX, yInicioBus, colBusX, yTop3D, halfTrace, true);

            if (targetPin != null) {
                double pinX = targetPin[0];
                double pinY = targetPin[1];

                // Elegir lado de entrada al MCU sin atravesar la cavidad del MCU
                boolean entrarPorIzquierda = (pinX <= (boxMinX + boxMaxX) / 2.0) && (boxMinX >= PASO_CARRIL_PISTA_MM * (idx + 1));
                double laneX;
                if (entrarPorIzquierda) {
                    laneX = boxMinX - 1.30 - idx * PASO_CARRIL_PISTA_MM;
                } else {
                    laneX = Math.min(maxPlacaX - 1.30 - idx * PASO_CARRIL_PISTA_MM, boxMaxX + 1.30 + idx * PASO_CARRIL_PISTA_MM);
                }

                // Tramo horizontal por el corredor inferior hasta laneX
                agregarSegmentoNet(pistasColumna, netCol, colBusX, yInicioBus, laneX, yInicioBus, halfTrace, false);
                // Tramo vertical por su carril dedicado hasta pinY
                agregarSegmentoNet(pistasColumna, netCol, laneX, yInicioBus, laneX, pinY, halfTrace, true);
                // Entrada horizontal directa al pad del pin del MCU
                agregarSegmentoNet(pistasColumna, netCol, laneX, pinY, pinX, pinY, halfTrace, false);

                if (cobreArriba) {
                    double bordeZocaloX = (pinX < laneX) ? (boxMaxX + 1.10) : (boxMinX - 1.10);
                    padsCobre.add(new NetRect(netCol, bordeZocaloX - 1.05, pinY - 1.05, bordeZocaloX + 1.05, pinY + 1.05, false));
                }
            }
        }

        // 5. Buses horizontales de fila (rodeando el MCU si está en medio) y enrutado planar hacia pines ROW
        List<Integer> rowsPorPinY = new ArrayList<>(rowsOrdenadas);
        rowsPorPinY.sort(Comparator.comparingDouble(r -> {
            double[] p = pinDestinoRow.get(r);
            return p != null ? p[1] : 0.0;
        }));

        for (int idx = 0; idx < rowsPorPinY.size(); idx++) {
            int row = rowsPorPinY.get(idx);
            int netRow = netPorRow.get(row);
            double rowBusY = ((norm.rows - 1) - row) * PASO_MODULO_MM + 17.35;

            List<Integer> colsEnFila = new ArrayList<>();
            for (ModuloCoord sw : switches) {
                if (sw.y() == row) colsEnFila.add(sw.x());
            }
            colsEnFila.sort(Integer::compareTo);

            // Agrupar segmentos contiguos de switches en esa fila (para no atravesar celdas del MCU)
            List<int[]> tramosContiguos = agruparTramosContiguos(colsEnFila);
            for (int[] tramo : tramosContiguos) {
                double xLeft = tramo[0] * PASO_MODULO_MM + 11.40;
                double xRight = (tramo[1] + 1) * PASO_MODULO_MM - 1.30;
                agregarSegmentoNet(pistasFilaSinCortar, netRow, xLeft, rowBusY, xRight, rowBusY, halfTrace, false);
            }

            // Si el MCU partió esta fila en dos tramos (ej. tecla a la izq y tecla a la der del MCU), unirlos rodeando el MCU
            double xSalidaDerecha;
            if (tramosContiguos.size() > 1) {
                int[] primerTramo = tramosContiguos.get(0);
                int[] ultimoTramo = tramosContiguos.get(tramosContiguos.size() - 1);
                double xPuenteIzq = (primerTramo[1] + 1) * PASO_MODULO_MM - 1.30;
                double xPuenteDer = (ultimoTramo[1] + 1) * PASO_MODULO_MM - 1.30;
                double yRodeo = (boxMaxY + 1.30 <= maxPlacaY - 1.00)
                        ? (boxMaxY + 1.30)
                        : Math.max(1.30, boxMinY - 1.30);

                agregarSegmentoNet(pistasFilaSinCortar, netRow, xPuenteIzq, rowBusY, xPuenteIzq, yRodeo, halfTrace, true);
                agregarSegmentoNet(pistasFilaSinCortar, netRow, xPuenteIzq, yRodeo, xPuenteDer, yRodeo, halfTrace, false);
                agregarSegmentoNet(pistasFilaSinCortar, netRow, xPuenteDer, yRodeo, xPuenteDer, rowBusY, halfTrace, true);
                xSalidaDerecha = xPuenteDer;
            } else {
                int[] unico = tramosContiguos.get(0);
                xSalidaDerecha = (unico[1] + 1) * PASO_MODULO_MM - 1.30;
            }

            double[] targetPin = pinDestinoRow.get(row);
            if (targetPin != null) {
                double pinX = targetPin[0];
                double pinY = targetPin[1];

                // Carril vertical escalonado por la derecha hacia el pin ROW del MCU
                double laneX = Math.max(boxMaxX + 1.30 + idx * PASO_CARRIL_PISTA_MM, xSalidaDerecha - idx * PASO_CARRIL_PISTA_MM);
                laneX = Math.min(laneX, maxPlacaX - 1.10);

                agregarSegmentoNet(pistasFilaSinCortar, netRow, xSalidaDerecha, rowBusY, laneX, rowBusY, halfTrace, false);
                agregarSegmentoNet(pistasFilaSinCortar, netRow, laneX, rowBusY, laneX, pinY, halfTrace, true);
                agregarSegmentoNet(pistasFilaSinCortar, netRow, laneX, pinY, pinX, pinY, halfTrace, false);

                if (cobreArriba) {
                    double bordeZocaloX = (pinX < laneX) ? (boxMaxX + 1.10) : (boxMinX - 1.10);
                    padsCobre.add(new NetRect(netRow, bordeZocaloX - 1.05, pinY - 1.05, bordeZocaloX + 1.05, pinY + 1.05, false));
                }
            }
        }

        // 6. Cortar automáticamente puentes aislantes en pistas ROW donde crucen cualquier pista COL
        List<NetRect> pistasFilaConPuentes = aplicarPuentesAislantesEnCruces(pistasFilaSinCortar, pistasColumna, PARED_AISLANTE_MIN_MM);

        List<NetRect> todasLasZonasCobre = new ArrayList<>();
        todasLasZonasCobre.addAll(padsCobre);
        todasLasZonasCobre.addAll(pistasColumna);
        todasLasZonasCobre.addAll(pistasFilaConPuentes);

        // 7. Discretizar ejes y aplicar verificación DRC anti-cortocircuitos
        TreeSet<Double> setX = new TreeSet<>();
        TreeSet<Double> setY = new TreeSet<>();
        for (int c = 0; c <= norm.cols; c++) agregarCoordUnica(setX, c * PASO_MODULO_MM);
        for (int r = 0; r <= norm.rows; r++) agregarCoordUnica(setY, r * PASO_MODULO_MM);

        registrarRectsEnEjes(setX, setY, agujerosPasantes, maxPlacaX, maxPlacaY);
        registrarNetRectsEnEjes(setX, setY, todasLasZonasCobre, maxPlacaX, maxPlacaY);

        agregarCoordUnica(setX, clamp(mcuGeo.pcbMinX, 0, maxPlacaX));
        agregarCoordUnica(setX, clamp(mcuGeo.pcbMaxX, 0, maxPlacaX));
        agregarCoordUnica(setX, clamp(mcuGeo.usbMinX, 0, maxPlacaX));
        agregarCoordUnica(setX, clamp(mcuGeo.usbMaxX, 0, maxPlacaX));
        agregarCoordUnica(setY, clamp(mcuGeo.pcbMinY, 0, maxPlacaY));
        agregarCoordUnica(setY, clamp(mcuGeo.pcbMaxY, 0, maxPlacaY));
        agregarCoordUnica(setY, clamp(mcuGeo.usbMinY, 0, maxPlacaY));
        agregarCoordUnica(setY, clamp(mcuGeo.usbMaxY, 0, maxPlacaY));

        double[] xs = setX.stream().mapToDouble(Double::doubleValue).toArray();
        double[] ys = setY.stream().mapToDouble(Double::doubleValue).toArray();
        double[] zs = new double[]{
                0.0,
                PROFUNDIDAD_PISTA_COBRE_MM,                    // 0.80 mm (rebaje inferior)
                ALTURA_CAMA_PINES_MM,                          // 1.80 mm (cama pines MCU)
                ALTURA_MALLA_MM - PROFUNDIDAD_PISTA_COBRE_MM,  // 4.20 mm (rebaje superior)
                ALTURA_MALLA_MM                                // 5.00 mm (cara superior)
        };

        int nx = xs.length - 1;
        int ny = ys.length - 1;
        int[][] netGrid = new int[nx][ny];

        for (int ix = 0; ix < nx; ix++) {
            double cx = (xs[ix] + xs[ix + 1]) / 2.0;
            for (int iy = 0; iy < ny; iy++) {
                double cy = (ys[iy] + ys[iy + 1]) / 2.0;
                for (NetRect nr : todasLasZonasCobre) {
                    if (nr.contiene(cx, cy)) {
                        if (netGrid[ix][iy] == 0) {
                            netGrid[ix][iy] = nr.netId;
                        }
                    }
                }
            }
        }

        // DRC Guard: si dos celdas adyacentes pertenecen a redes distintas, forzar pared aislante
        boolean[][] bloqueadoPorDrc = new boolean[nx][ny];
        for (int ix = 0; ix < nx; ix++) {
            for (int iy = 0; iy < ny; iy++) {
                int netActual = netGrid[ix][iy];
                if (netActual == 0) continue;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        if (dx == 0 && dy == 0) continue;
                        int vx = ix + dx;
                        int vy = iy + dy;
                        if (vx >= 0 && vx < nx && vy >= 0 && vy < ny) {
                            int netVecino = netGrid[vx][vy];
                            if (netVecino != 0 && netVecino != netActual) {
                                bloqueadoPorDrc[ix][iy] = true;
                            }
                        }
                    }
                }
            }
        }

        Set<SubBloque> solidos = new HashSet<>();
        for (int ix = 0; ix < nx; ix++) {
            double cx = (xs[ix] + xs[ix + 1]) / 2.0;
            int gridCol = (int) Math.floor(cx / PASO_MODULO_MM);

            for (int iy = 0; iy < ny; iy++) {
                double cy = (ys[iy] + ys[iy + 1]) / 2.0;
                int gridRow = (norm.rows - 1) - (int) Math.floor(cy / PASO_MODULO_MM);

                if (!setModulos.contains(new ModuloCoord(gridCol, gridRow))) {
                    continue;
                }

                // Agujero pasante completo (Z = 0.00 .. 5.00 mm)
                if (contieneEnLista(agujerosPasantes, cx, cy)) {
                    continue;
                }

                boolean esPistaCobre = (netGrid[ix][iy] != 0) && !bloqueadoPorDrc[ix][iy];
                boolean esCavidadMcuSuperior = mcuGeo.rectPcb.contiene(cx, cy) || mcuGeo.rectUsb.contiene(cx, cy);

                // gz = 0 [0.00 .. 0.80 mm]: omitido solo si cobreArriba == false y hay pista
                if (cobreArriba || !esPistaCobre) {
                    solidos.add(new SubBloque(ix, iy, 0));
                }

                // gz = 1 [0.80 .. 1.80 mm]: núcleo sólido base
                solidos.add(new SubBloque(ix, iy, 1));

                // gz = 2 [1.80 .. 4.20 mm]: cuerpo superior (omitido en cuna MCU y canal USB)
                if (!esCavidadMcuSuperior) {
                    solidos.add(new SubBloque(ix, iy, 2));
                }

                // gz = 3 [4.20 .. 5.00 mm]: cara superior (omitido en cuna MCU, canal USB o pista si cobreArriba == true)
                if (!esCavidadMcuSuperior && (!cobreArriba || !esPistaCobre)) {
                    solidos.add(new SubBloque(ix, iy, 3));
                }
            }
        }

        StringBuilder stl = new StringBuilder();
        stl.append(cobreArriba ? "solid macropad_pcb_cobre_arriba\n" : "solid macropad_pcb_cobre_abajo\n");
        volcarSolidosAStl(stl, solidos, xs, ys, zs);
        stl.append(cobreArriba ? "endsolid macropad_pcb_cobre_arriba\n" : "endsolid macropad_pcb_cobre_abajo\n");
        return stl.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Subdivide cualquier segmento de fila que cruce ortogonalmente una pista de columna,
     * dejando una pared sólida aislante (margenAislamiento) a ambos lados del cruce.
     */
    private List<NetRect> aplicarPuentesAislantesEnCruces(List<NetRect> pistasFila,
                                                          List<NetRect> pistasColumna,
                                                          double margenAislamiento) {
        List<NetRect> resultado = new ArrayList<>();

        for (NetRect seg : pistasFila) {
            boolean esHorizontal = (seg.x1 - seg.x0) >= (seg.y1 - seg.y0);

            if (esHorizontal) {
                List<double[]> cortes = new ArrayList<>();
                for (NetRect col : pistasColumna) {
                    if (col.netId == seg.netId) continue;
                    boolean solapaY = col.y1 > (seg.y0 - margenAislamiento) && col.y0 < (seg.y1 + margenAislamiento);
                    boolean solapaX = col.x1 > (seg.x0 - margenAislamiento) && col.x0 < (seg.x1 + margenAislamiento);
                    if (solapaX && solapaY) {
                        cortes.add(new double[]{col.x0 - margenAislamiento, col.x1 + margenAislamiento});
                    }
                }
                cortes.sort(Comparator.comparingDouble(a -> a[0]));
                double cursorX = seg.x0;
                for (double[] corte : cortes) {
                    if (corte[0] > cursorX + 0.25) {
                        resultado.add(new NetRect(seg.netId, cursorX, seg.y0, Math.min(corte[0], seg.x1), seg.y1, false));
                    }
                    cursorX = Math.max(cursorX, corte[1]);
                }
                if (seg.x1 > cursorX + 0.25) {
                    resultado.add(new NetRect(seg.netId, cursorX, seg.y0, seg.x1, seg.y1, false));
                }
            } else {
                List<double[]> cortes = new ArrayList<>();
                for (NetRect col : pistasColumna) {
                    if (col.netId == seg.netId) continue;
                    boolean solapaX = col.x1 > (seg.x0 - margenAislamiento) && col.x0 < (seg.x1 + margenAislamiento);
                    boolean solapaY = col.y1 > (seg.y0 - margenAislamiento) && col.y0 < (seg.y1 + margenAislamiento);
                    if (solapaX && solapaY) {
                        cortes.add(new double[]{col.y0 - margenAislamiento, col.y1 + margenAislamiento});
                    }
                }
                cortes.sort(Comparator.comparingDouble(a -> a[0]));
                double cursorY = seg.y0;
                for (double[] corte : cortes) {
                    if (corte[0] > cursorY + 0.25) {
                        resultado.add(new NetRect(seg.netId, seg.x0, cursorY, seg.x1, Math.min(corte[0], seg.y1), false));
                    }
                    cursorY = Math.max(cursorY, corte[1]);
                }
                if (seg.y1 > cursorY + 0.25) {
                    resultado.add(new NetRect(seg.netId, seg.x0, cursorY, seg.x1, seg.y1, false));
                }
            }
        }
        return resultado;
    }

    private List<double[]> seleccionarPinesOrdenadosPorY(List<double[]> disponibles, int cantidad, boolean desdeArriba) {
        if (disponibles.isEmpty() || cantidad <= 0) return List.of();
        List<double[]> copia = new ArrayList<>(disponibles);
        copia.sort(Comparator.comparingDouble(p -> p[1]));

        int n = Math.min(cantidad, copia.size());
        List<double[]> elegidos = desdeArriba
                ? new ArrayList<>(copia.subList(copia.size() - n, copia.size()))
                : new ArrayList<>(copia.subList(0, n));
        elegidos.sort(Comparator.comparingDouble(p -> p[1]));
        return elegidos;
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
                                    double halfW, boolean esColumna) {
        double minX = Math.min(xA, xB) - halfW;
        double maxX = Math.max(xA, xB) + halfW;
        double minY = Math.min(yA, yB) - halfW;
        double maxY = Math.max(yA, yB) + halfW;
        lista.add(new NetRect(netId, minX, minY, maxX, maxY, esColumna));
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
            List<double[]> pinesColDisponibles,
            List<double[]> pinesRowDisponibles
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
        double[][] bancoIzq = new double[spec.pinesPorLado][2];
        double[][] bancoDer = new double[spec.pinesPorLado][2];

        for (int i = 0; i < spec.pinesPorLado; i++) {
            bancoIzq[i] = calcularCoordPinMcu(pcbMidX, pcbMidY, rotacion, spec.pinesPorLado, true, i);
            bancoDer[i] = calcularCoordPinMcu(pcbMidX, pcbMidY, rotacion, spec.pinesPorLado, false, i);
            todos.add(bancoIzq[i]);
            todos.add(bancoDer[i]);
        }

        List<double[]> cols = new ArrayList<>();
        for (int idx : spec.pinesColIzq) {
            if (idx >= 0 && idx < bancoIzq.length) cols.add(bancoIzq[idx]);
        }

        List<double[]> rows = new ArrayList<>();
        for (int idx : spec.pinesRowDer) {
            if (idx >= 0 && idx < bancoDer.length) rows.add(bancoDer[idx]);
        }

        return new McuGeometria(
                pcbMinX, pcbMaxX, pcbMinY, pcbMaxY,
                usbMinX, usbMaxX, usbMinY, usbMaxY,
                new Rect2D(pcbMinX, pcbMinY, pcbMaxX, pcbMaxY),
                new Rect2D(usbMinX, usbMinY, usbMaxX, usbMaxY),
                todos, cols, rows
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