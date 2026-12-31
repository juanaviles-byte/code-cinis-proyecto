package com.codecinis.core.herreria;

/**
 * Junta las dos mitades: el trato dice si se cumple y el mineral, qué se hace. Aquí no hay ninguna lista de parejas. Sin
 * Minecraft: la simulación en C hace esta misma cuenta y las pruebas revisan que den igual.
 */
public final class Motor {
    /** Lo que asoma rinde seis décimos de lo que manda. */
    public static final float ASOMA = .6F;

    /** Lo que una parte recuerda. Lo primero se guarda en la pieza; el resto, solo mientras se lleva. */
    public static final class Ranura {
        public int usos, cuenta, tipo;
        public int gotas, vez, lista, descansa, ultima = -400, pelea = -1;
        public float carga;
    }

    /** Lo que importa de una pieza para actuar: dos minerales, el que acompaña a cada uno en su mezcla, y sus tratos. */
    public static final class Pieza {
        public final int[] mineral = new int[2], acompana = new int[2], trato = new int[2];
        /** Lo que se entienden quien la lleva y cada mineral. Lo pone {@link Sintonia}; no cambia la fuerza. */
        public final int[] sintonia = new int[2];
        public final Ranura[] ranura = {new Ranura(), new Ranura()};
        public int partes, elegida;

        public Pieza(Aleacion uno, int tratoUno, Aleacion tres, int tratoTres, int cruz) {
            mineral[0] = uno.a;
            mineral[1] = tres.a;
            // «A punto» alterna con lo otro de su mezcla; si va puro, con el metal de la cruz.
            acompana[0] = uno.cuartos == 4 ? cruz : uno.b;
            acompana[1] = tres.cuartos == 4 ? cruz : tres.b;
            trato[0] = tratoUno;
            trato[1] = tratoTres;
            // Nunca más de dos efectos; el mismo mineral con el mismo trato cuenta una vez.
            partes = uno.a == tres.a && tratoUno == tratoTres ? 1 : 2;
        }
    }

    private Motor() { }

    /** Pasa un suceso por la pieza. Deja las obras en {@code sale} y devuelve cuántas son: 0, 1 o 2. */
    public static int pasa(Pieza z, Contexto c, Obra[] sale) {
        int n = 0;
        for (int k = 0; k < z.partes; k++) {
            Ranura r = z.ranura[k];
            Trato.oye(z.trato[k], c, r);
            Mineral.Dato d = Mineral.de(z.mineral[k]);
            boolean otro = false;
            if (z.trato[k] == Trato.A_PUNTO) {
                // Se turnan. Si el momento del que toca no llega en diez segundos, pasa el que sí calza.
                otro = r.vez == 1;
                if (Mineral.de(otro ? z.acompana[k] : z.mineral[k]).momento() != c.suceso && c.ahora - r.ultima >= 200) otro = !otro;
                if (otro) d = Mineral.de(z.acompana[k]);
            }
            if (c.suceso != d.momento() || c.ahora < r.descansa || d.medida() == Mineral.PROYECTIL && !c.proyectil || d.medida() == Mineral.CARGADO && !c.cargado) continue;
            Obra o = sale[n];
            o.limpia();
            o.sinFin = z.trato[k] == Trato.MOHOSO || z.trato[k] == Trato.ENNEGRECIDO && c.deuda < Trato.TOPE_DEUDA;
            float m = Mineral.medida(d.medida(), c, r, o.sinFin);
            if (m <= 0) continue;
            float mana = z.trato[k] != Trato.LAVADO && Mineral.seNota(d.cuando(), c, r) ? Sintonia.mana(z.sintonia[k]) : 0;
            // La que resbala no actúa, y tampoco gasta lo que el trato tenía junto.
            if (d.mana() == Mineral.RESBALA && mana > 0) continue;
            float f = Trato.fuerza(z.trato[k], k, z.elegida, c, r, o);
            if (f <= 0) continue;
            // Lo que no descansa no puede apurarse: ese apuro, o esa demora, se vuelve fuerza.
            if (d.descansa() == 0 && o.descanso > 0) f *= Math.min(1.6F, 1 / o.descanso);
            // Y si cae todo junto, lo que se suma también.
            if (m > 2) o.otraFuerza *= m / 2;
            o.mana *= mana;
            // La perezosa tarda la mitad más. Afín, repite antes.
            if (d.mana() == Mineral.PEREZA) o.descanso *= o.mana > 0 ? 1.5F : o.mana < 0 ? .8F : 1;
            if (z.trato[k] == Trato.A_PUNTO) r.vez = otro ? 0 : 1;
            r.usos++;
            r.ultima = c.ahora;
            r.pelea = c.pelea;
            r.descansa = c.ahora + (int) (d.descansa() * o.descanso);
            o.mineral = otro ? z.acompana[k] : z.mineral[k];
            o.trato = z.trato[k];
            o.verbo = o.reves ? d.verbo().reves() : d.verbo();
            o.vale = d.vale() * m * f * Trato.PESA[z.trato[k]] * (k == 0 ? 1 : ASOMA);
            o.otraFuerza *= Trato.PESA[z.trato[k]] * (k == 0 ? 1 : ASOMA);
            n++;
        }
        return n;
    }
}
