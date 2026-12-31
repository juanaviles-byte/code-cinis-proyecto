package nexo.motor;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Letra pixelada de la guía (Jersey 10), ya convertida en cuadritos al compilar. */
public final class Fuente {
    public static final int FILAS = 18, BASE = 14;
    static final class Letra { int avance; final int[] filas = new int[FILAS]; }
    private final Map<Integer, Letra> letras = new HashMap<>();

    public Fuente(InputStream e) throws IOException {
        BufferedReader r = new BufferedReader(new InputStreamReader(e, StandardCharsets.UTF_8));
        for (String l; (l = r.readLine()) != null; ) {
            String[] p = l.trim().split(" ");
            if (p.length != FILAS + 2) continue;
            Letra x = new Letra(); x.avance = Integer.parseInt(p[1]);
            for (int i = 0; i < FILAS; i++) x.filas[i] = Integer.parseInt(p[i + 2], 16);
            letras.put(Integer.parseInt(p[0]), x);
        }
    }
    Letra letra(int c) { if (c == 0xa0) c = ' '; Letra l = letras.get(c); return l != null ? l : letras.get((int) '?'); }
    public int ancho(String t, int escala) { int n = 0; for (int i = 0; i < t.length(); i++) n += letra(t.charAt(i)).avance; return n * escala; }
}
