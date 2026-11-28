package enums;

public enum TipoCelda {
    VACIO(" . "),
    HUECO_TECLA("[ ]"),
    HUECO_ENCHUFE_MCU("[U]");

    private final String simboloPlano;

    TipoCelda(String simboloPlano) {
        this.simboloPlano = simboloPlano;
    }

    public String getSimboloPlano() {
        return simboloPlano;
    }
}