package nexo.bloques;

/**
 * El cielo de afuera. Sigue la hora y el clima del juego; mientras no haya enlace, usa datos de ejemplo que se eligen en Hoy.
 * Aquí solo se sabe qué hora es y qué colores tocan: lo pintan «cielo.frag» en las ventanas y «Dia» en la maqueta.
 */
final class Cielo {
    static final String[] HORAS = {"Amanecer", "Día", "Tarde", "Noche", "Avanza sola"}, CLIMAS = {"Despejado", "Lluvia", "Tormenta"}; static final String[] MUNDOS = {"Superficie", "Nether", "End"}; static final int NETHER = 1, END = 2, SOL = 0, LLUVIA = 1, TORMENTA = 2, DIA = 24000;
    private static final float[] EJEMPLO = {150, 5000, 11900, 17500};
    /** Hora del juego (0 amanece, 6000 es mediodía, 12000 atardece, 18000 es medianoche), color de arriba, color del horizonte, luz que entra y estrellas. */
    private static final float[][] CUADROS = {
        {0, .36f, .46f, .74f, 1, .68f, .46f, .92f, .72f, .58f, .1f}, {1400, .44f, .64f, .94f, .76f, .87f, 1, 1, .95f, .87f, 0}, {6000, .40f, .62f, 1, .74f, .86f, 1, 1, 1, 1, 0}, {10400, .44f, .60f, .92f, .82f, .86f, .96f, 1, .94f, .84f, 0},
        {12000, .30f, .32f, .60f, 1, .54f, .28f, .90f, .60f, .44f, .1f}, {13100, .12f, .13f, .30f, .52f, .28f, .36f, .42f, .34f, .46f, .5f}, {14400, .03f, .05f, .13f, .10f, .13f, .26f, .20f, .25f, .42f, 1}, {21600, .03f, .05f, .13f, .10f, .13f, .26f, .20f, .25f, .42f, 1}, {23000, .16f, .20f, .42f, .58f, .36f, .42f, .46f, .42f, .56f, .5f}, {24000, .36f, .46f, .74f, 1, .68f, .46f, .92f, .72f, .58f, .1f}};
    /** Lo que dijo el juego, o el ejemplo. */ float hora = EJEMPLO[1]; int clima, mundo; /** Aquí siempre hay tormenta, en cualquier lugar y a cualquier hora. */ private final boolean siempre; /** Cuánto se ve ya del Nether y del End: se pasa de a poco. */ final float[] otro = new float[2]; boolean delJuego; private boolean corre; /** El mundo tiene la hora detenida. */ boolean detenido;
    /** Lo que se ve: llega de a poco a lo que manda el juego. */ float vista = EJEMPLO[1], nublado, truena, estrellas, rayo; final float[] alto = new float[3], bajo = new float[3], luz = new float[3], /** Dónde van el sol y la luna: a la derecha amanece y a la izquierda se pone. */ astros = new float[4];
    /** Cambia solo cuando el cielo se ve distinto. */ int firma; /** Dónde cae el rayo. */ float donde; private int cuenta, falta = 90; private final java.util.Random r = new java.util.Random(9);
    Cielo(boolean siempre) { this.siempre = siempre; if (siempre) { clima = TORMENTA; nublado = truena = 1; } pinta(); }

    /** El ejemplo que se eligió en Hoy. */
    void ejemplo(int h, int c, int m) { if (delJuego) return; corre = h >= EJEMPLO.length; if (!corre) hora = EJEMPLO[Math.max(0, h)]; clima = siempre ? TORMENTA : c; mundo = siempre ? 0 : m; cuenta = 39; }
    /** Lo que manda el juego. */
    void juego(int h, int c, int m) { delJuego = true; corre = false; hora = Math.floorMod(h, DIA); clima = siempre ? TORMENTA : Math.max(0, Math.min(2, c)); mundo = siempre ? 0 : Math.max(0, Math.min(2, m)); cuenta = 39; }
    boolean noche() { return mundo == 0 && vista > 13000 && vista < 23000; } boolean llueve() { return mundo == 0 && clima != SOL; } /** Entra sol: de día y despejado. */ boolean sol() { return mundo == 0 && !noche() && nublado < .4f; }
    /** De 0 a 1: qué tan de noche es. */ float oscuro() { return Math.max(estrellas, .3f * otro[0] + .7f * otro[1]); }
    String cuando() { return mundo != 0 ? "Estás en el " + MUNDOS[mundo] + "." : vista < 1200 || vista >= 23000 ? "Está amaneciendo" : vista < 11000 ? "Es de día" : vista < 13000 ? "Atardece" : "Es de noche"; }
    String tiempo() { return mundo != 0 ? "" : clima == SOL ? "y está despejado." : clima == LLUVIA ? "y llueve." : "y hay tormenta."; }

    /** Un paso de juego. Si el lugar está quieto, el cielo se actualiza cada dos segundos en vez de veinte veces por segundo. */
    void paso(boolean vivo) {
        cuenta++; if (corre) hora = (hora + 10) % DIA; else if (delJuego && !detenido) hora = (hora + 1) % DIA; if (!vivo && cuenta % 40 != 0) { if (rayo > 0) { rayo = 0; pinta(); } return; } float k = vivo ? .07f : 1, d = hora - vista; if (d > DIA / 2) d -= DIA; if (d < -DIA / 2) d += DIA; vista = Math.abs(d) < 40 || !vivo ? hora : (vista + d * k + DIA) % DIA;
        nublado = llega(nublado, llueve() ? 1 : 0, k); truena = llega(truena, mundo == 0 && clima == TORMENTA ? 1 : 0, k); for (int i = 0; i < 2; i++) otro[i] = llega(otro[i], mundo == i + 1 ? 1 : 0, k); rayo = rayo < .04f ? 0 : rayo * .78f; if (vivo && mundo == 0 && clima == TORMENTA && --falta <= 0) { falta = 170 + r.nextInt(160); rayo = 1; donde = -.12f + .5f * r.nextFloat(); } pinta();
    }
    private static float llega(float a, float b, float k) { float v = a + (b - a) * k; return Math.abs(b - v) < .01f ? b : v; }
    /** Nether y End: arriba, horizonte y luz que entra. No tienen hora ni clima. */ private static final float[][] OTROS = {{.20f, .05f, .045f, .52f, .15f, .07f, .94f, .56f, .42f}, {.05f, .032f, .085f, .10f, .07f, .15f, .50f, .44f, .62f}};
    private void pinta() {
        int i = 1; while (CUADROS[i][0] < vista) i++; float[] a = CUADROS[i - 1], b = CUADROS[i]; float t = (vista - a[0]) / (b[0] - a[0]); float[] v = new float[11]; for (int k = 1; k < 11; k++) v[k] = a[k] + (b[k] - a[k]) * t; float claro = Math.max(v[7], v[9]), gris = 1 - .45f * truena;
        for (int k = 0; k < 3; k++) { float g = claro * gris; alto[k] = v[1 + k] + ((.30f + .03f * k) * g - v[1 + k]) * nublado * .92f; bajo[k] = v[4 + k] + ((.50f + .03f * k) * g - v[4 + k]) * nublado * .9f; luz[k] = v[7 + k] + (claro * (.62f + .03f * k) * gris - v[7 + k]) * nublado; } for (int o = 0; o < 2; o++) if (otro[o] > 0) for (int k = 0; k < 3; k++) { alto[k] += (OTROS[o][k] - alto[k]) * otro[o]; bajo[k] += (OTROS[o][3 + k] - bajo[k]) * otro[o]; luz[k] += (OTROS[o][6 + k] - luz[k]) * otro[o]; } estrellas = v[10] * (1 - nublado) * Math.max(0, 1 - otro[0] - otro[1]);
        double g = vista / DIA * 2 * Math.PI; for (int k = 0; k < 2; k++) { astros[k * 2] = .2f + .12f * (float) Math.cos(g + k * Math.PI); astros[k * 2 + 1] = .1f + .62f * (float) Math.sin(g + k * Math.PI); }
        if (otro[0] == 1 || otro[1] == 1) java.util.Arrays.fill(astros, 9); int f = 7; for (float[] q : new float[][] {alto, bajo, luz, astros}) for (float x : q) f = f * 31 + Math.round(x * 160); firma = (f * 31 + Math.round(estrellas * 40)) * 31 + Math.round(rayo * 20) + Math.round(nublado * 50) * 977 + Math.round(otro[0] * 40) * 7919 + Math.round(otro[1] * 40) * 104729;
    }
    static int argb(float[] c, float l) { int v = 0xff000000; for (int k = 0; k < 3; k++) v |= Math.max(0, Math.min(255, Math.round(c[k] * l * 255))) << 16 - 8 * k; return v; }
}
