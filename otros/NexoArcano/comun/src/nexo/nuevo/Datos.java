package nexo.nuevo;

import java.util.*;

/** Lo que contó el juego, tal como llegó. Un dato que falta y uno vacío dicen lo mismo: no tiene. Lo escribe el hilo de la pantalla y lo leen también los que dibujan. */
public final class Datos {
    /** Lo que contó el juego de verdad, uno solo para toda la app. */ public static final Datos JUEGO = new Datos();

    /** Los nombres acordados con el juego. Lo demás se ignora. */
    public static final Set<String> NOMBRES = new LinkedHashSet<>(Arrays.asList("rango", "granos", "piel", "cuna", "marcas", "viaje", "mapa", "mapa-0", "mapa-1", "mapa-2", "mapa-3", "mapa-4", "mapa-5", "mapa-6", "mapa-7", "pueblos", "encargo", "cartas", "arcano", "mazo", "partes", "levantado", "tope", "trato", "brebaje", "almacen", "novedades"
        /* solo del autor */, "rostro", "rostros", "cuerpo", "cuerpos", "metal", "metal-ordenes", "metal-cuerpo", "ficha", "ficha-botones", "ficha-conjuros"
        ));
    private final Map<String, String> v = new java.util.concurrent.ConcurrentHashMap<>(); /** Sube con cada cambio. */ public volatile int cambio = 1;
    /** Un renglón «nombre=valor». Dice si era de aquí. */
    public boolean llega(String l) { int i = l.indexOf('='); if (i < 0 || !NOMBRES.contains(l.substring(0, i))) return false; String n = l.substring(0, i), x = l.substring(i + 1); if (!x.equals(v.put(n, x))) cambio++; return true; }
    public String de(String n) { return v.getOrDefault(n, ""); } public boolean hay(String n) { return !de(n).isEmpty(); }
    /** Los elementos de una lista, cada uno partido en sus partes. */ public List<String[]> lista(String n) { List<String[]> r = new ArrayList<>(); if (hay(n)) for (String e : de(n).split(";")) if (!e.isEmpty()) r.add(e.split("\\|", -1)); return r; }
    public String[] partes(String n) { return hay(n) ? de(n).split("\\|", -1) : new String[0]; }
    public static String en(String[] p, int i) { return i < p.length ? p[i] : ""; } public static int numero(String[] p, int i, int si) { return numero(en(p, i), si); }
    public static int numero(String s, int si) { try { return (int) Math.round(Double.parseDouble(s.trim())); } catch (NumberFormatException e) { return si; } }
    /** Para guardarlo entero y volver a leerlo. La ficha prestada no se guarda nunca. */ public String todo() { StringBuilder s = new StringBuilder(); v.forEach((a, b) -> { if (!a.startsWith("ficha")) s.append(a).append('=').append(b).append('\n'); }); return s.toString(); }
}
