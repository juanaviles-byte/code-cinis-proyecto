package com.codecinis.core.golem;

import com.codecinis.core.vestuario.*;
import java.util.*;

/**
 * Lo que distingue a un gólem de otro, en 16 bytes. No conoce Minecraft.
 * <pre>
 * 0 versión · 1 quién es (1 a 30) · 2 medida y ladeo de la firma, y tres espejos · 3 hombros y pecho · 4 brazos y piernas
 * 5 lo que creció y lo que cuelga primero · 6 lo que cuelga después y dos espejos · 7 golpes que lleva guardados
 * 8 y 9 el día en que se vistió · 10 a 12 cada parte del cuerpo: cuánto se gastó y con qué se reparó
 * 13 a 15 su semilla propia: el grano, el ritmo y dónde cae cada golpe
 * </pre>
 */
public final class Traje {
    public static final int LARGO = 16, VERSION = 1, PARTES = 6;
    /** Cuánto daño gasta una parte, y cada cuántos días crece lo que crece. */
    public static final int DAÑO = 12, DIAS = 8;
    /** Lo que cuelgan los niños: sirve en todas partes. */
    public static final List<String> CUELGA = List.of("q_corona", "q_cinta", "q_dibujo", "q_molinete", "q_munequita", "q_banderines", "q_cencerro", "q_conchas", "q_calcetin", "q_gorrito");
    private static final List<String> HOMBROS = List.of("-");
    private static final String[] ZONAS = {"hombros", "pecho", "brazos", "piernas", "crece"};

    private final byte[] b;

    private Traje(byte[] b) { this.b = b; }

    /** Nulo si no es un traje que se entienda. */
    public static Traje lee(byte[] b) { return b == null || b.length != LARGO || b[0] != VERSION || b[1] < 1 ? null : new Traje(b.clone()); }
    public byte[] bytes() { return b.clone(); }

    /** El mismo lugar y la misma semilla dan siempre el mismo gólem. */
    public static Traje nace(Vestuario v, Vestuario.Identidad i, long semilla, long dia) {
        Azar a = new Azar(semilla); byte[] b = new byte[LARGO];
        b[0] = VERSION; b[1] = (byte) i.numero();
        b[2] = (byte) (a.de(3) | a.de(3) << 2 | a.de(2) << 4 | a.de(2) << 5 | a.de(2) << 6);
        int[] z = new int[5]; for (int k = 0; k < 5; k++) z[k] = a.de(de(i, ZONAS[k]).size());
        b[3] = (byte) (z[0] | z[1] << 4); b[4] = (byte) (z[2] | z[3] << 4);
        int uno = a.de(CUELGA.size()), otro = (uno + 1 + a.de(CUELGA.size() - 1)) % CUELGA.size();
        b[5] = (byte) (z[4] | uno << 4); b[6] = (byte) (otro | a.de(2) << 4 | a.de(2) << 5);
        b[8] = (byte) dia; b[9] = (byte) (dia >> 8);
        Traje t = new Traje(b);
        for (int k = 13; k < 16; k++) b[k] = (byte) a.de(256);
        // Ya venía usado: una parte gastada, y a veces un remiendo viejo.
        t.gasto(a.de(PARTES), 1 + a.de(2)); if (a.de(3) == 0) t.remienda(a.de(PARTES), 1 + a.de(3));
        return t;
    }

    private static List<String> de(Vestuario.Identidad i, String zona) { return i.lleva().getOrDefault(zona, HOMBROS); }

    public int quien() { return b[1]; }
    public int dia() { return b[8] & 255 | (b[9] & 255) << 8; }
    public long semilla() { return (b[13] & 255 | (b[14] & 255) << 8 | (b[15] & 255) << 16) * 0x9E3779B1L + b[1]; }
    /** De 1 a 3. El día se guarda en dos bytes: da la vuelta sin problema. */
    public int edad(long hoy) { int d = (int) (hoy - dia()) & 0xffff; return d > 0x8000 ? 1 : Math.min(3, 1 + d / DIAS); }

    public int gasto(int parte) { return b[10 + parte / 2] >> (parte % 2 * 4) & 3; }
    public int remiendo(int parte) { return b[10 + parte / 2] >> (parte % 2 * 4 + 2) & 3; }
    private void gasto(int parte, int n) { int s = parte % 2 * 4; b[10 + parte / 2] = (byte) (b[10 + parte / 2] & ~(3 << s) | n << s); }
    private void remienda(int parte, int n) { int s = parte % 2 * 4 + 2; b[10 + parte / 2] = (byte) (b[10 + parte / 2] & ~(3 << s) | n << s); }

    /** Le pegaron. Devuelve si algo cambió a la vista. */
    public boolean recibe(float daño) {
        int n = (b[7] & 255) + Math.max(0, Math.min(200, Math.round(daño))); boolean cambia = false;
        for (; n >= DAÑO; n -= DAÑO) { int suma = 0; for (int p = 0; p < PARTES; p++) suma += gasto(p) + remiendo(p) * 5; int p = new Azar(semilla() + suma * 7919L).de(PARTES);
            for (int k = 0; k < PARTES; k++, p = (p + 1) % PARTES) if (gasto(p) < 3) { gasto(p, gasto(p) + 1); cambia = true; break; } }
        b[7] = (byte) n; return cambia;
    }

    /** Lo repararon: la parte más gastada queda como nueva, con otro material. Devuelve cuál. */
    public int repara() {
        int peor = 0; for (int p = 1; p < PARTES; p++) if (gasto(p) > gasto(peor)) peor = p;
        if (gasto(peor) == 0) peor = new Azar(semilla() + remiendo(0) + remiendo(1) * 3L + remiendo(2) * 5L + remiendo(3) * 7L).de(PARTES);
        gasto(peor, 0); int r = remiendo(peor); remienda(peor, r == 0 ? 1 + new Azar(semilla() + peor).de(3) : r % 3 + 1); return peor; // con lo que haya a mano
    }

    /** Las piezas que lleva puestas, de la más importante a la menos. */
    public List<Puesta> piezas(Vestuario v) {
        Vestuario.Identidad i = v.identidad("golem", quien()); if (i == null) return List.of(); List<Puesta> l = new ArrayList<>();
        l.add(new Puesta(de(i, "firma").get(0), i.a(), i.b(), (b[2] & 3) - 1, (b[2] >> 2 & 3) - 1, (b[2] & 16) != 0));
        pon(l, i, "hombros", b[3] & 15, false); pon(l, i, "pecho", b[3] >> 4 & 15, (b[2] & 32) != 0); pon(l, i, "brazos", b[4] & 15, (b[2] & 64) != 0); pon(l, i, "piernas", b[4] >> 4 & 15, false); pon(l, i, "crece", b[5] & 15, (b[13] & 1) != 0);
        l.add(new Puesta(CUELGA.get(Math.min(CUELGA.size() - 1, b[5] >> 4 & 15)), i.a(), i.b(), 0, 0, (b[6] & 16) != 0));
        if ((b[14] & 3) != 0) l.add(new Puesta(CUELGA.get(Math.min(CUELGA.size() - 1, b[6] & 15)), i.a(), i.b(), 0, 0, (b[6] & 32) != 0)); // uno de cada cuatro lleva una sola cosa
        return l;
    }
    private static void pon(List<Puesta> l, Vestuario.Identidad i, String zona, int n, boolean espejo) { List<String> q = de(i, zona); String p = q.get(Math.min(n, q.size() - 1)); if (!p.equals("-")) l.add(new Puesta(p, i.a(), i.b(), 0, 0, espejo)); }

    public Armado armado(Vestuario v, long hoy) {
        byte[] g = new byte[PARTES], r = new byte[PARTES]; for (int p = 0; p < PARTES; p++) { g[p] = (byte) gasto(p); r[p] = (byte) remiendo(p); }
        return Armado.de(v, v.ser("golem"), piezas(v), semilla(), edad(hoy), g, r);
    }

    /** Lo que se ve, sin contar el grano: para saber si dos se parecen de verdad. */
    public String seVe(Vestuario v) { StringBuilder s = new StringBuilder(); for (Puesta p : piezas(v)) s.append(p).append(';'); for (int p = 0; p < PARTES; p++) s.append(gasto(p)).append(remiendo(p)); return s.toString(); }

    /** Azar propio: el mismo en el juego, en las pruebas y en las láminas. */
    public static final class Azar {
        private long s;
        public Azar(long s) { this.s = s ^ 0x5DEECE66DL; }
        public int de(int n) { long z = s += 0x9E3779B97F4A7C15L; z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L; z = (z ^ z >>> 27) * 0x94D049BB133111EBL; return (int) Math.floorMod(z ^ z >>> 31, (long) n); }
    }
}
