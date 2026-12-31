package com.codecinis.client.xp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * La barra de experiencia no pisa nada de lo que Minecraft dibuja ahí. Los rectángulos de Minecraft están escritos aquí
 * con sus propias medidas (las de {@code Gui} y {@code ForgeGui} de la 1.20.1), aparte del código que se prueba.
 */
class XpPlaceTest {
    /** Un rectángulo en píxeles de la interfaz. */
    private record Box(String name, int x, int y, int width, int height) {
        boolean touches(Box other) {
            return x < other.x + other.width && other.x < x + width && y < other.y + other.height && other.y < y + height;
        }

        boolean holds(Box other) {
            return other.x >= x && other.y >= y && other.x + other.width <= x + width && other.y + other.height <= y + height;
        }
    }

    /** Lo que puede haber alrededor de la barra. */
    private record Scene(boolean heartsShake, boolean foodShake, int selected, boolean offhandLeft, boolean offhandRight, boolean indicatorLeft) {
        int around() {
            return XpPlace.around(heartsShake, foodShake, selected, offhandLeft || indicatorLeft, offhandRight);
        }
    }

    private static final int[] WIDTHS = {320, 321, 427, 480, 640, 853, 854, 960, 1280, 1920, 1921};
    private static final int[] HEIGHTS = {240, 241, 360, 480, 540, 1080};

    private static List<Scene> scenes() {
        List<Scene> all = new ArrayList<>();
        for (int bits = 0; bits < 32; bits++) {
            for (int selected = 0; selected < 9; selected++) {
                all.add(new Scene((bits & 1) != 0, (bits & 2) != 0, selected, (bits & 4) != 0, (bits & 8) != 0, (bits & 16) != 0));
            }
        }
        return all;
    }

    /** Lo que Minecraft dibuja cerca, con sus medidas. */
    private static List<Box> minecraft(int width, int height, Scene scene) {
        int center = width / 2;
        int left = center - 91;
        List<Box> all = new ArrayList<>();
        // Diez corazones de 9 por 9, cada 8, desde la izquierda de la barra de objetos, a 39 del borde de abajo. Con cuatro
        // puntos de vida o menos, cada uno puede bajar un píxel.
        all.add(new Box("corazones", left, height - 39, 81, scene.heartsShake() ? 10 : 9));
        all.add(new Box("armadura", left, height - 49, 81, 9));
        // Diez muslos de 9 por 9, cada 8, desde la derecha. Sin saturación, de tanto en tanto suben o bajan un píxel.
        all.add(new Box("hambre", center + 91 - 81, height - 39 - (scene.foodShake() ? 1 : 0), 81, scene.foodShake() ? 11 : 9));
        all.add(new Box("aire", center + 91 - 81, height - 49, 81, 9));
        // La barra de objetos, de 182 por 22, y la casilla elegida, de 24 por 22, un píxel más arriba y más a la izquierda.
        all.add(new Box("barra de objetos", left, height - 22, 182, 22));
        all.add(new Box("casilla elegida", left - 1 + scene.selected() * 20, height - 22 - 1, 24, 22));
        // La mano libre, de 29 por 24, a un lado o al otro; el indicador de ataque «en la barra», de 18 por 18, al contrario.
        if (scene.offhandLeft()) {
            all.add(new Box("mano libre a la izquierda", left - 29, height - 23, 29, 24));
        }
        if (scene.offhandRight()) {
            all.add(new Box("mano libre a la derecha", center + 91, height - 23, 29, 24));
        }
        if (scene.indicatorLeft()) {
            all.add(new Box("indicador de ataque a la izquierda", left - 22, height - 20, 18, 18));
        }
        all.add(new Box("indicador de ataque a la derecha", center + 91 + 6, height - 20, 18, 18));
        return all;
    }

    /** Todo lo que la barra dibuja: los trozos del marco, el dibujo con sus granos y la franja de los granos del barrido. */
    private static List<Box> bar(int width, int height, Scene scene) {
        int x = XpPlace.left(width);
        int y = XpPlace.top(height);
        int[] pieces = new int[XpPlace.MAX_PIECES * 4];
        int count = XpPlace.pieces(scene.around(), pieces);
        assertTrue(count > 0 && count <= XpPlace.MAX_PIECES);
        List<Box> all = new ArrayList<>();
        for (int i = 0; i < count * 4; i += 4) {
            assertTrue(pieces[i] >= 0 && pieces[i + 1] >= 0 && pieces[i + 2] <= XpPlace.FRAME_WIDTH && pieces[i + 3] <= XpPlace.FRAME_HEIGHT
                    && pieces[i + 2] > pieces[i] && pieces[i + 3] > pieces[i + 1], "Cada trozo cabe en el marco");
            all.add(new Box("marco", x + pieces[i], y + pieces[i + 1], pieces[i + 2] - pieces[i], pieces[i + 3] - pieces[i + 1]));
        }
        all.add(new Box("dibujo y granos", x + XpPlace.INSIDE_X, y + XpPlace.INSIDE_Y, XpMath.COLUMNS, XpMath.ROWS));
        all.add(new Box("granos del barrido", x, y + XpPlace.INSIDE_Y, XpPlace.FRAME_WIDTH, XpMath.ROWS));
        return all;
    }

    @Test
    void noPisaNadaDeMinecraftEnNingunTamano() {
        for (int width : WIDTHS) {
            for (int height : HEIGHTS) {
                for (Scene scene : scenes()) {
                    List<Box> others = minecraft(width, height, scene);
                    for (Box mine : bar(width, height, scene)) {
                        for (Box other : others) {
                            assertFalse(mine.touches(other), "A " + width + " por " + height + ", " + scene + ": " + mine + " pisa " + other);
                        }
                    }
                }
            }
        }
    }

    @Test
    void quedaJustoEntreLosCorazonesYLaBarraDeObjetos() {
        for (int width : WIDTHS) {
            for (int height : HEIGHTS) {
                assertEquals(width / 2 - 91, XpPlace.left(width) + 6, "Su cuerpo empieza donde empieza la barra de objetos");
                assertEquals(height - 39 + 9, XpPlace.top(height) + 3, "Su borde de arriba va justo debajo de los corazones");
                assertEquals(height - 22, XpPlace.top(height) + 11, "Su borde de abajo va justo encima de la barra de objetos");
                assertEquals(height - 32 + 3, XpPlace.top(height) + XpPlace.INSIDE_Y, "El dibujo empieza donde la barra de Minecraft");
            }
        }
    }

    /** Pinta los trozos en una cuadrícula del tamaño del marco y cuenta cuántas veces se cubre cada punto. */
    private static int[][] painted(Scene scene) {
        int[] pieces = new int[XpPlace.MAX_PIECES * 4];
        int count = XpPlace.pieces(scene.around(), pieces);
        int[][] grid = new int[XpPlace.FRAME_HEIGHT][XpPlace.FRAME_WIDTH];
        for (int i = 0; i < count * 4; i += 4) {
            for (int y = pieces[i + 1]; y < pieces[i + 3]; y++) {
                for (int x = pieces[i]; x < pieces[i + 2]; x++) {
                    grid[y][x]++;
                }
            }
        }
        return grid;
    }

    private static int row(int[][] grid, int y, int from, int to) {
        int covered = 0;
        for (int x = from; x < to; x++) {
            covered += grid[y][x];
        }
        return covered;
    }

    @Test
    void sinNadaAlrededorSoloSeRecortaLoQueTocaria() {
        int[][] grid = painted(new Scene(false, false, 4, false, false, false));
        for (int[] line : grid) {
            for (int times : line) {
                assertTrue(times <= 1, "Ningún punto se dibuja dos veces");
            }
        }
        for (int y = 3; y <= 9; y++) {
            assertEquals(XpPlace.FRAME_WIDTH, row(grid, y, 0, XpPlace.FRAME_WIDTH), "El borde de arriba y el dibujo, enteros: renglón " + y);
        }
        assertEquals(194 - 24, row(grid, 10, 0, XpPlace.FRAME_WIDTH), "El borde de abajo se abre solo sobre la casilla elegida");
        assertEquals(0, row(grid, 10, 85, 109), "La casilla elegida es la del medio");
        for (int y : new int[] {0, 1, 2, 11, 12, 13}) {
            assertEquals(12, row(grid, y, 0, XpPlace.FRAME_WIDTH), "Fuera del cuerpo solo quedan las puntas: renglón " + y);
            assertEquals(0, row(grid, y, 6, 188), "La línea de fuera no se dibuja sobre los corazones ni la barra de objetos");
        }
    }

    @Test
    void elDibujoYSusCostadosEstanSiempre() {
        for (Scene scene : scenes()) {
            int[][] grid = painted(scene);
            for (int y = XpPlace.INSIDE_Y; y < XpPlace.INSIDE_Y + XpMath.ROWS; y++) {
                assertEquals(XpPlace.FRAME_WIDTH, row(grid, y, 0, XpPlace.FRAME_WIDTH), scene + ": renglón " + y);
            }
            for (int[] line : grid) {
                for (int times : line) {
                    assertTrue(times <= 1);
                }
            }
            // Lo que se recorta es poco: el borde de arriba solo si algo tiembla, y el de abajo solo sobre la casilla elegida.
            assertEquals(scene.heartsShake() ? 81 : 0, 81 - row(grid, 3, 6, 87), scene.toString());
            assertEquals(scene.foodShake() ? 81 : 0, 81 - row(grid, 3, 107, 188), scene.toString());
            assertEquals(20, row(grid, 3, 87, 107), "Entre los corazones y el hambre el borde nunca se corta");
            assertEquals(scene.selected() == 0 || scene.selected() == 8 ? 182 - 23 : 182 - 24, row(grid, 10, 6, 188), scene.toString());
        }
    }

    @Test
    void lasPuntasBajanSoloSiNoHayNadaAlLado() {
        Box frame = new Box("marco entero", 0, 0, XpPlace.FRAME_WIDTH, XpPlace.FRAME_HEIGHT);
        assertTrue(frame.holds(new Box("dibujo", XpPlace.INSIDE_X, XpPlace.INSIDE_Y, XpMath.COLUMNS, XpMath.ROWS)));
        for (Scene scene : scenes()) {
            int[][] grid = painted(scene);
            boolean leftFree = !scene.offhandLeft() && !scene.indicatorLeft() && scene.selected() != 0;
            boolean rightFree = !scene.offhandRight() && scene.selected() != 8;
            for (int y = 10; y < XpPlace.FRAME_HEIGHT; y++) {
                assertEquals(leftFree ? 6 : 0, row(grid, y, 0, 6), scene + ": punta izquierda, renglón " + y);
                assertEquals(rightFree ? 6 : 0, row(grid, y, 188, 194), scene + ": punta derecha, renglón " + y);
            }
            for (int y = 0; y < 3; y++) {
                assertEquals(12, row(grid, y, 0, XpPlace.FRAME_WIDTH), "Hacia arriba las puntas están siempre");
            }
        }
    }
}
