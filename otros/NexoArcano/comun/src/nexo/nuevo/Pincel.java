package nexo.nuevo;

/** Con qué se dibuja una página. La tablet lo hace con su pantalla y el PC con una imagen: la página es la misma. */
public interface Pincel {
    void caja(float x, float y, float w, float h, int color);
    /** Repite un cuadrado de «lado» puntos, ampliado sin suavizar. */ void trama(int[] px, int lado, float x, float y, float w, float h, float amplia);
    /** «y» es la línea de base. */ void texto(String t, float x, float y, float alto, int color);
    float ancho(String t, float alto);
    /** Hasta «suelta», nada se dibuja fuera. */ void recorta(float x, float y, float w, float h); void suelta();
}
