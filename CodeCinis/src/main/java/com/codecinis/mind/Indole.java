package com.codecinis.mind;

import com.codecinis.core.Axis;
import com.codecinis.core.data.LinesDef.Age;
import com.codecinis.core.data.LinesDef.Nature;
import org.jetbrains.annotations.Nullable;

/**
 * En quién se convierte el libro y cómo trata a su portador. La índole sale de los seis ejes: hay una dominante y otra
 * que asoma. Para cambiar de dominante, la nueva debe superar a la actual por {@value #VENTAJA} puntos y debe haber
 * pasado al menos un día de juego desde el último cambio. La edad sale del rango y no retrocede.
 *
 * <p>Los pesos de cada índole están decididos sin la persona, a partir de la tabla «qué la despierta» del manifiesto.
 * La Melancólica nace de pérdidas y despedidas, que todavía no se perciben: por ahora ningún eje la despierta.
 */
public final class Indole {
    public static final int VENTAJA = 15;
    /** Por índole, cuánto pesa cada eje, en el orden de {@link Axis}: compasión, valor, palabra, curiosidad, ambición, naturaleza. */
    private static final int[][] PESOS = {
            {1, 0, 1, 0, 0, 0},    // Guía: perdonar, proteger, cumplir
            {0, 1, 0, 0, 0, 0},    // Bufón: arriesgarse y salir vivo
            {0, 0, 0, 1, 0, 0},    // Erudito: explorar y observar
            {-1, 0, 2, 0, 0, 0},   // Severo: disciplina y justicia
            {0, 0, 0, 0, 1, 0},    // Tentador: deuda y ambición
            {0, 0, 0, 0, 0, 1},    // Salvaje: vivir con animales y monte
            {0, 0, 0, 0, 0, 0},    // Melancólico: pérdidas y despedidas (sin eje todavía)
            {-1, 0, -1, 0, 0, 0},  // Temeroso: crueldad y traición
    };

    private Indole() {
    }

    /** De −100 a 100: cuánto se parece el libro a esa índole. */
    public static int puntaje(Nature nature, int[] axes) {
        int[] pesos = PESOS[nature.ordinal()];
        int suma = 0;
        int total = 0;
        for (int i = 0; i < pesos.length; i++) {
            suma += pesos[i] * axes[i];
            total += Math.abs(pesos[i]);
        }
        return total == 0 ? 0 : suma / total;
    }

    /** La dominante después de mirar los ejes: la misma, salvo que otra la supere con ventaja y haya pasado un día. */
    public static Nature dominante(int[] axes, Nature actual, int hoy, int diaDelUltimoCambio) {
        if (hoy <= diaDelUltimoCambio) {
            return actual;
        }
        Nature mejor = actual;
        int limite = puntaje(actual, axes) + VENTAJA;
        for (Nature nature : Nature.values()) {
            int puntos = puntaje(nature, axes);
            if (puntos > 0 && puntos >= limite && (mejor == actual || puntos > puntaje(mejor, axes))) {
                mejor = nature;
            }
        }
        return mejor;
    }

    /** La otra que asoma: la segunda con más puntaje, si tiene alguno. Nulo si ninguna asoma. */
    @Nullable
    public static Nature queAsoma(int[] axes, Nature dominante) {
        Nature segunda = null;
        for (Nature nature : Nature.values()) {
            if (nature != dominante && puntaje(nature, axes) > 0
                    && (segunda == null || puntaje(nature, axes) > puntaje(segunda, axes))) {
                segunda = nature;
            }
        }
        return segunda;
    }

    /** Mentor en Ascua, Compañero en Llama, Cómico en Fragua, Confidente en Corona e Igual en Ceniza Eterna. */
    public static Age edad(int rango) {
        return Age.values()[Math.max(0, Math.min(Age.values().length - 1, rango))];
    }
}
