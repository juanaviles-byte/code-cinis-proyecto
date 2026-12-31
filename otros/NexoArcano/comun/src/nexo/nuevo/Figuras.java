package nexo.nuevo;

import java.util.*;

/** Cuerpos sencillos hechos de cajas, para armarlos con granos. */
final class Figuras {
    private Figuras() { }
    /** Las seis partes de una persona, en dieciseisavos de bloque: x0, y0, z0, x1, y1, z1. Cabeza, torso, un brazo, el otro, una pierna, la otra. */
    static final float[][] PERSONA = {{-4, 24, -4, 4, 32, 4}, {-4, 12, -2, 4, 24, 2}, {-8, 12, -2, -4, 24, 2}, {4, 12, -2, 8, 24, 2}, {-4, 0, -2, 0, 12, 2}, {0, 0, -2, 4, 12, 2}}; 
    static void parte(Granos.Molde m, int i, int color, float grano) { float[] q = PERSONA[i]; m.caja(q[0], q[1] - 16, q[2], q[3], q[4] - 16, q[5], 1, color, 0, grano); }
    /** El cuero del libro sin clase. */ static final int[] CUERO = {0x2a1a14, 0x5a3226, 0x7e4a34, 0x9a7a58, 0xd8c09a};
    /** Un libro cerrado, de pie, con sus cinco colores. Sin adorno no dice de quién es. */
    static void libro(Granos.Molde m, int[] t, boolean adorno) { float g = .62f; m.grande = g; justa(m, -5.6f, -7.4f, -1.1f, 5.3f, 7.4f, 1.1f, g, 0xe8dcc0, 0, .1f); for (int s = -1; s <= 1; s += 2) { float a = s < 0 ? -1.8f : 1.1f; justa(m, -6, -8, a, 6, 8, a + .7f, g, t[1], 0, .13f); } justa(m, -6.5f, -8, -1.8f, -5.8f, 8, 1.8f, g, t[0], 0, .13f); for (int i = -1; i <= 1; i++) justa(m, -6.9f, i * 5 - .6f, -2, -5.2f, i * 5 + .6f, 2, g, t[2], 0, .13f);
        for (int x = 0; x < 2; x++) for (int y = 0; y < 2; y++) { float a = x == 0 ? -5.4f : 4, b = y == 0 ? -7.9f : 5.9f; justa(m, a, b, 1.7f, a + 1.9f, b + 1.9f, 2.2f, g, t[2], 0, .13f); } justa(m, 4.6f, -1, -2, 6.5f, 1, 2.3f, g, t[2], 0, .13f); if (!adorno) return;
        for (int i = -5; i <= 5; i++) for (int j = -7; j <= 7; j++) { float d = Math.abs(i) / 5f + Math.abs(j) / 7f; if (d > 1.02f) continue; boolean orilla = d > .78f, centro = d < .42f; if (orilla || centro) m.punto(i * g - .3f, j * g, 2.1f, 0, 0, 0, Granos.tono(centro ? t[4] : t[3], i, j, .1f), centro ? .9f : 0); } }
    /** Una caja de bloquecillos enteros, centrada en su lugar: así no quedan rendijas. */
    static void justa(Granos.Molde m, float x0, float y0, float z0, float x1, float y1, float z1, float g, int color, float luz, float grano) { float a = Math.max(1, Math.round((x1 - x0) / g)) * g / 2, b = Math.max(1, Math.round((y1 - y0) / g)) * g, c = Math.max(1, Math.round((z1 - z0) / g)) * g / 2, x = (x0 + x1) / 2, z = (z0 + z1) / 2; m.caja(x - a, y0, z - c, x + a, y0 + b, z + c, g, color, luz, grano); }
    /** Un color fijo para cada nombre: los conocidos llevan el suyo. */
    static int color(String id) { String[] q = {"zombie", "5f9a4c", "husk", "b09a6a", "drowned", "4c8f8a", "skeleton", "cfcfc4", "stray", "8fa8b0", "wither", "2c2c30", "spider", "4a3a34", "creeper", "5cb04a", "enderman", "2a1c38", "blaze", "e8a030", "piglin", "d89a86", "villager", "a8785c", "witch", "6a4a80", "slime", "78c868", "phantom", "4a5c98", "iron", "d0ccc4"}; for (int i = 0; i < q.length; i += 2) if (id.contains(q[i])) return Integer.parseInt(q[i + 1], 16); int h = id.hashCode() * 0x9E3779B1; return 0x606060 + (h >>> 8 & 0x5f5f5f); }
}
