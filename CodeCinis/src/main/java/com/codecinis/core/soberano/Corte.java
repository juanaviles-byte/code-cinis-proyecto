package com.codecinis.core.soberano;

import java.util.Arrays;

/**
 * La corte y la arena que la sostiene. Diez puñados: lo que cubre a la corte deja de cubrir al Soberano, y la cantidad no
 * cambia nunca. Vive en el servidor y no se guarda: al salir del mundo, todos se van.
 */
public final class Corte {
    public static final int PUNADOS = 10, BRASA = 12, BRASA_MAREA = 20;
    public static final int ENTRE = 44, MAREA_CADA = 440, RECOGE_CADA = 300;
    public static final float PROTEGE = .04F, MANTO = 8, DANO_MAREA = 2;
    public static final int SUJETA = 44, MAXIMO = 3;

    /** Qué contesta la corte. Lo que no es SALE no gasta nada. */
    public enum Respuesta { SALE, SIN_BRASA, SIN_ARENA, LLENA, ESPERA }

    private static final class Uno { int id; Especie especie; long hasta; }

    private final Uno[] fuera = new Uno[MAXIMO];
    private long proximo, marea, recoger;
    private float manto;
    /** Puñados que ocupa el cuerpo prestado del propio jugador. */
    private int cuerpo;

    /** Cuántas invocaciones caben según el rango: una hasta Llama, dos en Fragua y tres desde Corona. */
    public static int tope(int rango) { return rango >= 3 ? 3 : rango == 2 ? 2 : 1; }

    public int cuantos() {
        int n = 0;
        for (Uno u : fuera) if (u != null) n++;
        return n;
    }

    /** El cuerpo que tomó el jugador ocupa esta cantidad, de los mismos diez. */
    public void cuerpo(int punados) { cuerpo = Math.max(0, Math.min(PUNADOS, punados)); }

    /** Puñados prestados ahora, a la corte y al cuerpo prestado. */
    public int prestados() {
        int n = cuerpo;
        for (Uno u : fuera) if (u != null) n += u.especie.punados();
        return n;
    }

    public int cubren() { return Math.max(0, PUNADOS - prestados()); }

    /** Parte del golpe que la arena detiene, de 0 a 0,4. */
    public float protege() { return cubren() * PROTEGE; }

    public Respuesta puede(Especie e, int rango, int brasa, long ahora) {
        if (cuantos() >= tope(rango)) return Respuesta.LLENA;
        if (e.punados() > cubren()) return Respuesta.SIN_ARENA;
        if (brasa < BRASA) return Respuesta.SIN_BRASA;
        return ahora < proximo ? Respuesta.ESPERA : Respuesta.SALE;
    }

    /** Anota a uno que ya salió. {@code acorde}: el siguiente no espera. */
    public void sale(int id, Especie e, long ahora, boolean acorde) {
        for (int i = 0; i < fuera.length; i++) {
            if (fuera[i] == null) {
                fuera[i] = new Uno();
                fuera[i].id = id;
                fuera[i].especie = e;
                fuera[i].hasta = ahora + e.dura();
                proximo = acorde ? ahora : ahora + ENTRE;
                return;
            }
        }
        throw new IllegalStateException("la corte está llena");
    }

    /** Uno cayó o se fue: su arena vuelve sola. */
    public boolean vuelve(int id) {
        for (int i = 0; i < fuera.length; i++) {
            if (fuera[i] != null && fuera[i].id == id) {
                fuera[i] = null;
                return true;
            }
        }
        return false;
    }

    /** Ese se queda más tiempo. Falso si no está fuera. */
    public boolean alarga(int id, int ticks) {
        for (Uno u : fuera) {
            if (u != null && u.id == id) {
                u.hasta += ticks;
                return true;
            }
        }
        return false;
    }

    /** Los que ya cumplieron su tiempo. Siguen contando hasta que se avise con {@link #vuelve}. */
    public int[] cumplidos(long ahora) {
        return Arrays.stream(fuera).filter(u -> u != null && ahora >= u.hasta).mapToInt(u -> u.id).toArray();
    }

    public int[] todos() { return Arrays.stream(fuera).filter(u -> u != null).mapToInt(u -> u.id).toArray(); }

    public boolean puedeMarea(int brasa, long ahora) { return brasa >= BRASA_MAREA && ahora >= marea; }

    /** Sin esperas, para practicar. */
    public void descansa() { proximo = marea = recoger = 0; }

    public void saleMarea(long ahora) { marea = ahora + MAREA_CADA; }

    /** Llama la arena de vuelta. Devuelve verdadero si alcanzó a hacerlo: quien llama deshace a la corte y aparta a los de cerca. */
    public boolean recoge(long ahora) {
        if (cuantos() == 0 || ahora < recoger) return false;
        Arrays.fill(fuera, null);
        recoger = ahora + RECOGE_CADA;
        proximo = Math.max(proximo, ahora + 70);
        manto = MANTO;
        return true;
    }

    /** Lo que de verdad llega de un golpe: primero la arena puesta y después el manto recogido. */
    public float recibe(float golpe) {
        float queda = golpe * (1 - protege());
        float para = Math.min(manto, queda);
        manto -= para;
        return queda - para;
    }

    /** El manto dura hasta el fin de la pelea. */
    public void sueltaManto() { manto = 0; }
    public float manto() { return manto; }
}
