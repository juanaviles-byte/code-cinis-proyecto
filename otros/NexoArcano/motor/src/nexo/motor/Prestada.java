package nexo.motor;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

/** Un libro sin archivos propios: el inicial, con el nombre y los colores que le presten. Sin nombre queda en blanco. Vive solo en la memoria. */
public final class Prestada {
    private Prestada() { }
    private static final String NOMBRE = "prestada", NADA = "\u00a0"; private static final Pattern ID = Pattern.compile(NOMBRE + "\\d*"), COLOR = Pattern.compile("(?<![\\w.])[0-9a-f]{6}(?![\\w.])");
    private static String titulo = ""; private static int[] tonos; private static int vez;
    public static boolean es(String id) { return id.startsWith(NOMBRE); }
    /** Presta otro nombre y otros colores. Devuelve cómo se llama por dentro; cada vez es distinto, para que nadie use lo de antes. */
    public static synchronized String presta(String ficha) { int i = ficha.indexOf('|'); titulo = i < 0 ? ficha : ficha.substring(0, i); tonos = nexo.nuevo.Tonos.de(ficha); return NOMBRE + ++vez; }
    /** Los mismos archivos, más los del libro prestado. */
    static Recursos sobre(Recursos base) { return n -> { Matcher m = ID.matcher(n); if (!m.find()) return base.abrir(n); String real = n.replace(m.group(), "inicial"); return real.endsWith(".txt") ? new ByteArrayInputStream(cambia(real, m.group(), base.texto(real)).getBytes(StandardCharsets.UTF_8)) : base.abrir(real); }; }

    private static synchronized String cambia(String de, String id, String s) {
        boolean ficha = de.contains("fichas/"), aspecto = de.contains("aspectos/"), dibuja = false; String n = titulo.trim().isEmpty() ? NADA : titulo.trim(); StringBuilder r = new StringBuilder();
        for (String l : s.split("\r?\n")) { String t = l.trim(), k = t.contains(" ") ? t.substring(0, t.indexOf(' ')) : t;
            if (ficha) switch (k) { case "id": l = "id " + id; break; case "nombre": case "saludo": l = k + " " + n; break; case "frase": l = "frase " + NADA; break; case "brasa": if (t.startsWith("brasa viva") && tonos != null) { StringBuilder b = new StringBuilder("brasa viva"); for (int c : tonos) b.append(String.format(" %06x", c)); l = b.toString(); } break; default: }
            else if (aspecto && (dibuja || k.equals("dibujo"))) dibuja = !k.equals("fin");
            else if (k.equals("ayuda")) continue; else if (k.equals("pagina")) l = "pagina " + NADA + " | " + NADA;
            else if (tonos != null && k.equals("chispas")) l = String.format("chispas %06x %06x", tonos[4], tonos[3]);
            else if (tonos != null && !k.equals("papel") && !k.equals("tinta") && !l.matches("[.\\w]{16}")) { Matcher m = COLOR.matcher(l); StringBuffer b = new StringBuffer(); while (m.find()) m.appendReplacement(b, String.format("%06x", tine(Integer.parseInt(m.group(), 16), k.equals("panel") ? .25f : .7f, tonos[3]))); l = m.appendTail(b).toString(); }
            r.append(l).append('\n'); } if (aspecto && tonos != null) r.append(String.format("cuero %06x\n", tine(0x62564e, .9f, tonos[2]))); return r.toString();
    }
    private static int luz(int c) { return ((c >> 16 & 255) * 30 + (c >> 8 & 255) * 59 + (c & 255) * 11) / 100; }
    /** Con la misma luz de antes, llevado hacia el color que manda: lo que se leía se sigue leyendo. */
    private static int tine(int c, float t, int m) { int y = luz(c), ym = luz(m), r = 0; for (int s = 16; s >= 0; s -= 8) { float a = c >> s & 255, b = Math.max(0, Math.min(255, (m >> s & 255) * (y + 8f) / (ym + 8f))); r |= Math.round(a * (1 - t) + b * t) << s; } int ya = luz(r), q = 0; for (int s = 16; s >= 0; s -= 8) q |= Math.max(0, Math.min(255, (r >> s & 255) + y - ya)) << s; return q; }
}
