package com.codecinis.core.vivo;

/** Lo que importa de un bloque para esto. Se saca una vez por bloque y se guarda. */
public final class Clase {
    public static final Regla[] NINGUNA = {};
    public Regla[] reglas = NINGUNA; /** Que hongo es, o -1. */ public int seta = -1, gigante = -1; public boolean planta, flecos, tallo, aire, solido, agua, cae, lava, suelo, piedra, yunque; /** Su alto, de 0 a 1. */ public float alto = 1; /** Hacia donde mira, para que lo suyo salga por la boca: 0 este, 1 oeste, 2 sur, 3 norte, o -1. */ public int frente = -1; /** Colores sacados de su dibujo, si alguna regla los pide. */ public int[] colores; /** Lo que guarda quien la hizo. */ public Object es;
    public boolean interesa() { return planta || seta >= 0 || gigante >= 0 || reglas.length > 0; }
}
