package nexo.micelio;

/** El Maestro hecho esporas: viajar más rápido, pasar por rendijas y meterse en un cuerpo prestado. Un paso son veinte por segundo. */
public final class Espora {
    public static final int ENTERO = 0, SUELTO = 1, DENTRO = 2;
    public static final float ENTRAR = 20, POR_SEGUNDO = 8, RAPIDEZ = 11.2f, SUBE = 3.5f, MOJADO = .4f;
    /** Pasos: máximo suelto, dentro de un cuerpo, y espera para volver a hacerlo. */
    public static final int SUELTO_MAX = 160, DENTRO_MAX = 400, ESPERA = 200;
    private int modo = ENTERO, van, espera;

    public int modo() {
        return modo;
    }

    public int espera() {
        return espera;
    }

    /** Devuelve la Brasa que gasta, o -1 si no se puede. No se puede cargando a otro, montado ni bajo el agua. */
    public float suelta(float brasa, boolean libre) {
        if (modo != ENTERO || espera > 0 || !libre || brasa < ENTRAR) return -1;
        modo = SUELTO;
        van = 0;
        return ENTRAR;
    }

    /** Entra solo en lo que ya es suyo por un rato: un cuerpo armado o un Tomado, y gasta uno de los dos prestados. */
    public boolean entra(boolean prestado) {
        if (modo != SUELTO || !prestado) return false;
        modo = DENTRO;
        van = 0;
        return true;
    }

    /** Un paso. Devuelve la Brasa que gasta. Si se acaba el tiempo o la Brasa, vuelve solo, siempre en un lugar donde quepa. */
    public float paso(float brasa, boolean anfitrionVivo) {
        if (espera > 0) espera--;
        if (modo == ENTERO) return 0;
        van++;
        if (modo == DENTRO) {
            if (!anfitrionVivo || van >= DENTRO_MAX) vuelve();
            return 0;
        }
        float g = POR_SEGUNDO / 20;
        if (brasa < g || van >= SUELTO_MAX) {
            vuelve();
            return 0;
        }
        return g;
    }

    public void vuelve() {
        if (modo == ENTERO) return;
        modo = ENTERO;
        van = 0;
        espera = ESPERA;
    }

    /** Bloques por segundo. Mojado cae y avanza poco; el fuego lo devuelve a su cuerpo con el doble de daño: eso lo hace el juego. */
    public static float rapidez(boolean llueve) {
        return llueve ? RAPIDEZ * MOJADO : RAPIDEZ;
    }
}
