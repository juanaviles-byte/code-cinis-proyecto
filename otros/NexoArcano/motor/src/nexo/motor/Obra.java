package nexo.motor;

/** Una maqueta de bloques de pie sobre la página, que se gira con el dedo. */
abstract class Obra extends Dinamica {
    Maqueta m; final Escena.Pieza p, p2; float giro, giroV, zoom = 1, inclina = 50, tiempo = 2.2f; float niega = 9, corre, alza; boolean rueda = true, sobre; float escala = 1; float[] mat = Mate.identidad(); /** Cuánto se inclina con el viento, en grados. */ float mece; private float antesX;
    Obra(Escena e, String n, Maqueta m) { super(e); this.m = m; p = e.obra(n, m.malla); p2 = e.obra(n + " al caer", m.viva); saltos = new Saltos(this, n); }
    /** Bloquecillos de adorno sobre el juego. */ final Saltos saltos; /** El grano suelto que hay bajo el dedo, si la obra tiene: lugar, color y luz. */ float[] grano(float x, float y, float asp) { return null; } /** Uno cualquiera. */ float[] grano() { return null; }
    @Override void entrar() { m.avance = 0; zoom = 1; corre = alza = 0; niega = 9; saltos.quita(); }
    @Override void salir() { oculta(); } @Override void oculta() { p.visible = p2.visible = false; saltos.oculta(); }
    void colocar(float dt, float esta) {
        p.visible = p2.visible = esta > .02f; if (!p.visible) { saltos.oculta(); return; } if (esta > .85f) m.avance = Math.min(1, m.avance + dt / tiempo); m.actualizar(); niega += dt; giro += giroV * dt; giroV *= (float) Math.exp(-dt * 3);
        ajustar(); float k = ajuste * zoom * (.25f + .75f * esta); escala = k; float y = alturaBase + alza, no = niega < 1.6f ? 13 * (float) Math.sin(niega * 21) * (float) Math.exp(-niega * 3) : 0;
        float x = baseX, z = baseZ + corre;
        mat = Mate.cadena(Mate.mover(x, y, z), Mate.girar(0, -inclina), Mate.girar(1, giro + no + e.inclinada() * 9), Mate.girar(2, mece), Mate.escalar(k, k, k), Mate.mover(-m.ancho / 2f, 0, -m.fondo / 2f)); p.matriz = p2.matriz = mat; p2.visible = m.avance < 1; saltos.vive(dt);
        e.alumbrar(x, y + 6, z + 2, 26 * esta);
    }
    /** Radio que barre al girar, si es redonda. */ float radio;
    /** Alto que debe caber, si hay algo flotando sobre los bloques. */ float techo;
    private float ajuste = .1f, alturaBase, baseX, baseZ; private final float[] visto = new float[6];
    /** Busca el tamaño y el lugar con que la maqueta cabe entera en su hueco, vista en perspectiva y en cualquier giro. */
    private void ajustar() {
        float[] h = e.hueco; float ex = e.ojoX(), ez = e.ojoZ(); if (Math.abs(h[0] - visto[0]) + Math.abs(h[1] - visto[1]) + Math.abs(h[2] - visto[2]) + Math.abs(h[3] - visto[3]) + Math.abs(ex - visto[4]) + Math.abs(ez - visto[5]) < .01f) return; System.arraycopy(h, 0, visto, 0, 4); visto[4] = ex; visto[5] = ez;
        int[] li = m.limites(); float[] b = ocupa(); if (b == null) b = new float[] {li[0], li[1], li[2], li[3], li[4]}; float alto = Math.max(b[4], techo), g = (float) Math.toRadians(inclina), s = (float) Math.sin(g), c = (float) Math.cos(g), cx = m.ancho / 2f, cz = m.fondo / 2f, R = radio > 0 ? radio : (float) Math.hypot(m.ancho, m.fondo) / 2; ajuste = .3f; baseX = h[0]; baseZ = (h[1] + h[2]) / 2;
        for (int v = 0; v < 12; v++) { alturaBase = e.magia.papel + .25f + (rueda ? R : m.fondo / 2f) * ajuste * s; float x0 = 1e9f, x1 = -1e9f, z0 = 1e9f, z1 = -1e9f;
            for (int i = 0; i < 24; i++) { float px, pz, py = i < 12 ? 0 : alto; int q = i % 12; if (rueda) { double a = q * Math.PI / 6; px = (float) Math.cos(a) * R; pz = (float) Math.sin(a) * R; } else { px = ((q & 1) == 0 ? b[0] : b[1]) - cx; pz = ((q & 2) == 0 ? b[2] : b[3]) - cz; }
                float x = baseX + px * ajuste, y = alturaBase + (py * c - pz * s) * ajuste, z = baseZ + (pz * c - py * s) * ajuste, f = Escena.OJO / (Escena.PLANO + Escena.OJO - y); x = ex + (x - ex) * f; z = ez + (z - ez) * f; x0 = Math.min(x0, x); x1 = Math.max(x1, x); z0 = Math.min(z0, z); z1 = Math.max(z1, z); }
            float k = Math.min(h[3] / (x1 - x0), (h[2] - h[1]) / (z1 - z0)); ajuste *= Mate.mezcla(1, k, .8f); baseX += (h[0] - (x0 + x1) / 2) * .8f; baseZ += ((h[1] + h[2]) / 2 - (z0 + z1) / 2) * .8f; }
    }
    /** Espacio que necesita toda la escena, si es más que la maqueta: x desde y hasta, z desde y hasta, alto. */ float[] ocupa() { return null; }
    /** Punto de la maqueta en la escena. */
    float[] punto(float x, float y, float z) { return Mate.aplicar(mat, x, y, z, 1); }
    /** Dónde toca el dedo el plano de cierta altura de la maqueta, en bloques. */
    float[] celda(float x, float y, float asp, float altura) { float[] inv = Mate.inversa(mat), r = e.rayo(x, y, asp), a = Mate.aplicar(inv, r[0], r[1], r[2], 1), b = Mate.aplicar(inv, r[3], r[4], r[5], 1); float k = (altura - a[1]) / (b[1] - a[1]); return new float[] {a[0] + (b[0] - a[0]) * k, a[2] + (b[2] - a[2]) * k}; }
    @Override boolean deLado() { return true; }
    @Override boolean abajo(float x, float y, float asp) { sobre = e.enHueco(); if (sobre && m.avance > .1f) m.avance = 1; antesX = e.tocaX; giroV = 0; return sobre; }
    @Override void mueve(float x, float y, float asp) { if (!sobre) return; float d = (e.tocaX - antesX) * 9; giro += d; giroV = Mate.topar(giroV * .6f + d * 22, -220, 220); antesX = e.tocaX; }
    @Override void arriba() { sobre = false; }
    @Override void dos(float abre, float gira) { zoom = Mate.topar(zoom * abre, .65f, 1.7f); giro -= gira; giroV = 0; }
}
