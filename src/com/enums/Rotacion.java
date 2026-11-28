package enums;

public enum Rotacion {
    GRADOS_0(0, "Arriba (Norte)"),
    GRADOS_90(90, "Derecha (Este)"),
    GRADOS_180(180, "Abajo (Sur)"),
    GRADOS_270(270, "Izquierda (Oeste)");

    private final int grados;
    private final String orientacionEnchufe;

    Rotacion(int grados, String orientacionEnchufe) {
        this.grados = grados;
        this.orientacionEnchufe = orientacionEnchufe;
    }

    public int getGrados() {
        return grados;
    }

    public String getOrientacionEnchufe() {
        return orientacionEnchufe;
    }

    public static Rotacion desdeGrados(int grados) {
        int normalizado = ((grados % 360) + 360) % 360;
        for (Rotacion r : values()) {
            if (r.grados == normalizado) {
                return r;
            }
        }
        throw new IllegalArgumentException("La rotación debe ser 0, 90, 180 o 270 grados.");
    }
}