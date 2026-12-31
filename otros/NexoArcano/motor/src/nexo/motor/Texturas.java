package nexo.motor;

/**
 * Materiales pintados por código al abrir la app: no ocupan espacio en el APK.
 * Cada uno entrega color con aspereza (RGBA) y relieve (mapa de normales).
 * El tono cambia por cuadritos, para que lo realista conserve el pulso de Minecraft.
 */
public final class Texturas {
    public static final int MADERA = 0, CUERO = 1, METAL = 2, CANTO = 3, TELA = 4, PERGAMINO = 5, LISO = 6, BRASA = 7, BLOQUE = 8, CUANTAS = 9;
    public static final int LADO = 512;
    public final byte[] color = new byte[LADO * LADO * 4], relieve = new byte[LADO * LADO * 4];
    private final float[] alto = new float[LADO * LADO];

    public static Texturas crear(int cual) {
        Texturas t = new Texturas();
        for (int y = 0; y < LADO; y++) for (int x = 0; x < LADO; x++) t.pinta(cual, x, y);
        t.tallar(cual == MADERA ? 1.5f : cual == CUERO ? .55f : cual == CANTO ? 2.2f : cual == TELA ? 1.6f : .7f);
        return t;
    }

    private static float r(float x, float y, int vx, int vy, int s) { return Mate.ruido(x / LADO * vx, y / LADO * vy, vx, vy, s); }

    /** Distancias a los dos centros más cercanos: poros del cuero y grietas del carbón. */
    private static float[] celdas(float x, float y, int lado) {
        float a = 9, b = 9, gx = x / lado, gy = y / lado; int v = LADO / lado;
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) { int ix = (int) Math.floor(gx) + i, iy = (int) Math.floor(gy) + j, mx = Math.floorMod(ix, v), my = Math.floorMod(iy, v); float dx = ix + Mate.azar(mx, my, 8 + lado) - gx, dy = iy + Mate.azar(mx, my, 9 + lado) - gy, d = (float) Math.sqrt(dx * dx + dy * dy); if (d < a) { b = a; a = d; } else if (d < b) b = d; }
        return new float[] {a, b};
    }

    private void pinta(int cual, int x, int y) {
        int cx = x / 8, cy = y / 8; // cuadrito
        float cuadro = Mate.azar(cx, cy, cual * 31 + 5) - .5f, fino = Mate.azar(x, y, cual * 17 + 3) - .5f;
        float R = 1, G = 1, B = 1, asp = .7f, h = 0;
        switch (cual) {
            case MADERA: {
                float curva = r(x, y, 2, 4, 1) * 34 + r(x, y, 5, 9, 2) * 9;
                float anillo = (float) Math.sin((y + curva) * Math.PI * 2 / LADO * 22) * .5f + .5f;
                float fibra = r(x, y, 5, 96, 3) * .6f + r(x, y, 14, 200, 4) * .4f;
                float veta = Math.max(0, r(x, y, 4, 90, 6) - .78f) * 3f;
                float largo = Mate.azar((x + (cy * 37 & 63)) / 64 & 7, cy, 77) - .5f; // cuadritos alargados, en el sentido de la tabla
                float t = .62f + .13f * anillo + .17f * (fibra - .5f) + .20f * largo + .05f * cuadro - .3f * veta;
                R = t; G = t * (.93f + .05f * anillo); B = t * (.84f + .08f * fibra); asp = .60f + .16f * fibra - .1f * anillo + veta * .2f; h = fibra * .45f + anillo * .3f - veta * 1.1f + largo * .25f; break;
            }
            case CUERO: {
                float[] c = celdas(x, y, 4); float surco = Mate.paso(0, .5f, c[1] - c[0]), uso = r(x, y, 4, 4, 12) * .7f + r(x, y, 11, 11, 13) * .3f; // poro fino, casi liso, con zonas pulidas por el uso
                float t = .84f + .16f * (uso - .5f) + .02f * surco + .035f * cuadro + .02f * fino;
                R = t; G = t * .97f; B = t * .95f; asp = .92f - .18f * uso; h = surco * .16f + uso * .3f; break;
            }
            case METAL: {
                float raya = r(x, y, 8, 200, 21) * .5f + r(x, y, 200, 8, 22) * .5f, mancha = r(x, y, 6, 6, 23), golpe = r(x, y, 22, 22, 24);
                float t = .8f + .16f * (raya - .5f) - .24f * Mate.paso(.5f, .85f, mancha) + .1f * cuadro;
                R = t; G = t * (1 - .05f * mancha); B = t * (1 - .07f * mancha); asp = .30f + .24f * mancha + .16f * (raya - .5f); h = golpe * .9f + raya * .2f; break;
            }
            case CANTO: { // el costado de las páginas: cientos de hojas apretadas y desparejas
                float onda = r(x, y, 6, 4, 31) * 5; int hoja = (int) Math.floor((y + onda) / 5.33f); float en = (y + onda) / 5.33f - hoja;
                float tono = Mate.azar(Math.floorMod(hoja, 96), 0, 32), sombra = Mate.paso(0, .35f, en) * (1 - Mate.paso(.75f, 1, en) * .6f);
                float t = .50f + .32f * sombra + .16f * (tono - .5f) + .07f * (r(x, y, 40, 96, 33) - .5f);
                R = t * 1.02f; G = t * .93f; B = t * .75f; asp = .92f; h = sombra + tono * .5f; break;
            }
            case TELA: {
                float hilo = (float) (Math.sin(x * Math.PI / 4) * Math.sin(y * Math.PI / 4)) * .5f + .5f, uso = r(x, y, 7, 7, 41), t = .76f + .14f * (hilo - .5f) + .16f * (uso - .5f) + .1f * cuadro;
                R = G = B = t; asp = .88f; h = hilo; break;
            }
            case PERGAMINO: { // textura de una página completa: bordes tostados y manchas en cuadritos
                float u = x / (float) LADO, w = y / (float) LADO, borde = Math.min(Math.min(u, 1 - u), Math.min(w, 1 - w));
                float nube = r(x, y, 5, 5, 51) * .6f + r(x, y, 13, 13, 52) * .4f, fibra = r(x, y, 60, 128, 53);
                float tostado = (1 - Mate.paso(0, .10f, borde + (Mate.azar(x / 7, y / 7, 54) - .5f) * .022f + (nube - .5f) * .05f)) * .24f;
                float t = .985f - .07f * (nube - .4f) - .035f * (fibra - .5f) + .01f * cuadro;
                R = t * (1.02f - tostado * .4f); G = t * (.965f - tostado * .66f); B = t * (.915f - tostado * .95f); asp = .86f - .1f * nube; h = fibra * .5f + nube * .8f; break;
            }
            case BRASA: { // carbón: oscuro, partido por grietas encendidas y con ceniza encima. La grieta se reconoce por su rojo.
                float onda = r(x, y, 9, 9, 61) * 9; float[] c = celdas(x + onda, y + onda * .7f, 40), d = celdas(x + onda * .5f, y, 16);
                float g = (1 - Mate.paso(.01f, .075f, c[1] - c[0])) * Mate.paso(.42f, .62f, r(x, y, 6, 6, 62)), ceniza = Mate.paso(.56f, .80f, r(x, y, 7, 7, 63) * .7f + r(x, y, 60, 60, 64) * .3f) * (1 - g) * .7f, filo = Mate.paso(.10f, .30f, d[1] - d[0]);
                float t = .040f + .05f * r(x, y, 40, 40, 65) + .02f * cuadro; R = Mate.mezcla(Mate.mezcla(t, .46f, ceniza), 1, g); G = Mate.mezcla(Mate.mezcla(t * .92f, .43f, ceniza), .34f, g); B = Mate.mezcla(Mate.mezcla(t * .92f, .40f, ceniza), .05f, g); asp = .62f + .3f * ceniza; h = -g * 1.2f + r(x, y, 30, 30, 66) * .5f + filo * .5f; break;
            }
            case BLOQUE: { // cada 64 puntos es la cara de un bloque: cuadritos parejos y un canto apenas más oscuro
                int bx = cx & 7, by = cy & 7; float canto = bx == 0 || by == 0 || bx == 7 || by == 7 ? .10f : 0, t = .90f + .20f * cuadro + .03f * fino - canto; R = G = B = t; asp = .86f; h = .5f * cuadro - canto; break;
            }
            default: R = G = B = .94f + .06f * cuadro; asp = .6f; h = .1f * cuadro;
        }
        int i = (y * LADO + x) * 4;
        color[i] = b(R); color[i + 1] = b(G); color[i + 2] = b(B); color[i + 3] = b(asp); alto[y * LADO + x] = h;
    }

    private void tallar(float fuerza) {
        for (int y = 0; y < LADO; y++) for (int x = 0; x < LADO; x++) {
            float dx = alto[y * LADO + (x + LADO - 1) % LADO] - alto[y * LADO + (x + 1) % LADO], dy = alto[(y + LADO - 1) % LADO * LADO + x] - alto[(y + 1) % LADO * LADO + x];
            float[] n = Mate.unitario(dx * fuerza, dy * fuerza, 1); int i = (y * LADO + x) * 4;
            relieve[i] = b(n[0] * .5f + .5f); relieve[i + 1] = b(n[1] * .5f + .5f); relieve[i + 2] = b(n[2] * .5f + .5f); relieve[i + 3] = (byte) 255;
        }
    }
    private static byte b(float x) { return (byte) Math.round(Mate.topar(x, 0, 1) * 255); }
}
