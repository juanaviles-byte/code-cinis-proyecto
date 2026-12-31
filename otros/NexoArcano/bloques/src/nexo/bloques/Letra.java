package nexo.bloques;

import java.io.*;
import java.util.*;

/** Letra pixelada propia, dibujada a mano en «letra.txt». Las tildes se arman aquí: así cada signo se dibuja una sola vez. */
final class Letra {
    static final int ALTO = 10, SOBRE = 2;
    /** Filas desde dos por encima de la mayúscula; cada una es una fila de bits, con el primero a la izquierda. */
    static final class Signo { int ancho; final int[] filas = new int[12]; }
    private final Map<Character, Signo> signos = new HashMap<>();

    Letra(String texto) {
        for (String l : texto.split("\r?\n")) {
            if (l.length() < 3 || l.startsWith("# ")) continue; Signo s = new Signo(); String[] f = l.substring(2).split("/", -1);
            if (l.charAt(0) == '/') f = l.substring(2).split("/", -1);
            for (int i = 0; i < f.length && i + SOBRE < 12; i++) for (int x = 0; x < f[i].length(); x++) { if (f[i].charAt(x) == '#') s.filas[i + SOBRE] |= 1 << x; s.ancho = Math.max(s.ancho, x + 1); }
            signos.put(l.charAt(0), s);
        }
        String con = "áéíóúÁÉÍÓÚ", sin = "aeıouAEIOU"; for (int i = 0; i < 10; i++) tilde(con.charAt(i), sin.charAt(i), 0);
        tilde('ñ', 'n', 1); tilde('Ñ', 'N', 1); tilde('ü', 'u', 2); Signo e = new Signo(); e.ancho = 3; signos.put(' ', e);
    }
    private void tilde(char c, char base, int cual) {
        Signo b = signos.get(base), s = new Signo(); s.ancho = b.ancho; System.arraycopy(b.filas, 0, s.filas, 0, 12); boolean chica = Character.isLowerCase(c); int f = chica ? 2 : 0;
        if (cual == 0) { if (b.ancho == 1) { s.ancho = 2; for (int i = 0; i < 12; i++) s.filas[i] = b.filas[i]; s.filas[f] |= 2; s.filas[f + (chica ? 1 : 0)] |= chica ? 1 : 0; if (chica) s.filas[f] = 2; } else if (chica) { s.filas[f] |= 8; s.filas[f + 1] |= 4; s.filas[f] &= 8; s.filas[f + 1] = 4; } else { s.filas[0] |= b.ancho > 3 ? 8 : 4; s.filas[1] |= b.ancho > 3 ? 4 : 2; } }
        else if (cual == 1) { if (chica) { s.filas[2] = 0b01010; s.filas[2] = 0b10110; s.filas[3] = 0; s.filas[2] = 0b01110; } else { s.filas[0] = 0b01110; } }
        else s.filas[2] = 0b01010;
        signos.put(c, s);
    }
    Signo de(char c) { if (c == 0xa0) c = ' '; Signo s = signos.get(c); if (s == null && Interfaz.tolera) return signos.get(' '); if (s == null) throw new IllegalArgumentException("falta dibujar el signo «" + c + "»"); return s; }
    int ancho(String t, boolean negra) { int n = 0; for (int i = 0; i < t.length(); i++) n += de(t.charAt(i)).ancho + (negra ? 2 : 1); return Math.max(0, n - 1); }
    /** Corta un texto en renglones que caben en «ancho» píxeles. */
    List<String> partir(String t, int ancho, boolean negra) {
        List<String> r = new ArrayList<>(); StringBuilder b = new StringBuilder();
        for (String p : t.split(" ")) { String q = b.length() == 0 ? p : b + " " + p; if (ancho(q, negra) > ancho && b.length() > 0) { r.add(b.toString()); b = new StringBuilder(p); } else b = new StringBuilder(q); }
        if (b.length() > 0) r.add(b.toString()); return r;
    }
}
