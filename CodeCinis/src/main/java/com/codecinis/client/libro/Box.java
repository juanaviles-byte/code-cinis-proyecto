package com.codecinis.client.libro;

/** Una caja del modelo, o un plano si una de sus medidas es cero. Sus coordenadas parten del pivote de su pieza. */
final class Box {
    /** A qué responde lo que brilla en esta caja. */
    enum Glow {
        /** Puntadas, vetas y brasas: suben con el rango y al lanzar. */
        BRASA,
        /** El dibujo de la página: se enciende al lanzar. */
        GLIFO,
        /** El canto de las páginas. Hoy no se enciende con nada: arrimarse no cambia el color ni el brillo del libro. */
        CANTO,
        /** Siempre encendido: llamas, líquidos y faroles. */
        FIJO,
        /** Sube con cada latido de un libro que late, y entre uno y otro queda en rescoldo. */
        PULSO
    }

    /** Orden de las caras: -x, +x, -y, +y, -z, +z. */
    static final int FACES = 6;
    static final String[] FACE_NAMES = {"-x", "+x", "-y", "+y", "-z", "+z"};
    /** Para cada cara: hacia dónde va la derecha de su dibujo y hacia dónde va su abajo, vista desde fuera. */
    static final int[][] RIGHT = {{0, -1, 0}, {0, 1, 0}, {1, 0, 0}, {1, 0, 0}, {-1, 0, 0}, {1, 0, 0}};
    static final int[][] DOWN = {{0, 0, -1}, {0, 0, -1}, {0, 0, -1}, {0, 0, 1}, {0, -1, 0}, {0, -1, 0}};
    static final int[][] NORMAL = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};

    float x0;
    float y0;
    float z0;
    float x1;
    float y1;
    float z1;
    /** Por cara: columna, fila, ancho y alto en la textura; nulo si la cara no se dibuja. */
    final int[][] rect = new int[FACES][];
    /** Por cara: 0 normal, 1 espejo de lado a lado, 2 espejo de arriba abajo. Así un plano se ve igual por sus dos lados. */
    final byte[] mirror = new byte[FACES];
    Glow glow = Glow.BRASA;
    boolean hasGlow;
    /** La cara que se enciende por zonas, como una tapa cuyas puntadas prenden desde el lomo; -1 si ninguna. */
    int gridFace = -1;
    /** Se dibuja con transparencia suave: para lo que aparece y desaparece de a poco. */
    boolean soft;
    /** Se ilumina como si mirara al cielo, esté como esté girada. */
    boolean lit;
    /** Se ilumina como si mirara hacia quien lee, esté como esté girada. */
    boolean flat;
    /** Una sola cara de un cuerpo calado: por detrás la tapa el propio cuerpo, así que nunca se ve. */
    boolean piel;
    /** Muestra lo que hay al fondo de un hueco: su dibujo se coloca según la pantalla y no según el libro. */
    boolean ventana;
    /** Cerrada y sin huecos en su dibujo: sus caras de atrás nunca se ven. Lo calcula el libro al pintar su textura. */
    boolean opaque;
    /** Por cara: tiene algo que se enciende. La pasada de brillo solo dibuja esas. */
    final boolean[] glowFace = new boolean[FACES];
    /** Si no es nulo, reemplaza el recorte de las caras ±y: así una misma caja muestra dibujos distintos. */
    int[] swap;

    Box(float x0, float y0, float z0, float x1, float y1, float z1) {
        this.x0 = Math.min(x0, x1);
        this.y0 = Math.min(y0, y1);
        this.z0 = Math.min(z0, z1);
        this.x1 = Math.max(x0, x1);
        this.y1 = Math.max(y0, y1);
        this.z1 = Math.max(z0, z1);
    }

    float size(int axis) {
        return axis == 0 ? x1 - x0 : axis == 1 ? y1 - y0 : z1 - z0;
    }

    /** Ancho en píxeles del dibujo de una cara. */
    int faceWidth(int face) {
        return pixels(size(axisOf(RIGHT[face])));
    }

    int faceHeight(int face) {
        return pixels(size(axisOf(DOWN[face])));
    }

    static int axisOf(int[] direction) {
        return direction[0] != 0 ? 0 : direction[1] != 0 ? 1 : 2;
    }

    private static int pixels(float size) {
        return Math.max(1, Math.round(size));
    }

    static int face(String name) {
        for (int i = 0; i < FACES; i++) {
            if (FACE_NAMES[i].equals(name)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Cara desconocida: " + name);
    }
}
