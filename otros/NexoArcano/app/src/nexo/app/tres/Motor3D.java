package nexo.app.tres;

import android.view.Surface;
import nexo.motor.Escena;

/** Un motor capaz de mostrar la escena. Todo se llama desde el hilo del libro. */
public interface Motor3D {
    String nombre();
    void superficie(Surface s, int ancho, int alto) throws Exception;
    void sinSuperficie();
    void nivel(int n);
    /** Falso si la gráfica iba atrasada y el cuadro se saltó. */
    boolean dibujar(Escena e, long nanos); /** Lo que tardó la última entrega a la pantalla. */ long espera();
    void cerrar();
}
