package com.codecinis.core.piel;

/**
 * Por dónde corre el golpe del mazo: una línea sobre el suelo, bloque a bloque. Sube o baja un escalón, y se corta en una
 * pared o en un hoyo. Mira unos pocos bloques, una sola vez por golpe. No cambia ninguno.
 */
public final class Surco {
    /** Medio ancho de la línea, y cuánto puede separarse del suelo alguien para que lo alcance. */
    public static final double ANCHO = .9, ALTO = 1.5;

    /** El terreno, visto como números. */
    @FunctionalInterface
    public interface Terreno {
        /** Hasta dónde llega lo sólido dentro de ese bloque, de 0 a 1,5; 0 si se puede pasar. */
        double tope(int x, int y, int z);
    }

    public final double x, z, dx, dz;
    /** Altura del suelo en cada paso, desde el primero, a un bloque del jugador. */
    private final double[] suelo;
    private final int largo;

    private Surco(double x, double z, double dx, double dz, double[] suelo, int largo) {
        this.x = x;
        this.z = z;
        this.dx = dx;
        this.dz = dz;
        this.suelo = suelo;
        this.largo = largo;
    }

    /** Desde los pies, hacia esa dirección horizontal de largo uno. */
    public static Surco traza(Terreno t, double x, double y, double z, double dx, double dz, int alcance) {
        double[] suelo = new double[alcance];
        double pies = y;
        int n = 0;
        for (; n < alcance; n++) {
            double s = piso(t, piso(x + dx * (n + 1)), pies, piso(z + dz * (n + 1)));
            if (Double.isNaN(s)) break;
            suelo[n] = pies = s;
        }
        return new Surco(x, z, dx, dz, suelo, n);
    }

    private static int piso(double v) {
        return (int) Math.floor(v);
    }

    /** El suelo en esa columna, cerca de esa altura: un escalón hacia arriba o dos hacia abajo. */
    private static double piso(Terreno t, int x, double pies, int z) {
        int y = piso(pies + 1e-3);
        for (int dy = 1; dy >= -3; dy--) {
            double tope = t.tope(x, y + dy, z);
            if (tope <= 0) continue;
            double alto = y + dy + tope;
            // Más de un escalón: es una pared.
            return alto > pies + 1.05 ? Double.NaN : alto;
        }
        return Double.NaN;
    }

    /** Cuántos bloques corre. Cero si no hay suelo por delante. */
    public int largo() {
        return largo;
    }

    /** Altura del suelo en ese paso, desde cero. */
    public double suelo(int paso) {
        return suelo[paso];
    }

    /** Si alcanza a alguien parado ahí, con ese medio ancho. */
    public boolean toca(double px, double py, double pz, double medio) {
        double a = (px - x) * dx + (pz - z) * dz, lado = Math.abs((px - x) * dz - (pz - z) * dx);
        if (largo == 0 || a < -medio || a > largo + .5 + medio || lado > ANCHO + medio) return false;
        double s = suelo[Math.max(0, Math.min(largo - 1, (int) Math.round(a) - 1))];
        return Math.abs(py - s) < ALTO;
    }
}
