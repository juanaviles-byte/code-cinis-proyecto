package nexo.motor;

import java.util.Arrays;

/**
 * La unión de las hojas: doce puntadas que cruzan el pliegue y se encienden de abajo hacia arriba según la Brasa.
 * El hilo es del material de cada pilar: el primero va a la izquierda y el segundo, a la derecha.
 * Reemplaza a la veta de rocas y lava. No guarda nada: quien la usa le dice qué puntadas están sueltas.
 */
public final class Costura {
    /** Doce puntadas, de a tres por hoja. La 0 es la de abajo, donde empieza a encenderse. */
    public static final int CUANTAS = 12, POR_HOJA = 3;
    /** De qué está hecho un hilo. */
    private static final class Hilo {
        final int hebras, lados, textura, remate; final float grueso, vueltas, metal, aspereza, serpea, nudos;
        Hilo(int hebras, int lados, float grueso, float vueltas, float serpea, float nudos, int textura, float metal, float aspereza, int remate) { this.hebras = hebras; this.lados = lados; this.grueso = grueso; this.vueltas = vueltas; this.serpea = serpea; this.nudos = nudos; this.textura = textura; this.metal = metal; this.aspereza = aspereza; this.remate = remate; }
    }
    private static final int NADA = 0, GOTA = 1, GRAPA = 2, PUNTA = 3;
    private static Hilo hilo(String pilar) {
        switch (pilar) {
            case "alquimia": return new Hilo(2, 5, .15f, 1.5f, 0, 0, Texturas.TELA, 0, .7f, GOTA);              // cordel encerado, con una gota de resina
            case "vigilia": return new Hilo(1, 4, .20f, 0, 0, .55f, Texturas.LISO, 0, .25f, PUNTA);            // cuentas de cristal, rectas
            case "sombras": return new Hilo(3, 3, .10f, .8f, .10f, .15f, Texturas.LISO, 0, .9f, NADA);         // tres hebras finas que no se juntan del todo
            case "corrupcion": return new Hilo(2, 4, .17f, .7f, .16f, .45f, Texturas.CANTO, 0, 1, PUNTA);      // fibra reseca, con nudos
            case "virtud": return new Hilo(3, 5, .125f, 1.3f, 0, 0, Texturas.METAL, .8f, .6f, NADA);           // trenza dorada
            case "oficio": return new Hilo(2, 5, .17f, .55f, .20f, .30f, Texturas.MADERA, 0, 1, PUNTA);        // hebra de raíz
            case "temple": return new Hilo(1, 6, .19f, 0, 0, 0, Texturas.METAL, .7f, .8f, GRAPA);              // alambre con grapas
            default: return new Hilo(2, 5, .16f, 1.4f, 0, 0, Texturas.TELA, 0, 1, NADA);                       // lino, el libro sin clase
        }
    }
    private static final int TRAMOS = 7, VN = 4, VL = 48; private static final float ANCHO = 1.32f;
    final Malla[] hilos = {new Malla(), new Malla()}; final Malla nudos = new Malla(), pliegue = new Malla();
    private final Hilo[] de = {hilo(""), hilo("")}; private String armada = ""; private float fondo = 21.7f;
    private final int[][] desde = new int[2][CUANTAS + 1]; private int porNudo;
    private final float[] z = new float[CUANTAS], medio = new float[CUANTAS], sesgo = new float[CUANTAS];
    /** Cuánto está suelta cada puntada, hacia dónde va y cuánto espera; y lo que vibra al pasarle el dedo. */
    private final float[] suelta = new float[CUANTAS], meta = new float[CUANTAS], espera = new float[CUANTAS], pulso = new float[CUANTAS], brillo = new float[CUANTAS]; private final boolean[] mueve = new boolean[CUANTAS];
    private float tira, tiraAntes, mala, malaAntes = -1; private boolean todas = true; private float dedoZ; private boolean tocaba;
    /** Con pocos cuadros: el hilo queda quieto y solo cambia su luz. */ public boolean quieta;

    // ---------- lo que se le pide ----------
    /** Las tres puntadas de una hoja se sueltan, de arriba hacia abajo. */
    public void saca(int hoja) { int a = hoja(hoja); for (int k = 0; k < POR_HOJA; k++) { meta[a + k] = 1; espera[a + k] = (POR_HOJA - 1 - k) * .14f; } }
    /** El hilo vuelve a unir la hoja, de abajo hacia arriba. */
    public void pon(int hoja) { int a = hoja(hoja); for (int k = 0; k < POR_HOJA; k++) if (meta[a + k] > 0) { meta[a + k] = 0; espera[a + k] = k * .22f; } }
    /** De una vez, sin movimiento: para cuando el libro se vuelve a armar. */
    public void deja(int hoja, boolean cosida) { int a = hoja(hoja); for (int k = 0; k < POR_HOJA; k++) { suelta[a + k] = meta[a + k] = cosida ? 0 : 1; espera[a + k] = 0; } todas = true; }
    private static int hoja(int n) { return Math.floorMod(n, CUANTAS / POR_HOJA) * POR_HOJA; }
    /** Cuántas puntadas faltan por dar en esa hoja. */
    public int faltan(int hoja) { int a = hoja(hoja), n = 0; for (int k = 0; k < POR_HOJA; k++) if (meta[a + k] > 0) n++; return n; }
    /**
     * Coser con el dedo: se cruza el pliegue, de una hoja a la otra, a la altura de una puntada suelta.
     * Devuelve la puntada que se acaba de dar, o −1.
     */
    public int cose(float x0, float x1, float altura) {
        if (x0 * x1 > 0 || Math.abs(x1 - x0) < .05f) return -1; int mejor = -1; float cerca = paso() * .75f;
        for (int i = 0; i < CUANTAS; i++) if (meta[i] > 0 && Math.abs(z[i] - altura) < cerca) { cerca = Math.abs(z[i] - altura); mejor = i; }
        if (mejor >= 0) { meta[mejor] = 0; espera[mejor] = 0; pulso[mejor] = 1; } return mejor;
    }
    private float paso() { return (fondo - 2.2f) / CUANTAS; }

    // ---------- forma ----------
    /** Se arma al cambiar la medida del libro o los pilares. */
    void arma(float fondo, String[] pilares) {
        String que = Math.round(fondo * 100) + String.join(" ", pilares); if (que.equals(armada)) return; armada = que; this.fondo = fondo;
        de[0] = hilo(pilares.length > 0 ? pilares[0] : ""); de[1] = hilo(pilares.length > 1 ? pilares[1] : pilares.length > 0 ? pilares[0] : "");
        for (int i = 0; i < CUANTAS; i++) { z[i] = fondo / 2 - 1.1f - (i + .5f) * paso() + (Mate.azar(i, 1, 61) - .5f) * .16f; medio[i] = ANCHO + (Mate.azar(i, 2, 61) - .5f) * .22f; sesgo[i] = (Mate.azar(i, 3, 61) - .5f) * .34f; }
        for (int l = 0; l < 2; l++) { hilos[l].vaciar(); for (int i = 0; i < CUANTAS; i++) { desde[l][i] = hilos[l].nv; puntada(l, i, true); } int n = desde[l][CUANTAS] = hilos[l].nv; hilos[l].mover(); hilos[l].nv = n; /* desde aquí, los triángulos no cambian */ }
        nudos.vaciar(); for (int i = 0; i < CUANTAS; i++) { nudos.caja(0, 0, 0, .1f, .1f, .1f, .03f, 0, 0); porNudo = nudos.nv / (i + 1); }
        pliegue.vaciar(); float m = fondo / 2 - .3f; pliegue.tela(VN, VL, (u, w, p) -> { float q = (w * 2 - 1) * m; p[0] = (u * 2 - 1) * .46f * punta(q); p[1] = Escena.altoPagina(p[0]) + .02f; p[2] = q; }, 1, 8, false, 0);
        for (int i = 0; i < CUANTAS; i++) for (int s = -1; s <= 1; s += 2) agujero(s * medio[i], z[i] + s * sesgo[i] * .5f); todas = true;
    }
    private float punta(float q) { float s = Math.min(1, Math.abs(q) / (fondo / 2 - .3f)); return (float) Math.sqrt(Math.max(0, 1 - s * s * s * s)); }
    private void agujero(float x, float q) { float a = .17f; int[] e = new int[4]; for (int k = 0; k < 4; k++) { float px = x + (k == 0 || k == 3 ? -a : a), pz = q + (k < 2 ? -a : a); e[k] = pliegue.punto(px, Escena.altoPagina(px) + .03f, pz, -Math.signum(x) * .6f, .8f, 0, 1, 0, 0, 0, 0, Malla.rgb(0x1a0d07)); } pliegue.cuadro(e[0], e[1], e[2], e[3]); }

    private final float[] pt = new float[3];
    /** Un punto del hilo: u va de un agujero al otro. Suelto, el lado derecho se sale, se levanta y cae hacia abajo. */
    private void camino(int i, float u) {
        float s = suelta[i], h = medio[i], hasta = Mate.mezcla(h, -h * .15f, s), x = Mate.mezcla(-h, hasta, u), a = Escena.altoPagina(x), cerca = Math.min(u, 1 - u), entra = Mate.topar(1 - cerca / .09f, 0, 1), libre = s * u;
        float pul = pulso[i] * (float) Math.sin(Math.PI * u), sube = tira * (float) Math.sin(Math.PI * u);
        pt[0] = x + sube * .10f; pt[1] = (float) Math.sqrt(a * a + .05f) + .10f - entra * .26f * (u > .5f ? 1 - s : 1) + libre * (.55f + .5f * (float) Math.sin(u * 3.1f)) + Math.abs(sube) * .16f;
        pt[2] = z[i] + (u * 2 - 1) * sesgo[i] * .5f + libre * libre * 1.15f + pul * .22f * (float) Math.sin(reloj * 46 + i) + sube * .12f;
    }
    private float reloj;
    private final float[] p0 = new float[3], p1 = new float[3], dir = new float[3], la = new float[3], ar = new float[3];
    private void puntada(int l, int i, boolean nueva) {
        Malla m = hilos[l]; Hilo t = de[l]; int antes = m.nv; if (!nueva) m.nv = desde[l][i]; float ida = l == 0 ? 0 : .5f;
        for (int e = 0; e < t.hebras; e++) { int base = m.nv;
            for (int k = 0; k <= TRAMOS; k++) {
                float u = ida + .5f * k / TRAMOS, d = .5f / TRAMOS; camino(i, Math.max(0, u - d)); System.arraycopy(pt, 0, p0, 0, 3); camino(i, Math.min(1, u + d)); System.arraycopy(pt, 0, p1, 0, 3); camino(i, u);
                for (int q = 0; q < 3; q++) dir[q] = p1[q] - p0[q]; uno(dir); la[0] = dir[1] * 0 - dir[2] * 1; la[1] = 0; la[2] = dir[0]; uno(la); ar[0] = la[1] * dir[2] - la[2] * dir[1]; ar[1] = la[2] * dir[0] - la[0] * dir[2]; ar[2] = la[0] * dir[1] - la[1] * dir[0]; if (ar[1] < 0) for (int q = 0; q < 3; q++) ar[q] = -ar[q];
                double g = e * 6.2832 / t.hebras + u * t.vueltas * 12.566 + i; float lejos = t.hebras == 1 ? 0 : t.grueso * .78f, ox = (float) Math.cos(g) * lejos + t.serpea * (Mate.azar(i * 9 + k, e, 62) - .5f) * 2 * (k == 0 || k == TRAMOS ? .2f : 1), oy = (float) Math.sin(g) * lejos * .8f, r = t.grueso * (t.nudos == 0 ? 1 : 1 + t.nudos * (t.hebras == 1 ? (k & 1) == 0 ? -.6f : .55f : Mate.azar(i * 9 + k, e, 63) * 2 - .9f)) * (1 - .35f * mala * Mate.azar(k, i + e, 64));
                float cx = pt[0] + la[0] * ox + ar[0] * oy, cy = pt[1] + la[1] * ox + ar[1] * oy, cz = pt[2] + la[2] * ox + ar[2] * oy;
                for (int j = 0; j <= t.lados; j++) { double f = 6.2832 * j / t.lados + g * .5; float co = (float) Math.cos(f), se = (float) Math.sin(f), nx = la[0] * co + ar[0] * se, ny = la[1] * co + ar[1] * se, nz = la[2] * co + ar[2] * se; m.punto(cx + nx * r, cy + ny * r, cz + nz * r, nx, ny, nz, dir[0], dir[1], dir[2], u * 1.4f + i * .37f, (float) j / t.lados * .5f, nueva ? 0 : m.color[m.nv]); }
            }
            if (nueva) { for (int k = 0; k < TRAMOS; k++) for (int j = 0; j < t.lados; j++) { int q = base + k * (t.lados + 1) + j; m.cuadro(q, q + 1, q + t.lados + 2, q + t.lados + 1); } }
        }
        remate(m, t, l, i, nueva); if (!nueva) m.nv = antes;
    }
    private static void uno(float[] v) { float l = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]) + 1e-7f; v[0] /= l; v[1] /= l; v[2] /= l; }
    /** Lo que se ve junto al agujero: gota de resina, grapa o punta afilada. Suelta, se va con el hilo. */
    private void remate(Malla m, Hilo t, int l, int i, boolean nueva) {
        if (t.remate == NADA) return; float s = l == 0 ? -1 : 1; camino(i, l == 0 ? .10f : Mate.mezcla(.90f, 1, suelta[i])); float x = pt[0], y = pt[1], q = pt[2], g = (float) Math.toDegrees(Math.atan2(Escena.altoPagina(1.3f) - Escena.altoPagina(1.1f), .2f)) * s * (l == 1 ? 1 - suelta[i] : 1); int de0 = m.nv;
        m.en(Mate.mover(x, y + .04f, q), Mate.girar(2, g)); int[] color = nueva ? null : Arrays.copyOfRange(m.color, de0, de0 + 24);
        if (t.remate == GOTA) m.caja(0, -.02f, 0, .40f, .30f, .44f, .12f, .3f, 0); else if (t.remate == GRAPA) m.caja(.04f * s, .02f, 0, .22f, .20f, .74f, .05f, .3f, 0); else m.caja(.06f * s, 0, 0, .46f, .15f, .19f, .06f, .3f, 0);
        m.en(); if (color != null) System.arraycopy(color, 0, m.color, de0, 24);
    }
    // ---------- cada cuadro ----------
    /** @param hoja cuánto ha pasado la hoja que se está dando vuelta, o −1 */
    void paso(float dt, float hoja, float malaSuave, boolean toca, float x, float altura) {
        reloj += dt; tira += ((hoja < 0 || quieta ? 0 : (float) Math.sin(Math.PI * hoja) * (hoja > .5f ? -1 : 1)) - tira) * (1 - (float) Math.exp(-dt * 14)); if (Math.abs(tira) < .004f && hoja < 0) tira = 0; mala = malaSuave;
        if (tira != tiraAntes || Math.abs(mala - malaAntes) > .04f) { todas = true; tiraAntes = tira; malaAntes = mala; }
        boolean sobre = toca && Math.abs(x) < 1.6f; if (sobre) { float a = tocaba ? Math.min(dedoZ, altura) : altura, b = tocaba ? Math.max(dedoZ, altura) : altura; for (int i = 0; i < CUANTAS; i++) if (z[i] > a - .18f && z[i] < b + .18f && (!tocaba || b - a > .02f)) pulso[i] = Math.max(pulso[i], .9f); } tocaba = sobre; dedoZ = altura;
        for (int i = 0; i < CUANTAS; i++) {
            // en mala senda el hilo se corta en tres partes: cuelga a medias, sin salirse
            float va = Math.max(meta[i], (i == 2 || i == 6 || i == 9) ? .42f * mala : 0); if (espera[i] > 0) espera[i] -= dt; else if (suelta[i] != va) { float v = quieta ? 1 : dt / .42f; suelta[i] = suelta[i] < va ? Math.min(va, suelta[i] + v) : Math.max(va, suelta[i] - v); mueve[i] = true; if (suelta[i] == va && va == 0) pulso[i] = 1; }
            if (pulso[i] > 0) { pulso[i] = quieta || pulso[i] < .02f ? 0 : pulso[i] * (float) Math.exp(-dt * 6); mueve[i] = true; }
        }
    }
    /** Mueve solo las puntadas que cambiaron y pone los colores. */
    void pinta(float brasa, float sopla, float hora, int apaga, int primero, int segundo, int vivo, int hondo, float fuerza, float pie) {
        boolean mov = todas; for (int i = 0; i < CUANTAS; i++) if (todas || mueve[i]) { for (int l = 0; l < 2; l++) puntada(l, i, false); mueve[i] = false; mov = true; } todas = false;
        float llena = brasa * CUANTAS; for (int i = 0; i < CUANTAS; i++) { float quiere = Mate.topar(llena - i, 0, 1), cerca = tocaba ? Math.max(0, 1 - Math.abs(z[i] - dedoZ) / 2.6f) : 0; brillo[i] = Mate.topar((Math.max(quiere, i == 0 ? .35f : 0) * (.80f + .12f * Mate.vaiven(hora * 1.3f + i * 1.7f)) + cerca * .55f + sopla * .18f * quiere + pulso[i] * .35f) * fuerza, 0, 1.2f) * (1 - .55f * suelta[i]) * pie; }
        for (int l = 0; l < 2; l++) { Malla m = hilos[l]; Hilo t = de[l]; int color = l == 0 ? primero : segundo, frio = Aspecto.mezcla(color, apaga, .82f);
            for (int i = 0; i < CUANTAS; i++) { float b = Math.min(1, brillo[i]); int k = desde[l][i], hasta = desde[l][i + 1], anillo = t.lados + 1;
                for (int e = 0; e < t.hebras; e++) for (int r = 0; r <= TRAMOS; r++) { float centro = l == 0 ? (float) r / TRAMOS : 1 - (float) r / TRAMOS, c = centro * centro * centro, claro = t.hebras > 1 ? 1 - .22f * e : (r & 1) == 0 ? 1 : .82f; int q = Malla.rgb(Aspecto.mezcla(frio, Aspecto.mezcla(Aspecto.mezcla(hondo, color, claro), vivo, c * .85f), Math.min(1, b * 1.15f)), b * (.30f + .50f * c)); Arrays.fill(m.color, k, k += anillo, q); }
                if (k < hasta) Arrays.fill(m.color, k, hasta, Malla.rgb(Aspecto.mezcla(Aspecto.mezcla(frio, apaga, .3f), color, b * .7f), t.remate == GOTA ? b * .55f : b * .12f)); }
            m.listo(); }
        for (int i = 0; i < CUANTAS; i++) { float s = suelta[i], b = Math.min(1, brillo[i]), g = .20f * (1 - s) + .001f; camino(i, .5f); if (mov) { nudo(i, pt[0], pt[1] + .08f, pt[2], g); } Arrays.fill(nudos.color, i * porNudo, (i + 1) * porNudo, Malla.rgb(Aspecto.mezcla(Aspecto.mezcla(primero, apaga, .7f), vivo, Math.min(1, b * 1.2f)), b * .85f)); } nudos.listo();
        for (int j = 0; j <= VL; j++) { float q = ((float) j / VL * 2 - 1) * (fondo / 2 - .3f), b = 0; int cual = Math.round((fondo / 2 - 1.1f - q) / paso() - .5f); for (int i = Math.max(0, cual - 1); i <= Math.min(CUANTAS - 1, cual + 1); i++) b = Math.max(b, brillo[i] * Math.max(0, 1 - Math.abs(z[i] - q) / 1.1f)); for (int i = 0; i <= VN; i++) { float o = Math.abs(i * 2f / VN - 1); pliegue.color[j * (VN + 1) + i] = Malla.rgb(Aspecto.mezcla(0x0c0705, hondo, b * (1 - o * .6f)), b * .30f * (1 - o)); } }
        pliegue.listo();
    }
    private void nudo(int i, float x, float y, float q, float g) { Malla m = nudos; int de0 = i * porNudo; for (int k = 0; k < porNudo; k++) { int a = (de0 + k) * Malla.NUMEROS; int e = k / 3, eje = k % 3; float canto = .6f; m.v[a] = x + ((e & 1) * 2 - 1) * g * (eje == 0 ? 1 : canto); m.v[a + 1] = y + ((e >> 1 & 1) * 2 - 1) * g * (eje == 1 ? 1 : canto); m.v[a + 2] = q + ((e >> 2 & 1) * 2 - 1) * g * 1.15f * (eje == 2 ? 1 : canto); } }
    int textura(int l) { return de[l].textura; } float metal(int l) { return de[l].metal; } float aspereza(int l) { return de[l].aspereza; }
}
