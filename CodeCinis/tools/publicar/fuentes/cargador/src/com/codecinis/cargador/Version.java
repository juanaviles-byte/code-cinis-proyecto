package com.codecinis.cargador;

/** Números de versión: «7.3», «7.10.1». Se comparan por partes, no por letras. */
public final class Version {
    private Version() { }

    public static boolean vale(String v) { return v != null && v.matches("\\d{1,5}(\\.\\d{1,5}){1,3}"); }

    /** Negativo si a es menor que b. Lo que no es una versión cuenta como la menor de todas. */
    public static int compara(String a, String b) {
        if (!vale(a) || !vale(b)) return Boolean.compare(vale(a), vale(b));
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int c = Integer.compare(i < x.length ? Integer.parseInt(x[i]) : 0, i < y.length ? Integer.parseInt(y[i]) : 0);
            if (c != 0) return c;
        }
        return 0;
    }
}
