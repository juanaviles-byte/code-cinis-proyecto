package nexo.nuevo;

import java.util.Random;

/** Bloquecillos que saltan, caen, rebotan y se achican hasta irse. Los usan los cuerpos del cuaderno y los juegos de las dos vistas. Quietos no gastan nada. */
public final class Bloquecillos {
    private final int cabe; private final float[] x, y, z, vx, vy, vz, lado, vida; private final int[] color; private final boolean[] luz; private int n; private final Random r = new Random(11); private final float[] q = new float[12]; private boolean habia;
    /** La fuerza que tira hacia abajo y el piso donde rebotan. */ public float peso = 30, piso = 0; private static final int[][] D = {{0, 0, 1}, {0, 1, 0}, {-1, 0, 0}, {1, 0, 0}, {0, 0, -1}};
    public Bloquecillos(int cabe) { this.cabe = cabe; x = new float[cabe]; y = new float[cabe]; z = new float[cabe]; vx = new float[cabe]; vy = new float[cabe]; vz = new float[cabe]; lado = new float[cabe]; vida = new float[cabe]; color = new int[cabe]; luz = new boolean[cabe]; }
    public int cuantos() { return n; } public void quita() { n = 0; }
    /** Uno que sale de ahí con esa fuerza hacia afuera. */
    public void suelta(float a, float b, float c, float mide, float fuerza, int rgb, boolean alumbra) { int i = n < cabe ? n++ : r.nextInt(cabe); x[i] = a; y[i] = b; z[i] = c; double g = r.nextDouble() * Math.PI * 2; float f = fuerza * (.35f + .65f * r.nextFloat()); vx[i] = f * .7f * (float) Math.cos(g); vz[i] = f * .5f * (float) Math.abs(Math.sin(g)); vy[i] = f * (.5f + .6f * r.nextFloat()); lado[i] = mide * (.7f + .5f * r.nextFloat()); vida[i] = .9f + .8f * r.nextFloat(); color[i] = Granos.luz(rgb, .85f + .3f * r.nextFloat()) & 0xffffff; luz[i] = alumbra; }
    /** Verdadero si hay que volver a armar la malla. */
    public boolean vive(float dt) {
        boolean cambio = n > 0 || habia; habia = n > 0; for (int i = 0; i < n; i++) { vida[i] -= dt; if (vida[i] <= 0) { n--; x[i] = x[n]; y[i] = y[n]; z[i] = z[n]; vx[i] = vx[n]; vy[i] = vy[n]; vz[i] = vz[n]; lado[i] = lado[n]; vida[i] = vida[n]; color[i] = color[n]; luz[i] = luz[n]; i--; continue; } vy[i] -= peso * dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt; z[i] += vz[i] * dt; float s = piso + lado[i] / 2; if (y[i] < s) { y[i] = s; vy[i] = vy[i] < -peso * .06f ? -vy[i] * .42f : 0; vx[i] *= .6f; vz[i] *= .6f; } } return cambio;
    }
    public void arma(Escenario.Pone m) { m.vaciar(); for (int i = 0; i < n; i++) { float h = lado[i] * Math.min(1, vida[i] * 3.5f) / 2; for (int[] d : D) { Bulto.cara(q, 0, x[i], y[i], z[i], h, d); m.cara(q, 0, d[0], d[1], d[2], color[i], luz[i]); } } m.listo(); }
}
