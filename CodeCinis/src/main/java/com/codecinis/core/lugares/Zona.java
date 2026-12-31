package com.codecinis.core.lugares;

/**
 * Lo que un lugar recuerda. Es un cuadrado de {@link #LADO} por lado y guarda pocos numeros: cuantos dias lo trabajaron, cuantos lo
 * cuidaron y cuando lo vieron por ultima vez. No corre nada mientras nadie esta: al volver se saca la cuenta de una vez.
 */
public final class Zona {
    public static final int LADO = 128, NADA = 0, HERIDA = 1, SANA = 2, SECA = 3, SOLA = 4, GRADOS = 3;
    /** Como quedo, en palabras de los textos. */ public static final String[] ETAPA = {"nada", "herida", "sana", "seca", "sola"};
    /** Bloques en un mismo dia para que se note, cuidados en un mismo dia para que cuenten, y dias que tarda cada paso. */
    public static final int GRANDE = 80, CUENTA = 4, TARDA = 2, LEJOS = 3, TOPE = 4;
    /** Lo que crecio solo. Se decide una vez y no cambia al salir y entrar. */
    public static final int SIN_OBRA = 0, PASO = 1, REFUGIO = 2, JARDIN = 3, SENAL = 4;

    /** El medio de lo que se saco, y si hay uno. */
    public int x, y, z; public boolean medio;
    public int etapa, grado, desde = -1, visto = -1, ultimo = -1, peso, sacados, cuidados;
    /** Hoy: que dia es para la cuenta, cuantos bloques, cuantos cuidados, y si ya valio cada cosa. */
    private int hoy = -1, golpes, mimos; private boolean valioSaca, valioCuida; private long sx, sy, sz; private int sn;
    /** Lo que ya broto en este grado, la obra, y si la 41 lo ayudo desde lejos. */
    public int brotes, obra, descansa = -1; public boolean ajena, animal;

    private void dia(int d) { if (d == hoy) return; hoy = d; golpes = mimos = 0; valioSaca = valioCuida = false; sx = sy = sz = 0; sn = 0; }

    /** Saco un bloque del mundo. Verdadero si con ese el lugar quedo marcado hoy. */
    public boolean saca(int d, int bx, int by, int bz, int vale) {
        dia(d); golpes += vale; sx += bx; sy += by; sz += bz; sn++; if (valioSaca || golpes < GRANDE) return false;
        valioSaca = true; sacados++; peso = Math.max(-TOPE, peso - 1); ultimo = d; int mx = (int) (sx / sn), my = (int) (sy / sn), mz = (int) (sz / sn);
        if (!medio || etapa == NADA) { x = mx; y = my; z = mz; medio = true; } if (etapa == NADA) pone(HERIDA, d); return true;
    }
    /** Planto, abono, dio de comer o tapo un poco. Verdadero si hoy ya cuenta como cuidado. */
    public boolean cuida(int d, int bx, int by, int bz, int vale) {
        dia(d); mimos += vale; if (valioCuida || mimos < CUENTA) return false; valioCuida = true; cuidados++; peso = Math.min(TOPE, peso + 1); ultimo = d; if (!medio) { x = bx; y = by; z = bz; medio = true; } return true;
    }
    private void pone(int e, int d) { if (etapa != e) { brotes = 0; animal = false; } etapa = e; grado = e == NADA || e == HERIDA ? 0 : 1; desde = d; ajena = false; }

    /** Hacia donde va, segun lo que mas se repitio y cuanto lleva solo. */
    private int va(int d) {
        int solo = d - Math.max(visto, ultimo); if (peso >= 1) return SANA; if (peso <= -2) return solo >= LEJOS * 2 ? SOLA : SECA; return etapa == NADA ? NADA : solo >= LEJOS || desde >= 0 && etapa == HERIDA && d - desde >= LEJOS * 2 ? SOLA : etapa;
    }
    /**
     * Al llegar, al escuchar o al pasar el dia: pone la cuenta al dia. Verdadero si cambio de etapa o de grado. Lo que se hizo hace
     * mucho pesa menos: cada seis dias sin tocarlo se olvida un poco.
     */
    public boolean alDia(int d) {
        if (visto < 0) visto = d; int antes = etapa * 10 + grado; int falta = d - Math.max(ultimo, 0); boolean primera = true;
        while (desde >= 0 && etapa != NADA || primera && peso >= 2 && etapa == NADA) {
            primera = false; int cuando = etapa == NADA ? d : Math.min(d, desde + TARDA); if (cuando > d || etapa != NADA && d - desde < TARDA) break; if (descansa >= cuando) { desde = Math.min(d, descansa); if (d - desde < TARDA) break; cuando = desde + TARDA; }
            int q = va(cuando); if (q != etapa) pone(q, cuando); else if (etapa != HERIDA && grado < GRADOS) { grado++; brotes = 0; desde = cuando; } else { desde = cuando; if (d - desde < TARDA) break; if (etapa != HERIDA && va(d) == etapa) { desde = d - (d - desde) % TARDA; break; } }
        }
        if (falta >= 6 && ultimo >= 0 && visto < d) { int olvida = (d - Math.max(ultimo, visto)) / 6; peso -= Integer.signum(peso) * Math.min(Math.abs(peso), olvida); }
        visto = Math.max(visto, d); return antes != etapa * 10 + grado;
    }
    /** La 41 le lleva lo que aprendio en otra parte. */
    public void empuja(int e, int g, int d) { if (etapa != e) pone(e, d); grado = Math.max(1, Math.min(GRADOS, Math.max(grado, g))); peso = e == SANA ? 2 : e == SECA ? -3 : 0; desde = d; ultimo = Math.max(ultimo, d); brotes = 0; ajena = true; }
    /** Le presto fuerza a otro: baja un grado y por unos dias no crece. */
    public void presta(int d, int dias) { grado = Math.max(1, grado - 1); descansa = d + dias; desde = Math.max(desde, d); }
    public boolean importa() { return etapa != NADA || cuidados > 0 || sacados > 0 || obra != SIN_OBRA; }
    public boolean cansada(int d) { return d < descansa; }

    public int[] guarda() { return new int[] {1, x, y, z, medio ? 1 : 0, etapa, grado, desde, visto, ultimo, peso, sacados, cuidados, brotes, obra, descansa, (ajena ? 1 : 0) | (animal ? 2 : 0) | (valioSaca ? 4 : 0) | (valioCuida ? 8 : 0), hoy, golpes, mimos}; }
    public static Zona lee(int[] v) {
        Zona q = new Zona(); if (v.length < 20) return q; q.x = v[1]; q.y = v[2]; q.z = v[3]; q.medio = v[4] == 1; q.etapa = Math.floorMod(v[5], ETAPA.length); q.grado = Math.max(0, Math.min(GRADOS, v[6])); q.desde = v[7]; q.visto = v[8]; q.ultimo = v[9]; q.peso = Math.max(-TOPE, Math.min(TOPE, v[10])); q.sacados = v[11]; q.cuidados = v[12]; q.brotes = v[13]; q.obra = v[14]; q.descansa = v[15];
        q.ajena = (v[16] & 1) != 0; q.animal = (v[16] & 2) != 0; q.valioSaca = (v[16] & 4) != 0; q.valioCuida = (v[16] & 8) != 0; q.hoy = v[17]; q.golpes = v[18]; q.mimos = v[19]; return q;
    }
}
