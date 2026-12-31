package nexo.motor;

import java.util.*;

/** Lo que muestran las cintas Hoy, Árbol y Misiones: ocupa el lugar de la llama y se mueve según lo que es. */
final class Paisaje extends Obra {
    static final int HOY = 0, ARBOL = 1, ISLA = 2; private final int cual; private Aspecto aspecto; private volatile Maqueta nueva; private volatile List<float[]> nuevas; private List<float[]> puntas = new ArrayList<>(); private Thread obrero;
    Paisaje(Escena e, int cual) {
        super(e, cual == HOY ? "hoy" : cual == ARBOL ? "árbol de brasas" : "isla", cual == HOY ? Maquetas.hoy() : cual == ARBOL ? new Maqueta(Maquetas.AX, Maquetas.AY, Maquetas.AZ) : new Maqueta(Maquetas.ISLA, 14, Maquetas.ISLA)); this.cual = cual;
        inclina = cual == ARBOL ? 62 : 48; tiempo = cual == ARBOL ? 3.2f : 2.4f; giro = cual == HOY ? 38 : 0; if (cual != ARBOL) techo = cual == HOY ? 18 : 10; if (cual == ISLA) radio = 11.4f; rueda = cual != ARBOL;
    }
    /** Arma la versión de otra clase aparte, para que el libro no se detenga. */
    void preparar(Aspecto a) { if (cual == HOY) return; esperar(); obrero = new Thread(() -> { List<float[]> p = new ArrayList<>(); Maqueta q = cual == ARBOL ? Maquetas.arbol(a.arbol, p) : Maquetas.isla(a.senda); nuevas = p; nueva = q; }, "paisaje"); obrero.start(); aspecto = a; }
    private void esperar() { if (obrero != null) try { obrero.join(); } catch (InterruptedException x) { Thread.currentThread().interrupt(); } obrero = null; }
    @Override void entrar() { esperar(); if (nueva != null) { m.tomar(nueva); puntas = nuevas; nueva = null; } super.entrar(); if (cual != HOY) giro = cual == ARBOL ? 0 : -14; }
    @Override void actualizar(float dt, float esta) {
        float t = e.hora; if (cual == ARBOL) { giro = Mate.topar(giro, -40, 40); if (!sobre) giro *= (float) Math.exp(-dt * 1.2f); mece = 1.5f * Mate.vaiven(t * .8f) + .6f * Mate.vaiven(t * 1.9f) + e.inclinada() * 3; }
        colocar(dt, esta); if (!p.visible || m.avance < .6f) return; float q = Mate.paso(.6f, 1, m.avance) * esta, k = escala; Magia g = e.magia;
        if (cual == HOY) { // nube con lluvia y un sol, prendidos del mismo mundo
            for (int i = 0; i < 20; i++) { float[] a = punto(1.5f + 6.5f * Mate.azar(i, 1, 80) + 1.2f * Mate.vaiven(t * .3f), 16.4f + 1.7f * Mate.azar(i, 2, 80), 2 + 4 * Mate.azar(i, 3, 80)); g.cubo(a[0], a[1], a[2], k * (1.5f + 1.1f * Mate.azar(i, 4, 80)) * q, i % 3 == 0 ? 0xdfe8f2 : 0xffffff, .10f); }
            for (int i = 0; i < 16; i++) { float f = (t * .9f + Mate.azar(i, 5, 80)) % 1; float[] a = punto(1.5f + 6 * Mate.azar(i, 6, 80), 15.5f - f * 11, 2 + 4 * Mate.azar(i, 7, 80)); g.cubo(a[0], a[1], a[2], k * .42f * q, 0x6fb4ea, .35f); }
            float[] s = punto(16.5f, 17.5f, 3); for (int i = 0; i < 9; i++) { double r = t * .35 + i * Math.PI / 4; float d = i == 8 ? 0 : k * (2.4f + .25f * Mate.vaiven(t * 2 + i)); g.cubo(s[0] + (float) Math.cos(r) * d, s[1], s[2] + (float) Math.sin(r) * d, k * (i == 8 ? 2.7f : .8f) * q, i == 8 ? 0xffe27a : 0xffb83a, 1); }
        } else if (cual == ARBOL) { // las brasas de las puntas respiran por turnos; de cada una sube una chispa
            int n = puntas.size(); for (int i = 0; i < n; i++) { float[] c = puntas.get(i); float late = Mate.paso(.2f, 1, .5f + .5f * (float) Math.sin(t * 1.7f - i * 1.3f)), f = (t * .32f + Mate.azar(i, 1, 81)) % 1; float[] a = punto(c[0], c[1], c[2]); g.cubo(a[0], a[1], a[2], k * (1.9f + 1.5f * late) * q, late > .5f ? 0xffe08a : aspecto.arbol[3], .7f + .3f * late); a = punto(c[0] + 1.4f * Mate.vaiven(t * 1.4f + i), c[1] + 1 + f * 7, c[2] + 1); g.cubo(a[0], a[1], a[2], k * .9f * (1 - f) * q, Magia.tono(.15f + .7f * f), 1 - f); }
            for (int i = 0; i < 14; i++) { float f = (t * .11f + Mate.azar(i, 2, 81)) % 1; boolean hoja = aspecto.arbol[2] != 0; float[] a = punto(6 + 31 * Mate.azar(i, 3, 81) + 3 * Mate.vaiven(t * .9f + i), 38 * (1 - f), 6 + 8 * Mate.azar(i, 4, 81)); g.cubo(a[0], a[1], a[2], k * 1.1f * q * Mate.paso(0, .1f, f) * (1 - Mate.paso(.9f, 1, f)), hoja ? aspecto.arbol[2] : i % 3 == 0 ? 0xff8a30 : 0x8f8780, hoja ? .15f : i % 3 == 0 ? .8f : 0); }
            float[] c = punto(Maquetas.AX / 2f, 30, 12); e.alumbrar(c[0], c[1] + 3, c[2], 48 * q);
        } else { // una luz recorre la senda y enciende las huellas al pasar
            float u = Math.min(1, (t * .13f % 1) * 1.25f), llega = Mate.paso(.96f, 1, u), base = 4; for (int i = 0; i < 15; i++) { float v = (i + .5f) / 15, pasa = u < v ? 0 : 1 - Mate.topar((u - v) * 2.2f, 0, .8f), x = Maquetas.sendaX(v), z = Maquetas.sendaZ(v), an = (float) Math.atan2(Maquetas.sendaZ(v + .02f) - z, .32f) + 1.57f; int l = i % 2 * 2 - 1; for (int j = 0; j < 2; j++) { float[] a = punto(x + .5f + l * .42f * (float) Math.cos(an) + j * .5f * (float) Math.sin(an), base + .08f, z + .5f + l * .42f * (float) Math.sin(an) - j * .5f * (float) Math.cos(an)); g.cubo(a[0], a[1], a[2], k * (j == 0 ? .5f : .36f) * q, Aspecto.mezcla(0x3f2d1c, 0xffd277, pasa), pasa); } }
            float x = Maquetas.sendaX(u) + .5f, z = Maquetas.sendaZ(u) + .5f; for (int i = 0; i < 10; i++) { float r = i == 0 ? 0 : .55f + .35f * Mate.azar(i, 1, 87); float[] a = punto(x + r * (float) Math.cos(t * 3 + i * 2.1f), base + 1.5f + .35f * Mate.vaiven(t * 4) + (i == 0 ? 0 : .7f * Mate.vaiven(t * 2.3f + i * 1.7f)), z + r * (float) Math.sin(t * 3 + i * 2.1f)); g.cubo(a[0], a[1], a[2], k * (i == 0 ? 1.1f + .5f * llega : .32f) * q, i == 0 ? 0xfff0b0 : 0xffc45a, 1); }
            float[] a = punto(x, base + 2, z); e.alumbrar(a[0], a[1] + 1.4f, a[2], (26 + 26 * llega) * q); for (int i = 0; i < 16; i++) { int nube = i / 8, j = i % 8; float f = (t * .035f + nube * .55f) % 1; a = punto(1 + 19 * f + (j % 4) * 1.25f + .4f * Mate.azar(i, 1, 88), 12.4f + nube * 1.5f + (j > 3 ? .9f : 0), 4 + nube * 7 + 1.5f * Mate.azar(i, 4, 88)); g.cubo(a[0], a[1], a[2], k * (j > 3 && j % 4 != 1 && j % 4 != 2 ? 1.1f : 1.75f) * q * Mate.paso(0, .15f, f) * (1 - Mate.paso(.82f, 1, f)), j % 3 == 0 ? 0xe3ebf4 : 0xffffff, .10f); }
        }
    }
}
