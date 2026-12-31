package com.codecinis.core.cuerpos;

/**
 * El cambio de un jugador, contado en ticks. Sin Minecraft, para poder probarlo solo.
 *
 * <p>Duele por zonas: el brazo del libro, el pecho, la cabeza, el otro brazo y las piernas. No hay un reloj aparte: el cuerpo
 * toma puñados de la arena al entrar y va comiendo de los que quedan libres. Cuando necesita uno y no hay, se vuelve.
 */
public final class Cambio {
    public enum Fase { NADA, ENTRA, DENTRO, SALE }

    /** Lo que pasa en un tick. {@code dano}: medios corazones, y nunca puede matar. */
    public record Paso(int zona, int dano, boolean termina, boolean sinArena, boolean come) {
        static final Paso NADA = new Paso(-1, 0, false, false, false);
    }

    public static final int CANSA = 400, SALE_DURA = 24, SIN_ARENA_DUELE = 2;
    private static final int[] ENTRA = {60, 44, 30}, DUELE = {1, 1, 1, 1, 0};
    /** Cuándo empieza cada zona, en proporción del cambio. */
    private static final float[] EMPIEZA = {.10F, .30F, .48F, .62F, .76F};
    public static final int ZONAS = 5;

    private Fase fase = Fase.NADA;
    private Cuerpo cuerpo;
    private int t, dura, cansado, tomados;
    private final int[] usos = new int[Cuerpo.cuantos()];

    public Fase fase() { return fase; }
    public Cuerpo cuerpo() { return cuerpo; }
    public int t() { return t; }
    public int dura() { return dura; }
    public int cansado() { return cansado; }
    /** Sin esperas, para practicar. */
    public void descansa() { cansado = 0; }
    /** Puñados que este cuerpo ocupa ahora. */
    public int tomados() { return tomados; }
    public int usos(Cuerpo c) { return usos[c.ordinal()]; }
    public void usos(Cuerpo c, int n) { usos[c.ordinal()] = Math.max(0, n); }
    /** Ya se tiene el cuerpo nuevo, aunque esté volviendo. */
    public boolean dentro() { return fase == Fase.DENTRO || fase == Fase.SALE; }

    /** 0 la primera vez, 1 desde la cuarta, 2 desde la duodécima: el cuerpo ajeno y el propio se conocen. */
    public int confianza(Cuerpo c) {
        int n = usos(c);
        return n >= 12 ? 2 : n >= 4 ? 1 : 0;
    }

    public boolean entra(Cuerpo c, int libres) {
        if (c == null || fase != Fase.NADA || cansado > 0 || libres < c.punados) return false;
        cuerpo = c;
        fase = Fase.ENTRA;
        t = 0;
        dura = ENTRA[confianza(c)];
        tomados = c.punados;
        return true;
    }

    public boolean sale() {
        if (fase != Fase.DENTRO) return false;
        fase = Fase.SALE;
        t = 0;
        dura = SALE_DURA;
        return true;
    }

    /** Morir, salir del mundo o perder el permiso: vuelve de golpe y sin cobrar. */
    public void corta() {
        fase = Fase.NADA;
        cuerpo = null;
        t = dura = tomados = 0;
    }

    /** @param libres puñados que nadie usa ahora, sin contar los que ya tomó este cuerpo */
    public Paso pasa(int libres) {
        if (cansado > 0) cansado--;
        switch (fase) {
            case NADA -> {
                return Paso.NADA;
            }
            case ENTRA -> {
                int antes = zonas((float) t / dura), ahora = zonas((float) ++t / dura);
                if (t >= dura) {
                    fase = Fase.DENTRO;
                    t = 0;
                    usos[cuerpo.ordinal()]++;
                    return new Paso(-1, 0, true, false, false);
                }
                if (ahora == antes) return Paso.NADA;
                return new Paso(ahora - 1, confianza(cuerpo) == 2 && ahora % 2 == 0 ? 0 : DUELE[ahora - 1], false, false, false);
            }
            case DENTRO -> {
                if (++t % cuerpo.come != 0) return Paso.NADA;
                if (libres > 0) {
                    tomados++;
                    return new Paso(-1, 0, false, false, true);
                }
                sale();
                return new Paso(-1, SIN_ARENA_DUELE, false, true, false);
            }
            default -> {
                if (++t < dura) return Paso.NADA;
                corta();
                cansado = CANSA;
                return new Paso(-1, 0, true, false, false);
            }
        }
    }

    public static float empieza(int zona) { return EMPIEZA[zona]; }

    /** Cuántas zonas ya empezaron a cambiar. */
    public static int zonas(float p) {
        int n = 0;
        for (float e : EMPIEZA) if (p >= e) n++;
        return n;
    }

    /** De 0 a 1: cuánto cambió esa zona. */
    public static float avance(int zona, float p) { return Math.max(0, Math.min(1, (p - EMPIEZA[zona]) / .2F)); }

    /** La zona que le toca a un grupo del modelo, por su nombre. */
    public static int zonaDe(String g) {
        if (g.startsWith("brazo_i") || g.startsWith("mano_i") || g.startsWith("ala_i")) return 0;
        if (g.startsWith("cabeza")) return 2;
        if (g.startsWith("brazo_d") || g.startsWith("mano_d") || g.startsWith("ala_d")) return 3;
        if (g.startsWith("pierna") || g.startsWith("pata") || g.startsWith("falda") || g.startsWith("cola")) return 4;
        return 1;
    }
}
