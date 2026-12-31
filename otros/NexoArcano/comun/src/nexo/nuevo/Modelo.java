package nexo.nuevo;

import java.util.*;

/** Una figura de cajas con su dibujo, igual que en el juego: un cuadrito del dibujo es un cuadrito aquí. Lee los mismos archivos: «grupo», «caja» y la textura, con su luz aparte. */
public final class Modelo {
    static final class Caja { int g, u, v, w, h, d; float[] infla = new float[3], desde = new float[3], lugar = new float[3], giro = new float[3]; }
    /** Recibe cada cuadrito visible: grupo, lugar, hacia dónde mira, color y si tiene luz propia. Ya viene con el frente hacia quien mira y lo alto hacia arriba. */
    public interface Cuadrito { void da(int grupo, float x, float y, float z, float nx, float ny, float nz, int color, float luz); }
    /** Recibe la cara entera de cada cuadrito: sus cuatro esquinas. */ interface Entero { void da(int grupo, float[] p, float nx, float ny, float nz, int color, boolean luz); }
    private List<float[]> hechos; private List<int[]> tintas;
    /** Los mismos cuadritos de «recorre», con sus esquinas. Se calculan una vez. */
    void cuadros(Entero q) { if (hechos == null) { hechos = new ArrayList<>(); tintas = new ArrayList<>(); recorre((g, x, y, z, nx, ny, nz, col, luz) -> { float[] p = new float[15]; for (int i = 0; i < 4; i++) { float s = i == 0 || i == 3 ? -1 : 1, t = i < 2 ? -1 : 1; p[i * 3] = x + s * ta[0] + t * tb[0]; p[i * 3 + 1] = y + s * ta[1] + t * tb[1]; p[i * 3 + 2] = z + s * ta[2] + t * tb[2]; } p[12] = nx; p[13] = ny; p[14] = nz; hechos.add(p); tintas.add(new int[] {g, col, luz > 0 ? 1 : 0}); }); } for (int i = 0; i < hechos.size(); i++) { float[] p = hechos.get(i); int[] t = tintas.get(i); q.da(t[0], p, p[12], p[13], p[14], t[1], t[2] > 0); } }
    /** Medio cuadrito hacia cada lado de la cara que se está entregando, ya girado. */ private final float[] ta = new float[3], tb = new float[3]; private float mx, my, mz;
    private void lados(float[] m, float nx, float ny, float nz) { float[] a = {0, 0, 0}, b = {0, 0, 0}; if (nx != 0) { a[1] = my; b[2] = mz; } else if (ny != 0) { a[2] = mz; b[0] = mx; } else { a[0] = mx; b[1] = my; } if (nx + ny + nz < 0) { float[] t = a; a = b; b = t; } for (int k = 0; k < 3; k++) { float s = k == 0 ? 1 : -1; ta[k] = s * (m[k * 3] * a[0] + m[k * 3 + 1] * a[1] + m[k * 3 + 2] * a[2]); tb[k] = s * (m[k * 3] * b[0] + m[k * 3 + 1] * b[1] + m[k * 3 + 2] * b[2]); } }
    public final List<String> grupos = new ArrayList<>(); private final List<float[]> ejes = new ArrayList<>(); final List<Caja> cajas = new ArrayList<>(); private final int[] px, lz; private final int an, al; private int tw = 64, th = 64;

    /** «px» y «lz» son el dibujo y su luz, en alfa, rojo, verde y azul; «lz» puede faltar. */
    public Modelo(String texto, int[] px, int[] lz, int an, int al) {
        this.px = px; this.lz = lz; this.an = an; this.al = al; for (String l : texto.split("\r?\n")) { if (l.isEmpty() || l.startsWith("#")) continue; String[] p = l.trim().split("\\s+"); switch (p[0]) {
            case "textura": tw = Integer.parseInt(p[1]); th = Integer.parseInt(p[2]); break; case "grupo": grupos.add(p[1]); ejes.add(new float[] {f(p[2]), f(p[3]), f(p[4])}); break;
            case "caja": { Caja c = new Caja(); c.g = grupos.indexOf(p[1]); c.u = (int) f(p[2]); c.v = (int) f(p[3]); c.w = (int) f(p[4]); c.h = (int) f(p[5]); c.d = (int) f(p[6]); for (int i = 0; i < 3; i++) { c.infla[i] = f(p[7 + i]); c.desde[i] = f(p[10 + i]); c.lugar[i] = f(p[13 + i]); c.giro[i] = f(p[16 + i]); } if (c.g >= 0) cajas.add(c); break; } default: } }
    }
    private static float f(String s) { return Float.parseFloat(s); }
    public int grupo(String n) { return grupos.indexOf(n); }
    /** El eje de un grupo, ya con lo alto hacia arriba. */ public float[] eje(int g) { float[] e = ejes.get(g); return new float[] {e[0], -e[1], -e[2]}; }

    public void recorre(Cuadrito q) {
        for (Caja c : cajas) { float[] m = giro(c.giro), e = ejes.get(c.g); int u = c.u, v = c.v, w = c.w, h = c.h, d = c.d; float sx = d2(w, c.infla[0]), sy = d2(h, c.infla[1]), sz = d2(d, c.infla[2]), x0 = c.desde[0] - c.infla[0], y0 = c.desde[1] - c.infla[1], z0 = c.desde[2] - c.infla[2], x1 = x0 + w * sx, y1 = y0 + h * sy, z1 = z0 + d * sz; mx = sx / 2; my = sy / 2; mz = sz / 2;
            for (int j = 0; j < h; j++) { float y = y0 + (j + .5f) * sy; for (int i = 0; i < w; i++) { float x = x0 + (i + .5f) * sx; uno(q, c, e, m, x, y, z0, 0, 0, -1, u + d + i, v + d + j); uno(q, c, e, m, x, y, z1, 0, 0, 1, u + 2 * d + 2 * w - 1 - i, v + d + j); } for (int k = 0; k < d; k++) { float z = z0 + (k + .5f) * sz; uno(q, c, e, m, x0, y, z, -1, 0, 0, u + d - 1 - k, v + d + j); uno(q, c, e, m, x1, y, z, 1, 0, 0, u + d + w + k, v + d + j); } }
            for (int k = 0; k < d; k++) { float z = z0 + (k + .5f) * sz; for (int i = 0; i < w; i++) { float x = x0 + (i + .5f) * sx; uno(q, c, e, m, x, y0, z, 0, -1, 0, u + d + i, v + d - 1 - k); uno(q, c, e, m, x, y1, z, 0, 1, 0, u + d + w + i, v + d - 1 - k); } } }
    }
    private static float d2(int n, float infla) { return n == 0 ? 0 : 1 + 2 * infla / n; }
    private void uno(Cuadrito q, Caja c, float[] e, float[] m, float x, float y, float z, float nx, float ny, float nz, int u, int v) {
        u = u * an / tw; v = v * al / th; if (u < 0 || v < 0 || u >= an || v >= al) return; int col = px[v * an + u], l = lz == null ? 0 : lz[v * an + u]; if (col >>> 24 < 128 && l >>> 24 < 64) return; float a = m[0] * x + m[1] * y + m[2] * z + c.lugar[0] + e[0], b = m[3] * x + m[4] * y + m[5] * z + c.lugar[1] + e[1], g = m[6] * x + m[7] * y + m[8] * z + c.lugar[2] + e[2], n1 = m[0] * nx + m[1] * ny + m[2] * nz, n2 = m[3] * nx + m[4] * ny + m[5] * nz, n3 = m[6] * nx + m[7] * ny + m[8] * nz;
        if (tapado(c, a + n1 * .35f, b + n2 * .35f, g + n3 * .35f)) return; boolean luz = l >>> 24 >= 64; lados(m, nx, ny, nz); q.da(c.g, a, -b, -g, n1, -n2, -n3, (luz ? l : col) & 0xffffff, luz ? 1 : 0);
    }
    /** Lo que queda dentro de otra caja del mismo grupo no se ve nunca. */
    private boolean tapado(Caja yo, float x, float y, float z) { float[] e = ejes.get(yo.g); for (Caja c : cajas) if (c != yo && c.g == yo.g && c.giro[0] == 0 && c.giro[1] == 0 && c.giro[2] == 0) { float a = x - e[0] - c.lugar[0] - c.desde[0], b = y - e[1] - c.lugar[1] - c.desde[1], d = z - e[2] - c.lugar[2] - c.desde[2]; if (a > 0 && b > 0 && d > 0 && a < c.w && b < c.h && d < c.d) return true; } return false; }
    /** El giro del juego: primero en x, después en y, al final en z. */
    private static float[] giro(float[] r) { float a = (float) Math.cos(r[0]), b = (float) Math.sin(r[0]), c = (float) Math.cos(r[1]), d = (float) Math.sin(r[1]), e = (float) Math.cos(r[2]), f = (float) Math.sin(r[2]); return new float[] {e * c, e * d * b - f * a, e * d * a + f * b, f * c, f * d * b + e * a, f * d * a - e * b, -d, c * b, c * a}; }
}
