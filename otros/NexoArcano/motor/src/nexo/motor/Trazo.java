package nexo.motor;

import java.util.Arrays;

/** Mi trazo y mi marca: quemo un dibujo en el papel, lo veo armarse en el aire y decido si queda. El trazo va a un conjuro; la marca, a la tapa. */
final class Trazo extends Dinamica {
    private final boolean marca; private final String[] claves, nombres; private final int cuantos;
    private static final String[][] FIGURA = {{".....r......", "....ro......", "...roo...r..", "...royo..o..", "..rooyor....", ".r.oyyyor...", "..roywyyor..", ".royywwyor..", ".roywwwyyor.", ".rooywwyoor.", "..rooyyoor..", "...rrooor..."}, {"....kkkk....", "...k....k...", "...kkkkkk...", "..kbbbbbbk..", "..k..oo..k..", "..k.oyyo.k..", "..k.oywo.k..", "..k.oyyo.k..", "..k..oo..k..", "..kbbbbbbk..", ".kbbbbbbbbk.", ".kkkkkkkkkk."}, {"...bbbbbb...", ".bbkkkkkkbb.", ".bk......kb.", "bk........kb", "bk...oo...kb", "bk..oyyo..kb", "bk..oyyo..kb", "bk...oo...kb", "bk........kb", ".bk......kb.", ".bbkkkkkkbb.", "...bbbbbb..."}};
    private static final int ELIGE = 0, DIBUJA = 1, SUBE = 2, AIRE = 3, ESPERA = 4, VUELA = 5, CAE = 6, QUEDA = 7, TAPA = 8;
    /** Los signos ya aprobados: se guardan en el aparato. */
    private final byte[][] mios = new byte[2][]; private int fase, cual; private float reloj, niega = 9, u = -1, w; private boolean dedo; private byte[] signo; private float cerca = 1; private final boolean[] solto = new boolean[Pagina.LADO * Pagina.LADO];
    Trazo(Escena e, boolean marca) { super(e); this.marca = marca; claves = marca ? new String[] {"marca"} : new String[] {"trazo-chispa", "trazo-candil"}; nombres = marca ? new String[] {"Dibujar"} : new String[] {"Chispa", "Candil"}; cuantos = claves.length; }
    void recordar(String n, byte[] d) { for (int i = 0; i < cuantos; i++) if (claves[i].equals(n)) mios[i] = d; } void olvidar() { mios[0] = mios[1] = null; }
    boolean dibujando() { return fase == DIBUJA; } @Override boolean aguarda() { return fase == ESPERA; }
    @Override boolean ocupada() { return fase != ELIGE; } @Override String huella() { return "" + fase; }
    private void pasar(int f) {
        fase = f; reloj = 0; java.util.Arrays.fill(solto, false); e.dibujando = f == DIBUJA; if (f == ELIGE) { e.mirarPagina(1); e.botones(nombres); } else e.mirarPagina(-1);
        if (f == DIBUJA) { e.izq.limpiar(); e.izq.esquinas(); u = -1; dedo = false; e.botones("Volver"); } else if (f == AIRE) e.botones("Grabar", "Ceniza"); else if (f != ELIGE) e.botones();
    }
    @Override void entrar() { pasar(ELIGE); } @Override void salir() { if (fase != ELIGE) { e.izq.limpiar(); pasar(ELIGE); } fase = ELIGE; e.dibujando = false; }
    /** El signo que se está dibujando o que espera en el aire: pasa a la otra vista tal como está. */
    void dejar(nexo.ficha.Estado s) { if (fase == DIBUJA && e.izq.haySigno()) s.conSigno(claves[cual], e.izq.signo()); else if (fase == SUBE || fase == AIRE || fase == ESPERA) s.conSigno(claves[cual], signo); }
    void tomar(nexo.ficha.Estado s) { for (int i = 0; i < cuantos; i++) if (claves[i].equals(s.clave)) { cual = i; signo = s.signo.clone(); cerca = 1; pasar(AIRE); } }
    void elegir(int i) { cual = i; pasar(DIBUJA); }
    @Override void boton(int i) {
        if (fase == ELIGE) elegir(i); else if (fase == DIBUJA) { e.izq.limpiar(); pasar(ELIGE); }
        else if (fase == AIRE) { if (i == 0) { pasar(ESPERA); e.pedir(claves[cual].replace('-', ':'), signo); } else pasar(CAE); }
    }
    @Override void respuesta(boolean si, String razon) {
        if (fase != ESPERA) return; if (si) { mios[cual] = signo.clone(); e.guardar(claves[cual], signo); if (marca) e.estampar(mios[0]); e.izq.limpiar(); e.izq.grabar(signo); e.destello(); pasar(VUELA); }
        else if (razon.equals("materiales")) pasar(CAE); else { pasar(AIRE); reloj = 9; niega = 0; } }
    @Override boolean abajo(float x, float y, float asp) {
        if (fase == ELIGE) { if (!e.enHueco()) return false; elegir(marca || e.tocaX < e.hueco[0] ? 0 : 1); return true; } if (fase != DIBUJA) return e.enHueco();
        float[] p = e.enPagina(x, y, asp); dedo = true; reloj = 0; if (p != null && p[0] < 0) { u = p[1]; w = p[2]; e.izq.trazar(u, w, u, w); } return true;
    }
    @Override void mueve(float x, float y, float asp) { if (fase != DIBUJA || !dedo) return; reloj = 0; float[] p = e.enPagina(x, y, asp); if (p != null && p[0] < 0) { if (u >= 0) e.izq.trazar(u, w, p[1], p[2]); u = p[1]; w = p[2]; } else u = -1; }
    @Override void arriba() { dedo = false; u = -1; reloj = 0; }
    @Override void dos(float abre, float gira) { if (fase == AIRE) cerca = Mate.topar(cerca * abre, .7f, 1.4f); }
    /** Levanta lo dibujado sin esperar. */
    void soltar() { if (fase == DIBUJA && e.izq.haySigno()) { signo = e.izq.signo(); cerca = 1; pasar(SUBE); } }

    @Override void actualizar(float dt, float esta) {
        reloj += dt; niega += dt; Magia g = e.magia; float[] h = e.hueco; Polvo v = e.ventana("papel");
        if (fase == ELIGE) { float an = h[3] / 2, z = h[2] - .3f, al = Math.min(h[2] - h[1], 9); if (marca) figura(0, h[0], z, Math.min(h[2] - h[1], 12), 9, esta); else for (int i = 0; i < 2; i++) figura(i, h[0] + (i - .5f) * an, z, al, Math.min(an - 1.6f, 6.4f), esta); e.alumbrar(h[0], g.papel + 4, z - 3, 34 * esta); return; }
        if (fase == DIBUJA) { if (v != null && dedo && u >= 0) { v.soltar("llama", e.tocaX, g.papel + .3f, e.tocaZ, 3, .35f); if (v.suerte() < .5f) v.soltar("pavesa", e.tocaX, g.papel + .3f, e.tocaZ + .5f, 1, .5f); } if (u >= 0) e.alumbrar(e.tocaX, g.papel + 2.6f, e.tocaZ, 40); if (!dedo && reloj > 1.15f) soltar(); return; }
        if (fase == TAPA) { if (reloj > .4f && !e.enTapa()) { e.izq.limpiar(); pasar(ELIGE); } return; }
        if (fase == QUEDA && marca) { if (reloj > .5f) { pasar(TAPA); e.mostrarTapa(); } return; }
        if (fase == QUEDA) { if (reloj > 2.4f) { e.izq.limpiar(); pasar(ELIGE); } return; }
        float cx = -(Escena.L + Escena.MEDIO) / 2, cy = Escena.PISO + Escena.G * 1.2f, celda = (Escena.L + Escena.MEDIO) * Pagina.CUADRO / Pagina.ANCHO, celdaZ = e.largoPagina() * Pagina.CUADRO / Pagina.ALTO, fin = 1, s = reloj, no = niega < 1.6f ? .22f * (float) Math.sin(niega * 21) * (float) Math.exp(-niega * 3) : 0; int n = Pagina.LADO; float espera = fase == ESPERA ? .5f + .5f * (float) Math.sin(s * 9) : 0;
        if (fase == SUBE && s < .05f) e.izq.limpiar();
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
            int f = signo[j * n + i] & 255; if (f <= 90) continue; float px = i + .5f - n / 2f, py = j + .5f - n / 2f, lejos = (float) Math.hypot(px, py) / n, azar = Mate.azar(i, j, 61);
            float sube = fase == SUBE ? Mate.paso(lejos * .5f + azar * .12f, lejos * .5f + azar * .12f + .75f, s) : 1, vuela = fase == VUELA ? Mate.topar((s - azar * .45f - (py + n / 2f) / n * .35f) / .8f, 0, 1) : 0, cae = fase == CAE ? Mate.topar((s - azar * .55f - (1 - (py + n / 2f) / n) * .2f) / .7f, 0, 1) : 0; vuela *= vuela; fin = Math.min(fin, Math.max(sube < 1 ? sube : fase == VUELA ? vuela : cae, 0));
            if (vuela >= 1) continue; float cabe = e.parado ? 1 : .80f, k = .94f * cerca * cabe, qx = px * celda * k, qz = py * celdaZ * k, x = cx + px * celda, y = cy + .2f, z = py * celdaZ, a = no + e.inclinada() * .22f, hx = qx * (float) Math.cos(a), hy = cy + 8.5f + lejos * 2.2f + (float) Math.sin(e.hora * 2 + i * .2f) * .15f + qx * (float) Math.sin(a), hz = 3.4f + qz, arco = (float) Math.sin(sube * Math.PI) * 1.6f;
            x = Mate.mezcla(x, cx + hx, sube) + (azar - .5f) * arco * 2; y = Mate.mezcla(y, hy, sube) + arco; z = Mate.mezcla(z, hz, sube); x = Mate.mezcla(x, (azar - .5f) * 5 - 3, vuela); y += vuela * 14; z -= vuela * 40;
            int c = Magia.tono(.12f + lejos * .7f + (1 - f / 255f) * .4f - espera * .15f); float luz = Mate.topar(1.05f - lejos * .6f + espera * .25f, .35f, 1), lado = celda * cerca * (.93f - .5f * vuela) * Mate.mezcla(1, cabe, sube);
            int de = j * n + i; if (fase == CAE) { float gris = Mate.paso(0, .35f, s - azar * .4f); c = Aspecto.mezcla(c, azar > .5f ? 0x8d857c : 0x5b544e, gris); luz *= 1 - gris; if (cae > 0) { if (!solto[de]) { solto[de] = true; if (v != null) { v.soltar("pavesa", x, y, z, 5, .3f); if (azar > .6f) v.soltar("llama", x, y, z, 2, .3f); } } continue; } } // cada cuadrito se vuelve ceniza que cae, se apila y se deshace
            else if (v != null && fase == VUELA && vuela > 0 && !solto[de]) { solto[de] = true; v.soltar("llama", x, y, z, 3, .4f); } else if (v != null && (fase == SUBE && sube > 0 && sube < 1 || fase == AIRE) && v.suerte() < (fase == SUBE ? .05f : .0016f)) v.soltar(fase == SUBE ? "llama" : "pavesa", x, y, z, 1, .3f);
            if (lado > .03f) g.cubo(x, y, z, lado, c, luz);
        }
        float br = fase == SUBE ? Mate.paso(0, .6f, s) : fase == CAE ? 1 - Mate.paso(0, .5f, s) : fase == VUELA ? 1 - Mate.paso(.3f, 1.2f, s) : 1; e.alumbrar(cx, 9, 1, 130 * br * (1 + espera * .3f));
        if (fase == SUBE && s > 1.5f) pasar(AIRE); else if (fase == VUELA && fin >= 1 && s > 1.2f) pasar(QUEDA); else if (fase == CAE && s > 1.95f) pasar(DIBUJA);
    }
    /** El conjuro en cubos, de pie; si ya tiene mi signo, muestra el mío. */
    private void figura(int i, float x, float z, float alto, float ancho, float esta) {
        Magia g = e.magia; float sy = .62f, sz = .785f, t = e.hora; int n = mios[i] == null ? 12 : 16; float c = Math.min(ancho, alto) / n;
        for (int j = 0; j < n; j++) for (int k = 0; k < n; k++) { int col; float luz, h = n - 1 - j;
            if (mios[i] == null) { char q = FIGURA[marca ? 2 : i][j].charAt(k); if (q == '.') continue; float late = .5f + .5f * Mate.vaiven(t * 2 + j * .6f + k * .4f); col = q == 'k' ? 0x3a3433 : q == 'b' ? 0xb0683c : Magia.tono(q == 'w' ? .02f : q == 'y' ? .22f : q == 'o' ? .48f : .8f); luz = q == 'k' || q == 'b' ? 0 : .5f + .4f * late; }
            else { int v = 0; for (int a = 0; a < 4; a++) v = Math.max(v, mios[i][(j * 2 + a / 2) * Pagina.LADO + k * 2 + a % 2] & 255); if (v <= 90) continue; float d = (float) Math.hypot(k - 7.5f, j - 7.5f) / 16; col = Magia.tono(.12f + d * .8f); luz = .85f - d * .5f; }
            float nace = Mate.topar(esta * 1.5f - h / n * .5f, 0, 1); g.cubo(x + (k + .5f - n / 2f) * c + e.inclinada() * h * c * .06f, g.papel + .15f + h * c * sy, z - h * c * sz, c * nace, col, luz * nace); }
    }
}
