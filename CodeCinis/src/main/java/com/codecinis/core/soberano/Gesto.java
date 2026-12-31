package com.codecinis.core.soberano;

/** Lo que la máscara muestra ahora. El orden viaja por la red. */
public enum Gesto {
    CALMA("calma"), DESAFIO("desafio"), CONJURO("conjuro"), HERIDA("herida");

    private final String id;

    Gesto(String id) { this.id = id; }

    public String id() { return id; }

    /** Manda lo más urgente: conjurar, después la herida y después la pelea. */
    public static Gesto de(float vida, float completa, boolean enPelea, boolean conjura) {
        return conjura ? CONJURO : vida <= completa * .3F ? HERIDA : enPelea ? DESAFIO : CALMA;
    }

    private static final Gesto[] TODOS = values();

    public static Gesto de(int numero) { return TODOS[Math.floorMod(numero, TODOS.length)]; }
}
