package com.codecinis.core.viva;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * El dibujo de lo vivo, leído de {@code assets/codecinis/viva/<clase>.json}: cubos de color sobre el jugador, su arma, su sombra
 * o el suelo. Sin Minecraft. Medidas en píxeles: 16 son un bloque.
 */
public final class Forma {
    /** Lo más que se dibuja a la vez de un jugador, con el traje entero. Lo que pase de ahí no se dibuja, y la prueba falla. */
    public static final int TOPE = 72;

    public enum Lugar { MANO, ARMA, ESPALDA, CABEZA, SUELO, SOMBRA, LUGAR, OTRA }
    public enum Mueve { QUIETO, RESPIRA, LATE, ONDEA, TIEMBLA, GIRA, ESTIRA }

    /** Un movimiento: qué, cada cuántos ticks se repite y cuánto. */
    public record Aire(Mueve mueve, float ritmo, float cuanto) { }

    public static final class Parte {
        public final Lugar lugar;
        /** Máscaras: en qué ánimos y modos se ve. */
        public final int animos, modos;
        public final int desde, hasta, gesto, dura;
        /** {@code vacia}: solo con la mano vacía, para no taparse con su instrumento. */
        public final boolean brilla, tenue, vacia;
        public final float[] eje;
        /** {@code fuera}: solo en tercera persona. {@code suelo}: toma el color del bloque que pisa. */
        public final boolean fuera, suelo;
        /** Inclinación fija en grados (x, y, z), una por ánimo; nulo si va derecha. */
        public final float[][] giro;
        /** Cuántos grados cede al correr, caer y golpear. Positivo, cuelga; negativo, se alza. */
        public final float pesa;
        /** Uno por ánimo. */
        public final Aire[] aires;
        /** De a siete: x, y, z, ancho, alto, fondo, color ARGB (como bits). */
        public final float[] cubos;
        public final int[] colores;

        Parte(ParteLeida p, int[] paleta) {
            lugar = p.donde;
            animos = mascara(p.animos);
            modos = mascara(p.modos);
            desde = p.desde;
            hasta = p.hasta;
            gesto = p.gesto;
            dura = p.dura;
            brilla = p.brilla;
            tenue = p.tenue;
            vacia = p.vacia;
            eje = p.eje == null ? new float[3] : p.eje;
            fuera = p.fuera;
            suelo = p.suelo;
            pesa = p.pesa;
            if (p.giro == null) giro = null;
            else {
                giro = new float[4][];
                for (int i = 0; i < 4; i++) if ((giro[i] = p.giro.get(Math.min(i, p.giro.size() - 1))).length != 3) throw new JsonSyntaxException("un giro son 3 números: x, y, z");
            }
            aires = new Aire[4];
            for (int i = 0; i < 4; i++) aires[i] = p.aire == null ? new Aire(Mueve.QUIETO, 1, 0) : aire(p.aire.get(Math.min(i, p.aire.size() - 1)));
            cubos = new float[p.cubos.size() * 6];
            colores = new int[p.cubos.size()];
            for (int i = 0; i < colores.length; i++) {
                float[] c = p.cubos.get(i);
                if (c.length != 7) throw new JsonSyntaxException("un cubo son 7 números: x, y, z, ancho, alto, fondo, color");
                System.arraycopy(c, 0, cubos, i * 6, 6);
                colores[i] = paleta[(int) c[6]];
            }
        }

        public int cuantos() { return colores.length; }

        public boolean seVe(int animo, int rango, int modo) { return (animos >> animo & 1) != 0 && (modos >> modo & 1) != 0 && rango >= desde && rango <= hasta; }

        private static int mascara(int[] v) {
            if (v == null) return -1;
            int m = 0;
            for (int i : v) m |= 1 << i;
            return m;
        }

        private static Aire aire(String s) {
            String[] p = s.trim().split(" +");
            return new Aire(Mueve.valueOf(p[0].toUpperCase(java.util.Locale.ROOT)), p.length > 1 ? Math.max(1, Float.parseFloat(p[1])) : 1, p.length > 2 ? Float.parseFloat(p[2]) : 0);
        }
    }

    private static final class ParteLeida {
        Lugar donde;
        int[] animos, modos;
        int desde, hasta = 4, gesto, dura = 10;
        boolean brilla, tenue, vacia, fuera, suelo;
        float pesa;
        List<float[]> giro;
        float[] eje;
        List<String> aire;
        List<float[]> cubos;
    }

    private static final class Hoja {
        List<String> paleta;
        List<ParteLeida> partes;
    }

    public static final Forma VACIA = new Forma(List.of());
    public final List<Parte> partes;

    private Forma(List<Parte> partes) { this.partes = partes; }

    public static Forma lee(Reader r) {
        Hoja h = new Gson().fromJson(r, Hoja.class);
        int[] paleta = new int[h.paleta.size()];
        for (int i = 0; i < paleta.length; i++) {
            // #RRGGBB, o #RRGGBBAA para las partes tenues.
            String s = h.paleta.get(i).substring(1);
            long v = Long.parseLong(s, 16);
            paleta[i] = s.length() == 8 ? (int) (v >> 8 | (v & 255) << 24) : (int) v | 0xFF000000;
        }
        List<Parte> l = new ArrayList<>();
        for (ParteLeida p : h.partes) {
            if (p.donde == null) throw new JsonSyntaxException("una parte no dice dónde va");
            if (p.donde == Lugar.LUGAR && p.gesto == 0) throw new JsonSyntaxException("LUGAR es solo para gestos");
            l.add(new Parte(p, paleta));
        }
        return new Forma(List.copyOf(l));
    }

    /** Lo más que podría verse a la vez, sin contar gestos: para la prueba del tope. */
    public int masCubos() {
        int mas = 0;
        for (int a = 0; a < 4; a++) for (int r = 0; r < 5; r++) for (int m = 0; m < 16; m++) {
            int n = 0;
            for (Parte p : partes) if (p.gesto == 0 && p.seVe(a, r, m)) n += p.cuantos();
            mas = Math.max(mas, n);
        }
        return mas;
    }
}
