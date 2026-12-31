package nexo.honor.app;

/** Una hoja del libro. Dibuja en las medidas de la lámina y recibe el dedo en esas mismas medidas. */
abstract class Pantalla {
    static final int C = Pincel.C; final Lienzo l; Pantalla(Lienzo l) { this.l = l; }
    /** Al llegar. «trae» es lo que manda la hoja anterior, o nulo. */ void entra(Object trae) { } void sale() { }
    abstract void dibuja(Pincel p, float dt);
    /** Un dedo que no tocó un botón, o que lo arrastró. Verdadero si la hoja se lo queda. */ boolean baja(float x, float y) { return false; } void mueve(float x, float y) { } void sube(float x, float y, boolean toque) { }
    /** Deslizar la hoja: -1 a la derecha, 1 a la izquierda. */ void desliza(int hacia) { }
    /** Un toque corto donde no había nada. */ void afuera(float x, float y) { }
    /** Si tiene la costura viva a la izquierda. */ boolean cose() { return true; }
    /** Atrás. Falso si la hoja no tiene a dónde volver. */ boolean atras() { l.va("inicio", null); return true; }
    /** Mientras sea verdad, la pantalla va a toda velocidad. */ boolean viva() { return false; }
}
