package model;

public class BaseMacropad {
    private final int filas;
    private final int columnas;
    private final double anchoTotalMm;
    private final double altoTotalMm;
    private final double grosorMm;
    private final boolean[][] coberturaSolida;

    public BaseMacropad(int filas, int columnas, double anchoTotalMm, double altoTotalMm,
                        double grosorMm, boolean[][] coberturaSolida) {
        this.filas = filas;
        this.columnas = columnas;
        this.anchoTotalMm = anchoTotalMm;
        this.altoTotalMm = altoTotalMm;
        this.grosorMm = grosorMm;
        this.coberturaSolida = coberturaSolida;
    }

    public int getFilas() { return filas; }
    public int getColumnas() { return columnas; }
    public double getAnchoTotalMm() { return anchoTotalMm; }
    public double getAltoTotalMm() { return altoTotalMm; }
    public double getGrosorMm() { return grosorMm; }
    public boolean[][] getCoberturaSolida() { return coberturaSolida; }

    public String renderizarPlano() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("BASE INFERIOR SÓLIDA (%.2f mm x %.2f mm | Grosor: %.1f mm)\n",
                anchoTotalMm, altoTotalMm, grosorMm));
        for (int f = 0; f < filas; f++) {
            for (int c = 0; c < columnas; c++) {
                sb.append(coberturaSolida[f][c] ? "[#]" : " . ");
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}