package com.codecinis.core.soberano;

/**
 * El libro recuerda y avisa; la máscara mira y manda. Aquí está lo que pasa entre los dos: el aviso, si se le hizo caso y
 * el Acorde. No cambia el daño de ningún hechizo. La grieta se guarda; lo demás dura lo que la pelea.
 */
public final class Vinculo {
    public static final int OYE = 60, ENTRE_AVISOS = 160, CASOS = 2, GRIETA_MAX = 100;

    /** Lo que se muestra. El orden viaja por la red. */
    public enum Momento { NADA, AVISO, ACORDE, DESOYE }

    private int grieta, casos;
    private boolean acorde, usado;
    private int peligro = -1;
    private long vence, siguiente;
    private Momento momento = Momento.NADA;
    private long muestra;

    /**
     * Hay un peligro que el jugador no ve. Devuelve verdadero si el libro lo avisa ahora.
     * @param id el que viene
     */
    public boolean avisa(int id, long ahora) {
        if (peligro >= 0 || ahora < siguiente) return false;
        peligro = id;
        vence = ahora + OYE;
        siguiente = ahora + ENTRE_AVISOS;
        muestra(Momento.AVISO, ahora, OYE);
        return true;
    }

    /** El que viene, o −1. */
    public int peligro() { return peligro; }

    /** El jugador miró hacia el aviso, o el peligro ya no está. Al segundo caso llega el Acorde, una vez por pelea. */
    public boolean caso(long ahora) {
        if (peligro < 0) return false;
        peligro = -1;
        if (!acorde && !usado && ++casos >= CASOS) {
            acorde = true;
            muestra(Momento.ACORDE, ahora, 60);
            return true;
        }
        muestra(Momento.NADA, ahora, 0);
        return false;
    }

    /** Lo hirió justo quien el libro avisó. */
    public boolean golpe(int id, long ahora) {
        if (peligro < 0 || peligro != id) return false;
        desoye(ahora);
        return true;
    }

    /** Pasa el tiempo. Si nadie miró, el libro se cierra. */
    public void pasa(long ahora) {
        if (peligro >= 0 && ahora >= vence) desoye(ahora);
        if (momento != Momento.NADA && ahora >= muestra) momento = Momento.NADA;
    }

    private void desoye(long ahora) {
        peligro = -1;
        casos = 0;
        agrieta(1);
        muestra(Momento.DESOYE, ahora, 50);
    }

    private void muestra(Momento m, long ahora, int dura) {
        momento = m;
        muestra = ahora + dura;
    }

    public Momento momento() { return momento; }
    public boolean hayAcorde() { return acorde; }

    /** Se gasta al llamar: esa vez sale toda la corte que quepa, sin espera. */
    public boolean gastaAcorde() {
        if (!acorde) return false;
        acorde = false;
        usado = true;
        return true;
    }

    public void terminaPelea() {
        casos = 0;
        usado = false;
        peligro = -1;
    }

    /** Crece y no se cierra. */
    public void agrieta(int cuanto) { grieta = Math.max(0, Math.min(GRIETA_MAX, grieta + Math.max(0, cuanto))); }
    public int grieta() { return grieta; }
    public void cargaGrieta(int valor) { grieta = Math.max(0, Math.min(GRIETA_MAX, valor)); }

    /** Tamaño que se dibuja: 0 sin grieta y de 1 a 4. */
    public static int tamano(int grieta) { return grieta <= 0 ? 0 : grieta < 20 ? 1 : grieta < 50 ? 2 : grieta < 85 ? 3 : 4; }

    /** Más hechicería, para la corte: hasta un 12 % más de daño. */
    public float fuerza() { return 1 + .03F * tamano(grieta); }
    /** Menos aguante: hasta un 12 % más de daño recibido. */
    public float quiebre() { return 1 + .03F * tamano(grieta); }
}
