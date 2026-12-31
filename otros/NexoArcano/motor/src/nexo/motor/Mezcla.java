package nexo.motor;

/** Gran Alquimista: elijo dos sustancias, las vierto inclinando la tablet o con el dedo, y las remuevo hasta que cambian de color. */
public final class Mezcla extends Obra {
    private static final int ELIGE = 0, VIERTE = 1, REMUEVE = 2, ESPERA = 3, SUBE = 4, LISTO = 5; private static final float CX = 8.5f, CZ = 9.5f, VUELTAS = 3, CAIDA = 60;
    /** Color de cada frasco y de lo que nace al juntar dos. */
    public static int color(int i) { return COLOR[i]; } public static int junta(int a, int b) { return JUNTAS[Math.min(a, b) * 4 + Math.max(a, b)]; }
    private static final int[] COLOR = {0xff7a1c, 0x58c832, 0x9a4ae0, 0x3cb4ea}, JUNTAS = {0, 0xf2c230, 0xe83a5c, 0xf6e2b0, 0, 0, 0x8a7a3a, 0x2ad8a4, 0, 0, 0, 0x5668f2};
    private final Malla[] vidrio = new Malla[5]; private final Escena.Pieza[] pv = new Escena.Pieza[5]; private final float[] nivel = {1, 1, 1, 1, 1}, visto = new float[5], va = new float[4], angulo = new float[4]; private final int[] sel = {-1, -1};
    private int fase, dedo = -1, tinta5; private float reloj, dentroA, dentroB, listo, vuelta, x0, antes, tira, gris, sinPulso; private boolean remueve, movio;
    Mezcla(Escena e) { super(e, "caldero", caldero()); inclina = 55; rueda = false; tiempo = 1.7f; for (int i = 0; i < 5; i++) { vidrio[i] = new Malla(); pv[i] = e.obra("frasco " + (i + 1), vidrio[i]); visto[i] = -1; } }
    private static Maqueta caldero() {
        Maqueta m = new Maqueta(17, 8, 15); m.caja(0, 4, 0, 16, 4, 3, 0x6b452a).caja(0, 4, 3, 16, 4, 3, 0xb8683e); for (int s = 0; s < 2; s++) m.caja(s * 16, 0, 1, s * 16, 3, 2, 0x4a2e1c); float[] R = {3.4f, 4.6f, 5.1f, 5.2f, 5.1f, 4.7f, 5.3f};
        for (int y = 0; y < 7; y++) for (int z = 4; z < 15; z++) for (int x = 2; x < 15; x++) { float d = (float) Math.hypot(x + .5f - CX, z + .5f - CZ); if (d > R[y] || y > 1 && d < R[y] - 1.25f || y == 0 && d < 2) continue; m.pon(x, y, z, y == 6 ? 0x8a8d99 : y == 3 && (x + z) % 3 == 0 ? 0xc8764a : Mate.azar(x * 3 + y, z, 91) > .6f ? 0x5d606c : 0x494c58); }
        for (int s = -1; s <= 1; s += 2) { int x = (int) (CX + s * 5.9f); m.pon(x, 5, 9, 0xc8764a).pon(x, 4, 9, 0xc8764a).pon(x, 4, 10, 0xc8764a).pon(x, 5, 10, 0xc8764a); }
        for (int i = 0; i < 26; i++) { double a = i * .2417; int x = (int) Math.floor(CX + Math.cos(a) * 4.9), z = (int) Math.floor(CZ + Math.sin(a) * 4.9); if (z > 4 && z < 15 && !m.hay(x, 0, z)) m.pon(x, 0, z, i % 3 == 0 ? 0xffb52e : i % 3 == 1 ? 0xe2480b : 0x3a2a24, i % 3 == 2 ? 0 : .7f); } return m.ordenar();
    }
    /** Un frasco: vidrio de borde azul oscuro, líquido hasta su nivel y corcho. Mide 3,4 de ancho y 6 de alto. */
    private void soplar(int i, int color, float n) {
        Malla m = vidrio[i]; m.vaciar(); int azul = Malla.rgb(0x2b3c58), claro = Malla.rgb(0xcfdfe8, .10f), q = Malla.rgb(color, .62f); float h = 2.9f * n; m.caja(0, .2f, 0, 3.5f, .4f, 3.5f, .06f, .1f, azul); for (int s = 0; s < 4; s++) m.caja((s % 2 * 2 - 1) * 1.6f, 1.8f, (s / 2 * 2 - 1) * 1.6f, .34f, 3.2f, .34f, .04f, .1f, azul);
        if (n > .02f) { m.caja(0, .4f + h / 2, 0, 3.1f, h, 3.1f, .04f, .1f, q); m.caja(-.7f, .4f + h * .62f, 1.56f, .55f, h * .28f, .08f, .01f, .1f, Malla.rgb(0xffffff, .5f)); } if (n < .98f) m.caja(0, .4f + h + (2.9f - h) / 2, 0, 3.0f, 2.9f - h, 3.0f, .04f, .1f, claro);
        m.caja(0, 3.5f, 0, 3.5f, .4f, 3.5f, .06f, .1f, azul); m.caja(0, 4.2f, 0, 1.5f, 1.2f, 1.5f, .05f, .1f, claro); m.caja(0, 4.85f, 0, 1.9f, .4f, 1.9f, .05f, .1f, azul); if (n > .98f) m.caja(0, 5.45f, 0, 1.3f, .9f, 1.3f, .06f, .1f, Malla.rgb(0xb07a44)); m.listo();
    }
    @Override float[] ocupa() { return new float[] {-.9f, 17.9f, 0, 15, 11.6f}; }
    @Override void entrar() { super.entrar(); fase = ELIGE; sel[0] = sel[1] = -1; dentroA = dentroB = listo = vuelta = gris = reloj = 0; dedo = -1; remueve = false; for (int i = 0; i < 4; i++) { nivel[i] = 1; va[i] = angulo[i] = 0; } ofrecer(); }
    @Override void oculta() { super.oculta(); for (Escena.Pieza q : pv) q.visible = false; }
    private void ofrecer() { if (fase == LISTO) e.botones("Otra mezcla"); else if (fase < ESPERA && sel[0] >= 0) e.botones("Devolver"); else e.botones(); }
    @Override boolean reserva() { return true; } @Override String huella() { return fase + " " + sel[0] + sel[1]; }
    /** Todo vuelve a sus frascos: nada se gastó. */
    @Override void boton(int i) { sel[0] = sel[1] = -1; fase = ELIGE; listo = reloj = 0; ofrecer(); }
    private float[] lugar(int i) { int k = sel[0] == i ? 0 : sel[1] == i ? 1 : -1; float f = Mate.paso(0, 1, va[i]), x = 2.5f + i * 4, y = 5, z = 1.9f; if (k >= 0 || f > 0) { float tx = k == 1 || k < 0 && x > CX ? 15.6f : 1.4f; x = Mate.mezcla(x, tx, f); y = Mate.mezcla(y, 7.8f, f) + 1.6f * (float) Math.sin(f * Math.PI); z = Mate.mezcla(z, CZ, f); } return new float[] {x, y, z}; }
    private int cual(float x, float y, float asp) { int mejor = -1; float d = 9; float[] p0 = null; for (int i = 0; i < 4; i++) { float[] q = lugar(i), a = punto(q[0], q[1] + 2.4f, q[2]), s = e.enPantalla(a[0], a[1], a[2], asp), b = e.enPantalla(a[0] + 2.1f * escala, a[1], a[2], asp); float r = Math.max((b[0] - s[0]) * asp, .034f), dd = (float) Math.hypot((s[0] - x) * asp, (s[1] - y) * .8f) / r; if (dd < d) { d = dd; mejor = i; } } return d < 1.45f ? mejor : -1; }
    @Override float[] guia(int i) { if (i > 3) return punto(CX, 6, CZ); float[] q = lugar(i); return punto(q[0], q[1] + 2.4f, q[2]); }
    @Override boolean deLado() { return true; } @Override boolean encima(float x, float y, float asp) { int i = fase == VIERTE ? cual(x, y, asp) : -1; return i >= 0 && (i == sel[0] || i == sel[1]); }
    @Override boolean abajo(float x, float y, float asp) {
        if (!e.enHueco()) return false; if (m.avance > .1f) m.avance = 1; x0 = e.tocaX; tira = 0; movio = false; dedo = fase <= VIERTE ? cual(x, y, asp) : -1; if (fase == VIERTE && dedo >= 0 && dedo != sel[0] && dedo != sel[1]) dedo = -1;
        if (fase == REMUEVE) { remueve = true; antes = rumbo(x, y, asp); } return true;
    }
    private float rumbo(float x, float y, float asp) { float[] c = celda(x, y, asp, 5); return (float) Math.atan2(c[1] - CZ, c[0] - CX); }
    @Override void mueve(float x, float y, float asp) {
        float d = e.tocaX - x0; if (Math.abs(d) > .5f) movio = true;
        if (fase == VIERTE && dedo >= 0) tira = d * (dedo == sel[0] ? 1 : -1);
        if (remueve && fase == REMUEVE) { float[] c = celda(x, y, asp, 5); if (Math.hypot(c[0] - CX, c[1] - CZ) < .7f) return; float a = rumbo(x, y, asp), g = a - antes; antes = a; if (g > Math.PI) g -= 2 * Math.PI; if (g < -Math.PI) g += 2 * Math.PI; g = Mate.topar(g, -.9f, .9f); vuelta += g; listo += Math.abs(g) / (2 * (float) Math.PI * VUELTAS); if (listo >= 1) { listo = 1; remueve = false; fase = ESPERA; reloj = 0; e.botones(); e.pedir("verter", new byte[] {(byte) sel[0], (byte) sel[1]}); } }
    }
    @Override void arriba() {
        if (dedo >= 0 && !movio) { if (fase == ELIGE) { if (sel[0] == dedo) sel[0] = -1; else if (sel[0] < 0) sel[0] = dedo; else { sel[1] = dedo; fase = VIERTE; sinPulso = e.inclinada(); } ofrecer(); } else if (fase == VIERTE && dentroA + dentroB <= 0) { int otro = dedo == sel[0] ? sel[1] : sel[0]; sel[0] = otro; sel[1] = -1; fase = ELIGE; ofrecer(); } } // tocarlo de nuevo lo devuelve
        dedo = -1; tira = 0; remueve = false;
    }
    @Override void dos(float abre, float gira) { dedo = -1; tira = 0; remueve = false; }
    @Override void respuesta(boolean si, String razon) { if (fase != ESPERA) return; reloj = 0; if (si) { tinta5 = junta(); fase = SUBE; e.destello(); return; } niega = 0; if (razon.equals("materiales")) { gris = 1; sel[0] = sel[1] = -1; listo = 0; fase = ELIGE; } else { listo = .4f; fase = REMUEVE; } ofrecer(); }
    private int junta() { int a = Math.min(sel[0], sel[1]), b = Math.max(sel[0], sel[1]); return JUNTAS[a * 4 + b]; }
    private int ca = COLOR[0], cb = COLOR[1], cj = 0xffffff;
    @Override void actualizar(float dt, float esta) {
        reloj += dt; gris = Math.max(0, gris - dt * .7f); colocar(dt, esta); if (!p.visible) { for (Escena.Pieza q : pv) q.visible = false; return; } Magia g = e.magia; float t = e.hora, k = escala; if (sel[0] >= 0) ca = COLOR[sel[0]]; if (sel[1] >= 0) { cb = COLOR[sel[1]]; cj = junta(); }
        for (int i = 0; i < 4; i++) { int s = sel[0] == i ? 0 : sel[1] == i ? 1 : -1; boolean fuera = s >= 0 && fase <= VIERTE && nivel[i] > 0; va[i] = Mate.topar(va[i] + (fuera ? dt : -dt) * 1.7f, 0, 1); float quiere = 0;
            if (fase == VIERTE && s >= 0 && va[i] >= 1) { float lado = s == 0 ? 1 : -1, in = e.apoyada ? 0 : lado * (e.inclinada() - sinPulso); quiere = Math.max(Mate.topar(tira * 34, 0, 118), Mate.topar((in - .10f) * 260, 0, 118)); } angulo[i] += (quiere - angulo[i]) * (1 - (float) Math.exp(-dt * 7)); // cuenta desde como la sostenía al elegir
            if (fase == VIERTE && s >= 0 && angulo[i] > CAIDA && nivel[i] > 0) { float c = Math.min(nivel[i], dt * (.25f + (angulo[i] - CAIDA) / 58 * .7f)); nivel[i] -= c; if (s == 0) dentroA += c; else dentroB += c; chorro(i, s, k, t); } else if (fase == ELIGE && nivel[i] < 1) nivel[i] = Math.min(1, nivel[i] + dt * 1.3f);
            if (nivel[i] < .004f) nivel[i] = 0; int paso = Math.round(nivel[i] * 28); if (visto[i] != paso) { visto[i] = paso; soplar(i, COLOR[i], paso / 28f); }
            float[] q = lugar(i); float flota = va[i] * .25f * Mate.vaiven(t * 1.6f + i * 2); pv[i].visible = esta > .05f; pv[i].matriz = Mate.cadena(mat, Mate.mover(q[0], q[1] + flota + 1.8f, q[2]), Mate.girar(2, s == 1 || s < 0 && q[0] > CX ? angulo[i] : -angulo[i]), Mate.mover(0, -1.8f, 0), Mate.escalar(esta, esta, esta)); }
        if (fase == ELIGE) { dentroA = Math.max(0, dentroA - dt * 1.3f); dentroB = Math.max(0, dentroB - dt * 1.3f); } else if (fase >= SUBE) { float f = Math.max(0, 1 - reloj / 1.1f); if (fase == LISTO) f = 0; dentroA = Math.min(dentroA, f); dentroB = Math.min(dentroB, f); }
        if (fase == VIERTE && nivel[sel[0]] <= 0 && nivel[sel[1]] <= 0 && va[sel[0]] < .4f && va[sel[1]] < .4f) { fase = REMUEVE; reloj = 0; }
        if (!remueve) vuelta += dt * (.25f + listo * .8f); float lleno = (dentroA + dentroB) / 2, alto = 1.9f + 3.5f * lleno, parte = dentroA / Math.max(.001f, dentroA + dentroB);
        if (lleno > .01f && m.avance >= 1) for (int j = -7; j <= 7; j++) for (int i = -7; i <= 7; i++) { // la superficie: dos colores que se enroscan hasta ser uno
            float x = i * .54f, z = j * .54f, r = (float) Math.hypot(x, z); if (r > 3.85f) continue; double a = Math.atan2(z, x) + vuelta * .55f - r * (.35f + 1.5f * listo); float lado = (float) Math.sin(a) + (parte - .5f) * 2.2f, onda = .10f * (float) Math.sin(t * 3 + r * 2.2f) + (remueve ? .16f * (r - 2) : 0); int c = Aspecto.mezcla(cb, ca, Mate.topar(lado * 2 + .5f, 0, 1)); c = Aspecto.mezcla(c, cj, Mate.paso(.35f, 1, listo + .2f * Mate.azar(i, j, 92) * listo)); if (gris > 0) c = Aspecto.mezcla(c, 0x6f6a66, Math.min(1, gris * 2)); float[] q = punto(CX + x, alto + onda, CZ + z); g.cubo(q[0], q[1], q[2], k * .60f, c, .42f + .20f * Mate.azar(i, j, 93) + .25f * listo * (.5f + .5f * Mate.vaiven(t * 5)) - .3f * gris); }
        hervir(lleno, alto, dt);
        if (remueve || fase == ESPERA) { float a = fase == ESPERA ? t * 7 : antes; for (int i = 0; i < 11; i++) { float r = 2.4f + i * .18f; float[] q = punto(CX + (float) Math.cos(a) * r, alto - .3f + i * .62f, CZ + (float) Math.sin(a) * r); g.cubo(q[0], q[1], q[2], k * (i < 2 ? .95f : .52f), i < 2 ? 0xc8764a : 0x7a5233, .05f); } }
        else if (fase == REMUEVE) for (int i = 0; i < 18; i++) { double a = i * .349 + t * 1.2; float f = i / 18f; float[] q = punto(CX + (float) Math.cos(a) * 4.9f, 7.5f, CZ + (float) Math.sin(a) * 4.9f); g.cubo(q[0], q[1], q[2], k * .42f * f, 0xffe2a0, .9f * f); } // una estela muestra que se remueve en círculos
        else if (fase == VIERTE) for (int s = 0; s < 2; s++) if (va[sel[s]] >= 1 && nivel[sel[s]] >= 1 && dedo != sel[s]) for (int i = 0; i < 4; i++) { float f = (t * .7f + i / 4f) % 1; float[] q = punto(Mate.mezcla(s == 0 ? 2 : 15, CX, f), 13.4f - f * f * 3.4f, CZ); g.cubo(q[0], q[1], q[2], k * .42f * (float) Math.sin(f * Math.PI), COLOR[sel[s]], .85f); }
        pv[4].visible = fase >= SUBE; if (fase >= SUBE) { float f = fase == LISTO ? 1 : Mate.paso(.2f, 1.5f, reloj); if (visto[4] != tinta5) { visto[4] = tinta5; soplar(4, tinta5, 1); } pv[4].matriz = Mate.cadena(mat, Mate.mover(CX, 1.5f + 6.3f * f + .3f * Mate.vaiven(t * 1.4f) * f, CZ), Mate.girar(1, 25 + 20 * Mate.vaiven(t * .5f) + (1 - f) * 300), Mate.escalar(f * 1.15f, f * 1.15f, f * 1.15f)); float[] q = punto(CX, 10, CZ); e.alumbrar(q[0], q[1] + 2, q[2] + 1, 70 * f * esta); for (int i = 0; i < 16; i++) { float u = (t * .5f + i / 16f) % 1; double a = i * 2.4 + t; q = punto(CX + (float) Math.cos(a) * (2.6f + u * 2), 7 + u * 6, CZ + (float) Math.sin(a) * (2.6f + u * 2)); g.cubo(q[0], q[1], q[2], k * .34f * (1 - u) * f, tinta5, .95f); } if (fase == SUBE && reloj > 1.6f) { fase = LISTO; ofrecer(); } }
        else if (lleno > .05f) { float[] q = punto(CX, 9, CZ); e.alumbrar(q[0], q[1] + 1, q[2] + 2, (24 + 50 * listo) * esta); }
    }
    /** El líquido sale del pico del frasco y cae de verdad: se junta con lo que ya hay y, donde se tocan los dos, nace el tercero. */
    private void chorro(int i, int s, float k, float t) {
        Polvo v = e.es("caldero") ? e.polvo : null; if (v == null) return; float lado = s == 0 ? 1 : -1, a = (float) Math.toRadians(angulo[i]); float[] q = lugar(i); float bx = q[0] + lado * (float) Math.sin(a) * 3.3f, by = q[1] + 1.8f + (float) Math.cos(a) * 3.3f, hasta = 1.9f + 3.5f * (dentroA + dentroB) / 2; byte m = v.de("sustancia" + i);
        for (int j = 0; j < 7; j++) { float f = v.suerte() * .8f; v.echar(m, bx + lado * f * 1.9f, Mate.mezcla(by, hasta, f * f), 1, .3f); }
    }
    private int piso = -1;
    /** La superficie viva del caldero: una capa delgada de los dos líquidos que se tocan, hierven y sueltan su aliento. */
    private void hervir(float lleno, float alto, float dt) {
        Polvo v = m.avance < 1 ? null : e.ventana("caldero", mat, -.5f, .5f, CZ, 60, 48, .3f); if (v == null) return; int f = v.fila(alto) , x0 = v.columna(CX - 3.7f), x1 = v.columna(CX + 3.7f), borde = v.fila(6.9f);
        if (v.nueva) { v.nueva = false; piso = -1; } if (f != piso) { for (int x = x0; x <= x1; x++) for (int y = Math.min(f, piso < 0 ? f : piso); y < v.al; y++) if (y > f) v.m.poner(x, y, Polvo.PARED); else if (v.m.que(x, y) == Polvo.PARED) v.m.poner(x, y, Polvo.NADA); if (piso < 0) for (int y = borde; y < v.al; y++) for (int k = 1; k < 4; k++) { v.m.poner(x0 - k, y, Polvo.PARED); v.m.poner(x1 + k, y, Polvo.PARED); } piso = f; }
        for (int x = 0; x < v.an; x++) if (v.m.que(x, v.al - 1) > Polvo.PARED) v.m.poner(x, v.al - 1, Polvo.NADA); // lo que cae fuera se pierde por abajo
        if (lleno < .02f || sel[0] < 0 && gris <= 0) { v.m.llenar(x0, borde, x1, f, Polvo.NADA); return; } if (gris > 0) { if (gris > .97f) for (int i = 0; i < 40; i++) v.echar(v.de("polvo_gris"), CX + (v.suerte() * 2 - 1) * 3.4f, alto + 1.5f, 1, 1.2f); return; }
        if (sel[1] < 0 || fase > SUBE) return; int a = Math.min(sel[0], sel[1]), b = Math.max(sel[0], sel[1]); byte qa = v.de("sustancia" + sel[0]), qb = v.de("sustancia" + sel[1]), qc = v.de("mezcla" + a + b), aura = v.de("aura" + a + b); int hay = v.m.contar(qa) + v.m.contar(qb) + v.m.contar(qc), cabe = 74;
        if (fase == REMUEVE || fase == ESPERA) { if (hay < cabe) for (int i = 0; i < 3; i++) v.echar(v.suerte() < listo * 1.1f ? qc : v.en(2) == 0 ? qa : qb, CX + (v.suerte() * 2 - 1) * 3.4f, alto + .7f, 1, 0); if (remueve) v.m.revolver((x0 + x1) / 2, f - 1, 11, 14); if (v.suerte() < .10f + .5f * listo) v.echar(aura, CX + (v.suerte() * 2 - 1) * 3.2f, alto + 1, 2, .4f); if (v.suerte() < .16f * listo) v.echar(qc, CX + (v.suerte() * 2 - 1) * 2.6f, alto + 1.6f + v.suerte() * 1.6f, 2, .2f); } // hierve: saltan gotas
        else if (fase == SUBE) { if (reloj < 1) v.echar(aura, CX, alto + 1.2f, 7, 2.6f); v.m.sacar(qc, 3, 0, 0, v.an - 1, v.al - 1); v.m.sacar(qa, 2, 0, 0, v.an - 1, v.al - 1); v.m.sacar(qb, 2, 0, 0, v.an - 1, v.al - 1); }
        if (hay > cabe) for (byte q : new byte[] {qa, qb, qc}) v.m.sacar(q, (hay - cabe) / 6 + 1, x0, borde, x1, f);
    }
}
