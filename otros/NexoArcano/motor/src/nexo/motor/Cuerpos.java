package nexo.motor;

import nexo.nuevo.*;

/** Los cuerpos de las páginas del juego, de pie sobre la hoja: los mismos bloques, la misma luz y la misma sombra que las maquetas del libro. Gemelo de «CuerposBloques». */
final class Cuerpos extends Dinamica {
    /** Pasa las caras a la malla del libro. */
    static final class Pinta implements Escenario.Pone {
        final Malla m; Pinta(Malla m) { this.m = m; } @Override public void vaciar() { m.vaciar(); } @Override public void listo() { m.listo(); }
        @Override public void cara(float[] p, int i, float nx, float ny, float nz, int color, boolean luz) {
            float tx = p[i + 3] - p[i], ty = p[i + 4] - p[i + 1], tz = p[i + 5] - p[i + 2], l = (float) Math.sqrt(tx * tx + ty * ty + tz * tz) + 1e-6f; int c = Malla.rgb(color, luz ? .8f : 0), a = m.nv, h = Math.round(p[i] * 7) * 374761393 + Math.round(p[i + 1] * 7) * 668265263 + Math.round(p[i + 2] * 7) * 1274126177; h = (h ^ h >>> 13) * 1274126177; float u = (h >>> 8 & 7) / 8f, w = (h >>> 16 & 7) / 8f; // cada bloquecillo toma su trozo de la misma piedra que las maquetas
            for (int k = 0; k < 4; k++) m.punto(p[i + k * 3], p[i + k * 3 + 1], p[i + k * 3 + 2], nx, ny, nz, tx / l, ty / l, tz / l, u + (k == 1 || k == 2 ? .125f : 0), w + (k > 1 ? .125f : 0), c); m.cuadro(a, a + 1, a + 2, a + 3);
        }
    }
    private final Pinta firme = new Pinta(new Malla()), cae = new Pinta(new Malla()), sueltos = new Pinta(new Malla()), rejilla = new Pinta(new Malla()); private final Escena.Pieza[] p; private final Armador arma = new Armador(); private final Bloquecillos salta = new Bloquecillos(120); private Escenario.Rejilla puesta; private float k, x, z, va, vx, vz; private String visto = ""; private float[] hueco; private boolean estrena; private final java.util.Random azar = new java.util.Random(3);
    Cuerpos(Escena e) { super(e); p = new Escena.Pieza[] {e.obra("bulto", firme.m), e.obra("bulto al caer", cae.m), e.obra("bloquecillos", sueltos.m), e.obra("materia suelta", rejilla.m)}; p[2].sombra = false; }
    @Override void entrar() { Bulto b = arma.bulto(); if (b != null) arma.pon(b); } @Override void salir() { oculta(); } @Override void oculta() { for (Escena.Pieza q : p) q.visible = false; }
    @Override void actualizar(float dt, float esta) {
        Escenario s = e.cuaderno(); Bulto b = s == null ? arma.bulto() : s.bulto; if (b == null || esta < .02f) { oculta(); return; } if (b != arma.bulto()) { arma.pon(b); visto = ""; estrena = !b.sigue; if (estrena) salta.quita(); }
        if (esta > .6f) arma.vive(dt, firme, cae); ajusta(b, s); float f = 1 - (float) Math.exp(-dt * 9); if (estrena) { f = 1; estrena = false; } k += (va - k) * f; x += (vx - x) * f; z += (vz - z) * f;
        float al = s == null ? b.alza : s.alza, g = s == null ? 0 : s.gira, t = k * (.3f + .7f * esta); float[] m = matriz(b, x, z, t, g, al); for (Escena.Pieza q : p) { q.matriz = m; q.visible = true; }
        if (s != null) { s.matriz = e.camara(m); Integer n; while ((n = s.golpes.poll()) != null) golpe(b, n); Escenario.Rejilla r = s.rejilla; if (r != puesta) { puesta = r; if (r == null) { rejilla.vaciar(); rejilla.listo(); } else r.arma(rejilla); } s.cuadro(System.nanoTime()); }
        salta.piso = b.abajo; salta.peso = b.radio * 3.4f; if (salta.vive(dt)) salta.arma(sueltos); p[1].visible = !arma.lista(); p[2].visible = salta.cuantos() > 0; p[3].visible = puesta != null; float[] h = Mate.aplicar(m, 0, b.arriba, b.radio * .5f, 1); e.alumbrar(h[0] + 3, h[1] + 7, h[2] + 4, 30 * esta);
    }
    /** Del propio cuerpo salen bloquecillos de su color. */ private void golpe(Bulto b, int n) { for (int i = 0; i < n && b.cuantas > 0; i++) { int j = azar.nextInt(b.cuantas) * 12, c = j / 12; float l = Math.abs(b.p[j + 3] - b.p[j]) + Math.abs(b.p[j + 4] - b.p[j + 1]) + Math.abs(b.p[j + 5] - b.p[j + 2]); salta.suelta((b.p[j] + b.p[j + 6]) / 2, (b.p[j + 1] + b.p[j + 7]) / 2, (b.p[j + 2] + b.p[j + 8]) / 2, l * 1.2f, b.radio * 1.7f, b.color[c], b.luz[c]); } }
    private float[] matriz(Bulto b, float x, float z, float k, float gira, float alza) { double i = Math.PI / 2 - alza; float alto = e.magia.papel + .22f + k * ((b.arriba - b.abajo) / 2 * Math.abs((float) Math.cos(i)) + b.radio * Math.abs((float) Math.sin(i))); return Mate.cadena(Mate.mover(x, alto, z), Mate.girar(0, -90 + (float) Math.toDegrees(alza)), Mate.girar(1, (float) Math.toDegrees(gira)), Mate.escalar(k, k, k), Mate.mover(0, -(b.abajo + b.arriba) / 2, 0)); }
    /** Busca el tamaño y el lugar con que el cuerpo cabe entero en su recuadro, visto en perspectiva y en cualquier giro. */
    private void ajusta(Bulto b, Escenario s) {
        if (s != null) hueco = s.hueco; if (hueco == null) return; float asp = e.aspecto(), papel = e.magia.papel; float[] o = e.enPantalla(0, papel, 0, asp), q = e.enPantalla(9, papel, 9, asp); String n = Math.round(o[0] * 500) + " " + Math.round(o[1] * 500) + " " + Math.round(q[0] * 500) + " " + Math.round(q[1] * 500) + " " + Math.round(hueco[0] * 900) + " " + Math.round(hueco[1] * 900) + " " + Math.round(hueco[2] * 900) + " " + Math.round(hueco[3] * 900); if (n.equals(visto)) return; visto = n;
        float ux = (q[0] - o[0]) / 9, uz = (q[1] - o[1]) / 9, cx = hueco[0] + hueco[2] / 2, cy = hueco[1] + hueco[3] / 2; va = .1f; vx = (cx - o[0]) / ux; vz = (cy - o[1]) / uz;
        for (int v = 0; v < 14; v++) { float[] m = e.camara(matriz(b, vx, vz, va, 0, b.alza)); float x0 = 9, x1 = -9, y0 = 9, y1 = -9; for (int i = 0; i < 24; i++) { double a = i * Math.PI / 6; float[] c = Mate.aplicar(m, (float) Math.cos(a) * b.radio, i < 12 ? b.abajo : b.arriba, (float) Math.sin(a) * b.radio, 1); float px = .5f + .5f * c[0] / c[3], py = .5f - .5f * c[1] / c[3]; x0 = Math.min(x0, px); x1 = Math.max(x1, px); y0 = Math.min(y0, py); y1 = Math.max(y1, py); }
            va *= Mate.mezcla(1, Math.min(hueco[2] / (x1 - x0), hueco[3] / (y1 - y0)), .85f); vx += (cx - (x0 + x1) / 2) / ux * .8f; vz += (cy - (y0 + y1) / 2) / uz * .8f; }
    }
}
