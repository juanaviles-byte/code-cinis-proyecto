package com.codecinis.core.hogar;

import java.util.*;
import java.util.function.Predicate;

/** Lo que una casa repite para verse de una sola persona: su madera, sus dos colores y de que hizo cada cosa. */
public final class Estilo {
    public final Tipo tipo; public final String madera, color, otro; private final Tipo origen; private final Predicate<String> existe; private final Random r; private final Map<String, String> fijo = new HashMap<>();

    Estilo(Libro l, Tipo t, Quien q, Predicate<String> existe, Map<String, Integer> vistos, Random r) {
        tipo = t; this.existe = existe; this.r = r; madera = raro(t.maderas, "m:", vistos, r); String[] c = raro(t.colores, "c:", vistos, r).split(" "); color = c[0]; otro = c[1];
        Tipo o = null; for (String p : q.pasado()) if (p.startsWith("vino_de:")) { o = l.tipos.get(p.substring(8)); break; } origen = o;
    }
    /** Entre lo que se puede, lo que menos se ha visto en esta aldea. */
    private static String raro(List<String> l, String k, Map<String, Integer> vistos, Random r) { String m = null; double mejor = 1e9; for (String x : l) { double n = vistos.getOrDefault(k + x, 0) + r.nextDouble() * .9; if (n < mejor) { mejor = n; m = x; } } return m; }

    /** Pone un bloque de verdad en vez de «$cosa». Las direcciones quedan con @, hasta saber contra que pared va. Nulo si no hay con que. */
    String resuelve(String s) { return resuelve(s, 0); }
    private String resuelve(String s, int hondo) {
        if (hondo > 5) return null; String extra = null, props = null; int b = s.indexOf('|'); if (b >= 0) { extra = s.substring(b + 1); s = s.substring(0, b); } if (extra != null) extra = extra.replace("{t}", tipo.id).replace("{c}", color).replace("{m}", madera); int c = s.indexOf('['); if (c >= 0) { props = s.substring(c + 1, s.length() - 1); s = s.substring(0, c); }
        if (s.startsWith("$")) {
            boolean cada = s.endsWith("*"); String k = s.substring(1, s.length() - (cada ? 1 : 0)); Tipo de = tipo; if (k.startsWith("origen.")) { if (origen == null) return null; de = origen; k = k.substring(7); }
            String v = cada ? null : fijo.get(k + de.id); if (v == null) { List<String> l = new ArrayList<>(); for (String x : de.cosa(k)) { String z = resuelve(x, hondo + 1); if (z != null) l.add(z); } if (l.isEmpty()) return null; v = l.get(r.nextInt(l.size())); if (!cada) fijo.put(k + de.id, v); }
            return junta(v, props, extra);
        }
        s = s.replace("{m}", madera).replace("{c}", color).replace("{d}", otro); if (!s.equals("air") && !s.equals(Bloque.MARCO) && !existe.test(s)) return null;
        return s + (props == null ? "" : "[" + props + "]") + (extra == null ? "" : "|" + extra);
    }
    /** Lo de afuera manda sobre lo que ya traia. */
    private static String junta(String v, String props, String extra) {
        String e = null; int b = v.indexOf('|'); if (b >= 0) { e = v.substring(b + 1); v = v.substring(0, b); } if (extra != null) e = extra; if (props != null && !v.equals("air")) { int c = v.indexOf('['); if (c < 0) v += "[" + props + "]"; else { Map<String, String> m = new LinkedHashMap<>(); for (String x : (v.substring(c + 1, v.length() - 1) + "," + props).split(",")) { String[] q = x.split("="); m.put(q[0], q[1]); } StringBuilder z = new StringBuilder(v.substring(0, c)).append('['); m.forEach((k, w) -> z.append(z.charAt(z.length() - 1) == '[' ? "" : ",").append(k).append('=').append(w)); v = z.append(']').toString(); } }
        return e == null ? v : v + "|" + e;
    }

    static final String[] CARA = {"north", "east", "south", "west"}; private static final String[] LOCAL = {"@atras", "@der", "@frente", "@izq"};
    /** Gira lo que quedo con @ segun la pared de fondo ({@code k}, 0 norte, a la derecha) y si va en espejo. */
    static String gira(String s, int k, boolean espejo) {
        if (s.indexOf('@') < 0) return s; for (int j = 0; j < 4; j++) s = s.replace(LOCAL[j], CARA[((espejo && (j & 1) == 1 ? 4 - j : j) + k) % 4]);
        return s.replace("@x", k % 2 == 0 ? "x" : "z").replace("@z", k % 2 == 0 ? "z" : "x");
    }
}
