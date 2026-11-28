package com.service;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class StlGeneratorService {

    // Dimensiones estándar y tolerancias para impresión 3D FDM (filamento genérico)
    public static final double PASO_MODULO_MM = 19.05;             // Estándar 1u
    public static final double HUECO_SWITCH_NOMINAL_MM = 14.00;    // Estándar Cherry MX / Gateron / Kailh
    public static final double TOLERANCIA_SWITCH_FDM_MM = 0.20;    // Holgura interior del switch -> 14.20 mm
    public static final double HUECO_SWITCH_REAL_MM = HUECO_SWITCH_NOMINAL_MM + TOLERANCIA_SWITCH_FDM_MM;

    // Dimensiones de la MALLA (placa superior)
    public static final double ALTURA_MALLA_MM = 5.00;             // Grosor total de la malla
    public static final double ALTURA_BASE_USB_MALLA_MM = 1.60;    // Deja 3.40 mm libres arriba para el USB

    // Dimensiones de la BASE (caja inferior de 2 cm con desnivel de encaje)
    public static final double ALTURA_BASE_TOTAL_MM = 20.00;       // 2.0 cm de profundidad total
    public static final double GROSOR_SUELO_BASE_MM = 2.00;        // Suelo inferior sólido
    public static final double PARED_EXTERIOR_BASE_MM = 2.40;      // Pared exterior perimetral
    public static final double REPISA_DESNIVEL_MM = 1.60;          // Apoyo interior bajo la malla
    public static final double TOLERANCIA_ENCAJE_MALLA_MM = 0.25;  // Holgura lateral para encajar la malla
    public static final double COTA_DESNIVEL_Z_MM = ALTURA_BASE_TOTAL_MM - ALTURA_MALLA_MM; // 15.00 mm

    public record ModuloCoord(int x, int y) {}

    public record DisenoMacropad(
            int filas,
            int columnas,
            int mcuX,
            int mcuY,
            int mcuRotacion,
            List<ModuloCoord> modulos
    ) {}

    /**
     * Genera el STL de la MALLA superior (placa con huecos de 14.20 mm para switches y hueco MCU).
     */
    public byte[] generarMallaStl(DisenoMacropad diseno) {
        DatosNormalizados norm = normalizarDiseno(diseno);

        double[] coordX = construirEjeMalla(norm.cols, HUECO_SWITCH_REAL_MM);
        double[] coordY = construirEjeMalla(norm.rows, HUECO_SWITCH_REAL_MM);
        double[] coordZ = new double[]{0.0, ALTURA_BASE_USB_MALLA_MM, ALTURA_MALLA_MM};

        Set<SubBloque> solidos = new HashSet<>();
        for (ModuloCoord m : norm.modulos) {
            int cx = m.x();
            int cy = (norm.rows - 1) - m.y(); // Invertir Y para coordenadas 3D
            boolean esMcu = (cx == norm.mcuX) && (m.y() == norm.mcuY);

            int baseGx = cx * 3;
            int baseGy = cy * 3;
            for (int ix = 0; ix < 3; ix++) {
                for (int iy = 0; iy < 3; iy++) {
                    if (ix == 1 && iy == 1) continue; // Hueco central pasante

                    solidos.add(new SubBloque(baseGx + ix, baseGy + iy, 0));
                    if (esMcu && esAperturaUsbMalla(ix, iy, norm.rotacion)) continue;
                    solidos.add(new SubBloque(baseGx + ix, baseGy + iy, 1));
                }
            }
        }

        return exportarSolidosAStl("macropad_malla", solidos, coordX, coordY, coordZ);
    }

    /**
     * Genera el STL de la BASE inferior (2.0 cm de profundidad) con cavidad interna y un
     * desnivel perimetral de 5.0 mm de profundidad donde la malla encaja a ras.
     */
    public byte[] generarBaseStl(DisenoMacropad diseno) {
        DatosNormalizados norm = normalizarDiseno(diseno);

        // Ejes finos de 7 subdivisiones por módulo: [-2.65, -1.60, -0.25, 0.0, +0.25, +1.60, +2.65]
        double[] coordX = construirEjeBaseFino(norm.cols);
        double[] coordY = construirEjeBaseFino(norm.rows);
        // Niveles Z:
        // [0..2.0]   -> Suelo sólido cerrado
        // [2.0..14.0] -> Cavidad interna inferior
        // [14.0..15.0]-> Cavidad interna superior (zona paso conector USB)
        // [15.0..20.0]-> Desnivel / rebaje perimetral de 5.0 mm donde encaja la malla
        double[] coordZ = new double[]{
                0.0,
                GROSOR_SUELO_BASE_MM,
                COTA_DESNIVEL_Z_MM - 1.0,
                COTA_DESNIVEL_Z_MM,
                ALTURA_BASE_TOTAL_MM
        };

        int maxFx = norm.cols * 7 + 6;
        int maxFy = norm.rows * 7 + 6;

        // 1. Huella exacta de la malla en la rejilla fina (cada módulo ocupa 7x7 celdas finas)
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

        // 2. Contorno exterior de la base (+2.65 mm: 0.25 mm holgura + 2.40 mm pared)
        Set<Celda2D> contornoExterior = dilatar2D(huellaMalla, 3, maxFx, maxFy);

        // 3. Hueco del desnivel superior (+0.25 mm de holgura respecto a la malla)
        Set<Celda2D> huecoDesnivel = dilatar2D(huellaMalla, 1, maxFx, maxFy);

        // 4. Cavidad interna inferior (-1.60 mm hacia dentro: deja una repisa/desnivel de 1.85 mm)
        Set<Celda2D> cavidadInterna = erosionar2D(huellaMalla, 2);

        // 5. Ranura para el enchufe USB del MCU en la pared de la base
        int mcuCx = norm.mcuX;
        int mcuCy = (norm.rows - 1) - norm.mcuY;
        Set<Celda2D> ranuraUsb = calcularRanuraUsbBase(mcuCx, mcuCy, norm.rotacion, huecoDesnivel, contornoExterior);

        // 6. Construir volúmenes sólidos por niveles Z
        Set<SubBloque> solidos = new HashSet<>();
        for (Celda2D c : contornoExterior) {
            // Nivel Z=0 [0.0 .. 2.0 mm]: suelo sólido completo
            solidos.add(new SubBloque(c.fx, c.fy, 0));

            // Nivel Z=1 [2.0 .. 14.0 mm]: pared gruesa + repisa de apoyo (todo excepto cavidad interna)
            if (!cavidadInterna.contains(c)) {
                solidos.add(new SubBloque(c.fx, c.fy, 1));
            }

            // Nivel Z=2 [14.0 .. 15.0 mm]: parte alta de la repisa (con rebaje inferior para conector USB)
            if (!cavidadInterna.contains(c) && !ranuraUsb.contains(c)) {
                solidos.add(new SubBloque(c.fx, c.fy, 2));
            }

            // Nivel Z=3 [15.0 .. 20.0 mm]: pared perimetral del desnivel (5 mm donde encaja la malla)
            if (!huecoDesnivel.contains(c) && !ranuraUsb.contains(c)) {
                solidos.add(new SubBloque(c.fx, c.fy, 3));
            }
        }

        return exportarSolidosAStl("macropad_base_con_desnivel", solidos, coordX, coordY, coordZ);
    }

    private Set<Celda2D> calcularRanuraUsbBase(int mcuCx, int mcuCy, int rotacion,
                                               Set<Celda2D> huecoDesnivel,
                                               Set<Celda2D> contornoExterior) {
        Set<Celda2D> usb = new HashSet<>();
        int startFx = mcuCx * 7 + 3;
        int startFy = mcuCy * 7 + 3;

        // Franja central de 15.85 mm de ancho (índices relativos 2, 3, 4 del módulo)
        if (rotacion == 0) { // Norte (+Y)
            for (int dx = 2; dx <= 4; dx++) {
                int fx = startFx + dx;
                for (int fy = startFy + 7; fy <= startFy + 10; fy++) {
                    Celda2D c = new Celda2D(fx, fy);
                    if (contornoExterior.contains(c) && !huecoDesnivel.contains(c)) usb.add(c);
                }
            }
        } else if (rotacion == 180) { // Sur (-Y)
            for (int dx = 2; dx <= 4; dx++) {
                int fx = startFx + dx;
                for (int fy = startFy - 4; fy <= startFy - 1; fy++) {
                    Celda2D c = new Celda2D(fx, fy);
                    if (contornoExterior.contains(c) && !huecoDesnivel.contains(c)) usb.add(c);
                }
            }
        } else if (rotacion == 90) { // Este (+X)
            for (int dy = 2; dy <= 4; dy++) {
                int fy = startFy + dy;
                for (int fx = startFx + 7; fx <= startFx + 10; fx++) {
                    Celda2D c = new Celda2D(fx, fy);
                    if (contornoExterior.contains(c) && !huecoDesnivel.contains(c)) usb.add(c);
                }
            }
        } else if (rotacion == 270) { // Oeste (-X)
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
        double margenBorde = (PASO_MODULO_MM - tamanoHuecoMm) / 2.0; // 2.425 mm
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
        double offsetExt = TOLERANCIA_ENCAJE_MALLA_MM + PARED_EXTERIOR_BASE_MM; // 2.65 mm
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

    private byte[] exportarSolidosAStl(String nombreSolido, Set<SubBloque> solidos,
                                       double[] coordX, double[] coordY, double[] coordZ) {
        StringBuilder stl = new StringBuilder(solidos.size() * 450);
        stl.append("solid ").append(nombreSolido).append("\n");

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

        stl.append("endsolid ").append(nombreSolido).append("\n");
        return stl.toString().getBytes(StandardCharsets.UTF_8);
    }

    private boolean esAperturaUsbMalla(int ix, int iy, int rotacion) {
        return switch (rotacion) {
            case 0   -> (ix == 1 && iy == 2); // Norte (+Y)
            case 90  -> (ix == 2 && iy == 1); // Este (+X)
            case 180 -> (ix == 1 && iy == 0); // Sur (-Y)
            case 270 -> (ix == 0 && iy == 1); // Oeste (-X)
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

        return new DatosNormalizados(rows, cols, mcuX, mcuY, rot, normalizados);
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
            int rows, int cols, int mcuX, int mcuY, int rotacion, List<ModuloCoord> modulos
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