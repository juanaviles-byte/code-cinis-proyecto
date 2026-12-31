package com.codecinis.core.vivo;

/**
 * El cuerpo de un hongo, armado en cajas de pixeles enteros. La forma va una vez a la tarjeta; respirar, abrirse, inclinarse y cerrarse
 * lo hace ella con el pie, el grado (cuanto esta en la orilla del sombrero) y la semilla de cada uno.
 */
public final class Seta {
    public static final int PARDO = 0, ROJO = 1, CARMESI = 2, TORCIDO = 3, PENUMBRA = 4;
    /** Que es cada cuadrado para la tarjeta. */ public static final int TALLO = 0, SOMBRERO = 1, LAMINA = 2, ALETA = 3, HEBRA = 4, CHARCO = 5, GRIETA = 6, VENA = 7, BROTE = 8, MATA = 9;
    /** Ancho del sombrero grande, alto del tallo, grueso del tallo y capas del sombrero, de abajo hacia arriba: alto y cuanto se angosta. */
    private static final int[][] FORMA = {{10, 6, 2, 2, 0, 1, 4}, {10, 6, 2, 2, 0, 2, 4, 1, 7}, {10, 6, 2, 2, 0, 2, 4, 1, 8}, {8, 8, 2, 2, 0, 2, 3, 2, 6}, {8, 4, 2, 2, 0, 1, 3}};
    private static final float P = 1 / 16F;
    /** Los tonos que puede tomar cada especie, de vecino en vecino: ambar, musgo, verde agua, azul noche, luna, rosa, coral. Morado, ninguno: es de lo corrupto; por eso el rosa tira a salmon, que con la luna no se vuelve violeta. */
    private static final int[][] TONOS = {{0xFFB84E, 0xFFD46A, 0xA8DC5C, 0x4CE0B0, 0x62BCFF}, {0xFF7A54, 0xFF9A90, 0xF8E6DA, 0x58B0FF, 0x3CDCD0}, {0xFF5A26, 0xFF9A34, 0xFF6A5A}, {0x2EE6C8, 0x4CB4FF, 0x74F0A0}, {0xB8E84E, 0x68E8A4, 0xF0EC84, 0xD4ECFF}};
    /**
     * El color de la luz de ese hongo. Cambia por manchas de terreno de unos quince bloques: los de al lado se parecen, y al caminar se pasa
     * de una familia a otra. La especie se sigue conociendo por el sombrero.
     */
    public static int luz(int e, int x, int z) { int[] t = TONOS[e]; float v = Math.max(0, Math.min(.999F, (mancha(x / 15F + e * 31, z / 15F) - .5F) * 1.7F + .5F)) * t.length; int i = (int) v; float f = Math.max(0, (v - i - .65F) / .35F) * .5F; int a = t[i], b = t[Math.min(t.length - 1, i + 1)]; return mezcla(a, b, f); }
    /** Claro, medio o casi blanco: los tres granos de un mismo tono. */ public static int grano(int c, int cual) { return cual == 0 ? c : mezcla(c, 0xFFFFFF, cual == 1 ? .28F : .62F); }
    static int mezcla(int a, int b, float k) { int o = 0; for (int i = 0; i < 24; i += 8) o |= Math.round((a >> i & 255) * (1 - k) + (b >> i & 255) * k) << i; return o; }
    private static float mancha(float x, float z) { int i = (int) Math.floor(x), j = (int) Math.floor(z); float u = x - i, v = z - j; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); float a = Semilla.uno(Semilla.de(i, 0, j, 61)), b = Semilla.uno(Semilla.de(i + 1, 0, j, 61)), c = Semilla.uno(Semilla.de(i, 0, j + 1, 61)), d = Semilla.uno(Semilla.de(i + 1, 0, j + 1, 61)); return (a * (1 - u) + b * u) * (1 - v) + (c * (1 - u) + d * u) * v; }
    private Seta() { }

    /** Todos los de un bloque: uno grande y, segun el lugar, crias alrededor. {@code pocos}: solo el grande. Devuelve donde queda la copa. */
    public static float grupo(Hojas h, int e, int x, int y, int z, float sx, float sy, float sz, int luz, boolean pocos) {
        int s = Semilla.de(x, y, z, 11), n = pocos ? 0 : e == PENUMBRA ? 2 + Semilla.hasta(s, 3) : Semilla.hasta(s, 4); int px = 8 + Semilla.hasta(s = Semilla.otra(s), 3) - 1, pz = 8 + Semilla.hasta(s = Semilla.otra(s), 3) - 1, alto = FORMA[e][1] + Semilla.hasta(s = Semilla.otra(s), 3) - 1; if (n > 0) { px += px < 8 ? -1 : 1; pz += pz < 8 ? -1 : 1; }
        int color = luz(e, x, z); uno(h, e, 0, px, pz, alto, sx, sy, sz, luz, s & 0xFFFF, color); double gira = Semilla.uno(s = Semilla.otra(s)) * 6.283;
        for (int i = 0; i < n; i++) { s = Semilla.otra(s); int talla = Semilla.uno(s) < .55F ? 1 : 2; double a = gira + i * 6.283 / n + (Semilla.uno(Semilla.otra(s)) - .5) * .8, r = talla == 1 ? 5.4 : 5; int cx = (int) Math.round(8 + Math.cos(a) * r), cz = (int) Math.round(8 + Math.sin(a) * r), m = talla == 1 ? 3 : 2; cx = Math.max(m, Math.min(16 - m, cx)); cz = Math.max(m, Math.min(16 - m, cz)); uno(h, e, talla, cx, cz, talla == 1 ? 2 + (s & 1) : 1 + (s & 1), sx, sy, sz, luz, s & 0xFFFF, color); }
        return (alto + 2) * P;
    }
    /** Uno solo. {@code talla}: 0 grande, 1 chico, 2 recien nacido. */
    private static void uno(Hojas h, int e, int talla, int cx, int cz, int alto, float sx, float sy, float sz, int luz, int semilla, int color) {
        int[] f = FORMA[e]; int w = talla == 0 ? f[0] : talla == 1 ? 6 : 4, corte = talla == 0 ? 2 : 1, tv = e * 16, tu = talla == 0 ? 0 : 10, tw = talla == 2 ? tv + 6 : tv; float g = talla == 0 ? f[2] / 2F : .5F, y = alto; Caja c = new Caja(h, e, cx, cz, alto, sx, sy, sz, luz, semilla, color);
        // Tallo: cuatro caras. Arriba se mete en el sombrero.
        c.caras(-g, 0, -g, g, y + 1, g, TALLO, 0, 0, 17 + (semilla & 3) * 4, tv + 16 - Math.min(10, alto + 1), Math.min(10, alto + 1));
        // Laminas, por debajo; despues cada capa: canto en cruz y tapa.
        float m = w / 2F; c.plano(-m, y + .02F, -m, m, m, LAMINA, 1, tu + 32, tw, w); float yy = y; int capas = talla == 0 ? (f.length - 3) / 2 : 2;
        for (int k = 0; k < capas; k++) {
            int hk = talla == 0 ? f[3 + k * 2] : k == 0 ? talla == 1 ? 2 : 1 : 1, menos = talla == 0 ? f[4 + k * 2] : k == 0 ? 0 : talla == 1 ? 2 : 2, q = w - menos; float r = q / 2F, grado = r / m, sub = k == 0 ? corte : q > 4 ? 1 : 0, gv = k == 0 ? 1 : grado * .8F; int cv = tv + 2 * Math.min(2, k);
            // La orilla baja mas que el centro: con eso el sombrero cerrado parece campana.
            float mete = k == 0 ? 0 : 1.8F; /* cada capa se hunde en la de abajo: al doblarse la orilla no queda aire entre ellas */ c.caras(-r, yy - mete, -r + sub, r, yy + hk, r - sub, SOMBRERO, gv, gv, 16, cv, hk); if (sub > 0) c.caras(-r + sub, yy - mete, -r, r - sub, yy + hk, r, SOMBRERO, gv, gv, 19, cv, hk);
            yy += hk; c.plano(-r, yy, -r, r, r, SOMBRERO, gv, tu + menos / 2F, tw + menos / 2F, q);
        }
    }
    private record Caja(Hojas h, int e, int cx, int cz, int alto, float sx, float sy, float sz, int luz, int semilla, int color) {
        private void v(float x, float y, float z, float u, float w, int parte, float grado, int tono) { h.punta(sx + (cx + x) * P, sy + y * P, sz + (cz + z) * P, tono << 24 | color, Math.round(u * 128), Math.round(w * 128), cx * 8 << 8 | cz * 8, semilla, luz, parte | e << 4, Math.round(grado * 255), alto * 8); }
        void caras(float x0, float y0, float z0, float x1, float y1, float z1, int parte, float g0, float g1, int u, int v, int hv) {
            float a = x1 - x0, b = z1 - z0; int t = parte == TALLO ? 255 : 255, o = 226, d = 196;
            v(x0, y1, z1, u, v, parte, g1, t); v(x0, y0, z1, u, v + hv, parte, g0, t); v(x1, y0, z1, u + a, v + hv, parte, g0, t); v(x1, y1, z1, u + a, v, parte, g1, t);
            v(x1, y1, z0, u, v, parte, g1, d); v(x1, y0, z0, u, v + hv, parte, g0, d); v(x0, y0, z0, u + a, v + hv, parte, g0, d); v(x0, y1, z0, u + a, v, parte, g1, d);
            v(x0, y1, z0, u, v, parte, g1, o); v(x0, y0, z0, u, v + hv, parte, g0, o); v(x0, y0, z1, u + b, v + hv, parte, g0, o); v(x0, y1, z1, u + b, v, parte, g1, o);
            v(x1, y1, z1, u, v, parte, g1, o); v(x1, y0, z1, u, v + hv, parte, g0, o); v(x1, y0, z0, u + b, v + hv, parte, g0, o); v(x1, y1, z0, u + b, v, parte, g1, o);
        }
        void plano(float x0, float y, float z0, float x1, float z1, int parte, float g, float u, float w, float q) { v(x0, y, z0, u, w, parte, g, 255); v(x0, y, z1, u, w + q, parte, g, 255); v(x1, y, z1, u + q, w + q, parte, g, 255); v(x1, y, z0, u + q, w, parte, g, 255); }
    }

    /** Las laminas de uno gigante: tiras que cuelgan bajo el bloque y corren hacia el tallo. {@code alLado}: corren de este a oeste. */
    public static void aletas(Hojas h, int e, int x, int y, int z, float sx, float sy, float sz, int luz, int tono, boolean alLado, boolean flecos, int cada) {
        int color = 0xFF000000 | tono, s = Semilla.de(x, y, z, 23), w = flecos ? 8 : 0, tv = e * 16 + w;
        for (int i = 0; i < 16; i += cada) { float o = (i + cada / 2F) * P, corre = Semilla.hasta(s = Semilla.otra(s), 4) * 4; int sem = s & 0xFFFF; float a = 0, b = 1; for (int k = 0; k < 4; k++) { boolean der = k > 1, aba = k == 1 || k == 2; float q = der ? b : a, u = 48 + (der ? 16 : 0), v = tv + (aba ? 8 : 0); h.punta(alLado ? sx + q : sx + o, sy - (aba ? .5F : 0), alLado ? sz + o : sz + q, color, Math.round(u * 128), Math.round(v * 128), (int) corre, sem, luz, ALETA | e << 4, aba ? 255 : 0, 0); } }
    }
    /** Una marca en el suelo. {@code giro}: cuartos de vuelta. */
    public static void marca(Hojas h, int parte, int e, int u, int v, int lado, int giro, float sx, float sy, float sz, int luz, int argb, int semilla) {
        for (int k = 0; k < 4; k++) { boolean der = k > 1, aba = k == 1 || k == 2; int q = k + giro & 3; boolean d = q > 1, b = q == 1 || q == 2; h.punta(sx + (der ? 1 : 0), sy, sz + (aba ? 1 : 0), argb, (u + (d ? lado : 0)) * 128, (v + (b ? lado : 0)) * 128, 0, semilla, luz, parte | e << 4, 0, 0); }
    }
}
