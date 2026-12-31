package com.codecinis.core.tumba;

/**
 * Una tumba de la lista. {@code pilares}: en orden, el que da la forma y el que la transforma. {@code gema}: color fijo, o -1.
 * {@code cubierta}: solo su dueño la ve destapada, igual que con el libro.
 * La placa va en píxeles del modelo mirando al sur: centro, frente y ancho útil del nombre.
 */
public record FichaTumba(String id, String modelo, int[] pilares, boolean necro, int gema, boolean cubierta,
                         float placaX, float placaY, float placaZ, float ancho) {
    int color() {
        if (gema >= 0) return gema;
        if (necro) return ColorPilar.NECRO;
        return pilares.length == 0 ? ColorPilar.SIN_CLASE : ColorPilar.de(pilares[pilares.length - 1]);
    }
}
