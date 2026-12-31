package nexo.motor;

/** Tinta que compromete: leo a qué me obligo, firmo con el dedo y, si juro, la firma arde y se hunde en el papel. */
final class Firma extends Dinamica {
    private static final int LEE = 0, FIRMA = 1, ESPERA = 2, ARDE = 3, HECHO = 4, HUMO = 5; private static final float LECTURA = 4;
    private static final String[] PLUMA = {"......aa", ".....abb", "....abba", "...abbca", "...abcba", "..abbcb.", "..abcba.", ".abbcb..", ".abcba..", ".bbcb...", ".bcb....", ".cb.....", ".c......", "dd......", "d.......", "f......."};
    private int fase; private float reloj, u = -1, w, niega = 9; private boolean dedo, con; private byte[] signo, mia; private final boolean[] solto = new boolean[Pagina.LADO * Pagina.LADO];
    Firma(Escena e) { super(e); } void recordar(byte[] d) { mia = d; }
    @Override boolean reserva() { return true; } @Override boolean ocupada() { return fase != LEE && fase != HECHO; } @Override String huella() { return "" + fase; } @Override boolean aguarda() { return fase == ESPERA; }
    private void pasar(int f) { fase = f; reloj = 0; java.util.Arrays.fill(solto, false); e.dibujando = f == FIRMA; e.mirarPagina(f == LEE ? 1 : -1); if (f == FIRMA) { e.jurar(); e.izq.esquinas(); u = -1; dedo = con = false; e.botones("Volver"); } else if (f == HECHO) e.botones("Leer de nuevo"); else e.botones(); }
    @Override void entrar() { con = false; pasar(LEE); if (mia != null) { e.jurar(); e.izq.grabar(mia); } } @Override void salir() { e.dibujando = false; if (fase != HECHO) fase = LEE; }
    @Override void boton(int i) {
        if (fase == LEE) pasar(FIRMA); else if (fase == HECHO) pasar(LEE); else if (fase == FIRMA) { if (!con) { e.jurar(); if (mia != null) e.izq.grabar(mia); pasar(LEE); } else if (i == 0) pasar(FIRMA); else { signo = e.izq.signo(); pasar(ESPERA); e.pedir("juramento", signo); } }
    }
    @Override void respuesta(boolean si, String razon) { if (fase != ESPERA) return; if (si) { mia = signo.clone(); e.guardar("firma", mia); e.jurar(); pasar(ARDE); con = false; e.destello(); } else if (razon.equals("materiales")) { e.jurar(); pasar(HUMO); } else { fase = FIRMA; e.dibujando = true; niega = 0; ofrecer(); } }
    private void ofrecer() { con = e.izq.haySigno(); if (con) e.botones("Borrar", "Jurar"); else e.botones("Volver"); }
    @Override boolean abajo(float x, float y, float asp) { if (fase != FIRMA) return e.enHueco(); float[] p = e.enPagina(x, y, asp); dedo = true; if (p != null && p[0] < 0) { u = p[1]; w = p[2]; e.izq.trazar(u, w, u, w); } return true; }
    @Override void mueve(float x, float y, float asp) { if (fase != FIRMA || !dedo) return; float[] p = e.enPagina(x, y, asp); if (p != null && p[0] < 0) { if (u >= 0) e.izq.trazar(u, w, p[1], p[2]); u = p[1]; w = p[2]; } else u = -1; }
    @Override void arriba() { dedo = false; u = -1; if (fase == FIRMA && !con) ofrecer(); }
    @Override void actualizar(float dt, float esta) {
        reloj += dt; niega += dt; Magia g = e.magia; float t = e.hora; Polvo v = e.ventana("papel"); if (v != null && fase == FIRMA && dedo && u >= 0) v.soltar("llama", e.tocaX, g.papel + .3f, e.tocaZ, 2, .3f);
        if (fase == LEE) { if (e.cuantosBotones() == 0 && !con && reloj > LECTURA && esta > .95f) { con = true; e.botones("Firmar"); } if (mia == null || e.parado) pluma(esta); return; } // primero hay tiempo de leer
        if (fase == FIRMA) { if (u >= 0) e.alumbrar(e.tocaX, g.papel + 2.6f, e.tocaZ, 40); if (niega < 1.3f) cubos(0, v); return; } if (fase == HECHO) return;
        cubos(esta, v); if (fase == ARDE && !con && reloj > 1.75f) { con = true; e.izq.grabar(signo); } if (fase == ARDE && reloj > 3.3f) pasar(HECHO); else if (fase == HUMO && reloj > 1.7f) pasar(FIRMA);
    }
    /** Cada cuadrito firmado: arde y baja hasta perderse en el papel, tiembla si no es el lugar, o se va en humo. */
    private void cubos(float esta, Polvo pol) {
        if (signo == null) return; Magia g = e.magia; int n = Pagina.LADO; float t = e.hora, cx = -(Escena.L + Escena.MEDIO) / 2, cy = Escena.PISO + Escena.G * 1.2f, c = (Escena.L + Escena.MEDIO) * Pagina.CUADRO / Pagina.ANCHO, cz = e.largoPagina() * Pagina.CUADRO / Pagina.ALTO, s = reloj;
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) { if ((signo[j * n + i] & 255) <= 90) continue; float x = cx + (i + .5f - n / 2f) * c, z = (j + .5f - n / 2f) * cz, a = Mate.azar(i, j, 101);
            if (fase == FIRMA) { float v = 1 - niega / 1.3f; g.cubo(x + .35f * v * (float) Math.sin(niega * 26 + j), cy + .3f + .5f * v, z, c * .8f * v, 0xe2480b, v); continue; }
            if (fase == ESPERA) { float v = .5f + .5f * (float) Math.sin(t * 8 - i * .4f); g.cubo(x, cy + .2f + .3f * v, z, c * .75f, Magia.tono(.5f - .3f * v), .6f + .4f * v); continue; }
            int de = j * n + i; if (fase == HUMO) { if (s < a * .7f) { g.cubo(x, cy + .2f, z, c * .8f, Aspecto.mezcla(0xd2561a, 0x6b655e, Math.min(1, s * 2)), .8f * (1 - Math.min(1, s * 2))); continue; } if (!solto[de]) { solto[de] = true; if (pol != null) { pol.soltar("humo", x, cy, z, 4, .35f); pol.soltar("pavesa", x, cy, z, 2, .3f); } } continue; } // sin materiales, la firma se va en humo
            float nace = Mate.paso(0, .35f, s - i * .018f), hunde = Mate.paso(1.35f, 2.3f, s - a * .25f), y = cy + (.25f + .9f * nace) * (1 - hunde) - .35f * hunde; if (hunde < 1) g.cubo(x, y, z, c * .92f * nace * (1 - .35f * hunde), Magia.tono(.10f + .45f * hunde), 1 - .5f * hunde);
            if (pol != null && nace > .5f && s < 1.7f && pol.suerte() < .16f) pol.soltar("llama", x, cy + .6f, z, 1, .35f); if (pol != null && hunde > .1f && !solto[de]) { solto[de] = true; pol.soltar(a < .3f ? "pavesa" : "llama", x, cy, z, 2, .35f); } }
        float br = fase == ARDE ? 1 - Mate.paso(1.6f, 3, s) : fase == HUMO ? .3f * (1 - Mate.topar(s, 0, 1)) : .5f; e.alumbrar(cx, 9, 0, 130 * br);
    }
    /** La pluma espera de pie sobre la página; su punta se enciende cuando ya hubo tiempo de leer. */
    private void pluma(float esta) { Magia g = e.magia; float[] h = e.hueco; float al = Math.min(h[2] - h[1], 12), c = al / PLUMA.length, t = e.hora, lista = Mate.paso(LECTURA - 1, LECTURA, reloj), z0 = Math.min(h[2] - .6f, (h[1] + h[2]) / 2 + al * .45f); for (int j = 0; j < PLUMA.length; j++) for (int i = 0; i < 8; i++) { char q = PLUMA[j].charAt(i); if (q == '.') continue; float y = PLUMA.length - 1 - j, nace = Mate.topar(esta * 1.5f - y / PLUMA.length * .5f, 0, 1); int col = q == 'a' ? 0x8c3a1c : q == 'b' ? 0xc9622e : q == 'c' ? 0xf0b070 : q == 'd' ? 0x54525c : 0xffb52e; g.cubo(h[0] + (i - 3.5f) * c + y * c * .05f * Mate.vaiven(t * 1.2f), g.papel + .2f + y * c * .62f + .25f * Mate.vaiven(t * .9f), z0 - y * c * .785f, c * nace, col, q == 'f' ? .2f + .8f * lista : q == 'b' || q == 'c' ? .12f : .04f); } e.alumbrar(h[0] - 2, g.papel + 3, z0, (14 + 26 * lista) * esta); }
}
