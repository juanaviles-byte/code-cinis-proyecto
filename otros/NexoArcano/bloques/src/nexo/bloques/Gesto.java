package nexo.bloques;

import java.util.List;
import nexo.materia.*;

/** Algo que se hace con las manos dentro de una ventana: una dinámica o un artefacto. Mismos nombres que «Dinamica» del libro, para que conectarlos sea traducir y no rehacer. */
abstract class Gesto {
    final Interfaz u; /** La ventana de materia, en píxeles de interfaz. */ int x, y, an, al; /** Sin materia, la pantalla usa el panel entero. */ Materia materia; int[] px; int version = Lienzo.otraSerie(); float niega = 9;
    Gesto(Interfaz u) { this.u = u; }
    void ventana(int an, int al, Materiales t) { materia = new Materia(an, al, t); px = new int[an * al]; }
    /** El artefacto de la clase se llama como dice su ficha; lo demás pone su propio nombre. */ String titulo() { return u.clase.ficha.artefacto; } abstract void entrar(); void salir() {}
    /** El dedo, medido en la ventana. */
    boolean abajo(float vx, float vy) { return false; } void mueve(float vx, float vy) {} void arriba() {} /** Android quitó el dedo: se suelta sin que cuente. */ void corta() { arriba(); } void dos(float abre, float gira) {}
    /** Tocar una casilla del panel, y el botón de abajo. */
    void casilla(int i) {} void boton(int i) {}
    boolean ocupado() { return false; } String huella() { return ""; }
    void respuesta(boolean si, String razon) {}
    /** Pinta las casillas y textos en el recuadro que le toca. */
    abstract void panel(Lienzo l, int x, int y, int an, int al);
    /** Pinta el fondo quieto de la ventana. */
    abstract void fondo(Lienzo l, int x, int y);
    abstract void actualizar(float dt); void cosas(List<Cosa> c) {} /** El brillo de lo que hace el objeto, encima de todo lo suyo. */ void brillo(List<Cosa> c) {}
    /** Lugares que toca el guion de pruebas, en la ventana; los negativos son casillas. */ float[] guia(int i) { return null; }
    /** Dibujo propio de la ventana, para lo que se mueve debajo de la materia sin repintar toda la interfaz. */ Lienzo hoja; boolean hojaNueva = true; private int[] granos;
    void conHoja() { hoja = new Lienzo(materia.ancho, materia.alto, u.letra, u.clase.pintor); granos = new int[px.length]; }
    /** Vuelve a pintar «hoja»; se llama solo si «hojaNueva». */ void dibujar() {}
    void pintarMateria() {
        if (materia == null) return; if (hoja == null) { if (materia.pintar(px)) version = Lienzo.otraSerie(); return; } boolean otra = hojaNueva; if (otra) { hojaNueva = false; hoja.limpiar(); dibujar(); } if (!materia.pintar(granos) && !otra) return; version = Lienzo.otraSerie();
        for (int i = 0; i < px.length; i++) { int g = granos[i], f = g >>> 24; px[i] = f == 0 ? hoja.px[i] : f == 255 || hoja.px[i] == 0 ? g : Pintor.mezcla(hoja.px[i], g | 0xff000000, f / 255f); }
    }
}
