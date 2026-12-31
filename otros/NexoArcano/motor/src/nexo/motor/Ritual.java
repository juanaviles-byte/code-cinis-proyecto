package nexo.motor;

/** Proyectar: el ritual sube de la página, se gira, se acerca y se empuja hacia arriba para que aparezca en el juego. */
final class Ritual extends Obra {
    private static final int LISTO = 0, ESPERA = 1, SALE = 2, FUERA = 3; private int fase; private float empuje, meta, reloj, x0, z0, falta; private int modo; private final Malla alambre = new Malla(); private final Escena.Pieza silueta;
    Ritual(Escena e) {
        super(e, "ritual", Maquetas.altar()); inclina = 47; giro = 32; tiempo = 2.8f;
        for (int[] f : Maquetas.FALTAN) for (int k = 0; k < 3; k++) for (int i = 0; i < 4; i++) { float a = i & 1, b = i >> 1, g = .12f; float x = k == 0 ? .5f : a, y = k == 1 ? .5f : k == 0 ? a : b, z = k == 2 ? .5f : b; alambre.caja(f[0] + x, f[1] + y, f[2] + z, k == 0 ? 1 + g : g, k == 1 ? 1 + g : g, k == 2 ? 1 + g : g, .02f, .1f, Malla.rgb(0xffc85a, 1)); }
        silueta = e.obra("silueta de lo que falta", alambre); silueta.sombra = false; alambre.listo();
    }
    @Override void entrar() { super.entrar(); fase = LISTO; empuje = meta = 0; e.botones(); }
    @Override void oculta() { super.oculta(); silueta.visible = false; }
    @Override boolean abajo(float x, float y, float asp) { if (fase != LISTO || !super.abajo(x, y, asp)) return false; x0 = e.tocaX; z0 = e.tocaZ; modo = 0; return true; }
    @Override void mueve(float x, float y, float asp) {
        if (!sobre || fase != LISTO) return; float dx = Math.abs(e.tocaX - x0), sube = z0 - e.tocaZ; if (modo == 0 && Math.max(dx, Math.abs(sube)) > .9f) modo = sube > dx * 1.15f && m.avance >= 1 ? 2 : 1;
        if (modo == 2) meta = Mate.topar((sube - .9f) / 6.5f, 0, 1.1f); else super.mueve(x, y, asp);
    }
    @Override void arriba() { boolean va = sobre && modo == 2; super.arriba(); if (!va || fase != LISTO) return; if (meta > .72f) { fase = ESPERA; reloj = 0; meta = .85f; e.pedir("proyectar", new byte[] {(byte) Math.floorMod(Math.round((giro - 32) / 90), 4)}); } else meta = 0; } // si no llegó arriba, vuelve a su lugar y no se gasta nada
    @Override void dos(float abre, float gira) { if (fase == LISTO) { super.dos(abre, gira); meta = 0; modo = 1; } }
    @Override void respuesta(boolean si, String razon) { if (fase != ESPERA) return; reloj = 0; if (si) { fase = SALE; return; } fase = LISTO; meta = 0; niega = 0; if (razon.equals("materiales")) falta = 2.4f; }
    @Override void boton(int i) { if (fase == FUERA) { e.pedir("recoger-ritual", new byte[0]); entrar(); } }
    @Override void actualizar(float dt, float esta) {
        reloj += dt; falta = Math.max(0, falta - dt); empuje += (meta - empuje) * (1 - (float) Math.exp(-dt * (fase == LISTO && meta == 0 ? 6 : 16))); float s = fase == SALE ? reloj / .75f : 0; if (fase == SALE && s >= 1) { fase = FUERA; reloj = 0; e.destello(); e.botones("Recoger"); }
        corre = -empuje * 4.2f - s * s * 34; alza = empuje * 3.5f + s * 7; if (fase == FUERA) { p.visible = p2.visible = silueta.visible = false; huella(esta); return; }
        colocar(dt, esta); silueta.visible = p.visible && m.avance >= 1; silueta.matriz = mat; float late = .55f + .45f * (float) Math.sin(e.hora * (falta > 0 ? 14 : 3)); silueta.brillo = falta > 0 ? 1.6f * late : .35f + .45f * late;
        Polvo v = e.ventana("altar"); if (v != null) { // al armarse y al levantarlo se le cae grava; al partir deja una estela de brasa
            int n = m.avance > .02f && m.avance < 1 ? 3 : Math.round(empuje * 5) + (s > 0 ? 14 : 0); for (int i = 0; i < n; i++) { float[] a = punto(m.ancho * v.suerte(), m.avance < 1 ? m.avance * m.alto : 0, m.fondo * (.4f + .6f * v.suerte())); v.soltar(m.avance < 1 || s == 0 && v.suerte() < .7f ? "grava" : "lumbre", a[0], a[1], a[2], 1, .3f); }
            if (falta > 1.9f) for (int[] f : Maquetas.FALTAN) { float[] a = punto(f[0] + .5f, f[1], f[2] + .5f); v.soltar("grava", a[0], a[1], a[2], 2, .5f); } }
        if (m.avance < 1) { float[] c = punto(7.5f, 1 + m.avance * m.alto, 7.5f); e.alumbrar(c[0], c[1] + 2, c[2], 60 * esta); }
    }
    /** Mientras está en el juego, en la página queda el contorno de su base, latiendo. */
    private void huella(float esta) { Magia g = e.magia; float[] h = e.hueco; float l = Math.min(h[3], h[2] - h[1]) * .34f, y = g.papel + .15f, z = (h[1] + h[2]) / 2; for (int i = 0; i < 60; i++) { float t = i / 15f; int q = (int) t; t = (t - q) * 2 - 1; float x = q == 0 ? t : q == 1 ? 1 : q == 2 ? -t : -1, w = q == 0 ? -1 : q == 1 ? t : q == 2 ? 1 : -t, v = .5f + .5f * (float) Math.sin(e.hora * 2.2f - i * .21f); if (i == 0) { Polvo pol = e.ventana("altar"); if (pol != null) for (int k = 0; k < 2; k++) pol.soltar("lumbre", h[0] + (pol.suerte() * 2 - 1) * l, y, z + (pol.suerte() * 2 - 1) * l, 1, .1f); } g.cubo(h[0] + x * l, y, z + w * l, .26f * esta * Math.min(1, reloj * 2), 0xffb040, .25f + .7f * v); } e.alumbrar(h[0], y + 4, z, 18 * esta); }
}
