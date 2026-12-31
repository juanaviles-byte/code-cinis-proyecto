package nexo.motor;

/** Cuentas de 3D. Matrices de 16 números por columnas, como las usan ambos motores. */
public final class Mate {
    private Mate() {}
    public static float[] identidad() { float[] m = new float[16]; m[0] = m[5] = m[10] = m[15] = 1; return m; }

    public static void por(float[] r, float[] a, float[] b) {
        for (int c = 0; c < 4; c++) for (int f = 0; f < 4; f++)
            r[c * 4 + f] = a[f] * b[c * 4] + a[4 + f] * b[c * 4 + 1] + a[8 + f] * b[c * 4 + 2] + a[12 + f] * b[c * 4 + 3];
    }
    public static float[] por(float[] a, float[] b) { float[] r = new float[16]; por(r, a, b); return r; }
    public static float[] mover(float x, float y, float z) { float[] m = identidad(); m[12] = x; m[13] = y; m[14] = z; return m; }
    public static float[] escalar(float x, float y, float z) { float[] m = identidad(); m[0] = x; m[5] = y; m[10] = z; return m; }

    /** Giro en grados alrededor de un eje (0 = x, 1 = y, 2 = z). */
    public static float[] girar(int eje, float grados) {
        double a = Math.toRadians(grados); float c = (float) Math.cos(a), s = (float) Math.sin(a);
        float[] m = identidad(); int i = (eje + 1) % 3, j = (eje + 2) % 3;
        m[i * 4 + i] = c; m[i * 4 + j] = s; m[j * 4 + i] = -s; m[j * 4 + j] = c;
        return m;
    }
    public static float[] cadena(float[]... ms) { float[] r = ms[0]; for (int i = 1; i < ms.length; i++) r = por(r, ms[i]); return r; }

    public static float[] perspectiva(float gradosAlto, float aspecto, float cerca, float lejos) {
        float f = (float) (1 / Math.tan(Math.toRadians(gradosAlto) / 2)); float[] m = new float[16];
        m[0] = f / aspecto; m[5] = f; m[10] = (lejos + cerca) / (cerca - lejos); m[11] = -1; m[14] = 2 * lejos * cerca / (cerca - lejos);
        return m;
    }
    public static float[] caja(float izq, float der, float aba, float arr, float cerca, float lejos) {
        float[] m = identidad();
        m[0] = 2 / (der - izq); m[5] = 2 / (arr - aba); m[10] = -2 / (lejos - cerca);
        m[12] = -(der + izq) / (der - izq); m[13] = -(arr + aba) / (arr - aba); m[14] = -(lejos + cerca) / (lejos - cerca);
        return m;
    }
    public static float[] mirar(float ex, float ey, float ez, float cx, float cy, float cz, float ux, float uy, float uz) {
        float[] f = unitario(cx - ex, cy - ey, cz - ez), s = unitario(f[1] * uz - f[2] * uy, f[2] * ux - f[0] * uz, f[0] * uy - f[1] * ux);
        float[] u = {s[1] * f[2] - s[2] * f[1], s[2] * f[0] - s[0] * f[2], s[0] * f[1] - s[1] * f[0]};
        float[] m = identidad();
        for (int i = 0; i < 3; i++) { m[i * 4] = s[i]; m[i * 4 + 1] = u[i]; m[i * 4 + 2] = -f[i]; }
        m[12] = -(s[0] * ex + s[1] * ey + s[2] * ez); m[13] = -(u[0] * ex + u[1] * ey + u[2] * ez); m[14] = f[0] * ex + f[1] * ey + f[2] * ez;
        return m;
    }
    public static float[] unitario(float x, float y, float z) { float l = (float) Math.sqrt(x * x + y * y + z * z); if (l < 1e-9f) return new float[] {0, 1, 0}; return new float[] {x / l, y / l, z / l}; }

    /** Inversa de un movimiento rígido o con escala. */
    public static float[] inversa(float[] m) {
        float[] r = new float[16]; double[][] a = new double[4][8];
        for (int f = 0; f < 4; f++) { for (int c = 0; c < 4; c++) a[f][c] = m[c * 4 + f]; a[f][4 + f] = 1; }
        for (int i = 0; i < 4; i++) {
            int p = i; for (int f = i + 1; f < 4; f++) if (Math.abs(a[f][i]) > Math.abs(a[p][i])) p = f;
            double[] t = a[i]; a[i] = a[p]; a[p] = t;
            double d = a[i][i]; for (int c = 0; c < 8; c++) a[i][c] /= d;
            for (int f = 0; f < 4; f++) if (f != i) { double k = a[f][i]; for (int c = 0; c < 8; c++) a[f][c] -= k * a[i][c]; }
        }
        for (int f = 0; f < 4; f++) for (int c = 0; c < 4; c++) r[c * 4 + f] = (float) a[f][4 + c];
        return r;
    }
    public static float[] aplicar(float[] m, float x, float y, float z, float w) {
        float[] r = new float[4]; for (int f = 0; f < 4; f++) r[f] = m[f] * x + m[4 + f] * y + m[8 + f] * z + m[12 + f] * w; return r;
    }

    public static float topar(float x, float a, float b) { return x < a ? a : Math.min(x, b); }
    public static float mezcla(float a, float b, float t) { return a + (b - a) * t; }
    /** Avance suave de 0 a 1 mientras x va de a hasta b. */
    public static float paso(float a, float b, float x) { float t = topar((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); }

    static float azar(int x, int y, int s) { int h = x * 374761393 + y * 668265263 + s * 1274126177; h = (h ^ (h >>> 13)) * 1274126177; return ((h ^ (h >>> 16)) & 0xffffff) / 16777215f; }
    /** Ruido suave que se repite cada «vuelta» casillas, para que las texturas no muestren costuras. */
    static float ruido(float x, float y, int vueltaX, int vueltaY, int s) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y); float fx = x - ix, fy = y - iy;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        int x0 = Math.floorMod(ix, vueltaX), x1 = (x0 + 1) % vueltaX, y0 = Math.floorMod(iy, vueltaY), y1 = (y0 + 1) % vueltaY;
        return mezcla(mezcla(azar(x0, y0, s), azar(x1, y0, s), fx), mezcla(azar(x0, y1, s), azar(x1, y1, s), fx), fy);
    }
    /** Vaivén que nunca se repite igual: tres ondas sin medida común. */
    public static float vaiven(float t) { return (float) (Math.sin(t) * .55 + Math.sin(t * 1.618 + 1.3) * .3 + Math.sin(t * .377 + 4.1) * .15); }
}
