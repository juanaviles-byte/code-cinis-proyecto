package nexo.motor;

import java.util.*;

/** Lee las formas que cada clase describe en su archivo y las convierte en objetos y adornos de la tapa. */
final class Formas {
    private Formas() {}
    /** Una forma: dónde va, de qué está hecha y sus medidas. */
    static final class Forma { String donde, material, tipo; char lado = '*'; float paso; int color; float luz; float[] n; }

    /** Material, textura, metal, aspereza y relieve. «gira» y «giram» son la parte que se mueve, de metal o de madera; «llama» parpadea. */
    static final String[] MATERIALES = {"metal", "cuero", "madera", "luz", "tela", "roca", "papel", "gira", "giram", "llama", "vidrio"};
    private static final int[] TEXTURA = {Texturas.METAL, Texturas.CUERO, Texturas.MADERA, Texturas.LISO, Texturas.TELA, Texturas.BLOQUE, Texturas.PERGAMINO, Texturas.METAL, Texturas.MADERA, Texturas.LISO, Texturas.LISO};
    private static final float[][] TRATO = {{.9f, 1.1f, 1}, {0, 1, 1}, {0, .9f, 1}, {0, 1, 0}, {0, 1, .3f}, {0, 1, 1}, {0, 1, .6f}, {.3f, 1, .5f}, {0, .9f, .7f}, {0, 1, 0}, {0, .12f, 0}};
    static int cual(String m) { for (int i = 0; i < MATERIALES.length; i++) if (MATERIALES[i].equals(m)) return i; throw new IllegalArgumentException(m); }
    static Escena.Pieza pieza(String n, int k) { Escena.Pieza p = new Escena.Pieza(n + ", " + MATERIALES[k], new Malla(), k == 10 ? Escena.VIDRIO : Escena.OPACO, TEXTURA[k], TRATO[k][0], TRATO[k][1], TRATO[k][2]); p.sombra = k != 10 && k != 9; return p; }

    /** «tipo color luz números». */
    static Forma leer(String[] p, int i) {
        Forma f = new Forma(); f.material = p[i]; cual(f.material); f.tipo = p[i + 1]; f.color = Integer.parseInt(p[i + 2], 16); f.luz = Float.parseFloat(p[i + 3]); f.n = new float[p.length - i - 4]; for (int k = 0; k < f.n.length; k++) f.n[k] = Float.parseFloat(p[i + 4 + k]);
        int n = f.n.length; boolean bien = f.tipo.equals("caja") ? n == 6 || n == 7 || n == 9 : f.tipo.equals("torno") ? n >= 9 && n % 2 == 1 : f.tipo.equals("aro") ? n == 7 : f.tipo.equals("tubo") && n >= 7 && n % 3 == 1; if (!bien) throw new IllegalArgumentException(f.tipo + " con " + n + " números"); return f;
    }

    static void poner(Malla m, Forma f, float[] base) {
        float[] n = f.n; int c = Malla.rgb(f.color, f.luz);
        switch (f.tipo) {
            case "caja": { float[] q = Mate.por(base, Mate.mover(n[0], n[1], n[2])); if (n.length > 8) q = Mate.por(q, Mate.girar((int) n[7], n[8])); m.en(q).caja(0, 0, 0, n[3], n[4], n[5], n.length > 6 ? n[6] : .12f, .1f, c); break; }
            case "torno": { // centro, eje (0 parado, 1 de frente, 2 acostado), lados y pares radio-altura
                float[] q = Mate.por(base, Mate.mover(n[0], n[1], n[2])); if (n[3] == 1) q = Mate.por(q, Mate.girar(0, 90)); else if (n[3] == 2) q = Mate.por(q, Mate.girar(2, -90)); m.en(q).torno(Arrays.copyOfRange(n, 5, n.length), (int) n[4], .1f, c); break; }
            case "aro": m.en(base).tubo(Objetos.aro(n[0], n[1], n[2], n[3], n[4], (int) n[6], 18, 0, Math.PI * 2), n[5], 1, 7, true, .1f, c); break; // centro, radios, grosor y plano (0 de pie, 1 acostado)
            default: m.en(base).tubo(Arrays.copyOfRange(n, 1, n.length), n[0], 1, 7, false, .1f, c); // grosor y puntos
        }
        m.en();
    }
}
