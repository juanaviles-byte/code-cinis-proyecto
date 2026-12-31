package com.codecinis.core.memoria;

import java.util.UUID;

/** Que alguien sabe un hecho, y por donde le llego. {@code origen} es quien lo vio de verdad: dos cuentos del mismo origen valen uno. */
public final class Saber {
    public final long hecho; public boolean visto; public UUID fuente, origen, otro; public int saltos, dia;
    Saber(long hecho, boolean visto, UUID fuente, UUID origen, int saltos, int dia) { this.hecho = hecho; this.visto = visto; this.fuente = fuente; this.origen = origen; this.saltos = saltos; this.dia = dia; }
    /** Cuantas fuentes distintas lo sostienen. Lo visto se sostiene solo. */ public int fuentes() { return visto ? 1 : otro == null ? 1 : 2; }
    public boolean seguro() { return visto || otro != null; }
}
