package com.codecinis.core.viva;

import java.nio.ByteBuffer;

/**
 * Lo vivo de la clase de un jugador: ánimo, necesidad, memoria y rango. Sin Minecraft. Se guarda en {@value #BYTES} bytes.
 */
public final class Vivo {
    static final int MEMORIAS = 8, PROPIOS = 4;
    private static final byte VERSION = 1;
    /** Versión, ánimo, segundos que le quedan, necesidad, rango y modo; ocho hechos con su cuenta; cuatro números de la clase. */
    private static final int SIN_VARIEDAD = 6 + MEMORIAS * 3 + PROPIOS * 4;
    /** Lo de siempre y, al final, los hechos distintos que ya vivió en este rango. */
    public static final int BYTES = SIN_VARIEDAD + 2;
    /**
     * Los hechos que cuentan como variedad: los que hace el jugador y cambian algo. El clima, la hora, correr o caerse, no; recibir un
     * golpe, sanar solo o morir, tampoco. Su lugar en la lista se guarda: lo nuevo va siempre al final, y como mucho son dieciséis.
     */
    private static final Hecho[] VARIEDAD = {Hecho.VENCE, Hecho.HACE, Hecho.PROPIO_A, Hecho.PROPIO_B, Hecho.LANZA, Hecho.BLOQUEA, Hecho.COMPLETA,
            Hecho.DUERME, Hecho.COME, Hecho.BIOMA, Hecho.MUNDO};

    private int animo, queda, necesidad, rango, modo, reloj, calla;
    private final byte[] cual = new byte[MEMORIAS];
    private final short[] veces = new short[MEMORIAS];
    private final int[] propio = new int[PROPIOS];
    private int vividos;
    private boolean sucio;

    public Vivo() { java.util.Arrays.fill(cual, (byte) -1); }

    /** De 0 a 3. Ver {@link Reglas}. */
    public int animo() { return animo; }
    /** De 0 a 100. */
    public int necesidad() { return necesidad; }
    /** De 0 (Ascua) a 4 (Ceniza Eterna). */
    public int rango() { return rango; }
    /** Lo elegido con la cruceta izquierda. De 0 a 15; qué significa lo dice la clase. */
    public int modo() { return modo; }
    public void modo(int m) { if (m != modo) { modo = m & 15; sucio = true; } }

    /** Cuántas veces pasó. 0 si la clase no lo recuerda. */
    public int recuerda(Hecho h) {
        for (int i = 0; i < MEMORIAS; i++) if (cual[i] == h.ordinal()) return veces[i];
        return 0;
    }

    /** Cuatro números que la clase usa como quiera y se guardan con el jugador. */
    public int propio(int i) { return propio[i]; }
    public void propio(int i, int v) { if (propio[i] != v) { propio[i] = v; sucio = true; } }

    /** Le da un ánimo por un rato, sin que pase ningún hecho. */
    public void anima(int cual, int segundos) {
        animo = cual & 3;
        queda = Math.max(1, Math.min(120, segundos));
        sucio = true;
    }

    public void necesita(int cuanto) {
        int n = Math.max(0, Math.min(100, necesidad + cuanto));
        if (n != necesidad) { necesidad = n; sucio = true; }
        if (queda == 0) animo = necesidad >= Reglas.PIDE ? 3 : 0;
    }

    /** Anota que lo vivió en este rango. Devuelve si es la primera vez y cuenta como variedad. */
    public boolean vive(Hecho h) {
        for (int i = 0; i < VARIEDAD.length; i++) {
            if (VARIEDAD[i] != h) continue;
            if (rango >= 4 || (vividos & 1 << i) != 0) return false;
            vividos |= 1 << i;
            return sucio = true;
        }
        return false;
    }

    /** Cuántos hechos distintos lleva vividos en este rango. */
    public int distintos() { return Integer.bitCount(vividos); }

    /** Si con lo que ya hizo le alcanza para subir. */
    public boolean sube(Reglas r, int distintos) { return crece(r, distintos); }

    public boolean hecho(Reglas r, Hecho h) { return hecho(r, h, 0); }

    /** Pasó algo. {@code distintos}: cuántos hechos distintos pide cada rango, o 0. Devuelve si subió de rango. */
    public boolean hecho(Reglas r, Hecho h, int distintos) {
        for (Reglas.Si s : r.si) {
            if (s.hecho() != h) continue;
            if (s.segundos() > 0) anima(s.animo(), s.segundos());
            necesita(s.necesidad());
        }
        return r.cuenta(h) && anota(h) && crece(r, distintos);
    }

    private boolean anota(Hecho h) {
        int libre = -1;
        for (int i = 0; i < MEMORIAS; i++) {
            if (cual[i] == h.ordinal()) {
                if (veces[i] == Short.MAX_VALUE) return false;
                veces[i]++;
                return sucio = true;
            }
            if (cual[i] < 0 && libre < 0) libre = i;
        }
        if (libre < 0) return false;
        cual[libre] = (byte) h.ordinal();
        veces[libre] = 1;
        return sucio = true;
    }

    private boolean crece(Reglas r, int distintos) {
        int antes = rango;
        while (rango < 4) {
            boolean pide = false, falta = false;
            for (Reglas.Crece c : r.crece) {
                if (c.rango() != rango + 1) continue;
                pide = true;
                falta |= recuerda(c.hecho()) < c.veces();
            }
            if (!pide || falta || distintos() < distintos) break;
            rango++;
            vividos = 0;
            sucio = true;
        }
        return rango > antes;
    }

    /** Una vez por segundo. */
    public void segundo(Reglas r) {
        if (calla > 0) calla--;
        if (queda > 0 && --queda == 0) {
            animo = necesidad >= Reglas.PIDE ? 3 : 0;
            sucio = true;
        }
        if (r.sube > 0 && ++reloj >= r.sube) {
            reloj = 0;
            necesita(1);
        }
    }

    /**
     * Si ahora decide algo solo. {@code azar} de 0 a 99. Más seguido cuando pide algo; nunca dos veces en medio minuto.
     */
    public boolean decide(int azar) {
        if (calla > 0 || azar >= (animo == 3 ? 6 : 1)) return false;
        calla = 30;
        return true;
    }

    /** Hay algo sin guardar. Al preguntarlo se da por guardado. */
    public boolean sucio() {
        boolean s = sucio;
        sucio = false;
        return s;
    }

    public byte[] escribe() {
        ByteBuffer b = ByteBuffer.allocate(BYTES);
        b.put(VERSION).put((byte) animo).put((byte) queda).put((byte) necesidad).put((byte) rango).put((byte) modo);
        for (int i = 0; i < MEMORIAS; i++) b.put(cual[i]).putShort(veces[i]);
        for (int v : propio) b.putInt(v);
        return b.putShort((short) vividos).array();
    }

    /** Lo que venga corto, dañado o de otra versión empieza de nuevo, sin fallar. */
    public static Vivo lee(byte[] a) {
        Vivo v = new Vivo();
        if (a == null || a.length < SIN_VARIEDAD || a[0] != VERSION) return v;
        ByteBuffer b = ByteBuffer.wrap(a, 1, a.length - 1);
        v.animo = b.get() & 3;
        v.queda = Math.max(0, b.get());
        v.necesidad = Math.max(0, Math.min(100, b.get()));
        v.rango = Math.max(0, Math.min(4, b.get()));
        v.modo = b.get() & 15;
        for (int i = 0; i < MEMORIAS; i++) {
            v.cual[i] = b.get();
            v.veces[i] = (short) Math.max(0, b.getShort());
            if (Hecho.de(v.cual[i]) == null) v.cual[i] = -1;
        }
        for (int i = 0; i < PROPIOS; i++) v.propio[i] = b.getInt();
        // Los guardados antes de los niveles no lo traen.
        if (a.length >= BYTES) v.vividos = b.getShort() & (1 << VARIEDAD.length) - 1;
        if (v.queda == 0 && v.animo != 0 && v.animo != 3) v.animo = 0;
        return v;
    }
}
