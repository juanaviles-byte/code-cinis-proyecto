package com.codecinis.client.xp;

/**
 * Las cuentas de la barra de experiencia, sin pantalla ni juego: se pueden probar solas. La barra no decide nada: solo
 * muestra la experiencia que el juego ya tiene.
 */
public final class XpMath {
    /** El dibujo lleno mide 180 por 6; cada columna es un paso de la barra. */
    public static final int COLUMNS = 180;
    public static final int ROWS = 6;
    /** Cuántos granos caen a la vez, como máximo. Sobre eso, cada grano vale por varios. */
    public static final int MAX_GRAINS = 60;
    /** A los tres segundos sin ganar ni perder experiencia se queda quieta. */
    public static final int REST_TICKS = 60;
    /** El gesto al subir de nivel dura un segundo y medio. */
    public static final int GESTURE_TICKS = 30;
    /** El fondo vacío del marco, y el contraste que el frente debe tener con él. */
    public static final int EMPTY = 0x111114;
    public static final double FRONT_CONTRAST = 5;

    private XpMath() {
    }

    /**
     * Cuántas columnas del dibujo se destapan con ese avance hacia el nivel siguiente, de 0 a 1. Es la misma cuenta de la
     * barra de Minecraft (que usa 183 para sus 182 píxeles): llena solo cuando de verdad falta menos de una columna.
     */
    public static int columns(float progress) {
        if (!(progress > 0)) {
            return 0;
        }
        return Math.min(COLUMNS, (int) (progress * (COLUMNS + 1)));
    }

    /** Por cuántas celdas vale cada grano para que esas celdas lleguen con sesenta granos o menos. */
    public static int grainValue(int cells) {
        return Math.max(1, (cells + MAX_GRAINS - 1) / MAX_GRAINS);
    }

    /** Luz de un color rrggbb, de 0 a 1, como la mide la regla de contraste. */
    public static double light(int rgb) {
        return 0.2126 * channel(rgb >> 16 & 0xFF) + 0.7152 * channel(rgb >> 8 & 0xFF) + 0.0722 * channel(rgb & 0xFF);
    }

    private static double channel(int value) {
        double v = value / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    /** Contraste entre dos colores, de 1 a 21. */
    public static double contrast(int a, int b) {
        double la = light(a);
        double lb = light(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    /** Si ese color se pierde contra el fondo vacío: entonces el último borde de la materia se aclara. */
    public static boolean dark(int rgb) {
        return contrast(rgb, EMPTY) < FRONT_CONTRAST;
    }
}
