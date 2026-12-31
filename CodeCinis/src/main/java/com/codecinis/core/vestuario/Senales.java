package com.codecinis.core.vestuario;

/** Lo que un vestido puede notar en este instante. Lo llena quien dibuja; aquí solo se guarda y se combina. */
public final class Senales {
    /** Ticks del mundo, con la parte del tick. */
    public double t;
    /** El paso (ángulo del modelo) y cuánto camina, de 0 a 1. */
    public float paso, anda;
    public float quieto, golpe, duele, noche, sol, lluvia, viento, agua, fuego, techo, cerca, nino, animal, companero;
    /** Corre el reloj de cada ser, para que dos iguales no se muevan a la vez. */
    public int desfase;
    public final float[] suyas = new float[8];

    static final String[] NOMBRES = {"onda", "gira", "pulso", "cae", "tirita", "paso", "salto", "anda", "quieto", "golpe", "duele", "noche", "dia", "sol", "lluvia", "viento",
            "agua", "fuego", "techo", "cerca", "nino", "animal", "companero", "s0", "s1", "s2", "s3", "s4", "s5", "s6", "s7"};
    private static final float VUELTA = (float) (Math.PI * 2);

    private static float sen(float x) { return (float) Math.sin(x); }

    /** Una señal: cuál, cada cuántos ticks, durante cuántos y desde cuál. */
    float vale(int cual, float n, float d, float desde, int corrida) {
        switch (cual) {
            case 0: return sen(vuelta(n, desde, corrida) * VUELTA);
            case 1: return vuelta(n, desde, corrida);
            case 2: { float x = vuelta(n, desde, corrida) * n; return x < d ? sen(x / d * (float) Math.PI) : 0; }
            case 3: { float x = vuelta(n, desde, corrida) * n; return x < d ? x / d : 0; }
            case 4: { float x = vuelta(n, desde, corrida) * n; return x < d ? sen(x * 2.4F) * (1 - x / d) : 0; }
            case 5: return sen(paso * .6662F) * anda;
            case 6: return Math.abs(sen(paso * .6662F)) * anda;
            case 7: return anda;
            case 8: return quieto;
            case 9: return golpe;
            case 10: return duele;
            case 11: return noche;
            case 12: return 1 - noche;
            case 13: return sol;
            case 14: return lluvia;
            case 15: return viento;
            case 16: return agua;
            case 17: return fuego;
            case 18: return techo;
            case 19: return cerca;
            case 20: return nino;
            case 21: return animal;
            case 22: return companero;
            default: return suyas[cual - 23];
        }
    }

    private float vuelta(float n, float desde, int corrida) {
        double x = (t + (desfase + corrida * 37 & 1023) - desde) / n;
        return (float) (x - Math.floor(x));
    }
}
