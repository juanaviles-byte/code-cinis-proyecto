package nexo.motor;

import java.util.Arrays;

/** Botánico de Ceniza: siembro con mi dibujo, acerco la brasa, arde en ese orden y nace un jardín igual. */
final class Siembra extends Obra {
    static final int MAX = 48, L = Maquetas.LADO; private static final int SIEMBRA = 0, ESPERA = 1, ARDE = 2, CENIZA = 3, NACE = 4, JARDIN = 5; private static final float PASO = .085f, FUEGO = 1.15f;
    private final int[] orden = new int[MAX], tandas = new int[MAX + 1]; private final float[] cuando = new float[MAX]; private final boolean[] sembrado = new boolean[L * L]; private int n, nt, fase, quemados; private float reloj, bx, by, bz, apaga; private boolean brasa, siembra; private float[] ultimo; private Maqueta jardin; private final Escena.Pieza pj, pj2;
    Siembra(Escena e) { super(e, "terreno", Maquetas.terreno()); jardin = new Maqueta(L * 3 + 6, 9, L * 3 + 6); pj = e.obra("jardín", jardin.malla); pj2 = e.obra("jardín al nacer", jardin.viva); inclina = 24; rueda = false; tiempo = 1.6f; techo = 6; }
    @Override void entrar() { super.entrar(); if (fase >= ESPERA) limpiar(); reloj = 0; ofrecer(); }
    @Override void salir() { super.salir(); brasa = siembra = false; } @Override void oculta() { super.oculta(); pj.visible = pj2.visible = false; }
    private void limpiar() { n = nt = quemados = 0; Arrays.fill(sembrado, false); jardin.vaciar(); jardin.avance = 0; jardin.actualizar(); fase = SIEMBRA; for (int z = 0; z < Maquetas.TERRENO; z++) for (int x = 0; x < Maquetas.TERRENO; x++) if (x != 8 && x != 9 && z != 8 && z != 9) Maquetas.labrar(m, x, z); m.ordenar(); }
    private void ofrecer() { if (fase == SIEMBRA && n > 0) e.botones("Recoger"); else if (fase == JARDIN) e.botones("Otro terreno"); else e.botones(); }
    @Override void boton(int i) { if (fase == JARDIN) { limpiar(); m.avance = 0; } else if (fase == SIEMBRA && nt > 0) { int hasta = tandas[--nt]; while (n > hasta) sembrado[orden[--n]] = false; } ofrecer(); }
    private float cx(int k) { return Maquetas.lugar(orden[k] % L) + .5f; } private float cz(int k) { return Maquetas.lugar(orden[k] / L) + .5f; }
    private void sembrar(float[] c) {
        int x = (int) Math.floor(c[0]), z = (int) Math.floor(c[1]); if (x < 0 || z < 0 || x >= Maquetas.TERRENO || z >= Maquetas.TERRENO || x == 8 || x == 9 || z == 8 || z == 9) return; int q = (z > 9 ? z - 2 : z) * L + (x > 9 ? x - 2 : x); if (sembrado[q] || n >= MAX) return; sembrado[q] = true; orden[n] = q; cuando[n++] = e.hora; }
    @Override boolean deLado() { return true; }
    @Override boolean abajo(float x, float y, float asp) {
        if (fase != SIEMBRA) return e.enHueco(); m.avance = 1; if (n > 0 && e.sobreBrasa()) { brasa = true; seguir(); return true; }
        if (!e.enHueco()) return false; float[] c = celda(x, y, asp, 3); siembra = true; tandas[nt++] = n; if (nt >= MAX) nt = MAX - 1; ultimo = c; sembrar(c); return true;
    }
    private void seguir() { bx = e.tocaX; bz = e.tocaZ; by = Escena.PLANO + 2.2f; }
    @Override void mueve(float x, float y, float asp) {
        if (brasa) { seguir(); float[] c = celda(x, y, asp, 3); if (c[0] > 0 && c[1] > 0 && c[0] < Maquetas.TERRENO && c[1] < Maquetas.TERRENO) { brasa = false; fase = ESPERA; reloj = 0; e.botones(); e.pedir("sembrar", datos()); } return; }
        if (!siembra) return; float[] c = celda(x, y, asp, 3); int k = 1 + (int) (Math.hypot(c[0] - ultimo[0], c[1] - ultimo[1]) * 2); for (int i = 1; i <= k; i++) sembrar(new float[] {Mate.mezcla(ultimo[0], c[0], (float) i / k), Mate.mezcla(ultimo[1], c[1], (float) i / k)}); ultimo = c;
    }
    @Override void arriba() { if (siembra && nt > 0 && tandas[nt - 1] == n) nt--; if (brasa) apaga = .5f; siembra = brasa = false; if (fase == SIEMBRA) ofrecer(); } // si suelto la brasa antes, vuelve al lomo
    @Override void dos(float abre, float gira) { if (siembra && nt > 0) { int h = tandas[--nt]; while (n > h) sembrado[orden[--n]] = false; } siembra = false; zoom = Mate.topar(zoom * abre, .8f, 1.5f); }
    /** Casillas en el orden en que se sembraron, una por byte. */
    private byte[] datos() { byte[] b = new byte[n]; for (int i = 0; i < n; i++) b[i] = (byte) orden[i]; return b; }
    @Override void respuesta(boolean si, String razon) { if (fase != ESPERA) return; reloj = 0; if (si) { fase = ARDE; quemados = 0; e.destello(); return; } fase = SIEMBRA; niega = 0; apaga = 1.4f; if (razon.equals("materiales")) { Polvo v = e.ventana("jardin"); if (v != null) for (int i = 0; i < n; i++) { float[] a = punto(cx(i), 3.4f, cz(i)); v.soltar("espora_suelta", a[0], a[1], a[2], 5, .3f); } while (n > 0) sembrado[orden[--n]] = false; nt = 0; } ofrecer(); } // sin materiales, las esporas vuelven a su montón
    @Override void actualizar(float dt, float esta) {
        reloj += dt; apaga = Math.max(0, apaga - dt); if (n > 0 && fase == SIEMBRA) e.llamarBrasa();
        colocar(dt, esta); if (!p.visible) { pj.visible = pj2.visible = false; return; } Magia g = e.magia; float t = e.hora, k = escala;
        if (fase == ARDE) { while (quemados < n && reloj > quemados * PASO + FUEGO * .55f) { m.pintar((int) cx(quemados), 2, (int) cz(quemados), quemados % 3 == 0 ? 0x8f8780 : 0x5f5852); quemados++; } if (reloj > n * PASO + FUEGO + .3f) { fase = CENIZA; reloj = 0; } }
        else if (fase == CENIZA && reloj > .8f) { for (int i = 0; i < n; i++) Maquetas.planta(jardin, (int) cx(i), (int) cz(i), (int) (Mate.azar(orden[i], 3, 78) * 8), (float) i / n); jardin.avance = 0; fase = NACE; reloj = 0; }
        else if (fase == NACE) { jardin.avance = Math.min(1, reloj / (1.6f + n * .05f)); if (jardin.avance >= 1) { fase = JARDIN; ofrecer(); } }
        pj.visible = fase >= NACE; pj2.visible = fase == NACE; if (pj.visible) { jardin.actualizar(); pj.matriz = pj2.matriz = Mate.cadena(mat, Mate.mover(0, 3, 0), Mate.escalar(1 / 3f, 1 / 3f, 1 / 3f)); }
        if (m.avance >= 1 && fase <= ARDE) for (int i = 0; i < n; i++) { // esporas y, después, su fuego
            float s = fase == ARDE ? reloj - i * PASO : -1; float[] a = punto(cx(i), 3.35f, cz(i)); if (s < 0) { float nace = Mate.paso(0, .22f, t - cuando[i]), late = .5f + .5f * Mate.vaiven(t * 2.4f + i); g.cubo(a[0], a[1] + (1 - nace) * 2.4f + .10f * late, a[2], k * (.40f + .12f * late) * (.4f + .6f * nace), i % 3 == 1 ? 0xff9a30 : 0x8ee84a, .45f + .45f * late); }
            else if (s < FUEGO) for (int j = 0; j < 2; j++) { float f = (s * 1.7f + j / 2f) % 1, v = Mate.paso(0, .15f, s) * (1 - Mate.paso(FUEGO * .7f, FUEGO, s)); a = punto(cx(i) + (Mate.azar(i, j, 83) - .5f) * .7f, 3.1f + f * 3.4f, cz(i) + (Mate.azar(i, j, 84) - .5f) * .7f); g.cubo(a[0], a[1], a[2], k * .72f * (1 - f * .75f) * v, Magia.tono(.05f + f * .85f), 1 - f * .4f); } }
        Polvo v = e.ventana("jardin"); if (v != null) { // las esporas caen del dedo, el fuego vivo recorre lo sembrado y su ceniza cae
            if (siembra && fase == SIEMBRA) v.soltar("espora_suelta", e.tocaX, Escena.PLANO, e.tocaZ, 1, .4f); if (fase == ARDE) for (int i = 0; i < n; i++) { float s = reloj - i * PASO; if (s < 0 || s > FUEGO || v.suerte() > .5f) continue; float[] a = punto(cx(i), 3.4f, cz(i)); v.soltar(v.suerte() < .85f ? "llama" : "pavesa", a[0], a[1], a[2], 2, .3f); }
            if (fase == CENIZA && n > 0) { int q = v.en(n); float[] a = punto(cx(q), 3.4f, cz(q)); v.soltar("pavesa", a[0], a[1], a[2], 2, .4f); } }
        if (fase >= NACE) for (int i = 0; i < 12; i++) { float f = (t * .22f + Mate.azar(i, 2, 85)) % 1; int q = i * 5 % n; float[] a = punto(cx(q) + Mate.vaiven(t + i), 5 + f * 6, cz(q)); g.cubo(a[0], a[1], a[2], k * .26f * Mate.paso(0, .2f, f) * (1 - f), i % 3 == 0 ? 0xffa53a : 0xa6f060, .9f); }
        if (fase <= ESPERA && m.avance >= 1) for (int i = n; i < MAX; i++) { int c = i % 16, f = i / 16; float[] a = punto(1 + c + .5f * (f % 2), 3.1f + .5f * f, 9 + (Mate.azar(i, 4, 85) - .5f) * .8f); g.cubo(a[0], a[1], a[2], k * .52f * esta, i % 3 == 1 ? 0xe88a2c : 0x7ed23e, .30f + .12f * Mate.vaiven(t * 1.3f + i)); } // el montón descansa en la senda del medio y se gasta al sembrar
        if (brasa || fase == ESPERA) { for (int i = 0; i < 9; i++) { float f = i / 9f, r = .7f * f; g.cubo(bx + (float) Math.cos(t * 5 + i * 2.1f) * r, by + f * .9f, bz + (float) Math.sin(t * 5 + i * 2.1f) * r * .7f, i == 0 ? 1.05f : .42f, Magia.tono(i == 0 ? .15f : .3f + f * .4f), 1); } e.alumbrar(bx, by + 1, bz, 90); }
        else if (apaga > 0) for (int i = 0; i < 8; i++) { float f = 1 - apaga / 1.4f; g.cubo(bx + (Mate.azar(i, 1, 86) - .5f) * 2 * f, by + f * 3, bz + (Mate.azar(i, 2, 86) - .5f) * 2 * f, .5f * (1 - f), 0x8b857e, 0); }
        if (fase == ARDE) { int i = Math.min(n - 1, (int) (reloj / PASO)); float[] a = punto(cx(i), 6, cz(i)); e.alumbrar(a[0], a[1] + 1, a[2], 120 * (1 - Mate.paso(n * PASO, n * PASO + 1.2f, reloj))); }
    }
    @Override boolean reserva() { return true; } @Override String huella() { return n + " " + fase; }
}
