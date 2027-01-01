package com.codecinis.core;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * Una partida de una sola clase. La pide un archivo del juego, {@code config/codecinis-edicion.txt}, con una linea {@code clase=3}. Sin
 * el, todo sigue igual. Con el, se empieza con esa clase, el libro no ofrece otra y queda fuera lo que no es para esa partida. No borra
 * nada: si el archivo se quita, vuelve todo. Un mundo que ya tenia lo otro lo conserva guardado.
 */
public final class Edicion {
    private static int una = -1; private static boolean leida;
    private Edicion() { }

    /** Lo primero que hace el mod al cargar. */
    public static void lee(Path carpeta) { int n = -1; try { Path a = carpeta.resolve("codecinis-edicion.txt"); if (Files.isRegularFile(a)) n = de(Files.readAllLines(a)); } catch (IOException | RuntimeException e) { /* ilegible: la de siempre */ } una = n; leida = true; }
    static int de(List<String> l) { for (String s : l) { String t = s.trim().toLowerCase(Locale.ROOT).replace(" ", ""); if (t.startsWith("clase=")) try { int n = Integer.parseInt(t.substring(6)); return suelta(n) ? n : -1; } catch (NumberFormatException e) { return -1; } } return -1; }
    /** Solo las que se pueden nombrar: ninguna pagina cerrada se abre con un archivo. */ private static boolean suelta(int n) { return n >= 0 && n <= 24 || n == 45; }

    /** La unica clase de esta partida, o −1. */ public static int clase() { return una; }
    public static boolean hay() { return una >= 0; }
    /** Si esa clase se puede llevar aqui. */ public static boolean ofrece(int clase) { return una < 0 || clase == una; }
    /** Si esa clase existe aqui, aunque sea de otro: los demas libros siguen en el mundo. */ public static boolean existe(int clase) { return una < 0 || suelta(clase); }

    private static final Set<String> FUERA = Set.of("mesa_de_costura", "parte", "cama_de_siembra", "percha", "pila", "espora_de_esbirro", "sombrero_de_esbirro", "costra", "vela_negra", "hueco", "cuenco", "hilo_rojo", "huso", "carrete", "campanilla", "venda_escrita", "peto_que_aprende", "pulso", "mascara", "viste", "atril_de_clases");
    /** Una cosa del mod que en esta partida no se hace ni se muestra. {@code clases}: los nombres de las cosas de cada clase, por numero. */
    public static boolean esconde(String cosa, Map<String, Integer> clases) { if (una < 0) return false; String n = cosa.substring(cosa.lastIndexOf('/') + 1); Integer de = clases.get(n); if (de != null) return de != una; if (cosa.startsWith("pulso/")) return true; if (n.startsWith("mano_")) return !n.equals("mano_" + una); return FUERA.contains(n); }

    /** Los capitulos del libro que no van. */
    private static final Set<String> CAPITULOS = Set.of("cuerpos", "clases", "hongos", "red", "rostro", "criaturas", "pegadas", "vacio", "pulso", "almacen", "metal"), NOTAS = Set.of("cuerpos", "clases", "hongos", "pulso", "sin_contar", "ingeniero", "almacen");
    public static boolean capitulo(String c) { return una < 0 || !CAPITULOS.contains(c); }
    public static boolean nota(String c) { return una < 0 || !NOTAS.contains(c); }

    /** Para las pruebas. */ static void pon(int n) { una = n; }
}
