import enums.Rotacion;
import model.Macropad;
import service.MacropadService;

public class Main {
    public static void main(String[] args) {
        MacropadService service = new MacropadService();

        // Ejemplo 1: Macropad de 9 huecos (8 teclas + 1 hueco enchufe MCU arriba a 0°)
        Macropad pad9 = service.generarMacropadPorHuecos(9, Rotacion.GRADOS_0);
        System.out.println(pad9);

        // Ejemplo 2: Macropad de 5 huecos (4 teclas + 1 hueco enchufe MCU orientado a la derecha 90°)
        Macropad pad5 = service.generarMacropadPorHuecos(5, Rotacion.GRADOS_90);
        System.out.println(pad5);
    }
}