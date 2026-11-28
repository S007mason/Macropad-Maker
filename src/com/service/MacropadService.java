package com.service;

import com.enums.Rotacion;
import com.enums.TipoCelda;
import com.model.BaseMacropad;
import com.model.Macropad;
import com.model.MallaMacropad;

public class MacropadService {

    private static final double GROSOR_BASE_ESTANDAR_MM = 2.0;

    /**
     * Genera un Macropad completo (con su base inferior sólida y su malla superior perforada)
     * en función del número total de huecos/módulos indicados.
     *
     * @param numeroHuecos    Cantidad total de módulos del teclado (mínimo 2: 1 tecla + 1 enchufe MCU).
     * @param rotacionEnchufe Orientación del conector USB del microcontrolador (0°, 90°, 180°, 270°).
     * @return Instancia de Macropad con base y malla generadas.
     */
    public Macropad generarMacropadPorHuecos(int numeroHuecos, Rotacion rotacionEnchufe) {
        if (numeroHuecos < 2) {
            throw new IllegalArgumentException(
                "El macropad necesita al menos 2 huecos (1 para tecla y 1 para el microcontrolador/enchufe)."
            );
        }

        // 1. Calcular distribución óptima de filas y columnas según el número de huecos
        int columnas = (int) Math.ceil(Math.sqrt(numeroHuecos));
        int filas = (int) Math.ceil((double) numeroHuecos / columnas);

        // Posición por defecto del microcontrolador/enchufe: fila superior, columna central
        int mcuFila = 0;
        int mcuColumna = columnas / 2;

        return generarMacropadPersonalizado(
            "Macropad-" + numeroHuecos + "u",
            numeroHuecos,
            filas,
            columnas,
            mcuFila,
            mcuColumna,
            rotacionEnchufe
        );
    }

    /**
     * Genera la base y la malla permitiendo especificar también la celda exacta del enchufe MCU.
     */
    public Macropad generarMacropadPersonalizado(String nombre, int numeroHuecos,
                                                 int filas, int columnas,
                                                 int mcuFila, int mcuColumna,
                                                 Rotacion rotacionEnchufe) {
        boolean[][] coberturaBase = new boolean[filas][columnas];
        TipoCelda[][] matrizMalla = new TipoCelda[filas][columnas];

        // Inicializar matriz vacía
        for (int f = 0; f < filas; f++) {
            for (int c = 0; c < columnas; c++) {
                coberturaBase[f][c] = false;
                matrizMalla[f][c] = TipoCelda.VACIO;
            }
        }

        // 2. Rellenar los huecos activos formando una estructura continua
        int modulosAsignados = 0;
        for (int f = 0; f < filas; f++) {
            for (int c = 0; c < columnas; c++) {
                if (modulosAsignados < numeroHuecos) {
                    coberturaBase[f][c] = true; // La base cubre toda la silueta por debajo
                    matrizMalla[f][c] = TipoCelda.HUECO_TECLA; // La malla lleva hueco de tecla
                    modulosAsignados++;
                }
            }
        }

        // Asegurar que la celda del microcontrolador esté dentro de un módulo activo
        if (!coberturaBase[mcuFila][mcuColumna]) {
            mcuFila = 0;
            mcuColumna = 0;
        }

        // 3. Reservar en la malla el hueco específico para el microcontrolador y su enchufe
        matrizMalla[mcuFila][mcuColumna] = TipoCelda.HUECO_ENCHUFE_MCU;

        double anchoTotalMm = columnas * Macropad.PASO_MODULO_MM;
        double altoTotalMm = filas * Macropad.PASO_MODULO_MM;

        // 4. Construir la BASE (tapa inferior cerrada) y la MALLA (placa superior con huecos)
        BaseMacropad base = new BaseMacropad(
            filas,
            columnas,
            anchoTotalMm,
            altoTotalMm,
            GROSOR_BASE_ESTANDAR_MM,
            coberturaBase
        );

        int huecosTeclaReales = numeroHuecos - 1;
        MallaMacropad malla = new MallaMacropad(
            filas,
            columnas,
            huecosTeclaReales,
            mcuFila,
            mcuColumna,
            rotacionEnchufe,
            matrizMalla
        );

        return new Macropad(
            nombre,
            numeroHuecos,
            filas,
            columnas,
            mcuFila,
            mcuColumna,
            rotacionEnchufe,
            base,
            malla
        );
    }
}