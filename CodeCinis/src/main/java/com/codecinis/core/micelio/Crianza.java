package com.codecinis.core.micelio;

/** Cómo sale un esbirro según lo que ve a su lado: su corazón y las costumbres que copia. Todo cabe en 34 bytes. */
public final class Crianza {
    /** Lo que aclara. Lo nuevo va al final de cada lista: viajan por número. */
    public static final String[] CLARO = {"curar", "salvar", "dejar_ir", "dejar_un_hongo", "volver_por_un_hermano", "compartir"};
    public static final String[] TURBIO = {"golpear_sin_necesidad", "matar_crias", "rematar_al_que_huye", "arrancarlos_todos", "abandonar_a_un_hermano", "quemar_el_bosque"};
    public static final String[] COSTUMBRE = {"esquivar", "resistir", "apuntar", "cubrirse", "conjurar", "sigilo", "picar", "plantar", "cocinar", "construir", "nadar", "explorar"};
    public static final int MEZCLADO = 0, CLARA = 1, TURBIA = 2, VE = 7, DIAS = 2;
    /** Las cosas turbias se cuentan desde aquí. */
    public static final int DESDE = 16;

    private final byte[] vio = new byte[VE];
    private int cuantas, corazon = MEZCLADO, asoma = MEZCLADO, desde = -1;
    private final int[] veces = new int[COSTUMBRE.length];

    /** Una cosa vista. Repetirla la refresca, no suma: solo cuentan las siete últimas distintas. */
    public void ve(int cosa) {
        boolean vale = cosa >= 0 && cosa < CLARO.length || cosa >= DESDE && cosa < DESDE + TURBIO.length;
        if (!vale) return;
        int i = 0;
        while (i < cuantas && vio[i] != cosa) i++;
        if (i == cuantas) {
            if (cuantas < VE) cuantas++;
            else i = VE - 1;
        }
        System.arraycopy(vio, 0, vio, 1, Math.min(i, VE - 1));
        vio[0] = (byte) cosa;
    }

    private int tira() {
        int c = 0;
        for (int i = 0; i < cuantas; i++) c += vio[i] < DESDE ? 1 : -1;
        return c >= 3 ? CLARA : c <= -3 ? TURBIA : MEZCLADO;
    }

    /** Una vez por día de juego. Verdadero si cambió hoy. Antes de cambiar asoma dos días, para que se note. */
    public boolean amanece(int dia) {
        int t = tira();
        if (t == corazon) {
            asoma = corazon;
            desde = -1;
            return false;
        }
        if (t != asoma || desde < 0) {
            asoma = t;
            desde = dia;
            return false;
        }
        if (dia - desde < DIAS) return false;
        corazon = t;
        desde = -1;
        return true;
    }

    public int corazon() {
        return corazon;
    }

    /** Lo que se le empieza a notar. Igual al corazón si nada está cambiando. */
    public int asoma() {
        return asoma;
    }

    public void hace(int costumbre) {
        if (costumbre >= 0 && costumbre < veces.length && veces[costumbre] < 30000) veces[costumbre]++;
    }

    /** Al pasar de etapa: la que más vio y todavía no tiene; -1 si no vio nada. Después olvida la mitad, para que cuente lo reciente. */
    public int aprende(int... yaTiene) {
        int mejor = -1;
        for (int i = 0; i < veces.length; i++) {
            boolean la = false;
            for (int y : yaTiene) la |= y == i;
            if (!la && veces[i] > 0 && (mejor < 0 || veces[i] > veces[mejor])) mejor = i;
        }
        for (int i = 0; i < veces.length; i++) veces[i] /= 2;
        return mejor;
    }

    /** Multiplica la vida. Lo que gana uno lo pierde el otro. */
    public float vida() {
        return corazon == CLARA ? 1.1f : corazon == TURBIA ? .9f : 1;
    }

    public float dano() {
        return corazon == TURBIA ? 1.1f : 1;
    }

    public byte[] guarda() {
        byte[] b = new byte[4 + VE + veces.length * 2];
        b[0] = 1;
        b[1] = (byte) (corazon | asoma << 2);
        b[2] = (byte) desde;
        b[3] = (byte) cuantas;
        System.arraycopy(vio, 0, b, 4, VE);
        for (int i = 0; i < veces.length; i++) {
            b[4 + VE + i * 2] = (byte) (veces[i] >> 8);
            b[5 + VE + i * 2] = (byte) veces[i];
        }
        return b;
    }

    /** {@code dia} es el de hoy: del día guardado solo se conserva lo necesario para la espera. Nulo si no vale. */
    public static Crianza lee(byte[] b, int dia) {
        if (b == null || b.length < 4 + VE || b[0] != 1 || (b[1] & 3) > 2 || (b[1] >> 2 & 3) > 2 || b[3] < 0 || b[3] > VE) return null;
        Crianza c = new Crianza();
        for (int i = b[3] - 1; i >= 0; i--) c.ve(b[4 + i]);
        c.corazon = b[1] & 3;
        c.asoma = b[1] >> 2 & 3;
        if (c.asoma != c.corazon) {
            int van = (byte) (dia - b[2]);
            c.desde = dia - Math.max(0, Math.min(DIAS, van));
        }
        for (int i = 0; i < c.veces.length && 5 + VE + i * 2 < b.length; i++) c.veces[i] = Math.max(0, (b[4 + VE + i * 2] & 127) << 8 | b[5 + VE + i * 2] & 255);
        return c;
    }
}
