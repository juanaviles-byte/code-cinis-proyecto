package nexo.motor;

/** Algo que vive en un pliego del libro. Solo la del pliego abierto se mueve; las demás no gastan nada. */
abstract class Dinamica {
    final Escena e; Dinamica(Escena e) { this.e = e; }
    void entrar() {} void salir() {}
    /** El dedo ya está en e.tocaX y e.tocaZ. Devuelve si se quedó con el gesto. */
    boolean abajo(float x, float y, float asp) { return false; } void mueve(float x, float y, float asp) {} void arriba() {}
    /** Dos dedos: cuánto se abren y cuánto giran, en grados. */
    void dos(float abre, float gira) {}
    /** Android cortó el gesto, o entró un segundo dedo: se suelta sin confirmar nada. */ void corta() { dos(1, 0); } /** Ya no se ve: guarda sus piezas sin perder lo hecho. */ void oculta() {}
    /** Lugares que toca el guion de pruebas. */ float[] guia(int i) { return null; }
    /** Usa el arrastre de lado en el centro de la página: ahí no se pasa la hoja. */ boolean deLado() { return false; } /** Bajo el dedo hay algo suyo que se arrastra, aunque esté cerca del borde. */ boolean suyo() { return false; } /** Con el libro acostado: justo bajo el dedo hay algo que se arrastra, así que la hoja no se vuelve. */ boolean encima(float x, float y, float asp) { return false; }
    void boton(int i) {} /** Guarda siempre el lugar de los botones, para que la escena no salte cuando aparecen. */ boolean reserva() { return false; }
    /** A medio hacer: no se puede pasar la hoja ni cambiar de clase. */ boolean ocupada() { return false; } /** Lo que no debe perderse al girar la pantalla. */ String huella() { return ""; }
    /** Lo que decide el juego. La razón nunca se muestra como aviso: cambia el gesto. */
    void respuesta(boolean si, String razon) {} /** Pidió grabar un dibujo y el juego aún no contesta. */ boolean aguarda() { return false; }
    /** «esta» va de 0 a 1: aparece al quedar abierto el pliego y se retira al pasar la hoja. */
    abstract void actualizar(float dt, float esta);
}
