package nexo.bloques;

import java.util.List;
import nexo.materia.Accion;

/** Los granos de «Accion» en Bloques: cubitos del color del libro, y uno de cada tres con luz. */
final class Brillo {
    private static final float R = 46; private final Interfaz u; private final Accion accion; private final Cosa cosa = new Cosa(new Forma(), Cosa.INTERFAZ); private final float[] o = new float[5];
    private Brillo(Interfaz u, Accion a) { this.u = u; accion = a; } /** Nada, si el objeto de ese libro no ataca, cura, protege ni sujeta. */ static Brillo de(Interfaz u, String clase) { Accion a = Accion.de(clase); return a == null ? null : new Brillo(u, a); }
    void pon(List<Cosa> l, float cx, float cy, float t) {
        if (t >= Accion.DURA) return; Forma f = cosa.forma; f.vaciar(); Pintor.Tela lisa = u.clase.pintor.de("blanco"); int base = Lienzo.tono(0xff000000 | u.clase.ficha.brasa[0][2], .34f);
        for (int i = 0; i < Accion.GRANOS; i++) if (accion.grano(i, t, o)) { float x = o[0] * R, y = o[1] * R, z = o[2] * R * .6f, m = o[3] * R / 2; boolean luz = o[4] > 0; f.caja(x - m, y - m, z - m, x + m, y + m, z + m, lisa, luz ? Lienzo.tono(0xff000000 | accion.brillo, .4f + .6f * o[4]) : base, luz, 2 | 8 | 16 | 32); } f.listo(); cosa.matriz = accion == Accion.SUJETA ? nexo.motor.Mate.por(u.lugarPlano(cx, cy, 40), nexo.motor.Mate.girar(0, 32)) : u.lugarPlano(cx, cy, 40); /* de frente, un anillo se vería como una raya */ l.add(cosa);
    }
}
