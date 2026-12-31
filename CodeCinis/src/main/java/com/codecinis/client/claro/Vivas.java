package com.codecinis.client.claro;

import java.util.function.Function;
import net.minecraft.client.resources.language.I18n;
import org.jetbrains.annotations.Nullable;

/**
 * Las clases de la base común ya dicen qué hace cada botón y si se puede ({@code <clave>.hace} y {@code <clave>.falta}). Aquí se
 * leen con la misma forma que las fichas, para que todas se vean igual. Sin la base no hace nada.
 */
public final class Vivas {
    /** @param puede 0 sí, 1 descansa, 2 falta Brasa, 3 falta otra cosa: el orden de la base */
    public record Accion(String clave, int puede) { }

    /** La pone quien integra: por GOLPE, ESPECIAL, L2, CONJURO_A, CONJURO_B, OFICIO, CAMBIA u ORDENA. */
    static Function<String, Accion> fuente = cual -> null;
    /** Lo que L2 hace según lo que se mira, y cómo se dice en la página. */
    private static final String[][] L2 = {{"l2_enemigo", "Al enemigo: "}, {"l2_aliado", "Al compañero: "}, {"l2_bloque", "Al bloque: "}, {"l2_aire", ""}};

    private static String de = "";
    private static int vuelta = -1;
    @Nullable private static Fichas.Clase clase;

    private Vivas() { }

    /** Los botones de la clase viva puesta, o nulo si no lleva una. Se arma una vez por clase. */
    @Nullable
    static Fichas.Clase clase() {
        Accion g = fuente.apply("GOLPE");
        if (g == null) return null;
        String raiz = g.clave.substring(0, g.clave.lastIndexOf('.') + 1);
        if (raiz.equals(de) && vuelta == Fichas.vuelta) return clase;
        de = raiz;
        vuelta = Fichas.vuelta;
        clase = new Fichas.Clase();
        pon("R2", false, false, raiz + "golpe", "GOLPE", "");
        pon("R2", true, false, raiz + "especial", "ESPECIAL", "");
        for (String[] x : L2) pon("L2", false, false, raiz + x[0], "L2", x[1]);
        pon("L2", false, true, raiz + "oficio", "OFICIO", "");
        pon("izquierda", false, false, raiz + "cambia", "CAMBIA", "");
        pon("derecha", false, false, raiz + "ordena", "ORDENA", "");
        return clase;
    }

    private static void pon(String boton, boolean mantiene, boolean agachado, String clave, String cual, String antes) {
        String hace = dice(clave + ".hace");
        if (!hace.isEmpty()) clase.cerrado.add(new Fichas.Boton(clave, boton, mantiene, agachado, antes.isEmpty() ? hace : antes + Character.toLowerCase(hace.charAt(0)) + hace.substring(1), "viva:" + cual, true, true));
    }

    /** Ese botón serviría ahora. L2 cambia de clave según lo que se mira: vale solo la que toca. */
    static boolean sirve(Fichas.Boton b) {
        Accion a = fuente.apply(b.cuando().substring(5));
        return a != null && a.puede == 0 && a.clave.equals(b.id());
    }

    /** Lo que dice la base de ese conjuro, o nulo si no es de la clase puesta. */
    @Nullable
    static Accion conjuro(String id) {
        for (String cual : new String[] {"CONJURO_A", "CONJURO_B"}) {
            Accion a = fuente.apply(cual);
            if (a != null && a.clave.equals("codecinis.page." + id)) return a;
        }
        return null;
    }

    /** El texto de esa clave, o vacío si nadie lo escribió. */
    static String dice(String clave) { return I18n.exists(clave) ? I18n.get(clave) : ""; }

}
