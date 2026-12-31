package com.codecinis.client.libro;

import com.mojang.blaze3d.platform.NativeImage;

/** La textura de un libro, pintada al armarlo: los colores, lo que brilla y la versión apagada. */
final class Atlas {
    final int size;
    final int[] base;
    final int[] glow;
    private int cursorX;
    private int cursorY;
    private int rowHeight;
    /** Por estantes: cada recorte va a la fila de alto más parecido. Un calado deja muchas tiras finas y de alturas mezcladas. */
    boolean estantes;
    /** Fila, alto y hasta dónde está ocupado cada estante. */
    private final java.util.List<int[]> filas = new java.util.ArrayList<>();

    Atlas(int size) {
        this.size = size;
        base = new int[size * size];
        glow = new int[size * size];
    }

    /** Reserva un rectángulo y devuelve columna, fila, ancho y alto. */
    int[] reserve(int width, int height) {
        if (estantes) {
            int[] mejor = null;
            for (int[] fila : filas) {
                if (fila[1] >= height && fila[1] <= height + 2 + height / 4 && fila[2] + width <= size && (mejor == null || fila[1] < mejor[1])) {
                    mejor = fila;
                }
            }
            if (mejor == null) {
                if (cursorY + height > size) {
                    throw new IllegalStateException("La textura del libro no cabe en " + size + " píxeles");
                }
                mejor = new int[] {cursorY, height, 0};
                filas.add(mejor);
                cursorY += height;
            }
            int[] rect = {mejor[2], mejor[0], width, height};
            mejor[2] += width;
            return rect;
        }
        if (cursorX + width > size) {
            cursorX = 0;
            cursorY += rowHeight;
            rowHeight = 0;
        }
        if (cursorY + height > size) {
            throw new IllegalStateException("La textura del libro no cabe en " + size + " píxeles");
        }
        int[] rect = {cursorX, cursorY, width, height};
        cursorX += width;
        rowHeight = Math.max(rowHeight, height);
        return rect;
    }

    void set(int[] rect, int x, int y, int argb, int litArgb) {
        int index = (rect[1] + y) * size + rect[0] + x;
        base[index] = argb;
        glow[index] = litArgb;
    }

    NativeImage image(int[] argb) {
        NativeImage image = new NativeImage(size, size, true);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int c = argb[y * size + x];
                // NativeImage guarda azul y rojo al revés.
                image.setPixelRGBA(x, y, c & 0xFF00FF00 | (c & 0xFF) << 16 | c >> 16 & 0xFF);
            }
        }
        return image;
    }

    /** Lo mismo, sin color y más oscuro: el libro sin Brasa. */
    int[] ash() {
        int[] out = new int[base.length];
        for (int i = 0; i < base.length; i++) {
            int c = base[i];
            int r = c >> 16 & 0xFF;
            int g = c >> 8 & 0xFF;
            int b = c & 0xFF;
            int grey = (r * 30 + g * 59 + b * 11) / 100;
            r = (grey * 82 + r * 18) / 100 * 80 / 100;
            g = (grey * 82 + g * 18) / 100 * 80 / 100;
            b = (grey * 82 + b * 18) / 100 * 84 / 100;
            out[i] = c & 0xFF000000 | r << 16 | g << 8 | b;
        }
        return out;
    }
}
