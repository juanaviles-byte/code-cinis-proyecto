package nexo.rostro;

import java.util.*;

/** Un gesto de la máscara, de 36 por 36 cuadritos: color, si tiene luz propia y si queda hundido. Lo leen el libro y Bloques. */
public final class Rostro {
    public static final int LADO = 36; public static final byte METAL = 0, LUZ = 1, HONDO = 2;
    public final int[] color = new int[LADO * LADO]; public final byte[] que = new byte[LADO * LADO];

    public static Map<String, Rostro> leer(String texto) {
        Map<String, Rostro> todos = new LinkedHashMap<>(); int[] tinta = new int[128]; Rostro r = null; int y = 0;
        for (String l : texto.split("\r?\n")) {
            if (l.isEmpty() || l.startsWith("#")) continue; String[] p = l.split(" ");
            if (p[0].equals("color")) tinta[p[1].charAt(0)] = Integer.parseInt(p[2], 16); else if (p[0].equals("gesto")) { todos.put(p[1], r = new Rostro()); y = 0; }
            else { if (r == null || y >= LADO || p[0].length() != LADO) throw new IllegalArgumentException("máscara: " + l); for (int x = 0; x < LADO; x++) { char c = p[0].charAt(x); int i = y * LADO + x; r.color[i] = tinta[c]; r.que[i] = c < 'a' ? LUZ : p[1].charAt(x) == '.' ? HONDO : METAL; } y++; }
        }
        return todos;
    }
    /** Cuánto sale cada cuadrito, de 0 a 1: el metal claro sobresale y lo oscuro se hunde. */
    public float alto(int i) { int c = color[i]; if (que[i] == HONDO) return 0; float s = ((c >> 16 & 255) + (c >> 8 & 255) + (c & 255)) / 765f; return que[i] == LUZ ? .30f : s < .14f ? .16f : Math.min(1, .42f + s); }
}
