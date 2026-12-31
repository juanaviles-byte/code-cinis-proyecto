package nexo.micelio;

import nexo.herreria.Hoja;
import nexo.herreria.Moldes;

/**
 * Un sello vivo sobre una pieza forjada. El Maestro pone hasta cinco esporas; desde ahí crecen hebras por los granos de la
 * pieza. Se guardan las esporas y la semilla, no el dibujo: con lo mismo sale siempre igual, en el juego y en la app.
 */
public final class Sello {
    public static final int TOPE = 5, ETAPAS = 4;
    public static final String[] HONGO = {"risueno", "del_reves", "eco", "gigante", "manso", "farol"}, ETAPA = {"punto", "hilos", "red", "flor"};
    /** Parte de la pieza que cubre en cada etapa. */
    private static final float[] CUBRE = {.05f, .13f, .23f, .32f};
    /** Usos que valen para llegar a cada etapa. Repetir con el mismo blanco no vale: eso lo cuenta quien lo use. */
    private static final int[] USOS = {0, 40, 160, 480};
    /** Sin un Maestro que lo ponga, con hongos del mundo en el caldero, no pasa de aquí. */
    public static final int SOLO = 1;

    public final int hongo, acompana, semilla;
    private final byte[] esporas;

    private Sello(int hongo, int acompana, int semilla, byte[] esporas) {
        this.hongo = hongo;
        this.acompana = acompana;
        this.semilla = semilla;
        this.esporas = esporas;
    }

    /** {@code acompana} es -1 si el hongo es puro. Cada espora son dos bytes, x e y. Nulo si algo no vale: sirve para revisar lo que llega de la red. */
    public static Sello de(Hoja pieza, int hongo, int acompana, int semilla, byte[] esporas) {
        if (pieza == null || esporas == null || esporas.length < 2 || esporas.length > TOPE * 2 || esporas.length % 2 != 0) return null;
        if (hongo < 0 || hongo >= HONGO.length || acompana < -1 || acompana >= HONGO.length || acompana == hongo) return null;
        for (int i = 0; i < esporas.length; i += 2) {
            if (!pieza.hay(esporas[i], esporas[i + 1])) return null;
            for (int j = 0; j < i; j += 2) if (esporas[i] == esporas[j] && esporas[i + 1] == esporas[j + 1]) return null;
        }
        return new Sello(hongo, acompana, semilla & 0xffff, esporas.clone());
    }

    public byte[] esporas() {
        return esporas.clone();
    }

    public static int etapa(int usos) {
        int e = 0;
        while (e < ETAPAS - 1 && usos >= USOS[e + 1]) e++;
        return e;
    }

    /**
     * Los granos con sello, en el orden en que brotan: sirve para dibujarlo creciendo. Cada etapa empieza igual que la
     * anterior. Se calcula al sellar o al cambiar de etapa, nunca por cuadro.
     */
    public int[] granos(Hoja pieza, int etapa) {
        int A = Moldes.ANCHO, meta = Math.max(esporas.length / 2, Math.round(pieza.granos() * CUBRE[Math.max(0, Math.min(ETAPAS - 1, etapa))]));
        boolean[] mio = new boolean[Moldes.N];
        int[] sale = new int[meta], borde = new int[Moldes.N * 8];
        int n = 0, b = 0;
        long z = semilla * 0x9E3779B97F4A7C15L + hongo * 31L + 7;
        for (int i = 0; i < esporas.length; i += 2) {
            int p = esporas[i + 1] * A + esporas[i];
            mio[p] = true;
            sale[n++] = p;
            b = vecinos(pieza, p, mio, borde, b);
        }
        // Hebras: se crece desde un borde al azar; primero solo donde toca un único hilo, y si ya no queda lugar, donde quepa.
        for (int vuelta = 0; vuelta < 3 && n < meta; vuelta++) {
            for (int pasos = 0; pasos < 40000 && n < meta && b > 0; pasos++) {
                z = z * 6364136223846793005L + 1442695040888963407L;
                int r = (int) ((z >>> 33) % b), k = (z >>> 60 & 3) != 0 ? Math.max(0, b - 1 - (int) ((z >>> 40) % 6)) : r, p = borde[k];
                borde[k] = borde[--b];
                if (mio[p] || junto(pieza, p, mio) > 1 + vuelta) continue;
                mio[p] = true;
                sale[n++] = p;
                b = vecinos(pieza, p, mio, borde, b);
            }
            if (n < meta) {
                b = 0;
                for (int i = 0; i < n && b < borde.length - 4; i++) b = vecinos(pieza, sale[i], mio, borde, b);
            }
        }
        return n == meta ? sale : java.util.Arrays.copyOf(sale, n);
    }

    private static int junto(Hoja h, int p, boolean[] mio) {
        int x = p % Moldes.ANCHO, y = p / Moldes.ANCHO, n = 0;
        if (h.hay(x - 1, y) && mio[p - 1]) n++;
        if (h.hay(x + 1, y) && mio[p + 1]) n++;
        if (h.hay(x, y - 1) && mio[p - Moldes.ANCHO]) n++;
        if (h.hay(x, y + 1) && mio[p + Moldes.ANCHO]) n++;
        return n;
    }

    private static int vecinos(Hoja h, int p, boolean[] mio, int[] borde, int b) {
        int x = p % Moldes.ANCHO, y = p / Moldes.ANCHO;
        if (b < borde.length - 4) {
            if (h.hay(x - 1, y) && !mio[p - 1]) borde[b++] = p - 1;
            if (h.hay(x + 1, y) && !mio[p + 1]) borde[b++] = p + 1;
            if (h.hay(x, y - 1) && !mio[p - Moldes.ANCHO]) borde[b++] = p - Moldes.ANCHO;
            if (h.hay(x, y + 1) && !mio[p + Moldes.ANCHO]) borde[b++] = p + Moldes.ANCHO;
        }
        return b;
    }

    /** Cuánto del sello cayó en cada parte de la pieza. Suman 1: poner más en una es poner menos en otra. */
    public float[] reparto(Hoja pieza, int etapa) {
        int[] g = granos(pieza, etapa);
        float[] r = new float[3];
        for (int p : g) r[Math.min(2, pieza.parte(p % Moldes.ANCHO, p / Moldes.ANCHO))] += 1f / g.length;
        return r;
    }

    /** Cada cuántos usos salta el efecto: en la parte principal salta más seguido. De 9 a 4. */
    public int cada(float[] reparto, int etapa) {
        return Math.round(9 - etapa * .8f - 2.6f * reparto[0]);
    }

    /** Segundos que dura: en la parte del medio dura más. De 1 a 4. */
    public float dura(float[] reparto, int etapa) {
        return 1 + etapa * .3f + 2 * reparto[1];
    }

    /** Lo que devuelve a quien la lleva, en Brasa por cada efecto: en la tercera parte devuelve más. De 0 a 4. */
    public float devuelve(float[] reparto, int etapa) {
        return (1 + etapa * .4f) * 1.8f * reparto[2];
    }
}
