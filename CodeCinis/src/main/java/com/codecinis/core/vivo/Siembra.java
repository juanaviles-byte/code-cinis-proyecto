package com.codecinis.core.vivo;

import java.util.*;

/**
 * Mira un cubo de 16 y anota lo que ahi vive: hongos, laminas, hebras, marcas y de donde sale cada mota. Es siempre el mismo resultado
 * para el mismo cubo. No sabe de Minecraft: el mundo se lo muestra {@link Donde}, y por eso se puede probar solo.
 */
public final class Siembra {
    public interface Donde { Clase en(int x, int y, int z); /** Bloque, y cielo en los cuatro bits de arriba. */ int luz(int x, int y, int z); /** La familia del bioma, o -1. */ int bioma(int x, int y, int z); /** Un color del bloque, ya con el tinte del lugar. */ int color(Clase c, int x, int y, int z, int semilla); /** Hay un yunque a unos doce bloques. */ boolean yunque(int x, int y, int z); /** Las hojas de una mata, tal como las dibuja el juego, para que se mezan. */ void mata(Clase c, int x, int y, int z, float sx, float sy, float sz, int luz, Hojas h); }
    /** Lo que da un cubo. */ public final Hojas motas = new Hojas(), cuerpos = new Hojas(), suelos = new Hojas(), plantas = new Hojas(); /** Los hongos: x, y, z, especie. */ public final List<int[]> setas = new ArrayList<>(); public int huella;
    private static final int[][] CRUZ = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /**
     * @param nivel 1 normal, 2 alto, 3 maximo  @param estados este cubo toca un lugar que no esta sano: se anotan sus marcas
     * @param bx la base: las posiciones van desde ahi, para que quepan en numeros chicos
     */
    public void cubo(Donde d, int x0, int y0, int z0, int nivel, boolean estados, int bx, int by, int bz) { empieza(x0, y0, z0, nivel, estados, bx, by, bz); sigue(d, 16); }
    /** Lo que vive solo, lo que solo contesta y la onda del yunque tienen cada uno su cupo: un piso de piedra no puede dejar sin chispas a la fragua. */
    private final int[] van = new int[3];
    private int x0, y0, z0, nivel, bx, by, bz, va; private boolean estados;
    public void empieza(int x, int y, int z, int n, boolean e, int a, int b, int c) { motas.vacia(); cuerpos.vacia(); suelos.vacia(); plantas.vacia(); setas.clear(); Arrays.fill(van, 0); x0 = x; y0 = y; z0 = z; nivel = n; estados = e; bx = a; by = b; bz = c; va = 0; }
    /** Unas cuantas capas mas. Verdadero cuando ya esta entero: asi un cubo lleno de cosas no frena un cuadro. */
    public boolean sigue(Donde d, int capas) {
        int hasta = Math.min(16, va + capas), desde = va; va = hasta;
        for (int y = y0 + desde; y < y0 + hasta; y++) for (int z = z0; z < z0 + 16; z++) for (int x = x0; x < x0 + 16; x++) {
            Clase c = d.en(x, y, z); if (c.aire) continue; float sx = x - bx, sy = y - by, sz = z - bz; float copa = c.planta ? .72F : .5F;
            if (c.planta && nivel > 1 && !plantas.llena()) d.mata(c, x, y, z, sx, sy, sz, d.luz(x, y, z), plantas);
            if (c.seta >= 0) { int l = d.luz(x, y, z); if (!cuerpos.llena()) copa = Seta.grupo(cuerpos, c.seta, x, y, z, sx, sy, sz, l, nivel < 2); setas.add(new int[] {x, y, z, c.seta}); bajo(d, c.seta, x, y, z, sx, sy, sz, nivel); }
            if (c.gigante >= 0 && d.en(x, y - 1, z).aire && !cuerpos.llena() && (!c.flecos || Semilla.uno(Semilla.de(x, y, z, 29)) < .38F)) { int l = d.luz(x, y - 1, z); boolean lado = haciaElTallo(d, x, y, z); Seta.aletas(cuerpos, c.gigante, x, y, z, sx, sy, sz, l, Seta.luz(c.gigante, tx, tz), lado, c.flecos, c.flecos ? 8 : nivel < 2 ? 5 : 4); }
            if (estados && c.suelo && c.alto > .8F && !suelos.llena()) { Clase a = d.en(x, y + 1, z); if (!a.solido && !a.agua) marcas(d, x, y, z, sx, sy + c.alto, sz, nivel); }
            for (Regla r : c.reglas) { if (van[cupo(r)] >= motas.tope * CUPO[cupo(r)]) continue; int s = Semilla.de(x, y, z, 101 + r.numero); if (r.unoDe > 1 && Semilla.uno(s) * r.unoDe >= 1) continue; if (y < r.sobre || y > r.bajo) continue; planta(d, c, r, x, y, z, sx, sy, sz, copa, Semilla.otra(s), r.cuantos[nivel]); }
        }
        return va >= 16;
    }
    private static final float[] CUPO = {1, .7F, 1.6F}; private static int cupo(Regla r) { return r.junto.equals("yunque") ? 2 : r.solo ? 1 : 0; }
    /** El tallo mas cercano dice hacia donde corren las laminas, para que se abran en abanico, y de que tono es el hongo entero. */
    private int tx, tz; private boolean haciaElTallo(Donde d, int x, int y, int z) {
        for (int r = 1; r <= 4; r++) for (int a = -r; a <= r; a++) for (int l = 0; l < 4; l++) { int u = l == 0 ? r : l == 1 ? -r : a, v = l < 2 ? a : l == 2 ? r : -r; if (!d.en(x + u, y - 1, z + v).tallo) continue; tx = x + u; tz = z + v; return l < 2; }
        tx = x & ~7; tz = z & ~7; return (Semilla.de(x >> 2, y, z >> 2, 5) & 1) == 0;
    }

    /** Bajo cada hongo: la luz que cae de sus laminas, en nueve partes que calzan, y las hebras que lo unen a los de al lado. */
    private void bajo(Donde d, int e, int x, int y, int z, float sx, float sy, float sz, int nivel) {
        int c = Seta.luz(e, x, z) | 0xFF000000, r = 1, s = Semilla.de(x, y, z, 31);
        for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) { Clase b = d.en(x + i, y - 1, z + j); if (!b.solido || suelos.llena()) continue; Clase a = d.en(x + i, y, z + j); if (a.solido || a.agua) continue; Seta.marca(suelos, Seta.CHARCO, e, 16 + i * 16, 160 + j * 16, 16, 0, sx + i, sy, sz + j, d.luz(x + i, y, z + j), c, s & 0xFFFF); }
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) { int q = Semilla.de(x + i, y, z + j, 37); if (Semilla.uno(q) > (nivel < 2 ? .22F : .5F) || suelos.llena()) continue; Clase b = d.en(x + i, y - 1, z + j); if (!b.suelo || b.alto < .9F) continue; Clase a = d.en(x + i, y, z + j); if (a.solido || a.agua || a.seta >= 0 && (i | j) != 0) continue; /* cada suelo lo anota un solo hongo */ if (!mia(d, x + i, y, z + j, x, z)) continue; Seta.marca(suelos, Seta.HEBRA, e, (q & 3) * 16, 80, 16, q >> 2 & 3, sx + i, sy, sz + j, d.luz(x + i, y, z + j), c, q >> 8 & 0xFFFF); }
    }
    private static boolean mia(Donde d, int x, int y, int z, int mx, int mz) { for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) if (d.en(x + i, y, z + j).seta >= 0) return x + i == mx && z + j == mz; return false; }
    private void marcas(Donde d, int x, int y, int z, float sx, float sy, float sz, int nivel) {
        int s = Semilla.de(x, y, z, 41), l = d.luz(x, y + 1, z), g = s >> 3 & 3, q = s & 3; float k = nivel < 2 ? .5F : 1; if (Semilla.uno(s) < .62F * k) Seta.marca(suelos, Seta.GRIETA, 0, q * 16, 96, 16, g, sx, sy, sz, l, 0xFFFFFFFF, s >> 8 & 0xFFFF); s = Semilla.otra(s); if (Semilla.uno(s) < .46F * k) Seta.marca(suelos, Seta.VENA, 0, q * 16, 112, 16, g, sx, sy, sz, l, 0xFFFFFFFF, s >> 8 & 0xFFFF); s = Semilla.otra(s); if (Semilla.uno(s) < .34F * k) Seta.marca(suelos, Seta.BROTE, 0, q * 16, 128, 16, g, sx, sy, sz, l, 0xFFFFFFFF, s >> 8 & 0xFFFF);
    }

    private void planta(Donde d, Clase c, Regla r, int x, int y, int z, float sx, float sy, float sz, float copa, int s, int n) {
        if (n <= 0 || r.junto.equals("yunque") && !d.yunque(x, y, z)) return; if (r.junto.equals("agua") && agua(d, x, y, z)) n *= 3; int lx = x, ly = y, lz = z, rumbo = 0; float px = .5F, py = .5F, pz = .5F; boolean lado = false;
        switch (r.cara) {
            case ARRIBA -> { Clase a = d.en(x, y + 1, z); if (a.solido || a.agua != (!c.agua && r.modo == 8)) return; ly = y + 1; rumbo = 9; if (c.gigante >= 0) haciaElTallo(d, x, y, z); py = c.agua ? .90F : c.alto + .02F; }
            case ABAJO -> { Clase a = d.en(x, y - 1, z); if (!a.aire) return; if (c.gigante >= 0) haciaElTallo(d, x, y, z); ly = y - 1; py = -.02F; }
            case LADO -> { int k = c.frente >= 0 ? c.frente : Semilla.hasta(s, 4); boolean hay = false; for (int i = 0; i < 4 && !hay; i++, k = k + 1 & 3) { int ax = k == 0 ? 1 : k == 1 ? -1 : 0, az = k == 2 ? 1 : k == 3 ? -1 : 0; Clase a = d.en(x + ax, y, z + az); if (a.solido || a.agua && !c.agua) continue; hay = true; lx = x + ax; lz = z + az; rumbo = k; px = ax == 0 ? .5F : ax > 0 ? 1.02F : -.02F; pz = az == 0 ? .5F : az > 0 ? 1.02F : -.02F; } if (!hay) return; lado = true; }
            case COPA -> py = copa;
            case ORILLA -> { int k = Semilla.hasta(s, 4); boolean hay = false; for (int i = 0; i < 4 && !hay; i++, k = k + 1 & 3) { int ax = k == 0 ? 1 : k == 1 ? -1 : 0, az = k == 2 ? 1 : k == 3 ? -1 : 0; if (!d.en(x + ax, y, z + az).agua || !d.en(x + ax, y + 1, z + az).aire) continue; hay = true; lx = x + ax; ly = y + 1; lz = z + az; rumbo = k; px = ax == 0 ? .5F : ax > 0 ? 1.08F : -.08F; pz = az == 0 ? .5F : az > 0 ? 1.08F : -.08F; py = .92F; } if (!hay) return; }
            case PIE -> { Clase a = d.en(x, y - 1, z); if (!a.solido && !(a.agua && !a.cae)) return; py = a.solido ? .1F : .02F; }
            default -> { }
        }
        if (r.biomas != 0) { int b = d.bioma(lx, ly, lz); if (b < 0 || (r.biomas >> b & 1) == 0) return; } int luz = d.luz(lx, ly, lz), cielo = luz >> 4; if (r.techo && cielo > 3 || r.cielo && cielo < 13) return; int cae = r.cae;
        if (r.piso) { int h = 0, max = Math.max(2, r.cae / 8); Clase a = null; for (; h <= max; h++) { if (h == 0 && r.cara != Regla.Cara.ABAJO) continue; a = d.en(lx, ly - h, lz); if (a.solido || a.agua || a.lava) break; } if (h > max) return; float alto = y + py - (ly - h + (a.agua ? .9F : a.alto)); cae = Math.round(alto * 8); if (cae < 4) return; }
        int herm = r.modo == 5 ? 4 : r.modo == 6 ? 5 : r.modo == 15 ? 8 : 1;
        for (int i = 0; i < n; i++) { van[cupo(r)] += herm;
            s = Semilla.otra(s); float a = Semilla.uno(s), b = Semilla.uno(s = Semilla.otra(s)), e = Semilla.uno(s = Semilla.otra(s)), qx = px, qy = py, qz = pz;
            switch (r.cara) { case ARRIBA, ABAJO -> { qx = a; qz = b; } case LADO -> { qy = .1F + .8F * a; if (rumbo < 2) qz = b; else qx = b; } case ORILLA -> { if (rumbo < 2) qz = b; else qx = b; } case PIE -> { qx = a; qz = b; } case DENTRO -> { qx = .2F + .6F * a; qz = .2F + .6F * b; qy = .15F + .7F * e; } default -> { qx = .5F + (a - .5F) * .4F; qz = .5F + (b - .5F) * .4F; } }
            if (r.modo == 6) { qx = snap(qx, rumbo < 2 && lado); qz = snap(qz, rumbo > 1 && lado); qy = lado ? snap(qy, false) : qy; }
            int k = c.seta >= 0 && r.color == null ? Seta.grano(Seta.luz(c.seta, x, z), Semilla.hasta(s, 3)) : c.gigante >= 0 && r.color == null && !r.tinte ? Seta.grano(Seta.luz(c.gigante, tx, tz), Semilla.hasta(s, 3)) : r.color != null ? r.color[Semilla.hasta(s, r.color.length)] : d.color(c, x, y, z, s); if (r.modo == 2 && r.tinte) /* suelta se ve mas clara que la copa: le da la luz por los dos lados */ k = Seta.mezcla(k, Semilla.uno(Semilla.otra(s ^ 77)) < .34F ? 0xF0C850 : 0xE8F4A8, .46F); int sem = Semilla.otra(s ^ 0x5bd1e995) & 0xFFFF, argb = Math.round(r.brilla * 255) << 24 | k & 0xFFFFFF;
            for (int q = 0; q < herm; q++) { float ox = 0, oy = 0, oz = 0; if (r.modo == 6 && q > 0) { int u = CRUZ[q][0], v = CRUZ[q][1]; float m = r.lado / 128F; if (!lado) { ox = u * m; oz = v * m; } else { oy = v * m; if (rumbo < 2) oz = u * m; else ox = u * m; } } motas.mota(sx + qx + ox, sy + qy + oy, sz + qz + oz, argb, sem, r.modo, r.numero, q, r.vida, r.lado, cae, r.anda, luz, r.oye, r.solo, rumbo); }
        }
    }
    /** Agua a seis bloques, mirando veinte lugares: alcanza para que lo que la busca se junte ahi. */
    private static boolean agua(Donde d, int x, int y, int z) { for (int i = 0; i < 20; i++) { double a = i * 2.4, r = 1 + i * .27; int u = x + (int) Math.round(Math.cos(a) * r), v = z + (int) Math.round(Math.sin(a) * r); if (d.en(u, y - 1, v).agua || d.en(u, y - 2, v).agua) return true; } return false; }
    private static float snap(float v, boolean fija) { return fija ? v : ((int) (v * 16) + .5F) / 16; }
}
