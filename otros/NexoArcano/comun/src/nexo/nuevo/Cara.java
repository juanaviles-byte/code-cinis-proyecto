package nexo.nuevo;

import java.io.IOException;
import java.util.*;

/** El rostro puesto, en cajas, con sus gestos. Lo usan la página y el artefacto de las dos vistas, para que siempre sea el mismo. Todo se mueve a saltos de un cuarto de cuadrito. */
public final class Cara {
    public interface Trae { byte[] leer(String nombre) throws IOException; }
    /** Una cara de cuadrito: cuatro esquinas vistas desde afuera, en el orden contrario al reloj. */ public interface Cuadro { void da(float[] p, float nx, float ny, float nz, int color, boolean luz); }
    /** De la barbilla a la corona, y dónde está la piedra de la frente. */ public static final float ABAJO = -7.6f, ALTO = 33.6f, FRENTE = 15.5f;
    private final Trae trae; private final Map<String, Modelo> todos = new HashMap<>(); private Modelo m, antes; /** Cuánto falta para que el rostro nuevo tape al anterior, de 8 a 0. */ private float falta; private String id = "", gesto = "calma"; private int visto = -1; private float[][] va = new float[0][4], ya = new float[0][4]; private float reloj, parpadea = 3, mx, my;
    private static final float[] NADA = new float[4];
    public Cara(Trae t) throws IOException { trae = t; elige("madre"); }
    /** «n» es la ruta sin terminación. */ public static Modelo modelo(Trae t, String n) throws IOException { Textos.Foto a = Textos.Foto.leer(t.leer(n + ".png")), b = Textos.Foto.leer(t.leer(n + "_luz.png")); return new Modelo(new String(t.leer(n + ".txt"), java.nio.charset.StandardCharsets.UTF_8), a.px, b.px, a.an, a.al); }
    private void elige(String n) throws IOException { if (n.equals(id)) return; Modelo q = todos.get(n); if (q == null) { q = modelo(trae, "comun/datos/autor/mascara/mascara_" + n); todos.put(n, q); } antes = m; falta = antes == null ? 0 : 8; id = n; m = q; va = new float[m.grupos.size()][4]; ya = new float[va.length][4]; for (float[] f : ya) f[0] = 99; }
    public void gesto(String g) { gesto = g; } /** Hacia dónde miran los ojos, de -1 a 1. */ public void mira(float x, float y) { mx = Math.max(-1, Math.min(1, x)); my = Math.max(-1, Math.min(1, y)); }
    /** Verdadero si algo saltó y hay que volver a armarla. */
    public boolean vive(float dt) {
        if (Datos.JUEGO.cambio != visto) { visto = Datos.JUEGO.cambio; String n = Datos.en(Datos.JUEGO.partes("rostro"), 0); try { elige(n.isEmpty() ? "madre" : n); } catch (IOException | RuntimeException e) { /* un rostro que no conozco: queda el que estaba */ } }
        reloj += dt; if ((parpadea -= dt) < 0) parpadea = 3 + 3 * (float) Math.abs(Math.sin(reloj * 7)); float s = 1 - (float) Math.exp(-dt * 12); boolean salto = false; if (falta > 0) { int f = (int) Math.ceil(falta); falta = Math.max(0, falta - dt * 10); salto = f != (int) Math.ceil(falta); }
        String juego = Datos.en(Datos.JUEGO.partes("rostro"), 1), g = gesto.equals("calma") && !juego.isEmpty() ? juego : gesto; // en calma, el gesto que tiene en el juego
        for (int i = 0; i < va.length; i++) { float[] q = lugar(m.grupos.get(i), g, reloj, parpadea < .13f, mx, my), v = va[i], y = ya[i]; for (int k = 0; k < 3; k++) { v[k] += (q[k] - v[k]) * s; float c = Math.round(v[k] * 4) / 4f; if (c != y[k]) { y[k] = c; salto = true; } } if (y[3] != q[3]) { y[3] = q[3]; salto = true; } } return salto;
    }
    /** Los gestos que ya conoce el juego: cuánto se corre cada parte y si se esconde. Uno que no se conozca deja el rostro en calma. */
    static float[] lugar(String g, String como, float reloj, boolean cierra, float mx, float my) {
        float x = 0, y = 0, z = 0, no = 0; int lado = g.endsWith("_d") ? -1 : 1; boolean duelo = como.equals("desafio"), conjura = como.equals("conjuro"), duele = como.equals("herida"), abre = como.equals("abierta");
        if (g.startsWith("ceja")) { y = duelo ? -1.25f : conjura || abre ? 1 : duele ? .75f : 0; x = duelo ? -.5f * lado : 0; } else if (g.startsWith("parp")) y = cierra ? -2.25f : duelo ? .25f : duele ? -1.5f : 2.25f; else if (g.startsWith("pup")) { x = mx; y = my + (duele ? -.75f : 0); }
        else if (g.equals("menton") || g.equals("boca")) y = abre ? -2.75f : conjura ? -1.5f : duele ? -.75f : 0; else if (g.equals("puntadas")) no = abre || conjura ? 1 : 0; else if (g.equals("puerta")) { y = conjura || abre ? 2.25f : 0; z = conjura || abre ? 1.25f : 0; } else if (g.startsWith("mej")) x = abre ? lado : 0; return new float[] {x, y, z, no};
    }
    /** Entrega las caras a escala «k», con la barbilla en cero. Al cambiar de rostro, los cuadritos del nuevo van tapando los del anterior: nunca queda un hueco. */
    public void arma(float k, Cuadro c) { int f = (int) Math.ceil(falta); if (f > 0) pone(antes, k, c, f, true); else antes = null; pone(m, k, c, f, false); }
    private void pone(Modelo m, float k, Cuadro c, int f, boolean viejo) { float[] p = new float[12]; m.cuadros((g, q, nx, ny, nz, col, luz) -> { if (f > 0) { int h = Math.round(q[0]) * 374761393 + Math.round(q[1]) * 668265263; h = (h ^ h >>> 13) * 1274126177; if ((((h ^ h >>> 16) & 7) < f) != viejo) return; } float[] v = viejo ? NADA : ya[g]; if (v[3] > 0) return; for (int i = 0; i < 12; i += 3) { p[i] = (q[i] + v[0]) * k; p[i + 1] = (q[i + 1] + v[1] - ABAJO) * k; p[i + 2] = (q[i + 2] + v[2]) * k; } c.da(p, nx, ny, nz, col, luz); }); }
}
