package com.codecinis.client;

/**
 * Para dibujar un dibujo de puntos con menos rectángulos: los puntos seguidos del mismo color, en un mismo renglón, se
 * juntan en uno solo. Lo usa la rueda de marcapáginas.
 */
final class DotRuns {
    private DotRuns() {
    }

    /** Cuántos puntos seguidos, desde ese, tienen su mismo color sin salir de su renglón. Siempre uno al menos. */
    static int length(int[] dots, int from, int rowLength) {
        int end = Math.min(dots.length, from - from % rowLength + rowLength);
        int run = 1;
        while (from + run < end && dots[from + run] == dots[from]) {
            run++;
        }
        return run;
    }
}
