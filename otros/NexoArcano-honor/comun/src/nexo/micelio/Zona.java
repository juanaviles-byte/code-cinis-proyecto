package nexo.micelio;

/** Los mantos: un lugar cubierto de esporas por un rato. Los pagan con Brasa. */
public final class Zona {
    public static final int PUDRE = 0, SANA = 1, AVIVA = 2, FRENA = 3, ABONA = 4;
    public static final String[] TIPO = {"pudre", "sana", "aviva", "frena", "abona"};
    public static final int[] COLOR = {0xE8323C, 0x46E16E, 0xFF9632, 0x78D2FF, 0x46E16E}, BRASA = {25, 30, 25, 20, 25}, SEGUNDOS = {10, 8, 10, 8, 6};
    /** Daño o cura por segundo; aumento del daño; freno; pulsos de abono. */
    public static final float[] FUERZA = {.8f, .5f, .2f, .35f, 3};
    public static final int PLANTAS = 12, GRANOS = 140;
    public static final float RADIO = 4;

    private Zona() {
    }

    /** Un manto a la vez; dos si algún esbirro es Anciano. */
    public static int cuantas(boolean hayAnciano) {
        return hayAnciano ? 2 : 1;
    }

    /** Pulsos de crecimiento por planta: uno solo con esporas, tres si se gasta algo podrido o abono. */
    public static int pulsos(boolean conAbono) {
        return conAbono ? (int) FUERZA[ABONA] : 1;
    }

    /** A los jefes les hace la mitad; la lluvia agranda y acorta. */
    public static float radio(boolean llueve) {
        return llueve ? RADIO * 1.25f : RADIO;
    }

    public static float dura(int tipo, boolean llueve) {
        return SEGUNDOS[tipo] * (llueve ? .7f : 1);
    }
}
