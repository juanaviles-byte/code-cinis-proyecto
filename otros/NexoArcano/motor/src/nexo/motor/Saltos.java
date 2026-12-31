package nexo.motor;

import nexo.nuevo.*;

/** Los bloquecillos de los juegos del libro: al arrastrar saltan del bloque que roza el dedo, al aceptar brotan de toda la obra y al negar caen unos pocos. La obra no cambia. */
final class Saltos {
    private final Obra o; private final Escena.Pieza p; private final Cuerpos.Pinta malla = new Cuerpos.Pinta(new Malla()); private final Bloquecillos salta = new Bloquecillos(90); private final java.util.Random azar = new java.util.Random(5); private float[] antes; private float sigue; private static final float LADO = .34f;
    Saltos(Obra o, String n) { this.o = o; p = o.e.obra(n + " bloquecillos", malla.m); p.sombra = false; salta.peso = 26; }
    void oculta() { p.visible = false; antes = null; } void quita() { salta.quita(); antes = null; } void suelta() { antes = null; }
    void vive(float dt) { if (antes != null && (sigue += dt) > .15f) { sigue = 0; uno(antes, 1); } /* sostener también suelta */ salta.piso = o.m.hay(o.m.ancho / 2, 0, o.m.fondo / 2) ? 1 : 0; if (salta.vive(dt)) salta.arma(malla); p.matriz = o.mat; p.visible = salta.cuantos() > 0; }
    /** El dedo pasa por encima: uno o dos cada medio bloque. Al aire, chispas de la clase. */
    void roza(float x, float y, float asp) {
        if (o.m.avance < 1) return; float[] q = toca(x, y, asp); if (antes != null && Math.hypot(Math.hypot(q[0] - antes[0], q[1] - antes[1]), q[2] - antes[2]) < .55f) return; antes = q; sigue = 0; uno(q, q[3] < 0 ? 1 : 2);
    }
    private void uno(float[] q, int n) { int c = q[3] < 0 ? o.e.magia.chispaB : (int) q[3]; for (; n > 0; n--) salta.suelta(q[0], q[1], q[2], LADO, 7, c & 0xffffff, q[3] < 0 || q[4] > .2f); }
    /** El primer bloque o grano que encuentra el dedo: su lugar, su color y su luz; sin color si no toca nada. */
    private float[] toca(float x, float y, float asp) {
        float[] inv = Mate.inversa(o.mat), r = o.e.rayo(x, y, asp), a = Mate.aplicar(inv, r[0], r[1], r[2], 1), b = Mate.aplicar(inv, r[3], r[4], r[5], 1); float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz); dx /= l; dy /= l; dz /= l; float medio = (o.m.ancho / 2f - a[0]) * dx + (o.m.alto / 2f - a[1]) * dy + (o.m.fondo / 2f - a[2]) * dz, R = o.m.ancho + o.m.alto + o.m.fondo; float[] g = o.grano(x, y, asp);
        for (float t = medio - R / 2; t < medio + R / 2; t += .3f) { float px = a[0] + dx * t, py = a[1] + dy * t, pz = a[2] + dz * t; if (g != null && pz <= g[2]) return g; int c = o.m.en((int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz)); if (c != 0) return new float[] {px - dx * .4f, py - dy * .4f, pz - dz * .4f, c & 0xffffff, 0}; }
        return g != null ? g : new float[] {a[0] + dx * medio, a[1] + dy * medio, a[2] + dz * medio, -1, 1};
    }
    void contesta(boolean si) { for (int i = si ? 44 : 12; i > 0; i--) { float[] g = i % 2 == 0 ? o.grano() : null; if (g == null) g = bloque(); if (g != null) salta.suelta(g[0], g[1], g[2], LADO * (si ? 1.2f : 1), si ? 13 : 4, (int) g[3], g[4] > .2f); } }
    /** Un bloque cualquiera que tenga aire encima. */ private float[] bloque() { Maqueta m = o.m; for (int k = 0; k < 60; k++) { int x = azar.nextInt(m.ancho), y = azar.nextInt(m.alto), z = azar.nextInt(m.fondo), c = m.en(x, y, z); if (c != 0 && !m.hay(x, y + 1, z)) return new float[] {x + .5f, y + 1.2f, z + .5f, c & 0xffffff, 0}; } return null; }
}
