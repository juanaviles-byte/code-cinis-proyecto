package nexo.ficha;

import java.util.*;

/** Lo que una clase tiene igual en todas partes: nombre, pilares, frase de la portada, artefacto y colores de la brasa. Cada vista pone después su propio dibujo. */
public final class Ficha {
    /** Los tres estados de la brasa. */ public static final int VIVA = 0, APAGADA = 1, MALA = 2; public static final String[] ESTADOS = {"viva", "apagada", "mala"};
    public String id = "", nombre = "", /** Lo que dice arriba la portada; casi siempre, el nombre. */ saludo = "", frase = "", artefacto = ""; public String[] pilares = {};
    /** Cinco tonos por estado: dos hondos, el calor de abajo, el que manda y el más vivo. */ public final int[][] brasa = new int[3][];

    public static Ficha leer(String texto) {
        Ficha f = new Ficha(); for (String r : texto.split("\r?\n")) { r = r.trim(); if (r.isEmpty() || r.startsWith("#")) continue; int c = r.indexOf(' '); if (c < 0) throw new IllegalArgumentException("ficha: " + r); String k = r.substring(0, c), v = r.substring(c + 1).trim();
            switch (k) { case "id": f.id = v; break; case "nombre": f.nombre = v; break; case "saludo": f.saludo = v; break; case "pilares": f.pilares = v.split("\\s+"); break; case "frase": f.frase = v; break; case "artefacto": f.artefacto = v; break;
                case "brasa": { String[] p = v.split("\\s+"); int e = Arrays.asList(ESTADOS).indexOf(p[0]); if (e < 0 || p.length != 6) throw new IllegalArgumentException("ficha: " + r); f.brasa[e] = new int[5]; for (int i = 0; i < 5; i++) f.brasa[e][i] = Integer.parseInt(p[i + 1], 16); break; } default: throw new IllegalArgumentException("ficha: no conozco «" + k + "»"); } }
        if (f.id.isEmpty() || f.nombre.isEmpty() || f.frase.isEmpty() || f.brasa[0] == null || f.brasa[1] == null || f.brasa[2] == null) throw new IllegalArgumentException("ficha incompleta: " + f.id); if (f.saludo.isEmpty()) f.saludo = f.nombre; return f;
    }
    /** Los renglones con algo escrito: así se lee «lista.txt», que manda en el orden de los libros en todas partes. */
    public static List<String> lista(String texto) { List<String> q = new ArrayList<>(); for (String l : texto.split("\r?\n")) if (!l.trim().isEmpty()) q.add(l.trim()); return q; }
}
