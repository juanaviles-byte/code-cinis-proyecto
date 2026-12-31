package com.codecinis.viva;

/**
 * Lo que un jugador puede hacer con su clase, para contarlo en pantalla. Cada cosa tiene una clave de texto, y con ella dos frases
 * cortas: {@code <clave>.hace} y {@code <clave>.falta}.
 */
public enum Boton {
    GOLPE, ESPECIAL, L2, CONJURO_A, CONJURO_B, OFICIO, CAMBIA, ORDENA;

    /** Si se puede ahora. FALTA: lo dice {@code <clave>.falta}. ESPERA y BRASA: {@code codecinis.viva.falta.espera} y {@code .brasa}. */
    public enum Puede { SI, ESPERA, BRASA, FALTA }

    /** Lo que mira, para L2. */
    public enum Mira { AIRE, ENEMIGO, ALIADO, BLOQUE }

    /** {@code codecinis.viva.<clase>.golpe}, {@code .especial}, {@code .l2_enemigo}, {@code .oficio}, {@code .cambia}, {@code .ordena}, o {@code codecinis.page.<conjuro>}. */
    public String clave(ClaseViva c, Mira m) {
        return switch (this) {
            case L2 -> "codecinis.viva." + c.nombre + ".l2_" + m.name().toLowerCase(java.util.Locale.ROOT);
            case CONJURO_A, CONJURO_B -> {
                int i = this == CONJURO_A ? 0 : 1;
                yield i < c.suyos().length ? "codecinis.page." + c.suyos()[i].nombre() : "";
            }
            default -> "codecinis.viva." + c.nombre + "." + name().toLowerCase(java.util.Locale.ROOT);
        };
    }

    static int junta(Puede[] p, Mira m) {
        int v = m.ordinal() << 16;
        for (int i = 0; i < p.length; i++) v |= p[i].ordinal() << 2 * i;
        return v;
    }

    /** Lo que mandó el servidor, leído. */
    public Puede puede(int junto) { return Puede.values()[junto >> 2 * ordinal() & 3]; }
    public static Mira mira(int junto) { return Mira.values()[junto >> 16 & 3]; }
}
