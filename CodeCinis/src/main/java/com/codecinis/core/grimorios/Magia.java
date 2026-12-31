package com.codecinis.core.grimorios;

/** Las siete magias, en el mismo orden que {@code Pillar}, con la materia que dejan en el aire: con ella se cruzan los conjuros. */
public enum Magia {
    ALQUIMIA("savia"), VIGILIA("nieve"), SOMBRAS("ceniza"), CORRUPCION("rescoldo"), VIRTUD("agua"), OFICIO("espora"), TEMPLE("barro");

    public final String materia;
    Magia(String materia) { this.materia = materia; }
    public int bit() { return 1 << ordinal(); }
    public String clave() { return name().toLowerCase(java.util.Locale.ROOT); }
    /** La primera de esas magias: la que manda en quien tiene dos. */
    public static Magia primera(int bits) { for (Magia m : values()) if ((bits & m.bit()) != 0) return m; return TEMPLE; }
}
