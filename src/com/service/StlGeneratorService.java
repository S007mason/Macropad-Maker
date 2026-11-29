package com.service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

public class StlGeneratorService {

    // Dimensiones estándar y tolerancias para impresión 3D FDM (filamento genérico)
    public static final double PASO_MODULO_MM = 19.05;             // Estándar 1u
    public static final double HUECO_SWITCH_NOMINAL_MM = 14.00;    // Estándar Cherry MX / Gateron / Kailh
    public static final double TOLERANCIA_SWITCH_FDM_MM = 0.20;    // Holgura interior del switch -> 14.20 mm
    public static final double HUECO_SWITCH_REAL_MM = HUECO_SWITCH_NOMINAL_MM + TOLERANCIA_SWITCH_FDM_MM;

    // Dimensiones de la MALLA (placa superior)
    public static final double ALTURA_MALLA_MM = 5.00;             // Grosor total de la malla
    public static final double ALTURA_BASE_USB_MALLA_MM = 1.60;    // Hueco plano: base bajo USB
    public static final double ALTURA_CAMA_PINES_MM = 1.80;        // Encaje pines: grosor suelo con mini agujeros

    // Cotas estándar de pines DIP y tolerancias FDM para el zócalo del MCU
    public static final double PASO_PINES_MM = 2.54;               // 0.1" estándar
    public static final double SEPARACION_FILAS_PINES_MM = 15.24;  // 0.6" estándar Pro Micro / XIAO / RP2040-Zero
    public static final double TAMANO_MINI_AGUJERO_MM = 1.30;      // Agujero pasante calibrado para pin 0.64 mm en FDM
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
            List<ModuloCoord> modulos
    ) {}

    private record SpecMcu(
            String id,
            double anchoPcbMm,
            double largoPcbMm,
            int pinesPorLado,
            int celdasLargo
    ) {}

    private static SpecMcu obtenerSpecMcu(String modelo) {
        if (modelo == null) {
            return new SpecMcu("xiao-rp2040", 17.78, 17.50, 7, 1);
        }
        return switch (modelo.toLowerCase(Locale.ROOT)) {
            case "rp2040-zero" -> new SpecMcu("rp2040-zero", 18.00, 23.50, 9, 2);
            case "pro-micro"   -> new SpecMcu("pro-micro", 18.00, 33.00, 12, 2);
            case "nice-nano"   -> new SpecMcu("nice-nano", 18.00, 33.00, 12, 2);
            default            -> new SpecMcu("xiao-rp2040", 17.78, 17.50, 7, 1);
        };
    }

    /**
     * Genera el STL de la MALLA superior:
     * - Módulos de teclas con hueco de 14.20 x 14.20 mm.
     * - Módulo del MCU en modo "plano" o en modo "pines" (cuna PCB + mini agujeros).
     */
    public byte[] generarMallaStl(DisenoMacropad diseno) {
        DatosNormalizados norm = normalizarDiseno(diseno);
        SpecMcu spec = obtenerSpecMcu(norm.mcuModelo);
        boolean encajeConPines = "pines".equalsIgnoreCase(norm.tipoEncaje);

        Set<ModuloCoord> setModulos = new HashSet<>(norm.modulos);
        Set<ModuloCoord> celdasMcu = calcularCeldasOcupadasMcu(
                norm.mcuX, norm.mcuY, norm.rotacion, spec.celdasLargo, setModulos
        );

        StringBuilder stl = new StringBuilder();
        stl.append("solid macropad_malla\n");

        // 1. Generar todos los módulos de interruptores (excluyendo las celdas reservadas al MCU)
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
                    if (ix == 1 && iy == 1) continue; // Hueco pasante del switch
                    solidosTeclas.add(new SubBloque(baseGx + ix, baseGy + iy, 0));
                    solidosTeclas.add(new SubBloque(baseGx + ix, baseGy + iy, 1));
                }
            }
        }
        volcarSolidosAStl(stl, solidosTeclas, coordX, coordY, coordZ);

        // 2. Generar la estructura del Microcontrolador según el tipo de encaje elegido
        if (encajeConPines) {
            generarZocaloMcuConPines(stl, norm, celdasMcu, spec);
        } else {
            generarHuecoMcuPlano(stl, norm, celdasMcu);
        }

        stl.append("endsolid macropad_malla\n");
        return stl.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Opción A ("plano"): hueco pasante abierto con canal USB en el extremo del puerto.
     */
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
                    // Si ocupa 2 celdas, eliminar pared divisoria interna entre ambas
                    if (celdasMcu.size() > 1 && esParedInternaEntreCeldasMcu(m, ix, iy, norm.rotacion, esAnclaUsb)) {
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

    private boolean esParedInternaEntreCeldasMcu(ModuloCoord celda, int ix, int iy, int rotacion, boolean esAncla) {
        // En rotación 0° (USB Norte), el MCU se extiende hacia el Sur (iy == 0 en ancla, iy == 2 en segunda)
        return switch (rotacion) {
            case 0   -> esAncla ? (ix == 1 && iy == 0) : (ix == 1 && iy == 2);
            case 180 -> esAncla ? (ix == 1 && iy == 2) : (ix == 1 && iy == 0);
            case 90  -> esAncla ? (ix == 0 && iy == 1) : (ix == 2 && iy == 1);
            case 270 -> esAncla ? (ix == 2 && iy == 1) : (ix == 0 && iy == 1);
            default  -> false;
        };
    }

    /**
     * Opción B ("pines"): genera un zócalo cerrado por debajo con mini agujeros pasantes de 1.30 mm
     * a paso 2.54 mm y una cuna rebajada superior donde encaja a medida la PCB del microcontrolador.
     */
    private void generarZocaloMcuConPines(StringBuilder stl, DatosNormalizados norm,
                                          Set<ModuloCoord> celdasMcu, SpecMcu spec) {
        // Calcular caja envolvente exacta en milímetros (espacio 3D) de las celdas del MCU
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

        double centroX = (boxMinX + boxMaxX) / 2.0;
        double centroY = (boxMinY + boxMaxY) / 2.0;

        double anchoCavidad = spec.anchoPcbMm + TOLERANCIA_PCB_FDM_MM;
        double largoCavidad = spec.largoPcbMm + TOLERANCIA_PCB_FDM_MM;
        double paredFrontalUsb = 0.80;

        // Rectángulo de la cuna PCB y del canal USB según orientación
        double pcbMinX, pcbMaxX, pcbMinY, pcbMaxY;
        double usbMinX, usbMaxX, usbMinY, usbMaxY;

        if (norm.rotacion == 0) { // USB hacia Norte (+Y)
            pcbMinX = centroX - anchoCavidad / 2.0;
            pcbMaxX = centroX + anchoCavidad / 2.0;
            pcbMaxY = boxMaxY - paredFrontalUsb;
            pcbMinY = pcbMaxY - largoCavidad;

            usbMinX = centroX - ANCHO_CANAL_USB_MM / 2.0;
            usbMaxX = centroX + ANCHO_CANAL_USB_MM / 2.0;
            usbMinY = pcbMaxY;
            usbMaxY = boxMaxY;
        } else if (norm.rotacion == 180) { // USB hacia Sur (-Y)
            pcbMinX = centroX - anchoCavidad / 2.0;
            pcbMaxX = centroX + anchoCavidad / 2.0;
            pcbMinY = boxMinY + paredFrontalUsb;
            pcbMaxY = pcbMinY + largoCavidad;

            usbMinX = centroX - ANCHO_CANAL_USB_MM / 2.0;
            usbMaxX = centroX + ANCHO_CANAL_USB_MM / 2.0;
            usbMinY = boxMinY;
            usbMaxY = pcbMinY;
        } else if (norm.rotacion == 90) { // USB hacia Este (+X)
            pcbMinY = centroY - anchoCavidad / 2.0;
            pcbMaxY = centroY + anchoCavidad / 2.0;
            pcbMaxX = boxMaxX - paredFrontalUsb;
            pcbMinX = pcbMaxX - largoCavidad;

            usbMinY = centroY - ANCHO_CANAL_USB_MM / 2.0;
            usbMaxY = centroY + ANCHO_CANAL_USB_MM / 2.0;
            usbMinX = pcbMaxX;
            usbMaxX = boxMaxX;
        } else { // 270°: USB hacia Oeste (-X)
            pcbMinY = centroY - anchoCavidad / 2.0;
            pcbMaxY = centroY + anchoCavidad / 2.0;
            pcbMinX = boxMinX + paredFrontalUsb;
            pcbMaxX = pcbMinX + largoCavidad;

            usbMinY = centroY - ANCHO_CANAL_USB_MM / 2.0;
            usbMaxY = centroY + ANCHO_CANAL_USB_MM / 2.0;
            usbMinX = boxMinX;
            usbMaxX = pcbMinX;
        }

        // Calcular centros de todos los mini agujeros de pines (2 hileras x N pines)
        List<double[]> centrosPines = new ArrayList<>();
        double spanLargoPines = (spec.pinesPorLado - 1) * PASO_PINES_MM;
        double pcbMidX = (pcbMinX + pcbMaxX) / 2.0;
        double pcbMidY = (pcbMinY + pcbMaxY) / 2.0;
        double halfRow = SEPARACION_FILAS_PINES_MM / 2.0;
        double halfHole = TAMANO_MINI_AGUJERO_MM / 2.0;

        boolean vertical = (norm.rotacion == 0 || norm.rotacion == 180);
        for (int i = 0; i < spec.pinesPorLado; i++) {
            double offset = -spanLargoPines / 2.0 + i * PASO_PINES_MM;
            if (vertical) {
                centrosPines.add(new double[]{pcbMidX - halfRow, pcbMidY + offset});
                centrosPines.add(new double[]{pcbMidX + halfRow, pcbMidY + offset});
            } else {
                centrosPines.add(new double[]{pcbMidX + offset, pcbMidY - halfRow});
                centrosPines.add(new double[]{pcbMidX + offset, pcbMidY + halfRow});
            }
        }

        // Construir ejes de discretización exactos para el bloque del MCU
        TreeSet<Double> setX = new TreeSet<>();
        TreeSet<Double> setY = new TreeSet<>();
        agregarCoordUnica(setX, boxMinX);
        agregarCoordUnica(setX, boxMaxX);
        agregarCoordUnica(setX, pcbMinX);
        agregarCoordUnica(setX, pcbMaxX);
        agregarCoordUnica(setX, usbMinX);
        agregarCoordUnica(setX, usbMaxX);

        agregarCoordUnica(setY, boxMinY);
        agregarCoordUnica(setY, boxMaxY);
        agregarCoordUnica(setY, pcbMinY);
        agregarCoordUnica(setY, pcbMaxY);
        agregarCoordUnica(setY, usbMinY);
        agregarCoordUnica(setY, usbMaxY);

        for (double[] pin : centrosPines) {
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

                // Nivel Z=0 [0.0 .. 1.80 mm]: cama sólida perforada únicamente por los mini agujeros de pines
                boolean dentroDePin = false;
                for (double[] pin : centrosPines) {
                    if (Math.abs(cx - pin[0]) < halfHole && Math.abs(cy - pin[1]) < halfHole) {
                        dentroDePin = true;
                        break;
                    }
                }
                if (!dentroDePin) {
                    solidosZocalo.add(new SubBloque(ix, iy, 0));
                }

                // Nivel Z=1 [1.80 .. 5.00 mm]: paredes perimetrales de retención (hueco PCB + canal USB abiertos)
                boolean dentroPcb = (cx > pcbMinX && cx < pcbMaxX && cy > pcbMinY && cy < pcbMaxY);
                boolean dentroUsb = (cx > usbMinX && cx < usbMaxX && cy > usbMinY && cy < usbMaxY);
                if (!dentroPcb && !dentroUsb) {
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
        ModuloCoord ancla = new ModuloCoord(mcuX, mcuY);
        ocupadas.add(ancla);

        if (celdasLargo <= 1) return ocupadas;

        // Dirección de extensión opuesta al puerto USB (en coordenadas de pantalla Y hacia abajo)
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

        ModuloCoord segunda = new ModuloCoord(mcuX + dx, mcuY + dy);
        if (modulosActivos.contains(segunda)) {
            ocupadas.add(segunda);
        }
        return ocupadas;
    }

    /**
     * Genera el STL de la BASE inferior (2.0 cm de profundidad) con cavidad interna y un
     * desnivel perimetral de 5.0 mm de profundidad donde la malla encaja a ras.
     */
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
                ? "xiao-rp2040" : diseno.mcuModelo();
        String encaje = (diseno.tipoEncaje() == null || diseno.tipoEncaje().isBlank())
                ? "plano" : diseno.tipoEncaje();

        return new DatosNormalizados(rows, cols, mcuX, mcuY, rot, modelo, encaje, normalizados);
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
            String mcuModelo, String tipoEncaje, List<ModuloCoord> modulos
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