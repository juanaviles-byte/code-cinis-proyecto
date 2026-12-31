package com.codecinis.client.calidad;

/**
 * Cuanto se dibuja en cada nivel, todo en un solo lugar. Son limites de lo que este jugador ve: ninguno decide algo del juego ni le
 * llega a otro. NORMAL es lo de la 13.1. LIGERO va por debajo. Lo que manda es el gasto: libro y efectos, 0,25 ms por cuadro.
 * Se preguntan cada vez, asi cambiar de nivel en los Ajustes vale al tiro.
 */
public final class Topes {
    private Topes() { }
    private static int de(int ligero, int normal, int alto, int maximo) { return switch (Calidad.actual()) { case LIGERO -> ligero; case NORMAL -> normal; case ALTO -> alto; case MAXIMO -> maximo; }; }
    private static float de(float ligero, float normal, float alto, float maximo) { return switch (Calidad.actual()) { case LIGERO -> ligero; case NORMAL -> normal; case ALTO -> alto; case MAXIMO -> maximo; }; }

    /** Los granos sueltos que pueden existir a la vez, en cualquier nivel. */ public static final int GRANOS = 2400;
    public static int granos(boolean hd) { return hd ? de(450, 900, 1500, GRANOS) : de(150, 300, 700, 1200); }
    /** Cuantos suelta cada paso, golpe o bloque roto, frente a la cuenta escrita en cada familia. */
    public static float suelta(boolean hd) { return hd ? de(1.4F, 2.2F, 3, 4) : de(1, 1.4F, 2, 2.6F); }
    /** Desde cuantos milisegundos por cuadro nacen menos granos solos: 40 cuadros en un equipo chico, 60 en uno con tarjeta. */
    public static float justo() { return de(25F, 25F, 16.7F, 16.7F); }
    /** Hasta donde se notan los pasos de los demas, en bloques. */ public static double pasos() { return de(10, 16, 24, 32); }

    /** Las huellas que pueden existir a la vez, en cualquier nivel. */ public static final int HUELLAS = 512;
    public static int huellas() { return de(48, 96, 256, HUELLAS); }
    public static double huellasLejos() { return de(16, 24, 40, 56); }

    /** Ondas de la veta a la vez. El alcance no sube: una onda mas grande tapa lo que se mira. */
    public static int ondas() { return de(3, 6, 8, 10); }

    /** Golems y monstruos que llevan su ropa a la vez. */ public static int vestidos() { return de(6, 12, 24, 36); }
    /** Hasta donde la llevan, frente a la distancia de cada ser. */ public static float vestidosLejos() { return de(.75F, 1, 1.25F, 1.5F); }
    /** Hasta donde se ven sus detalles, en bloques. */ public static float detalle() { return de(14, 20, 32, 48); }

    /** Lo que se ve de otro jugador (placas, vetas, carga, granos) y lo que el mundo suelta, frente a su distancia de siempre. */
    public static double lejos(double normal) { return normal * de(.75F, 1, 1.5F, 2); }
    /** Lo mismo, ya al cuadrado, para comparar sin sacar raices. */ public static double lejos2(double normal) { double d = lejos(normal); return d * d; }
    /** Hasta donde se dibuja el libro que lleva un portador: mas alla mide menos que un pixel de letra. */ public static double libro() { return de(24, 48, 64, 96); }
}
