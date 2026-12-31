package nexo.motor;

/** Juez Crepuscular: corro la línea entre luz y sombra y todo el libro cambia con ella. Al soltarla, el mazo se alza y golpea. */
final class Linea extends Obra {
    private static final int LISTO = 0, MUEVE = 1, ALZA = 2, ESPERA = 3, CAE = 4, DICHO = 5; private static final float GRADOS = 12, TAN = (float) Math.tan(Math.toRadians(GRADOS));
    private final Malla mazo = new Malla(); private final Escena.Pieza pm; private int fase; private float f = .5f, meta = .5f, antes = .5f, alzado, alzadoV, reloj, apaga, onda = 9, agarre; private boolean golpea;
    Linea(Escena e) {
        super(e, "estrado", estrado()); inclina = 34; rueda = false; tiempo = 1.3f; pm = e.obra("mazo", mazo); int hueso = Malla.rgb(0xe9ddcf), violeta = Malla.rgb(0x54266a), mango = Malla.rgb(0x6d3586), aro = Malla.rgb(0xb7c0cc);
        mazo.caja(-4.4f, 0, 0, 8.4f, 1.0f, 1.0f, .12f, .1f, mango); mazo.caja(-.3f, 0, 0, 1.0f, 1.35f, 1.35f, .1f, .1f, aro); mazo.caja(-7.4f, 0, 0, .5f, 1.4f, 1.4f, .08f, .1f, aro); mazo.caja(-9.4f, 0, 0, 3.7f, 3.0f, 3.7f, .1f, .1f, violeta); for (int s = -1; s <= 1; s += 2) { mazo.caja(-9.4f, s * 2.2f, 0, 4.1f, 1.5f, 4.1f, .14f, .1f, hueso); mazo.caja(-9.4f, s * 1.35f, 0, 3.95f, .25f, 3.95f, .04f, .1f, aro); } mazo.listo();
    }
    private static Maqueta estrado() {
        Maqueta m = new Maqueta(15, 6, 9); for (int z = 0; z < 9; z++) for (int x = 0; x < 15; x++) { if ((x == 0 || x == 14) && (z == 0 || z == 8)) continue; boolean claro = x < 7 + (z % 3 == 1 ? 1 : 0); m.pon(x, 0, z, claro ? 0xcfc6bd : 0x2b2736); if (x > 0 && x < 14 && z > 0 && z < 8) m.pon(x, 1, z, claro ? 0xe6ddd2 : 0x3a3448); }
        for (int z = 0; z < 9; z++) for (int x = 0; x < 9; x++) { double d = Math.hypot(x + .5 - 3.6, z + .5 - 4.5); if (d < 3.1) m.pon(x, 2, z, d > 2.2 ? 0xb8683e : 0x5a3822); } m.caja(12, 2, 4, 13, 3, 4, 0x6d3586).pon(12, 4, 4, 0xb7c0cc).pon(13, 4, 4, 0xb7c0cc); return m.ordenar();
    }
    @Override float[] ocupa() { return new float[] {0, 15, 0, 9, 19}; }
    @Override void entrar() { super.entrar(); fase = LISTO; f = meta = antes = e.juicio; alzado = alzadoV = apaga = 0; onda = 9; e.botones(); }
    @Override void oculta() { super.oculta(); pm.visible = false; }
    @Override String huella() { return fase + " " + Math.round(f * 100); }
    private float desde() { return e.parado ? e.hueco[0] - 6.4f : -13.6f; } private float hasta() { return e.parado ? e.hueco[0] + 6.4f : 13.6f; }
    private float x() { return Mate.mezcla(desde(), hasta(), f); } private float manija() { return e.hueco[2] - 1.0f; }
    @Override float[] guia(int i) { return new float[] {x() - TAN * manija(), Escena.PLANO, manija()}; }
    @Override boolean deLado() { return true; } @Override boolean suyo() { return (fase <= ALZA || fase == DICHO) && Math.abs(e.tocaX - (x() - TAN * e.tocaZ)) < 2.2f && Math.abs(e.tocaZ) < e.largoPagina() / 2; }
    @Override boolean abajo(float x, float y, float asp) {
        boolean cerca = Math.abs(e.tocaX - (x() - TAN * e.tocaZ)) < 2.2f && Math.abs(e.tocaZ) < e.largoPagina() / 2; if (cerca && (fase <= ALZA || fase == DICHO)) { if (fase != ALZA) antes = f; fase = MUEVE; agarre = x() - TAN * e.tocaZ - e.tocaX; return true; } // mientras el mazo se alza, tomarla otra vez lo detiene
        return e.enHueco();
    }
    @Override void mueve(float x, float y, float asp) { if (fase == MUEVE) meta = Mate.topar((e.tocaX + agarre + TAN * e.tocaZ - desde()) / (hasta() - desde()), 0, 1); }
    @Override void arriba() { if (fase != MUEVE) return; reloj = 0; if (Math.abs(meta - antes) < .05f) { meta = antes; fase = LISTO; } else fase = ALZA; } // un roce no dicta nada
    @Override void dos(float abre, float gira) { if (fase == MUEVE) { meta = antes; fase = LISTO; } }
    @Override void respuesta(boolean si, String razon) { if (fase != ESPERA) return; reloj = 0; if (si) { fase = CAE; return; } niega = 0; meta = antes; fase = LISTO; if (razon.equals("materiales")) apaga = 1.6f; } // la línea vuelve a donde estaba; sin materiales, además se apaga
    @Override void actualizar(float dt, float esta) {
        reloj += dt; onda += dt; apaga = Math.max(0, apaga - dt); f += (meta - f) * (1 - (float) Math.exp(-dt * (fase == MUEVE ? 14 : 5))); colocar(dt, esta); pm.visible = p.visible && m.avance > .5f; Magia g = e.magia; float t = e.hora, k = escala, x = x(), sube = fase == ALZA || fase == ESPERA ? 52 : fase == MUEVE ? 14 : 0;
        if (fase == CAE) { alzadoV -= 1500 * dt; alzado += alzadoV * dt; if (alzado <= 0) { alzado = 0; alzadoV = 0; fase = DICHO; onda = 0; golpea = true; e.juicio = f; e.golpe(); } } else { alzadoV = 0; alzado += (sube - alzado) * (1 - (float) Math.exp(-dt * (sube > 0 ? 5 : 3))); } if (fase == ALZA && reloj > 1.1f) { fase = ESPERA; e.pedir("juicio", new byte[] {(byte) Math.round(f * 100)}); }
        e.ponerLinea(x, 0, GRADOS, 1, esta); e.lineaViva = apaga > 0 ? (Mate.azar((int) (t * 18), 3, 95) > .6f ? .8f : .05f) : fase == MUEVE ? 1.7f : 1 + (onda < 1 ? 2 * (1 - onda) : 0);
        if (!p.visible) return; float salto = onda < .5f ? 6 * (float) Math.sin(onda / .5f * Math.PI) * (1 - onda) : 0; pm.matriz = Mate.cadena(mat, Mate.mover(13, 5.95f, 4.5f), Mate.girar(2, -alzado - salto), Mate.escalar(Math.min(1, m.avance * 2 - 1 + .01f), Math.min(1, m.avance * 2 - 1 + .01f), Math.min(1, m.avance * 2 - 1 + .01f)));
        astro(1.6f, .35f + .65f * f, 0xffe7a0, 0xffb648, t, k, esta); astro(13.2f, .35f + .65f * (1 - f), 0xb79cf0, 0x6a48b8, t + 9, k, esta); // el lado que gana crece y brilla más
        float mz = manija(), mx = x - TAN * mz, viva = fase == MUEVE ? 1 : .6f + .25f * Mate.vaiven(t * 2.4f); for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) if (Math.abs(i) + Math.abs(j) <= 2) g.cubo(mx + i * .44f, g.papel + .5f, mz + j * .44f, .43f * esta, i < 0 ? 0xfff2d0 : i > 0 ? 0x8a5ad0 : 0xffffff, viva); for (int s = -1; s <= 1; s += 2) for (int j = -1; j <= 1; j++) { float c = .25f * (.5f + .5f * Mate.vaiven(t * 3)); g.cubo(mx + s * (1.9f + c - Math.abs(j) * .34f), g.papel + .5f, mz + j * .36f, .34f * esta, s < 0 ? 0xffd890 : 0xa47ae8, viva); }
        Polvo v = e.ventana("linea"); if (v != null && m.avance >= 1) { // la arena cae clara de un lado y oscura del otro; donde se tocan, se anulan en un destello
            float[] h = e.hueco; int n = fase == MUEVE ? 5 : 1; if (fase == MUEVE || v.suerte() < .5f) for (int i = 0; i < n; i++) { float z = h[1] + v.suerte() * (h[2] - h[1]) * .8f, l = v.en(2) * 2 - 1; v.soltar(l < 0 ? "claro_suelto" : "oscuro_suelto", x - TAN * z + l * (.3f + .8f * v.suerte()), g.papel, z, 1, .1f); }
            if (golpea) for (int i = 0; i < 260; i++) { double a = v.suerte() * 2 * Math.PI; float r = 2.4f + 1.6f * v.suerte(); float[] q = punto(3.6f + (float) Math.cos(a) * r, 2.6f, 4.5f + (float) Math.sin(a) * r); v.soltar(i % 5 == 0 ? "filo" : Math.cos(a) < 0 ? "claro_suelto" : "oscuro_suelto", q[0], q[1], q[2], 1, .5f); }
            if (apaga > 1.55f) { v.m.cambiar(v.de("claro_suelto"), v.de("gris_suelto"), 0, 0, v.an - 1, v.al - 1); v.m.cambiar(v.de("oscuro_suelto"), v.de("gris_suelto"), 0, 0, v.an - 1, v.al - 1); } } golpea = false;
        if (onda < 1.1f) { float r = 2.6f + onda * 9; for (int i = 0; i < 40; i++) { double a = i * .157; float[] q = punto(3.6f + (float) Math.cos(a) * r, 2.4f + 1.2f * (float) Math.sin(onda / 1.1f * Math.PI), 4.5f + (float) Math.sin(a) * r); g.cubo(q[0], q[1], q[2], k * .6f * (1 - onda / 1.1f), Math.cos(a) < 0 ? 0xffe2a0 : 0x8a5ad8, 1 - onda * .7f); } }
        float[] q = punto(4, 9, 5); e.alumbrar(q[0], q[1] + 2, q[2] + 2, (22 + (onda < 1 ? 90 * (1 - onda) : 0)) * esta);
    }
    private void astro(float x, float fuerza, int claro, int borde, float t, float k, float esta) { float r = 1.15f + 1.1f * fuerza, c = .52f; for (int j = -5; j <= 5; j++) for (int i = -5; i <= 5; i++) { float d = (float) Math.hypot(i, j) * c; if (d > r) continue; float[] q = punto(x + i * c, 16.4f + j * c + .15f * Mate.vaiven(t * .9f), 4.5f); e.magia.cubo(q[0], q[1], q[2], k * c * 1.05f * esta, d > r - .55f ? borde : claro, .25f + .65f * fuerza); } }
}
