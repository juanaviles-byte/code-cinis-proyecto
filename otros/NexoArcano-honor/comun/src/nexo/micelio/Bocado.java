package nexo.micelio;

/** Los bocados: honguitos chicos que sueltan los esbirros. Se comen o se regalan. */
public final class Bocado {
    /** En el orden de los doce hongos del mundo. */
    public static final String[] HONGO = {"risueno", "del_reves", "eco", "gigante", "manso", "farol", "altura", "marea", "raiz", "rescoldo", "tormenta", "luna"};
    /** Efecto de Minecraft; «brasa» y «limpia» son nuestros. */
    public static final String[] EFECTO = {"speed", "slow_falling", "invisibility", "strength", "regeneration", "night_vision", "jump_boost", "water_breathing", "haste", "fire_resistance", "brasa", "limpia"};
    /** La mitad de lo que dura la poción, o menos. */
    public static final int[] SEGUNDOS = {90, 45, 30, 45, 10, 180, 90, 180, 90, 60, 60, 0};
    public static final int GUARDA = 3, HAMBRE = 1, A_LA_VEZ = 2, EMPACHO = 20;

    private Bocado() {
    }

    /** Uno al día si está bien cuidado y no es Brote. Se detiene al juntar tres. */
    public static int suelta(int etapa, boolean bienCuidado, int tiene) {
        return etapa > Ramas.BROTE && bienCuidado && tiene < GUARDA ? 1 : 0;
    }

    /** Qué pasa al comer otro. Falso: empacho, no hace efecto y da hambre por veinte segundos. Repetir el mismo solo lo renueva. */
    public static boolean cabe(int hongo, int... activos) {
        int n = 0;
        for (int a : activos) {
            if (a == hongo) return true;
            n++;
        }
        return n < A_LA_VEZ;
    }
}
