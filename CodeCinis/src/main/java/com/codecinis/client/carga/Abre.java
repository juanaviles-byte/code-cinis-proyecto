package com.codecinis.client.carga;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Cómo se abre la carga: cada clase a su manera, la misma que dice su frase. Son cuadritos que tapan la ventana y se van. */
final class Abre {
    private static final int LADO = 8;
    /** Hacia dónde se van los cuadritos. */
    private enum Va { CAE, SUBE, AFUERA, LADO_A, LADO_B, NADA }
    private Abre() { }

    /** Milisegundos hasta quedar abierta. Nunca estorba: se puede hacer clic desde el primer momento. */
    static int dura(int clase) { return switch (clase) { case 13 -> 160; case 8, 9 -> 260; case 18, 33, 29 -> 640; case -1 -> 280; default -> 460; }; }

    private static Va va(int clase) {
        return switch (clase) {
            case 2, 9, 16, 17, 19, 21, 28, 39 -> Va.CAE; case 1, 12, 24, 30, 32, 41 -> Va.SUBE; case 0, 5, 14, 27, 34 -> Va.LADO_A; case 23, 25, 26, 37 -> Va.LADO_B; case 8, 10, 13, 42 -> Va.NADA; default -> Va.AFUERA;
        };
    }

    private static float rara(int i, int j) { int h = i * 374761393 + j * 668265263; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 1023) / 1023F; }
    private static float giro(float x, float y) { return (float) (Math.atan2(y, x) / (2 * Math.PI) + 1.25) % 1; }

    /** Cuándo se va cada cuadrito, de 0 a 1. u y v van de 0 a 1 por la ventana; r es su suerte. */
    private static float cuando(int clase, float u, float v, float r) {
        float x = u - .5F, y = v - .5F, ax = Math.abs(x) * 2, ay = Math.abs(y) * 2, lejos = Mth.sqrt(x * x + y * y) * 1.41F; int fila = (int) (v * 6), col = (int) (u * 9);
        return switch (clase) {
            case 0 -> (fila % 2 == 0 ? u : 1 - u) * .6F + fila / 6F * .4F;                          // el nudo cede, vuelta por vuelta
            case 1 -> lejos * .7F + r * .3F;                                                           // el brazo entra en la sombra
            case 2 -> v * .8F + .1F + Mth.sin(u * 14) * .08F;                                          // la destapas: baja el nivel
            case 3 -> Math.max(ax, ay) > .86F ? giro(x, y) * .5F : .55F + ax * .4F;                    // se traza la puerta y se abre
            case 4 -> ((u < .5F ? 0 : 1) + (v < .5F ? 0 : 2)) * .22F + r * .12F;                       // cuatro piedras, una por una
            case 5 -> col / 9F * .85F + v * .1F;                                                       // pasan las fichas
            case 6 -> (1 - v) * .6F + (col % 3) * .12F;                                                // los puestos se levantan
            case 7 -> Math.max(ax, ay) < .4F ? ay * .3F : Math.min(ax, ay) < .4F ? .3F + Math.max(ax, ay) * .3F : .65F + r * .2F; // centro, cruz y esquinas
            case 8 -> r * .9F;                                                                         // sin ruido
            case 9 -> (int) (v * 4) / 4F * .9F;                                                        // cae de golpe, en cuatro topes
            case 10 -> u + v < 1 ? (u + v) * .45F : .5F + (2 - u - v) * .45F;                          // primero un lado, después el otro
            case 11 -> Math.abs(x + Mth.sin(v * 5) * .12F) * 1.5F;                                     // la vaina se parte
            case 12 -> (1 - ay) * .3F + r * .55F;                                                      // el suelo alumbra y aparece
            case 13 -> Math.abs(x - ((int) (v * 5) % 2 == 0 ? .12F : -.12F)) * .9F;                    // un rayo
            case 14 -> .5F - Math.abs(ax - .5F) + v * .4F;                                             // dos alforjas
            case 15 -> v * .9F;                                                                        // se desenrolla
            case 16 -> ((int) (lejos * 5)) / 5F * .9F;                                                 // la ficha hace anillos
            case 17 -> (col / 3) * .28F + v * .3F;                                                     // tres frascos, uno tras otro
            case 18 -> giro(x, y) * .8F + (1 - lejos) * .1F;                                           // el anillo se completa
            case 19 -> Mth.clamp(u * .5F + v * .4F, 0, 1);                                             // se inclina y vierte
            case 20 -> ax * .55F + (fila % 2) * .35F;                                                  // las costillas se separan
            case 21 -> (int) (giro(x, y) * 6) / 6F * .75F + r * .1F;                                   // seis cámaras
            case 22 -> (int) (v * 3) * .28F + ax * .25F;                                               // tres bandejas
            case 23 -> Math.abs(x - (rara(0, (int) (v * 24)) - .5F) * .2F) * 1.7F;                     // el pagaré se rasga
            case 24 -> u * .55F + r * .4F;                                                             // un soplo largo
            case 25 -> Math.abs(giro(x, y - .4F) - .5F) * 1.3F + .1F;                                  // la mano se abre
            case 26 -> Math.abs(u - v) * .9F;                                                          // el tirón cruza la tela
            case 27 -> ((int) (u * 23) % 2 == 0 ? v : 1 - v) * .9F;                                    // el hilo sale en zigzag
            case 28 -> col / 9F * .5F + (1 - v) * .4F;                                                 // las monedas, columna a columna
            case 29 -> ay < .12F ? u * .4F : .45F + ay * .5F;                                          // una línea y la página se abre
            case 30 -> ax * .9F;                                                                       // la rendija se ensancha
            case 31 -> ((int) (u * 2) + (int) (v * 2) * 2) % 4 * .15F + (fila % 2 == 0 ? u : 1 - u) * .4F; // las placas se corren
            case 32 -> (1 - v) * .4F + r * .5F;                                                        // la manada escarba
            case 33 -> Math.max(ax, ay) * .5F + ((int) (giro(x, y) * 4)) * .12F;                       // el paño, punta por punta
            case 34 -> u * .4F + (fila % 3) * .18F;                                                    // salen las flechas
            case 35 -> Math.abs(giro(x, y) - .5F) * .9F + lejos * .1F;                                 // la llave gira
            case 36 -> v * .5F + (1 - ax) * .4F;                                                       // el guardián se arrodilla
            case 37 -> (int) (v * 12) / 12F * .7F + ax * .2F;                                          // punto por punto
            case 38 -> ax * .6F + ay * .3F;                                                            // el pecho se abre
            case 39 -> r < .5F ? lejos * .5F : .3F + lejos * .6F;                                      // el molde se parte en trozos
            case 41 -> (1 - v) * .5F + Mth.abs(Mth.sin(u * 9.4F)) * .4F;                               // los pliegues se levantan
            case 42 -> Mth.sqrt(x * x * 2 + (v - 1) * (v - 1)) * .7F + r * .1F;                        // el charco crece desde los pies
            case 43 -> ((int) (u * 4) * 3 + (int) (v * 4) * 5) % 8 / 8F * .85F;                        // los módulos, en su orden
            case 44 -> v * .6F + Mth.sin(u * 7 + 1) * .12F + .15F;                                     // el metal baja y se abre
            default -> ay * .9F;
        };
    }

    /** De 0 a 1. En 1 ya no dibuja nada. */
    static void tapa(GuiGraphics g, int clase, float va, int x, int y, int w, int h, int a, int b, java.util.function.IntBinaryOperator tono) {
        if (va >= 1) return; int cols = w / LADO, filas = (h + LADO - 1) / LADO; Va d = va(clase); g.pose().pushPose(); g.pose().translate(0, 0, 420);
        for (int j = 0; j < filas; j++) for (int i = 0; i < cols; i++) {
            float r = rara(i, j), u = (i + .5F) / cols, v = (j + .5F) / filas, t = Mth.clamp(cuando(clase, u, v, r), 0, 1) * .8F, k = (va - t) / .2F; if (k >= 1) continue;
            int px = x + i * LADO, py = y + j * LADO, lado = LADO, ph = Math.min(LADO, y + h - py), c = tono.applyAsInt(r > .86F ? 80 : r > .55F ? 14 : 0, (i + j) % 2);
            if (k > 0) { int s = (int) (k * 4) * 4; lado = k < .5F ? LADO : LADO / 2; ph = Math.min(ph, lado); switch (d) { case CAE -> py += s; case SUBE -> py -= s; case LADO_A -> px += s; case LADO_B -> px -= s; case AFUERA -> { px += (u < .5F ? -s : s); py += (v < .5F ? -s : s) / 2; } default -> { } } }
            g.fill(px, py, px + lado, py + ph, c);
        }
        g.pose().popPose();
    }
}
