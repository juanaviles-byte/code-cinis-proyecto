package com.codecinis.core.soberano;

/** Los monstruos que la costra sabe imitar, con sus números simulados. La posición viaja por la red y se guarda: no cambiar el orden. */
public enum Especie {
    ZOMBI("zombi", Puesto.MURO, 3, 18, 1.6F, 30, 260),
    ESQUELETO("esqueleto", Puesto.TIRADOR, 2, 7, 2.6F, 30, 220),
    ARANA("arana", Puesto.FILO, 2, 9, 2.4F, 22, 200);

    /** Dónde se pone en la pelea. */
    public enum Puesto { MURO, FILO, TIRADOR }

    private final String id;
    private final Puesto puesto;
    private final int punados, cada, dura;
    private final float vida, dano;

    Especie(String id, Puesto puesto, int punados, float vida, float dano, int cada, int dura) {
        this.id = id;
        this.puesto = puesto;
        this.punados = punados;
        this.vida = vida;
        this.dano = dano;
        this.cada = cada;
        this.dura = dura;
    }

    public String id() { return id; }
    public Puesto puesto() { return puesto; }
    /** Cuánta arena de la armadura se lleva. */
    public int punados() { return punados; }
    public float vida() { return vida; }
    public float dano() { return dano; }
    /** Ticks entre un golpe y otro. */
    public int cada() { return cada; }
    /** Ticks que pasa en el mundo. */
    public int dura() { return dura; }

    private static final Especie[] TODAS = values();

    public static Especie de(int numero) { return TODAS[Math.floorMod(numero, TODAS.length)]; }
    public static int cuantas() { return TODAS.length; }
}
