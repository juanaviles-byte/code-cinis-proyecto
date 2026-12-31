package com.codecinis.core.monstruos;

/**
 * Todo lo de un monstruo en 8 bytes: así se guarda en él y así viaja. La semilla dice cómo es; lo demás, lo que le ha pasado y
 * lo que está haciendo. Un cero es «sin vestir».
 */
public final class Estado {
    /** Entera, suelta, perdida. */
    public static final int ENTERA = 0, SUELTA = 1, PERDIDA = 2;
    public static final int ZONAS = 5;

    public int semilla, historia, lugar, recuerdo, verbo, cosa, rumbo, altura, turno, cierre;
    /** 0 ninguna, 1 y 2 las suyas, 3 la que aprendió con la fama. */
    public int mana;
    public final int[] zonas = new int[ZONAS];
    public boolean mojado, quemado, avisa;

    public long junta() {
        long r = 1; r = r << 16 | semilla & 0xffff; r = r << 3 | historia & 7; r = r << 3 | lugar & 7; for (int z : zonas) r = r << 2 | z & 3;
        r = r << 1 | (mojado ? 1 : 0); r = r << 1 | (quemado ? 1 : 0); r = r << 1 | (avisa ? 1 : 0);
        r = r << 4 | recuerdo & 15; r = r << 5 | verbo & 31; r = r << 5 | cosa & 31; r = r << 5 | rumbo & 31; r = r << 2 | altura & 3; r = r << 3 | turno & 7; r = r << 2 | cierre & 3; return r << 2 | mana & 3;
    }
    /** Nulo si no lleva nada. */
    public static Estado abre(long r) {
        if (r == 0) return null; Estado e = new Estado();
        e.mana = (int) (r & 3); r >>>= 2; e.cierre = (int) (r & 3); r >>>= 2; e.turno = (int) (r & 7); r >>>= 3; e.altura = (int) (r & 3); r >>>= 2; e.rumbo = (int) (r & 31); r >>>= 5; e.cosa = (int) (r & 31); r >>>= 5; e.verbo = (int) (r & 31); r >>>= 5; e.recuerdo = (int) (r & 15); r >>>= 4;
        e.avisa = (r & 1) != 0; r >>>= 1; e.quemado = (r & 1) != 0; r >>>= 1; e.mojado = (r & 1) != 0; r >>>= 1;
        for (int i = ZONAS - 1; i >= 0; i--) { e.zonas[i] = (int) (r & 3); r >>>= 2; } e.lugar = (int) (r & 7); r >>>= 3; e.historia = (int) (r & 7); r >>>= 3; e.semilla = (int) (r & 0xffff); return e;
    }
    /** Lo que queda guardado: sin el gesto del momento. */
    public long guarda() { int v = verbo, m = mana; boolean a = avisa; verbo = 0; mana = 0; avisa = false; long r = junta(); verbo = v; mana = m; avisa = a; return r; }
    /** Lo que cambia su cuerpo: si es igual, no hay que volver a coser. */
    public long aspecto() { long r = semilla; r = r << 3 | historia; for (int z : zonas) r = r << 2 | z; return r << 1 | (quemado ? 1 : 0); }
    public int perdidas() { int m = 0; for (int i = 0; i < ZONAS; i++) if (zonas[i] == PERDIDA) m |= 1 << i; return m; }
}
