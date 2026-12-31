package com.codecinis.client.herreria;

import com.codecinis.core.herreria.Hoja;

/** Los colores de los tres metales del Fogón, en el orden de la herrería: hierro, cobre y oro. Sirven para la pantalla y para el arma. */
public final class Metales {
    private static final int[] CLARO = {0xD8DCE0, 0xE58B5C, 0xFDE35A}, MEDIO = {0xA9ADB4, 0xC56E44, 0xE9B93C}, OSCURO = {0x6E727A, 0x8A4A2C, 0xB07E22};
    /** El ámbar de forjar, y el oscuro del metal al rojo que no lleva luz. */
    private static final int AMBAR = 0xFF9632, AMBAR_CLARO = 0xFFC46A, BRASA = 0x6A2410;

    private Metales() { }

    /** El grano ya frío: el borde oscuro y un brillo a la izquierda. RGB. */
    public static int frio(Hoja h, int[] metal, int x, int y) {
        int m = metal[h.parte(x, y)];
        if (!h.hay(x - 1, y) || !h.hay(x + 1, y) || !h.hay(x, y - 1) || !h.hay(x, y + 1)) return OSCURO[m];
        // Un filo de luz junto al borde izquierdo; el resto, parejo.
        return !h.hay(x - 2, y) ? CLARO[m] : MEDIO[m];
    }

    /**
     * El grano al rojo: es materia viva. La base es oscura y cerca de un tercio de los granos lleva la luz ámbar de forjar, que
     * corre hacia abajo como un líquido.
     */
    public static int alRojo(Hoja h, int[] metal, int x, int y, int ticks) {
        // Cada grano tiene su turno: el dibujo baja con el tiempo y no forma rayas.
        int n = x * 374761393 + (y - ticks / 3) * 668265263;
        n = (n ^ n >>> 13) * 1274126177;
        n ^= n >>> 16;
        if (Math.floorMod(n, 3) == 0) return (n >>> 8 & 3) == 0 ? AMBAR_CLARO : AMBAR;
        int m = OSCURO[metal[h.parte(x, y)]];
        return mezcla(BRASA, m, .25F);
    }

    public static int claro(int metal) { return CLARO[metal]; }

    public static int mezcla(int a, int b, float t) {
        int r = 0;
        for (int s = 16; s >= 0; s -= 8) r |= Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t) << s;
        return r;
    }
}
