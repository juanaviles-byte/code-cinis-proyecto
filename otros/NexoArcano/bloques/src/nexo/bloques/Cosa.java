package nexo.bloques;

import nexo.motor.Mate;

/** Un objeto suelto que se mueve entero: su malla, dónde está y qué le pasa. */
final class Cosa {
    static final int MUNDO = 0, MANO = 1, INTERFAZ = 2; Forma forma; float[] matriz = Mate.identidad(); int lugar = MUNDO; boolean visible = true, clara; float luz = 15, encanto; int tinte;
    Cosa(Forma f, int lugar) { forma = f; this.lugar = lugar; }
}
