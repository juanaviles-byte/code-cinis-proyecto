package nexo.bloques;

import nexo.motor.Mate;

/** Una construcción chica de bloques enteros, para girarla con el dedo dentro de una ventana. Las caras tapadas no se dibujan. */
final class Bloquitos {
    final int an, al, fo; private final String[] q; /** Triángulos que lleva la malla después de cada bloque, para armarla de a uno. */ int[] hasta = new int[0]; int cuantos;
    Bloquitos(int an, int al, int fo) { this.an = an; this.al = al; this.fo = fo; q = new String[an * al * fo]; }
    private boolean dentro(int x, int y, int z) { return x >= 0 && y >= 0 && z >= 0 && x < an && y < al && z < fo; }
    String que(int x, int y, int z) { return dentro(x, y, z) ? q[(y * fo + z) * an + x] : null; }
    /** «tela» puede traer otra para la cara de arriba: «c_tierra|c_pasto». */
    Bloquitos pon(int x, int y, int z, String tela) { if (dentro(x, y, z)) q[(y * fo + z) * an + x] = tela; return this; }
    Bloquitos caja(int x0, int y0, int z0, int x1, int y1, int z1, String tela) { for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) pon(x, y, z, tela); return this; }
    /** Malla de 16 por bloque, centrada en su base. Los bloques van de abajo hacia arriba. */
    Forma forma(Pintor p) {
        Forma f = new Forma(); hasta = new int[q.length + 1]; cuantos = 0; for (int y = 0; y < al; y++) for (int z = 0; z < fo; z++) for (int x = 0; x < an; x++) {
            String t = que(x, y, z); if (t == null) continue; int m = 0, a = f.nv; int[][] d = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}}; for (int k = 0; k < 6; k++) if (que(x + d[k][0], y + d[k][1], z + d[k][2]) == null) m |= 1 << k; if (m == 0) continue;
            String[] s = t.split("\\|"); boolean luz = s[0].equals("c_luz") || s[0].equals("c_brasa") || s[0].equals("c_fragua"); if (s.length > 1) { f.caja(0, 0, 0, 16, 16, 16, p.de(s[0]), -1, luz, m & ~(1 << Forma.ARRIBA)); f.caja(0, 0, 0, 16, 16, 16, p.de(s[1]), -1, luz, m & 1 << Forma.ARRIBA); } else f.caja(0, 0, 0, 16, 16, 16, p.de(s[0]), -1, luz, m);
            for (int i = a; i < f.nv; i++) { f.v[i * 9] += (x - an / 2f) * 16; f.v[i * 9 + 1] += y * 16; f.v[i * 9 + 2] += (z - fo / 2f) * 16; } hasta[++cuantos] = f.nt; } f.listo(); return f;
    }
    /** Cómo se ve en la ventana: centro, puntos por bloque, giro e inclinación. */
    static float[] mira(Interfaz u, float cx, float cy, float z, float lado, float giro, float cae) { return Mate.cadena(u.lugarPlano(cx, cy, z), Mate.girar(0, cae), Mate.girar(1, giro), Mate.escalar(lado / 16, lado / 16, lado / 16)); }
    /** Dónde cae un punto de la construcción, medido desde el centro, con x a la derecha y y hacia abajo. */
    float[] plano(float x, float y, float z, float lado, float giro, float cae) { float[] r = Mate.aplicar(Mate.cadena(Mate.girar(0, cae), Mate.girar(1, giro)), (x - an / 2f) * lado, y * lado, (z - fo / 2f) * lado, 1); return new float[] {r[0], -r[1]}; }
}
