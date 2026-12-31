package nexo.herreria;

/**
 * El dedo y el movimiento de la Mesa de forja, iguales en el libro y en Bloques. Todo se mide en una ventana de 208 por 140, hacia abajo; cada vista la dibuja a su manera
 * y recoge lo que pasó: chispas, vapor, un lingote que cayó. Nada de aquí sabe de gráficos.
 */
public final class Faena {
    /** El molde, el pico del crisol, el agua y cuánto mide un punto de la hoja. */ public static final int P = 2, X0 = 76, Y0 = 40, ALTA = 6, PICOX = 158, PICOY = 28, AGUA = 104, FONDO = 136;
    public static final int NADA = 0, PARTE = 1, LINGOTE = 2, CRISOL = 3, PIEZA = 4; private static final float CAE = .09f, OLVIDO = 30;
    public final Taller taller = new Taller(); /** Qué lleva el dedo. */ public int tiene; public int material = -1, parte = -1; public float x, y;
    /** Grados del crisol; de 0 en el molde a 1 sobre el yunque; de 0 a 1 en el agua; segundos desde el último martillazo; lo que tiembla; de 0 a 1 el salto al cambiar de molde. */ public float inclina, alza, hunde, mazo = 9, tiembla, salta;
    /** Dónde cae el martillo. */ public float golpeX = 150, golpeY = 60;
    /** Ya está hecha: sube del agua para mostrarse. */ public boolean sale;
    /** Avisos que la vista recoge y borra. */ public int chispas; public boolean rebota, anillo, vapor, burbuja, lleno; public int cayo = -1;
    private float ox, oy, ang, espera; private boolean baja; private float[] pend; private final float[] ritmo = new float[4]; private float reloj, olvido; private boolean corrio;

    /** Arriba de la hoja en la ventana. */ public float arriba() { return Y0 + (ALTA - Y0) * suave(alza) + 30 * hunde; }
    /** Un arma se da vuelta para entrar de punta. */ public float gira() { return taller.familia() == Moldes.ARMA ? 180 * suave(hunde * 1.5f) : 0; }
    private static float suave(float t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); } private float hx(float x) { return (x - X0) / P; } private float hy(float y) { return (y - arriba()) / P; }
    /** El metal está suelto y en el aire: se puede martillar o llevar al agua. */ public boolean suelta() { return taller.lleno() >= 1 && alza > .8f; }
    /** Hay algo de la mesa bajo el dedo que se arrastra. */ public boolean encima(float x, float y) { int p = taller.paso(); return p <= Taller.METAL ? taller.parte(hx(x), hy(y), 5) >= 0 : p == Taller.VERTER ? enCrisol(x, y) : x > X0 - 10 && x < X0 + 74 && y > 0 && y < AGUA; }
    private static boolean enCrisol(float x, float y) { return x > PICOX - 14 && y < 82; } private static float angulo(float x, float y) { return (float) Math.toDegrees(Math.atan2(y - PICOY, Math.max(4, x - PICOX))); }

    /** El dedo toma un lingote de la repisa. */
    public boolean toma(int m, float x, float y) { if (taller.paso() > Taller.METAL || !taller.hay(m)) return false; tiene = LINGOTE; material = m; this.x = ox = x; this.y = oy = y; return true; }
    public boolean abajo(float x, float y) {
        this.x = ox = x; this.y = oy = y; baja = corrio = false; int p = taller.paso(); if (p == Taller.VERTER) { if (!enCrisol(x, y)) return false; tiene = CRISOL; ang = angulo(x, y); return true; }
        if (p <= Taller.METAL) { parte = taller.parte(hx(x), hy(y), 5); if (parte < 0) return false; tiene = PARTE; return true; } if (taller.templada() || !suelta() || !encima(x, y)) return false; tiene = PIEZA; return true;
    }
    public void mueve(float x, float y) {
        this.x = x; this.y = y; float dx = x - ox, dy = y - oy; if (tiene == PARTE && Math.abs(dx) > (corrio ? 30 : 12)) { taller.cambia(parte, dx < 0 ? 1 : -1); corrio = true; ox = x; salta = 1; }
        else if (tiene == CRISOL) inclina = Math.max(0, Math.min(80, Math.max(ang - angulo(x, y), -dx * 1.3f))); else if (tiene == PIEZA) { if (!baja && dy > 9 && dy > Math.abs(dx) * 1.2f) baja = true; if (baja) hunde = Math.max(0, Math.min(1, (dy - 9) / 44)); }
    }
    /** Verdadero si la pieza quedó en el agua. */
    public boolean arriba(boolean vale) {
        int t = tiene; tiene = NADA; if (!vale) { baja = false; return false; } if (t == LINGOTE) { int p = taller.parte(hx(x), hy(y), 7); if (taller.pone(p, material)) cayo = p; }
        else if (t == PIEZA && baja) { baja = false; if (hunde > .7f && taller.templa()) { vapor = true; return true; } }
        else if (t == PIEZA && taller.paso() == Taller.MARTILLAR) { cae(); if (taller.parte(hx(ox), hy(oy), 4) >= 0) { pend = new float[] {hx(ox), hy(oy), (x - ox) / P, (y - oy) / P}; golpeX = ox; golpeY = oy; mazo = 0; } } return false;
    }
    private void cae() {
        if (pend == null) return; int r = taller.golpe(pend[0], pend[1], pend[2], pend[3]); pend = null; if (r == Taller.FUERA) return; rebota = r == Taller.REBOTA; chispas = rebota ? 4 : 26; if (rebota) { tiembla = .35f; return; } System.arraycopy(ritmo, 1, ritmo, 0, 3); ritmo[3] = reloj;
        float a = ritmo[1] - ritmo[0], b = ritmo[2] - ritmo[1], c = ritmo[3] - ritmo[2], m = (a + b + c) / 3; if (ritmo[0] > 0 && m < 1.3f && Math.abs(a - m) < m * .15f && Math.abs(b - m) < m * .15f && Math.abs(c - m) < m * .15f) { anillo = true; ritmo[0] = ritmo[1] = ritmo[2] = 0; }
    }
    public void vive(float dt) {
        reloj += dt; mazo += dt; tiembla = Math.max(0, tiembla - dt); salta = Math.max(0, salta - dt * 5); if (pend != null && mazo >= CAE) cae(); if (tiene != CRISOL) inclina *= (float) Math.exp(-dt * 7);
        if (taller.paso() == Taller.VERTER) { espera = .35f; if (inclina > 28 && taller.vierte(dt * (inclina - 24) / 48)) { lleno = true; if (tiene == CRISOL) tiene = NADA; } olvido = tiene == NADA ? olvido + dt : 0; if (olvido > OLVIDO) { olvido = 0; burbuja = true; } } else olvido = 0;
        espera -= dt; alza = taller.lleno() >= 1 ? espera > 0 ? alza : Math.min(1, alza + dt * 1.6f) : Math.max(0, alza - dt * 2.5f); if (taller.templada() && !sale) hunde = Math.min(1, hunde + dt * 3); else if (tiene != PIEZA) hunde = Math.max(0, hunde - dt * 3);
    }
    /** Cuánto metal cae ahora, de 0 a 1. */ public float chorro() { return taller.paso() == Taller.VERTER && inclina > 28 ? Math.min(1, (inclina - 24) / 48) : 0; }
    /** Fila de la hoja hasta donde llega el metal. */ public int fila() { return Math.round(Moldes.ALTO * (1 - taller.lleno())); }
    public void nueva() { taller.nueva(); tiene = NADA; pend = null; olvido = 0; }
}
