package com.codecinis.client.xp;

/**
 * Dónde va la barra de experiencia y qué parte de su marco se dibuja, sin pantalla ni juego. La regla: no pisa nada de lo
 * que Minecraft pone ahí. Ni los corazones, ni el hambre, ni la armadura, ni el aire, ni la barra de objetos con su
 * casilla elegida, ni la mano libre.
 *
 * <p>Entre los corazones y la barra de objetos hay ocho renglones. El cuerpo del marco usa justo esos: su borde de
 * arriba, los seis del dibujo y su borde de abajo. Lo demás del dibujo de la persona (la línea oscura de fuera y las
 * puntas) se recorta en pantalla donde tocaría algo; la imagen no se cambia. Y cuando algo de Minecraft se mete en esos
 * ocho renglones, la barra le deja el paso: el borde de abajo se abre sobre la casilla elegida, y el de arriba sobre los
 * corazones o el hambre mientras tiemblan.
 *
 * <p>Todo se mide en píxeles de la interfaz y con números enteros, igual que Minecraft: vale para cualquier escala.
 */
public final class XpPlace {
    /** La imagen: arriba el marco, de 194 por 14; el dibujo de 180 por 6 va dentro, desde (7, 4). */
    public static final int FRAME_WIDTH = 194;
    public static final int FRAME_HEIGHT = 14;
    public static final int INSIDE_X = 7;
    public static final int INSIDE_Y = 4;
    /** En pantalla: centrada, con su esquina 97 a la izquierda del centro y 33 sobre el borde de abajo. */
    public static final int HALF = FRAME_WIDTH / 2;
    public static final int FROM_BOTTOM = 33;
    /** Cuántos trozos puede tener el marco recortado, como máximo. Cada uno son cuatro números. */
    public static final int MAX_PIECES = 12;

    /** El cuerpo: del borde de arriba (renglón 3) al de abajo (renglón 10), sobre el ancho de la barra de objetos. */
    private static final int TOP = 3;
    private static final int BOTTOM = 10;
    private static final int LEFT = 6;
    private static final int RIGHT = 188;
    /** Sobre qué columnas del marco están los diez corazones y los diez muslos. */
    private static final int HEARTS_END = LEFT + 81;
    private static final int FOOD_START = RIGHT - 81;

    private XpPlace() {
    }

    public static int left(int screenWidth) {
        return screenWidth / 2 - HALF;
    }

    public static int top(int screenHeight) {
        return screenHeight - FROM_BOTTOM;
    }

    /**
     * Lo que hay alrededor, en un número: sirve para no volver a recortar mientras nada cambie.
     *
     * @param heartsShake los corazones tiemblan (queda poca vida) y pueden bajar un renglón
     * @param foodShake el hambre tiembla en este tick y puede bajar un renglón
     * @param selected la casilla elegida de la barra de objetos, de 0 a 8
     * @param leftTaken a la izquierda de la barra de objetos hay algo: la mano libre o el indicador de ataque
     * @param rightTaken lo mismo a la derecha
     */
    public static int around(boolean heartsShake, boolean foodShake, int selected, boolean leftTaken, boolean rightTaken) {
        return Math.max(0, Math.min(8, selected)) | (heartsShake ? 16 : 0) | (foodShake ? 32 : 0) | (leftTaken ? 64 : 0) | (rightTaken ? 128 : 0);
    }

    /**
     * Los trozos del marco que se pueden dibujar, en las medidas de la imagen: izquierda, arriba, derecha y abajo de cada
     * uno (derecha y abajo sin incluir). Devuelve cuántos son.
     */
    public static int pieces(int around, int[] out) {
        int selected = around & 15;
        boolean heartsShake = (around & 16) != 0;
        boolean foodShake = (around & 32) != 0;
        // La casilla elegida sobresale un píxel a cada lado y uno hacia arriba: en las de los extremos alcanza a la punta.
        boolean leftFree = (around & 64) == 0 && selected != 0;
        boolean rightFree = (around & 128) == 0 && selected != 8;
        int n = 0;
        // Los seis renglones del dibujo, con sus costados: ahí Minecraft nunca pone nada.
        n = add(out, n, 0, TOP + 1, FRAME_WIDTH, BOTTOM);
        // Las puntas hacia arriba, a los lados de los corazones y del hambre.
        n = add(out, n, 0, 0, LEFT, TOP + 1);
        n = add(out, n, RIGHT, 0, FRAME_WIDTH, TOP + 1);
        // El borde de arriba: pegado a los corazones y al hambre, sin tocarlos. Si tiemblan, les deja el renglón.
        n = add(out, n, heartsShake ? HEARTS_END : LEFT, TOP, foodShake ? FOOD_START : RIGHT, TOP + 1);
        // El borde de abajo: pegado a la barra de objetos. Se abre donde está la casilla elegida.
        int notch = LEFT - 1 + selected * 20;
        n = add(out, n, LEFT, BOTTOM, Math.max(LEFT, notch), BOTTOM + 1);
        n = add(out, n, Math.min(RIGHT, notch + 24), BOTTOM, RIGHT, BOTTOM + 1);
        // Las puntas hacia abajo, a los lados de la barra de objetos: solo si ahí no hay nada.
        if (leftFree) {
            n = add(out, n, 0, BOTTOM, LEFT, FRAME_HEIGHT);
        }
        if (rightFree) {
            n = add(out, n, RIGHT, BOTTOM, FRAME_WIDTH, FRAME_HEIGHT);
        }
        return n;
    }

    private static int add(int[] out, int n, int x0, int y0, int x1, int y1) {
        if (x1 <= x0 || y1 <= y0) {
            return n;
        }
        out[n * 4] = x0;
        out[n * 4 + 1] = y0;
        out[n * 4 + 2] = x1;
        out[n * 4 + 3] = y1;
        return n + 1;
    }
}
