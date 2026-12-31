package com.codecinis.core.piel;

import java.util.Locale;

/** Las armas que nacen del brazo. El orden se guarda: lo nuevo va al final. Las cuatro primeras son las de la primera prueba. */
public enum Arma {
    ESPADA(15, 6f, 13, 1, false),
    MAZO(35, 12f, 25, 2, false),
    BALLESTA(20, 7.5f, 20, 1, true),
    TALADRO(25, 4f, 10, 1, false),
    LANZA(20), GUANTELETE(10), CANON_DE_BRAZO(30), DISCO(20), ARPON(20), GARFIO(10), SIERRA(25), LENTE(5);

    /** Partes de piel que toma, de 100. */
    public final int piel;
    /** 0 mientras no tenga número fijado: esa arma todavía no se construye. */
    public final float dano;
    /** Ticks entre un golpe y otro. */
    public final int cada;
    /** Cuánto calienta cada golpe. El mazo pega la mitad de veces y calienta el doble. */
    public final int calienta;
    public final boolean deLejos;

    Arma(int piel) {
        this(piel, 0, 0, 1, false);
    }

    Arma(int piel, float dano, int cada, int calienta, boolean deLejos) {
        this.piel = piel;
        this.dano = dano;
        this.cada = cada;
        this.calienta = calienta;
        this.deLejos = deLejos;
    }

    public boolean lista() {
        return dano > 0;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
