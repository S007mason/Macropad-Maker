package model;

import enums.Rotacion;
import enums.TipoCelda;

public class Macropad {
    public static final double PASO_MODULO_MM = 19.05; // Estándar 1u

    private int id;
    private String nombre;
    private int numeroHuecosTotales;
    private int filas;
    private int columnas;
    private int mcuFila;
    private int mcuColumna;
    private Rotacion rotacionMcu;

    private BaseMacropad base;
    private MallaMacropad malla;

    public Macropad() {
        this.rotacionMcu = Rotacion.GRADOS_0;
    }

    public Macropad(String nombre, int numeroHuecosTotales, int filas, int columnas,
                    int mcuFila, int mcuColumna, Rotacion rotacionMcu,
                    BaseMacropad base, MallaMacropad malla) {
        this.nombre = nombre;
        this.numeroHuecosTotales = numeroHuecosTotales;
        this.filas = filas;
        this.columnas = columnas;
        this.mcuFila = mcuFila;
        this.mcuColumna = mcuColumna;
        this.rotacionMcu = rotacionMcu;
        this.base = base;
        this.malla = malla;
    }

    public void rotarMcu90Grados() {
        this.rotacionMcu = Rotacion.desdeGrados(this.rotacionMcu.getGrados() + 90);
        if (this.malla != null) {
            this.malla = new MallaMacropad(
                    filas, columnas,
                    malla.getCantidadHuecosTecla(),
                    mcuFila, mcuColumna,
                    this.rotacionMcu,
                    malla.getMatrizHuecos()
            );
        }
    }

    public double getAnchoMm() {
        return columnas * PASO_MODULO_MM;
    }

    public double getAltoMm() {
        return filas * PASO_MODULO_MM;
    }

    // Getters y Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public int getNumeroHuecosTotales() { return numeroHuecosTotales; }
    public void setNumeroHuecosTotales(int numeroHuecosTotales) { this.numeroHuecosTotales = numeroHuecosTotales; }

    public int getFilas() { return filas; }
    public void setFilas(int filas) { this.filas = filas; }

    public int getColumnas() { return columnas; }
    public void setColumnas(int columnas) { this.columnas = columnas; }

    public int getMcuFila() { return mcuFila; }
    public void setMcuFila(int mcuFila) { this.mcuFila = mcuFila; }

    public int getMcuColumna() { return mcuColumna; }
    public void setMcuColumna(int mcuColumna) { this.mcuColumna = mcuColumna; }

    public Rotacion getRotacionMcu() { return rotacionMcu; }
    public void setRotacionMcu(Rotacion rotacionMcu) { this.rotacionMcu = rotacionMcu; }

    public BaseMacropad getBase() { return base; }
    public void setBase(BaseMacropad base) { this.base = base; }

    public MallaMacropad getMalla() { return malla; }
    public void setMalla(MallaMacropad malla) { this.malla = malla; }

    @Override
    public String toString() {
        return String.format("Macropad '%s' [%dx%d | %d módulos totales (%.2f x %.2f mm)]\n\n%s\n%s",
                nombre, filas, columnas, numeroHuecosTotales,
                getAnchoMm(), getAltoMm(),
                base != null ? base.renderizarPlano() : "Sin base",
                malla != null ? malla.renderizarPlano() : "Sin malla");
    }
}