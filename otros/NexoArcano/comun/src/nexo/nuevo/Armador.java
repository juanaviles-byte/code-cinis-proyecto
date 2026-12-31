package nexo.nuevo;

/** Arma un bulto de a poco: lo que ya llegó va a una malla que solo crece, y lo que viene cayendo a otra chica. Cuando termina no gasta nada. Es el mismo en las dos vistas. */
public final class Armador {
    private static final float CAE = .10f, DURA = 1.5f; private Bulto b; private int[] fila = {}; private int puestas, cuadro; private float t; private boolean nuevo, lista = true; private final float[] q = new float[12]; private static final int[][] LADOS = {{0, 0, 1}, {0, 1, 0}, {1, 0, 0}, {-1, 0, 0}};
    public Bulto bulto() { return b; } public boolean lista() { return lista; }
    public void pon(Bulto x) { b = x; nuevo = true; lista = false; t = 0; puestas = 0; long[] o = new long[x.cuantas]; for (int i = 0; i < o.length; i++) o[i] = (long) (Math.max(0, x.orden[i] + 1e-4f) * 1e6f) << 32 | i; java.util.Arrays.sort(o); fila = new int[o.length]; for (int i = 0; i < o.length; i++) fila[i] = (int) o[i]; }
    /** Lo termina de una vez. */ public void ya() { t = 9; }
    public void vive(float dt, Escenario.Pone firme, Escenario.Pone cae) {
        if (lista || b == null) return; if (nuevo) { nuevo = false; firme.vaciar(); } t += dt / DURA; int hasta = puestas; while (hasta < fila.length && b.orden[fila[hasta]] <= t - CAE) hasta++; boolean fin = hasta == fila.length;
        if (hasta > puestas && (puestas == 0 || fin || ++cuadro % 6 == 0)) { for (; puestas < hasta; puestas++) una(firme, fila[puestas]); firme.listo(); } else if (fin) firme.listo();
        cae.vaciar(); for (int i = puestas; i < fila.length; i++) { int f = fila[i]; float e = (t - b.orden[f]) / CAE; if (e <= 0) break; if (e >= 1) { una(cae, f); continue; } cubo(cae, f, e); } cae.listo(); lista = fin;
    }
    private void una(Escenario.Pone m, int f) { m.cara(b.p, f * 12, b.n[f * 3], b.n[f * 3 + 1], b.n[f * 3 + 2], b.color[f], b.luz[f]); }
    /** Lo que viene en camino es un bloquecillo entero, que crece mientras cae a su lugar. */
    private void cubo(Escenario.Pone m, int f, float e) { int i = f * 12; float[] p = b.p; float x = (p[i] + p[i + 6]) / 2, y = (p[i + 1] + p[i + 7]) / 2, z = (p[i + 2] + p[i + 8]) / 2, l = .5f * (float) Math.sqrt((p[i + 3] - p[i]) * (p[i + 3] - p[i]) + (p[i + 4] - p[i + 1]) * (p[i + 4] - p[i + 1]) + (p[i + 5] - p[i + 2]) * (p[i + 5] - p[i + 2])), h = l * (.3f + .7f * e); y += (1 - e) * (1 - e) * b.radio * .22f; for (int[] d : LADOS) { Bulto.cara(q, 0, x - b.n[f * 3] * h, y - b.n[f * 3 + 1] * h, z - b.n[f * 3 + 2] * h, h, d); m.cara(q, 0, d[0], d[1], d[2], b.color[f], b.luz[f]); } }
}
