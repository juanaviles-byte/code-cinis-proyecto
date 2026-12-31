package nexo.micelio;

/** Los plantados cuidan las plantaciones que el jugador marcó dentro del territorio: cosechan, replantan y guardan en la despensa. */
public final class Huerto {
    /** Por etapa del vivero: plantas que pueden cuidar y los que trabajan a la vez. Los que trabajan cuentan entre los que pueden estar de pie. */
    public static final int[] PLANTAS = {32, 64, 96, 128}, TRABAJAN = {1, 1, 2, 3};
    /** Segundos por planta, y una de cada cuántas se comen. */
    public static final int SEGUNDOS = 8, SE_COMEN = 8;
    public static final int ESPERA = 0, COSECHA = 1, REPLANTA = 2;

    private Huerto() {
    }

    /** Segundos entre una planta y otra para uno solo. La costumbre de plantar y una hoz quitan un quinto cada una. */
    public static float cada(boolean costumbrePlantar, boolean herramienta) {
        return SEGUNDOS * (costumbrePlantar ? .8f : 1) * (herramienta ? .8f : 1);
    }

    /** Cuántos trabajan ahora: ninguno si el jugador lo apagó, si hay enemigos o si la despensa está llena. */
    public static int trabajan(int etapa, int plantadosBien, boolean encendido, boolean enemigos, boolean despensaConLugar) {
        return !encendido || enemigos || !despensaConLugar ? 0 : Math.min(TRABAJAN[etapa], plantadosBien);
    }

    /** Qué hacer con una planta. Madura, se cosecha solo si después se puede replantar o si rebrota sola. Vacía, se replanta si hay semilla. */
    public static int hace(boolean madura, boolean vacia, boolean rebrota, boolean daSemilla, boolean semillaEnDespensa) {
        if (madura) return rebrota || daSemilla || semillaEnDespensa ? COSECHA : ESPERA;
        return vacia && semillaEnDespensa ? REPLANTA : ESPERA;
    }

    /** De lo cosechado, lo que llega a la despensa. {@code van} es la cuenta de todo lo cosechado antes: así se reparte parejo. */
    public static int paraTi(long van, int cosechadas) {
        return cosechadas - (int) ((van + cosechadas) / SE_COMEN - van / SE_COMEN);
    }
}
