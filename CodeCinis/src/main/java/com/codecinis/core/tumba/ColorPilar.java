package com.codecinis.core.tumba;

/** Colores de la gema. El orden es el de {@code Pillar} y no se cambia: es el que ya está guardado en los mundos. */
public final class ColorPilar {
    /** Alquimia, Vigilia, Sombras, Corrupción, Virtud, Oficio, Temple. Sombras va en gris azulado: el violeta es solo de lo necro. */
    static final int[] PILAR = {0xE8862E, 0xBFE6F5, 0x5F7389, 0xA02C44, 0xF2C14E, 0x8FD06A, 0xC0563A};
    public static final int NECRO = 0x9B5DE0;
    public static final int SIN_CLASE = 0xE8862E;
    /** Canto de la placa cuando no hubo clase anterior. */
    public static final int CANTO = 0x4A4E56;

    private ColorPilar() {
    }

    public static int de(int pilar) {
        return pilar >= 0 && pilar < PILAR.length ? PILAR[pilar] : SIN_CLASE;
    }

    /** Para una mezcla que no está en la lista: el pilar que ella trae de más, y si no, el primero que haya. */
    public static int deMascara(int pilares) {
        return pilares == 0 ? SIN_CLASE : de(31 - Integer.numberOfLeadingZeros(pilares));
    }
}
