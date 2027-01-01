package com.codecinis.core;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Las clases que estan en juego. Las otras quedan en suspension: no se borra nada de ellas ni de quien ya las lleva. */
public final class Activas {
    public static final Set<Integer> SON = lee();
    private Activas() { }

    /** Si el juego la ofrece hoy. */
    public static boolean es(int clase) { return SON.contains(clase) && Edicion.existe(clase); }

    private static Set<Integer> lee() {
        try (InputStream en = Activas.class.getResourceAsStream("/assets/codecinis/dos_libros/activas.txt"); BufferedReader r = new BufferedReader(new InputStreamReader(en, StandardCharsets.UTF_8))) {
            Set<Integer> s = new TreeSet<>(); r.lines().map(String::trim).filter(x -> !x.isEmpty() && x.charAt(0) != '#').forEach(x -> s.add(Integer.parseInt(x))); return Collections.unmodifiableSet(s);
        } catch (IOException e) { throw new UncheckedIOException("falta activas.txt", e); }
    }
}
