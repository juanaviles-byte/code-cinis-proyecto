package com.codecinis.core.vacio;

/** Las doce Vislumbres. El nombre es el identificador del texto aprobado. */
public enum Escena {
    DIA_CORREGIDO(Voz.CORRIGE, Reverso.FUEGO, Reverso.HIELO), LISTA_DE_LA_CASA(Voz.CUENTA), TURNO_DE_GUARDIA(Voz.PREGUNTA),
    PIEZA_SIN_NOMBRE(Voz.CUENTA), CUARTO_CON_LETREROS(Voz.CORRIGE, Reverso.LUZ, Reverso.SOMBRA), SIN_SENAL(Voz.PREGUNTA),
    COCINA_AJENA(Voz.CUENTA), MARCAS_A_LA_DERECHA(Voz.PREGUNTA), CARTA_MOJADA(Voz.CORRIGE, Reverso.AGUA, Reverso.PIEDRA),
    CASI_SEGURO(Voz.PREGUNTA), MEJOR_PENSADO(Voz.CORRIGE, Reverso.RAYO, Reverso.RAIZ), CUENTA_DEL_CORRAL(Voz.CUENTA);

    public enum Voz { CUENTA, CORRIGE, PREGUNTA }
    /** Hacen lo contrario de lo esperado con la misma fuerza. {@code brasa} es el costo aprobado y {@code descansa}, en ticks, lo que dura: nunca hay dos a la vez. */
    public enum Reverso {
        FUEGO(5, 200), HIELO(10, 200), LUZ(5, 160), SOMBRA(5, 80), AGUA(5, 200), PIEDRA(10, 100), RAYO(5, 400), RAIZ(5, 40);
        public final int brasa, dura;
        Reverso(int b, int d) { brasa = b; dura = d; }
        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    public final Voz voz; public final Reverso mira, escucha;
    Escena(Voz v) { this(v, null, null); }
    Escena(Voz v, Reverso m, Reverso e) { voz = v; mira = m; escucha = e; }
    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    public static Escena de(String s) { for (Escena e : values()) if (e.id().equals(s)) return e; return null; }
}
