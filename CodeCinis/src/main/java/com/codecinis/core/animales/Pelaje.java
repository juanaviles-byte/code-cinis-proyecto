package com.codecinis.core.animales;

import java.util.*;

/**
 * Pinta el cuerpo de un animal sobre el dibujo que tenga puesto. Sabe donde cae cada pixel en el cuerpo, asi que la nieve va al lomo, los
 * calcetines a las patas y las rayas dan la vuelta. Lo raro del dibujo, como ojos, pico y pezunas, se queda como estaba. No sabe del juego.
 */
public final class Pelaje {
    /** Seis maneras de ser del mismo lugar, y dos raras: muy claro y muy oscuro. */ public static final int MANERAS = 6, CLARO = 6, OSCURO = 7;
    /** Cada cuantos nace uno raro. */ static final int RARO = 64;
    public static final class Cuerpo {
        public final int w, h; /** Por pixel: x, alto de 0 a 1, largo de 0 (cara) a 1 (cola), y hacia donde mira. */ public final float[] x, y, z, nx, ny, nz; public final boolean[] hay; /** Cuantos pixeles de dibujo mide el cuerpo de largo. */ public float escala = 16;
        public Cuerpo(int w, int h) { this.w = w; this.h = h; int n = w * h; x = new float[n]; y = new float[n]; z = new float[n]; nx = new float[n]; ny = new float[n]; nz = new float[n]; hay = new boolean[n]; }
    }
    /** El dibujo nuevo y lo que brilla solo, que puede no haber. En AARRGGBB. */ public record Hecho(int[] piel, int[] luz) { }
    private Pelaje() { }

    /** La manera de ser de cada uno sale de quien es: siempre la misma. */
    public static int manera(long id) { long k = mezcla(id); int r = (int) Long.remainderUnsigned(k, RARO * 2L); return r == 0 ? CLARO : r == 1 ? OSCURO : (int) Long.remainderUnsigned(k >>> 20, MANERAS); }
    static long mezcla(long z) { z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L; z = (z ^ z >>> 27) * 0x94D049BB133111EBL; return z ^ z >>> 31; }

    /** fuerza: 1 un animal; menos, a quien tiene que reconocerse de lejos. */
    public static Hecho pinta(int[] era, Cuerpo c, Tierra t, int manera, int mal, float fuerza) {
        boolean suave = fuerza < .6F;
        int n = c.w * c.h; int[] sale = era.clone(), luz = new int[n]; boolean hayLuz = false; boolean[] pelo = pelo(era, c); int s = manera * 7919 + 13; float[] tr = tramo(era, pelo);
        float claro = manera == CLARO ? 1.28F : manera == OSCURO ? .46F : .93F + .035F * (manera % 5), manda = t.manda * fuerza, e = c.escala / 16;
        for (int i = 0; i < n; i++) {
            int a = era[i] >>> 24; if (a < 20) continue; if (!c.hay[i]) { if (pelo[i]) sale[i] = a << 24 | mezcla(era[i] & 0xFFFFFF, rampa(t.pelo, lum(era[i])), manda * .8F); continue; }
            float x = c.x[i] * c.escala, y = c.y[i], z = c.z[i] * c.escala, Y = y * c.escala * .9F; int col = era[i] & 0xFFFFFF;
            if (pelo[i]) {
                // El tono de la especie manda lo claro y lo oscuro; el lugar manda el color.
                float v = cl((lum(era[i]) - tr[0]) / tr[1]) * .62F + lum(era[i]) * .38F; /* un animal negro sigue siendo oscuro en la nieve */ v = .14F + .70F * v + .20F * (ruido(x * .32F, Y * .32F, z * .32F, s) - .5F) + .13F * (ruido(x * 1.5F, Y * .55F, z * 1.5F, s + 5) - .5F) + .10F * (y - .5F) * -1; int base = rampa(t.pelo, v * claro); col = mezcla(col, base, manda);
                float q = traza(t.traza, x, Y, z, y, c.nx[i], c.ny[i], c.nz[i], s, e); q *= .35F + .65F * fuerza; col = mezcla(col, t.otro, q * (manera == CLARO ? .25F : .86F)); if (manera == OSCURO) col = por(col, .62F);
                // Hebras: un pelo mas claro al lado de uno mas oscuro.
                col = por(col, .93F + .14F * ruido(x * 2.9F, Y * .8F, z * 2.9F, s + 9));
            } else col = mezcla(col, rampa(t.pelo, lum(col)), manda * .16F);
            if (t.brilla != 0 && pelo[i]) { float b = t.traza == Tierra.Traza.GRIETAS ? grieta(x, Y, z, s + 3, .060F) : punto(x, Y, z, s + 21, 3.1F, t == Tierra.CREPUSCULO || t == Tierra.PROFUNDA ? .13F : .10F); if (b > .5F && !suave) { col = mezcla(col, t.brilla, .9F); luz[i] = 0xFF000000 | t.brilla; hayLuz = true; } }
            if (mal > 0) {
                // Sube desde las patas, a manchas. Lo que todavia no toca se ve sin color.
                float borde = y * .82F + .55F * (ruido(x * .34F, Y * .34F, z * .34F, s + 31) - .30F), hasta = mal * .30F; col = mezcla(col, gris(col), .22F * mal); if (borde < hasta) { float f = cl((hasta - borde) * 6); col = mezcla(col, rampa(MALO, .10F + .75F * lum(col) + .25F * (ruido(x * 1.1F, Y * 1.1F, z * 1.1F, s + 37) - .5F)), .55F + .40F * f); luz[i] = 0; if (pelo[i] && grieta(x, Y, z, s + 41, .034F + .012F * mal) > .5F) { col = VENA; luz[i] = 0xFF000000 | VENA; hayLuz = true; } }
            }
            sale[i] = a << 24 | col;
        }
        return new Hecho(sale, hayLuz ? luz : null);
    }
    private static final int[] MALO = {0x0E0A14, 0x241A30, 0x42324E, 0x6E5A78}; private static final int VENA = 0x9A4CF0;

    /** La mascara de lo que se pega. Abajo: desde las patas. Arriba: lo que mira al cielo. Nivel de 1 a 3. */
    public static int[] mascara(Cuerpo c, boolean arriba, int nivel) {
        int[] m = new int[c.w * c.h]; for (int i = 0; i < m.length; i++) { if (!c.hay[i]) continue; float x = c.x[i] * c.escala, y = c.y[i], z = c.z[i] * c.escala, r = ruido(x * .9F, y * 14, z * .9F, 77), g = ruido(x * 2.3F, y * 34, z * 2.3F, 78); boolean si = arriba ? c.ny[i] > .5F ? r * .6F + g * .4F < .24F + .22F * nivel : c.ny[i] > -.5F && y > .93F - .07F * nivel - .10F * r && g < .25F + .2F * nivel : y < .05F + .13F * nivel + .16F * (r - .5F) && g < .45F + .18F * nivel; if (si) { int k = 205 + (int) (50 * g); m[i] = 0xFF000000 | k << 16 | k << 8 | k; } } return m;
    }

    // ------------------------------------------------------------------ trazos
    private static float traza(Tierra.Traza t, float x, float Y, float z, float y, float nx, float ny, float nz, int s, float e) {
        float r = ruido(x * .30F, Y * .30F, z * .30F, s + 50);
        return switch (t) {
            case PARCHES -> paso(ruido(x * .17F, Y * .17F, z * .17F, s + 51) + .10F * (r - .5F), .56F, .59F);
            case MOTAS -> y > .32F ? punto(x, Y, z, s + 52, 2.7F, .62F) : 0;
            case ROSETAS -> { float d = lejos(x, Y, z, s + 53, 4.3F); yield d > .20F && d < .38F + .05F * r ? 1 : 0; }
            case RAYAS -> { float q = (float) Math.sin((z + 1.5F * (r - .5F) * 4 + Math.abs(x) * .35F) * 1.25F); yield y > .16F ? paso(q * (.55F + .45F * y), .34F, .46F) : paso((float) Math.sin(Y * 2.4F), .2F, .4F) * .8F; }
            case ESTRATOS -> { float q = Y * .62F + 1.1F * (r - .5F); int k = (int) Math.floor(q); yield new float[] {0, .85F, .15F, .55F, 0, .95F}[Math.floorMod(k + s, 6)]; }
            case CORTEZA -> { float q = ruido(x * .22F + 9, Y * 1.15F, z * .22F, s + 54); yield paso(q, .66F, .70F); }
            case CAPA -> Math.max(paso(.40F - y + .18F * (r - .5F), 0, .10F) * .75F, ny < -.5F ? .9F : 0);
            case LOMO -> Math.max(y > .62F ? paso(1.6F + .8F * r - Math.abs(x), 0, .25F) : 0, punto(x, Y, z, s + 55, 3.6F, .30F) * .6F);
            case CALCETIN -> paso(.38F + .16F * (r - .5F) - y, 0, .05F);
            case GRIETAS -> grieta(x, Y, z, s + 3, .15F) * .85F;
        };
    }
    private static float grieta(float x, float y, float z, int s, float g) { float a = Math.abs(ruido(x * .26F, y * .26F, z * .26F, s) - .5F), b = ruido(x * .11F, y * .11F, z * .11F, s + 1); return a < g * b * 1.1F ? 1 : 0; }
    private static float punto(float x, float y, float z, int s, float lado, float r) { return lejos(x, y, z, s, lado) < r * .5F ? 1 : 0; }
    /** Lo lejos que queda del centro de la mancha mas cercana, en lados. */
    private static float lejos(float x, float y, float z, int s, float lado) { x /= lado; y /= lado; z /= lado; int X = (int) Math.floor(x), Y = (int) Math.floor(y), Z = (int) Math.floor(z); float m = 9; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (int k = -1; k <= 1; k++) { float a = X + i + .2F + .6F * azar(X + i, Y + j, Z + k, s) - x, b = Y + j + .2F + .6F * azar(X + i, Y + j, Z + k, s + 1) - y, c = Z + k + .2F + .6F * azar(X + i, Y + j, Z + k, s + 2) - z; m = Math.min(m, a * a + b * b + c * c); } return (float) Math.sqrt(m); }

    // ------------------------------------------------------------------ que es pelo
    /** Los colores que mas se repiten son el pelo. Lo demas son ojos, pico, nariz o pezunas. */
    static boolean[] pelo(int[] p, Cuerpo c) {
        Map<Integer, Integer> son = new HashMap<>(); int total = 0; for (int i = 0; i < p.length; i++) if (p[i] >>> 24 > 20 && c.hay[i]) { son.merge(grueso(p[i]), 1, Integer::sum); total++; } List<Map.Entry<Integer, Integer>> l = new ArrayList<>(son.entrySet()); l.sort((a, b) -> b.getValue() != a.getValue().intValue() ? b.getValue() - a.getValue() : a.getKey() - b.getKey()); List<Integer> manda = new ArrayList<>(); int va = 0; for (var q : l) { if (va > total * .86F || manda.size() >= 40) break; manda.add(q.getKey()); va += q.getValue(); }
        Map<Integer, Boolean> ya = new HashMap<>(); boolean[] r = new boolean[p.length]; for (int i = 0; i < p.length; i++) if (p[i] >>> 24 > 20) r[i] = ya.computeIfAbsent(grueso(p[i]), k -> { for (int m : manda) if (dista(k, m) < 30) return true; return false; }); return r;
    }
    private static int grueso(int c) { return c & 0xF8F8F8; } private static int dista(int a, int b) { int r = (a >> 16 & 255) - (b >> 16 & 255), g = (a >> 8 & 255) - (b >> 8 & 255), z = (a & 255) - (b & 255); return (int) Math.sqrt(r * r + g * g + z * z); }
    private static float[] tramo(int[] p, boolean[] pelo) { float[] l = new float[p.length]; int n = 0; for (int i = 0; i < p.length; i++) if (pelo[i]) l[n++] = lum(p[i]); if (n == 0) return new float[] {0, 1}; Arrays.sort(l, 0, n); float a = l[n / 20], b = l[n - 1 - n / 20]; /* un pelo parejo no se estira: quedaria a manchas */ float ancho = Math.max(.34F, b - a); return new float[] {(a + b) / 2 - ancho / 2, ancho}; }

    // ------------------------------------------------------------------ cuentas
    static float cl(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; } private static float paso(float v, float a, float b) { v = cl((v - a) / (b - a)); return v * v * (3 - 2 * v); }
    public static float lum(int c) { return ((c >> 16 & 255) * .30F + (c >> 8 & 255) * .59F + (c & 255) * .11F) / 255; } private static int gris(int c) { int g = (int) (lum(c) * 255); return g << 16 | g << 8 | g; }
    public static int mezcla(int a, int b, float k) { k = cl(k); int r = (int) ((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * k), g = (int) ((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * k), z = (int) ((a & 255) + ((b & 255) - (a & 255)) * k); return r << 16 | g << 8 | z; }
    public static int por(int c, float k) { return Math.min(255, (int) ((c >> 16 & 255) * k)) << 16 | Math.min(255, (int) ((c >> 8 & 255) * k)) << 8 | Math.min(255, (int) ((c & 255) * k)); }
    public static int rampa(int[] r, float v) { v = cl(v) * (r.length - 1); int i = Math.min(r.length - 2, (int) v); return mezcla(r[i], r[i + 1], v - i); }
    static float azar(int x, int y, int z, int s) { int h = x * 374761393 + y * 668265263 + z * 2147483647 + s * 1274126177; h = (h ^ h >>> 13) * 1103515245; h ^= h >>> 16; return (h & 0xFFFFFF) / 16777216F; }
    static float ruido(float x, float y, float z, int s) { int X = (int) Math.floor(x), Y = (int) Math.floor(y), Z = (int) Math.floor(z); x -= X; y -= Y; z -= Z; x = x * x * (3 - 2 * x); y = y * y * (3 - 2 * y); z = z * z * (3 - 2 * z); float r = 0; for (int i = 0; i < 8; i++) r += azar(X + (i & 1), Y + (i >> 1 & 1), Z + (i >> 2), s) * ((i & 1) == 0 ? 1 - x : x) * ((i >> 1 & 1) == 0 ? 1 - y : y) * ((i >> 2) == 0 ? 1 - z : z); return r; }
}
