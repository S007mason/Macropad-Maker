package model;

import enums.Rotacion;
import enums.TipoCelda;

public class MallaMacropad {
    public static final double TAMANO_HUECO_TECLA_MM = 14.0;
    public static final double ANCHO_ENCHUFE_USB_MM = 9.0;

    private final int filas;
    private final int columnas;
    private final int cantidadHuecosTecla;
    private final int filaEnchufeMcu;
    private final int columnaEnchufeMcu;
    private final Rotacion rotacionEnchufe;
    private final TipoCelda[][] matrizHuecos;

    public MallaMacropad(int filas, int columnas, int cantidadHuecosTecla,
                         int filaEnchufeMcu, int columnaEnchufeMcu,
                         Rotacion rotacionEnchufe, TipoCelda[][] matrizHuecos) {
        this.filas = filas;
        this.columnas = columnas;
        this.cantidadHuecosTecla = cantidadHuecosTecla;
        this.filaEnchufeMcu = filaEnchufeMcu;
        this.columnaEnchufeMcu = columnaEnchufeMcu;
        this.rotacionEnchufe = rotacionEnchufe;
        this.matrizHuecos = matrizHuecos;
    }

    public int getFilas() { return filas; }
    public int getColumnas() { return columnas; }
    public int getCantidadHuecosTecla() { return cantidadHuecosTecla; }
    public int getFilaEnchufeMcu() { return filaEnchufeMcu; }
    public int getColumnaEnchufeMcu() { return columnaEnchufeMcu; }
    public Rotacion getRotacionEnchufe() { return rotacionEnchufe; }
    public TipoCelda[][] getMatrizHuecos() { return matrizHuecos; }

    public String renderizarPlano() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("MALLA SUPERIOR (%d huecos tecla de %.1f mm + 1 hueco enchufe MCU en (%d,%d) @ %d° - %s)\n",
                cantidadHuecosTecla, TAMANO_HUECO_TECLA_MM,
                columnaEnchufeMcu, filaEnchufeMcu,
                rotacionEnchufe.getGrados(), rotacionEnchufe.getOrientacionEnchufe()));

        for (int f = 0; f < filas; f++) {
            for (int c = 0; c < columnas; c++) {
                sb.append(matrizHuecos[f][c].getSimboloPlano());
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}