package nexo.honor.app;

import android.graphics.Bitmap;
import java.util.*;
import nexo.bloques.Puente;

/** Las dos letras del proyecto, cada una con su vista. Cada frase se arma una vez y se guarda. */
final class Letras {
    static final int[] LIBRO = {3, 4, 6, 9, 30}, BLOQUES = {4, 6, 8, 12, 42}; private static final Map<Integer, int[]> SIGNOS = new HashMap<>(); boolean bloques;
    private final Map<String, Bitmap> hechas = new LinkedHashMap<String, Bitmap>(256, .75f, true) { @Override protected boolean removeEldestEntry(Map.Entry<String, Bitmap> e) { return size() > 400; } };
    static void abre(String t) { for (String l : t.split("\n")) { String[] p = l.trim().split(" "); if (p.length != 20) continue; int[] v = new int[19]; v[0] = Integer.parseInt(p[1]); for (int i = 0; i < 18; i++) v[i + 1] = Integer.parseInt(p[i + 2], 16); SIGNOS.put(Integer.parseInt(p[0]), v); } }
    int ancho(String t, int k) { if (bloques) return Puente.ancho(t) * BLOQUES[k]; int n = 0; for (int i = 0; i < t.length(); i++) n += signo(t.charAt(i))[0]; return n * LIBRO[k]; }
    int alto(int k) { return bloques ? 7 * BLOQUES[k] : 9 * LIBRO[k]; } int cuadro(int k) { return bloques ? BLOQUES[k] : LIBRO[k]; }
    int cabe(String t, int k, int max) { while (k > 0 && ancho(t, k) > max) k--; return k; } int cabeTodo(int k, int max, String... t) { for (String s : t) k = Math.min(k, cabe(s, k, max)); return k; }
    private static int[] signo(char c) { int[] s = SIGNOS.get((int) c); return s != null ? s : SIGNOS.get((int) '?'); }
    /** Un punto por cuadrito; en Bloques lleva la sombra de siempre si la letra es clara. */
    Bitmap frase(String t, int rgb, boolean sombra) {
        String k = (bloques ? sombra ? "s" : "b" : "l") + Integer.toHexString(rgb) + t; Bitmap b = hechas.get(k); if (b != null) return b; int an, al; int[] p;
        if (bloques) { an = Puente.ancho(t) + 2; al = 14; p = Puente.texto(t, rgb, sombra); } else { an = 1; for (int i = 0; i < t.length(); i++) an += signo(t.charAt(i))[0]; an += 16; al = 18; p = new int[an * al]; int x = 0; for (int i = 0; i < t.length(); i++) { int[] s = signo(t.charAt(i)); for (int f = 0; f < 18; f++) for (int q = 0; q < 16; q++) if ((s[f + 1] >> q & 1) != 0) p[f * an + x + q] = 0xff000000 | rgb; x += s[0]; } }
        b = Bitmap.createBitmap(p, an, al, Bitmap.Config.ARGB_8888); hechas.put(k, b); return b;
    }
}
