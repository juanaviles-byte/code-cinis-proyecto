package com.codecinis.core.carga;

/** Lo que las reglas necesitan saber de un objeto. La clave junta el nombre y sus datos: dos cosas se apilan solo si la clave es igual. */
public final class Cosa {
    /** Lo más que puede pesar guardado un montón. Una caja portátil, un saco u otra mochila con cosas no entran nunca. */
    public static final int BYTES = 2048, CLAVE = 200;

    public final String clave;
    public final int tope, bytes;
    public final boolean guardaOtras;

    public Cosa(String clave, int tope, int bytes, boolean guardaOtras) {
        this.clave = clave;
        this.tope = tope;
        this.bytes = bytes;
        this.guardaOtras = guardaOtras;
    }

    public static Cosa de(String clave, int tope) {
        return new Cosa(clave, tope, 48, false);
    }

    public boolean entra() {
        return clave != null && !clave.isEmpty() && clave.length() <= CLAVE && (tope == 1 || tope == 16 || tope == 64) && bytes >= 1 && bytes <= BYTES && !guardaOtras;
    }

    /** Montones que ocupa esa cantidad. */
    public int montones(int n) {
        return (n + tope - 1) / tope;
    }
}
