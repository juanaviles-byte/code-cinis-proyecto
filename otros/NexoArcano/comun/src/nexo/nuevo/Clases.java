package nexo.nuevo;

import java.util.*;

/** Qué libro va con la clase que dice el juego. De la 25 en adelante manda el número: el nombre que las acompaña puede cambiar de una versión a otra. */
public final class Clases {
    private final Map<Integer, String> libros = new HashMap<>(); private String libro = ""; private int numero = -1; /** Un dato que solo llega con una clase, y cuál es. */ private final Map<String, Integer> pistas = new HashMap<>(); private int pista = -1;
    /** Renglones «número|libro», o «número|libro|dato que solo llega con ella». */
    public void suma(String t) { for (String l : t.split("\r?\n")) { String[] q = l.trim().split("\\|"); if (q.length < 2 || !q[0].matches("\\d{1,3}")) continue; int n = Integer.parseInt(q[0]); libros.put(n, q[1].trim()); if (q.length > 2) pistas.put(q[2].trim(), n); } }
    /** Anota lo que llega, «libro=…» o «clase=…». Verdadero si era una de las dos. */
    public boolean llega(String d) { if (d.startsWith("libro=")) libro = d.substring(6); else if (d.startsWith("clase=")) numero = Datos.numero(d.substring(6), -1); else return false; return true; }
    /** Mientras el juego no diga el número, un dato que solo trae una clase también la delata. Verdadero si cambió algo. */
    public boolean pista(String d) { int i = d.indexOf('='); Integer n = i < 0 ? null : pistas.get(d.substring(0, i)); if (n == null) return false; int va = i + 1 < d.length() ? n : pista == n ? -1 : pista; if (va == pista) return false; pista = va; return numero < 0; }
    /** El libro que toca; un nombre que nadie tiene si la app no trae esa clase; vacío si el juego no ha dicho nada. */
    public String toca() { int n = numero < 0 ? pista : numero; if (n < 25 || n == 43) return libro; String id = libros.get(n); return id == null ? "-" : id; }
}
