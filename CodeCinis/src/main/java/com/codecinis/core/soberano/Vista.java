package com.codecinis.core.soberano;

/**
 * Lo que los demás necesitan para dibujar a un Soberano, en un solo número de 32 bits. Se envía solo si cambió.
 * El rumbo es hacia dónde queda el peligro, en dieciseisavos de vuelta y en coordenadas del mundo. Los tres bits que
 * llevaban el arma que flotaba quedan libres: ya no flota nada.
 */
public record Vista(boolean es, int prestados, Gesto gesto, int grieta, Especie especie, Vinculo.Momento momento, int rumbo, boolean acorde) {
    public static final Vista NADA = new Vista(false, 0, Gesto.CALMA, 0, Especie.ZOMBI, Vinculo.Momento.NADA, 0, false);

    public int junta() {
        return (es ? 1 : 0) | prestados << 1 | gesto.ordinal() << 5 | grieta << 7 | especie.ordinal() << 13
                | momento.ordinal() << 18 | (rumbo & 15) << 20 | (acorde ? 1 : 0) << 24;
    }

    public static Vista separa(int n) {
        return new Vista((n & 1) != 0, Math.min(Corte.PUNADOS, n >> 1 & 15), Gesto.de(n >> 5 & 3), Math.min(4, n >> 7 & 7), Especie.de(n >> 13 & 31),
                Vinculo.Momento.values()[n >> 18 & 3], n >> 20 & 15, (n >> 24 & 1) != 0);
    }

    /** Dibujo de la arena: 0 completa, 5 casi nada. */
    public int paso() { return Math.min(5, prestados / 2); }

    /** Hacia dónde queda ese punto, como lo mide el juego: 0 es el sur y crece hacia el oeste. */
    public static int rumbo(double dx, double dz) { return Math.floorMod((int) Math.round(Math.atan2(-dx, dz) / (Math.PI / 8)), 16); }
}
