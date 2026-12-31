package nexo.materia;

/**
 * Un objeto rígido que se mueve entre la materia: frasco, cuchara, reloj. Empuja lo que toca y lleva lo que tiene dentro.
 * La forma es un dibujo de cuadritos: 0 fuera, 1 pared, 2 dentro.
 */
public final class Cuerpo {
    public static final byte FUERA = 0, PARED = 1, DENTRO = 2;
    public final int ancho, alto; public final byte[] forma; /** Color de cada pared; en lo de dentro, el velo que se ve por delante (vidrio). */ public final int[] imagen;
    /** Punto alrededor del cual gira, dentro de su dibujo. */
    public float ejeX, ejeY;
    /** Dónde está ese punto en la cuadrícula, y su giro en grados, hacia la derecha. */
    public float x, y, angulo; public boolean puesto;
    int[] celdas = new int[0]; byte[] tipos = new byte[0]; int cuantas;

    public Cuerpo(int ancho, int alto) { this.ancho = ancho; this.alto = alto; forma = new byte[ancho * alto]; imagen = new int[ancho * alto]; ejeX = ancho / 2f; ejeY = alto / 2f; }
    /** Radio que alcanza al girar. */
    int radio() { double a = Math.max(ejeX, ancho - ejeX), b = Math.max(ejeY, alto - ejeY); return (int) Math.ceil(Math.hypot(a, b)) + 1; }
    int[] caja() { int r = radio(); return new int[] {(int) Math.floor(x) - r, (int) Math.floor(y) - r, (int) Math.floor(x) + r, (int) Math.floor(y) + r}; }
    /** De un punto del dibujo a la cuadrícula. */
    public float[] fuera(float lx, float ly) { double a = Math.toRadians(angulo), c = Math.cos(a), s = Math.sin(a); float dx = lx - ejeX, dy = ly - ejeY; return new float[] {(float) (x + dx * c - dy * s), (float) (y + dx * s + dy * c)}; }
    void agrega(int celda, byte tipo) { if (cuantas == celdas.length) { celdas = java.util.Arrays.copyOf(celdas, Math.max(256, cuantas * 2)); tipos = java.util.Arrays.copyOf(tipos, celdas.length); } celdas[cuantas] = celda; tipos[cuantas++] = tipo; }
}
