package nexo.motor;

import java.nio.ByteBuffer;

/** Lo poco que el motor propio le pide a la gráfica. Hay una versión para Android y otra para la vista previa del PC. */
public interface Gl {
    int programa(String vertices, String colores);
    int lugar(int programa, String nombre);
    void usar(int programa);
    void entero(int lugar, int v);
    void num(int lugar, float v);
    /** Manda «cuantos» vectores de «partes» números. */
    void vec(int lugar, int partes, int cuantos, float[] v);
    void mat(int lugar, float[] m);

    int RGBA = 0, SOMBRA = 1;
    int arreglo(int lado, int capas, boolean color);
    void capa(int textura, int capa, int lado, ByteBuffer d);
    /** Todas las capas de una vez, desde la primera. */ void capas(int textura, int cuantas, int lado, ByteBuffer d);
    void reducir(int textura);
    int textura(int ancho, int alto, int tipo);
    void subir(int textura, int ancho, int alto, ByteBuffer d);
    void unir(int unidad, boolean arreglo, int textura);

    int lienzo(int color, int profundidad, int ancho, int alto);
    void enLienzo(int lienzo, int ancho, int alto, boolean limpiarColor, boolean limpiarProfundidad, float r, float g, float b);

    /** Devuelve {vao, puntos, triángulos}. */
    int[] malla();
    void datos(int[] malla, ByteBuffer puntos, int cuantosPuntos, ByteBuffer triangulos, int bytesTriangulos, boolean cambia);
    void dibujar(int[] malla, int indices);
    void pantalla();

    int NORMAL = 0, MOLDE = 1, VIDRIO = 2, SUMA = 3, PLANO = 4;
    void modo(int modo);
    void borrarTextura(int t); /** Suelta una malla que ya no se dibuja. */ void borrarMalla(int[] malla);
    void borrarLienzo(int l);
}
