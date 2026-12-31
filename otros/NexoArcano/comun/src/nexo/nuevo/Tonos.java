package nexo.nuevo;

import java.util.*;

/** Los cinco colores que manda el juego. */
public final class Tonos {
    private Tonos() { }
    /** Los colores de «título|a,b,c,d,e»: tres de fondo y dos de acento, cada grupo del más hondo al más claro. Nada si no son cinco. */
    public static int[] de(String ficha) { int i = ficha.indexOf('|'); if (i < 0) return null; String[] p = ficha.substring(i + 1).split(","); if (p.length != 5) return null; Integer[] r = new Integer[5]; try { for (int k = 0; k < 5; k++) { String s = p[k].trim().replace("#", "").replace("0x", ""); r[k] = s.matches("[0-9a-fA-F]{6}") ? Integer.parseInt(s, 16) : (int) Long.parseLong(s) & 0xffffff; } } catch (NumberFormatException e) { return null; } Arrays.sort(r, 0, 3, Comparator.comparingInt(Tonos::luz)); Arrays.sort(r, 3, 5, Comparator.comparingInt(Tonos::luz)); int[] q = new int[5]; for (int k = 0; k < 5; k++) q[k] = r[k]; return q; }
    private static int luz(int c) { return ((c >> 16 & 255) * 30 + (c >> 8 & 255) * 59 + (c & 255) * 11) / 100; }
}
