package com.codecinis.core.herreria;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cómo se ve cada mineral y cada trato, leído de «materia.txt». Un mineral son cuatro colores y un grano; un trato, una capa y
 * una manera de moverse. Se combinan solos: nadie dibuja un material. Sin Minecraft: la misma cuenta en el juego, en la tablet y
 * en las láminas. Los números son los de {@link Aleacion#MATERIAL} y {@link Trato}.
 */
public final class Materia {
    /** Granos que se sueltan en un golpe, como máximo. */
    public static final int SUELTOS = 12;
    /** Cuadros del juego que dura un movimiento con «d» igual a 1. */
    public static final int DURA = 12;
    private static final int G = 16, LARGO = 48, APARTE = 46;
    private static final int TODO = 0, ORILLA = 1, LINEA = 2, CENTRO = 3;

    /** @param color de claro a oscuro @param grano 16 por 16, de 0 a 3 @param talla 16 por 16: 0 nada, 1 con luz, 2 de frente, 3 en sombra */
    public record Mineral(String clave, int[] color, byte[] grano, byte[] talla) { }

    /** @param capa 16 por 48: 0 nada, 1 claro, 2 oscuro, 3 y 4 tintes, 5 aclara un paso, 6 oscurece un paso */
    public record Trato(String clave, int donde, int cuanto, int tinte, int hondo, byte[] capa, Paso[] paso) { }

    /** Un sumando del movimiento: a qué se suma, cuánto, y las señales que lo multiplican. */
    private record Paso(char a, float por, char[] signo, float[] num) { }

    private static final Trato SIN = new Trato("ninguno", TODO, 0, 0, 0, null, lee("x:.5 x:.6*r*u y:.25*v y:-.5*uu y:.2*q z:.4*w*u t:.1*i d:.7 s:-.5*u"));
    private final List<Mineral> minerales = new ArrayList<>();
    private final List<Trato> tratos = new ArrayList<>(List.of(SIN));

    private float[] corre = {0, -.34F};

    private Materia() { }

    public static Materia lee(Reader de) throws IOException {
        Materia m = new Materia();
        Map<String, byte[]> tallas = new HashMap<>();
        BufferedReader r = new BufferedReader(de);
        for (String l; (l = r.readLine()) != null; ) {
            if (l.isBlank() || l.charAt(0) == '#') continue;
            String[] p = l.trim().split(" +");
            switch (p[0]) {
                case "talla" -> tallas.put(p[1], cifras(p[2], G * G));
                case "mineral" -> m.minerales.add(new Mineral(p[1], new int[] {rgb(p[3]), rgb(p[4]), rgb(p[5]), rgb(p[6])}, cifras(p[7], G * G), tallas.get(p[2])));
                case "trato" -> {
                    int c = p[2].indexOf(':');
                    String donde = c < 0 ? p[2] : p[2].substring(0, c);
                    m.tratos.add(new Trato(p[1], switch (donde) { case "orilla" -> ORILLA; case "linea" -> LINEA; case "centro" -> CENTRO; default -> TODO; },
                            c < 0 ? 0 : Integer.parseInt(p[2].substring(c + 1)), rgb(p[3]), rgb(p[4]), cifras(p[5], G * LARGO), lee(l.substring(l.indexOf(p[5]) + p[5].length()).trim())));
                }
                default -> throw new IOException("materia: " + p[0]);
            }
        }
        m.corrientes();
        return m;
    }

    private static Materia comun;

    /** La del mod, leída una sola vez. Si faltara el archivo, el juego sigue: sale un único mineral gris. */
    public static synchronized Materia comun() {
        if (comun != null) return comun;
        try (java.io.InputStream en = Materia.class.getResourceAsStream("/assets/codecinis/herreria/materia.txt")) {
            if (en == null) throw new IOException("falta materia.txt");
            comun = lee(new java.io.InputStreamReader(en, java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            System.err.println("Code Cinis: no se pudo leer materia.txt: " + e);
            comun = new Materia();
            comun.minerales.add(new Mineral("hierro", new int[] {0xD8DCE0, 0xA9ADB4, 0x6E727A, 0x44474D}, new byte[G * G], new byte[G * G]));
        }
        return comun;
    }

    /** El número de una clave, o -1. */
    public int numero(String clave) {
        for (int i = 0; i < minerales.size(); i++) if (minerales.get(i).clave().equals(clave)) return i;
        return -1;
    }

    public int minerales() { return minerales.size(); }
    public int tratos() { return tratos.size(); }
    /** Con un número desconocido, el primero: nunca se cae el dibujo. */
    public Mineral mineral(int i) { return minerales.get(i < 0 || i >= minerales.size() ? 0 : i); }
    public Trato trato(int i) { return tratos.get(i < 0 || i >= tratos.size() ? 0 : i); }

    // ---------------------------------------------------------------- la pieza

    /**
     * El color de un grano de la pieza ya fría. «mineral», el que manda en cada parte. «manda» es el trato de la primera parte y
     * cubre toda la pieza menos la tercera; «asoma», el de la tercera, y cubre solo esa.
     */
    public int frio(Hoja h, int[] mineral, int manda, int asoma, int x, int y) {
        int parte = h.parte(x, y);
        Mineral m = mineral(mineral[parte]);
        int g = m.grano[(y & 15) * G + (x + 8 & 15)], orilla = orilla(h, x, y);
        Trato t = trato(parte == 2 ? asoma : manda);
        int c = t.capa == null || !cabe(t, orilla) ? 0 : t.capa[Math.min(LARGO - 1, y) * G + (x + 8 & 15)];
        // El borde de la pieza siempre es más oscuro, y a la izquierda lleva un filo de luz: así se lee la forma antes que el grano.
        int col = pinta(m, t, g, c);
        if (orilla == 0) return mezcla(c == 3 || c == 4 ? t.hondo : m.color[Math.max(2, c == 5 ? g - 1 : g)], 0x08080A, h.hay(x - 1, y) ? .5F : .28F);
        return c == 0 && !h.hay(x - 2, y) ? mezcla(col, m.color[0], .45F) : col;
    }

    /**
     * La pieza al rojo: base oscura y cerca de un tercio de los granos con el ámbar de forjar. Cada trato corre a su manera: hacia
     * dónde van sus granos al golpear es hacia dónde corren aquí. Sin trato, baja derecho.
     */
    public int alRojo(Hoja h, int[] mineral, int trato, int x, int y, int ticks) {
        int cx = x + (int) (corre[Math.max(0, Math.min(tratos.size() - 1, trato)) * 2] * ticks), cy = y + (int) (corre[Math.max(0, Math.min(tratos.size() - 1, trato)) * 2 + 1] * ticks);
        int n = cx * 374761393 + cy * 668265263;
        n = (n ^ n >>> 13) * 1274126177;
        n ^= n >>> 16;
        if (Math.floorMod(n, 3) == 0) return (n >>> 8 & 3) == 0 ? 0xFFC46A : 0xFF9632;
        return mezcla(0x6A2410, mineral(mineral[h.parte(x, y)]).color[3], .25F);
    }

    /** Hacia dónde corre cada trato al rojo, en granos por cuadro: sale de su propio movimiento. */
    private void corrientes() {
        corre = new float[tratos.size() * 2];
        float[] a = new float[6], b = new float[6];
        for (int t = 0; t < tratos.size(); t++) {
            float x = 0, y = 0;
            if (t > 0) for (int n = 0; n < SUELTOS; n++) {
                suma(t, n, .2F, 3, a);
                suma(t, n, .8F, 3, b);
                x += b[0] - a[0];
                y += b[1] - a[1];
            }
            float l = (float) Math.sqrt(x * x + y * y);
            corre[t * 2] = l < .5F ? 0 : -.34F * x / l;
            corre[t * 2 + 1] = l < .5F ? -.34F : .34F * y / l;
        }
    }

    /** El trozo en bruto: 0 si ahí no hay nada. Con trato, muestra también su capa. */
    public int bruto(int mineral, int trato, int x, int y) {
        Mineral m = mineral(mineral);
        int cara = x < 0 || y < 0 || x >= G || y >= G ? 0 : m.talla[y * G + x];
        if (cara == 0) return 0;
        Trato t = trato(trato);
        int c = t.capa == null || t.donde == LINEA ? 0 : t.donde == ORILLA && cara == 2 ? 0 : t.capa[(y + 6) * G + x], g = m.grano[y * G + x];
        int col = pinta(m, t, g, c);
        return 0xFF000000 | (cara == 1 ? mezcla(col, m.color[0], .4F) : cara == 3 ? mezcla(col, 0x08080A, .42F) : col);
    }

    /** Un grano «g» del mineral con lo que la capa pide en «c». */
    private static int pinta(Mineral m, Trato t, int g, int c) {
        int de = m.color[g];
        return switch (c) {
            case 1 -> aparta(m.color[0], de, 34);
            case 2 -> aparta(m.color[3], de, 34);
            case 3 -> aparta(t.tinte, de, APARTE);
            case 4 -> aparta(t.hondo, de, APARTE);
            case 5 -> g > 0 ? m.color[g - 1] : mezcla(de, 0xFFFFFF, .4F);
            case 6 -> g < 3 ? m.color[g + 1] : mezcla(de, 0, .45F);
            default -> de;
        };
    }

    /** Un tinte que en gris se confunde con el mineral se corre hasta que se note: más oscuro sobre lo claro, más claro sobre lo oscuro. */
    private static int aparta(int tinte, int fondo, int aparte) {
        int a = gris(tinte), b = gris(fondo);
        if (Math.abs(a - b) >= aparte) return tinte;
        return b >= 110 ? mezcla(tinte, 0, 1 - Math.max(0, b - aparte) / (float) Math.max(1, a)) : mezcla(tinte, 0xFFFFFF, Math.min(1, (b + aparte - a) / (float) (255 - a)));
    }

    /** Cuán claro se ve un color, de 0 a 255. */
    public static int gris(int c) { return ((c >> 16 & 255) * 77 + (c >> 8 & 255) * 150 + (c & 255) * 29) >> 8; }

    private static boolean cabe(Trato t, int orilla) {
        return switch (t.donde) { case ORILLA -> orilla <= t.cuanto; case LINEA -> orilla == t.cuanto; case CENTRO -> orilla >= t.cuanto; default -> true; };
    }

    /** A cuántos granos está del borde: 0 es el borde. Mira hasta 3. */
    private static int orilla(Hoja h, int x, int y) {
        for (int n = 1; n < 4; n++) if (!h.hay(x - n, y) || !h.hay(x + n, y) || !h.hay(x, y - n) || !h.hay(x, y + n)) return n - 1;
        return 3;
    }

    // ---------------------------------------------------------------- el movimiento

    /** Cuántos cuadros del juego dura el movimiento entero, contando la espera del último grano. */
    public int dura(int trato) {
        float mas = 0;
        float[] o = new float[6];
        for (int n = 0; n < SUELTOS; n++) {
            suma(trato, n, 0, 7, o);
            mas = Math.max(mas, o[4] + o[5]);
        }
        return (int) Math.ceil(mas * DURA);
    }

    /**
     * Dónde va el grano «n» en el momento «cuadro» desde que tocó. Deja en «o»: adelante, arriba y al lado, en bloques desde el
     * punto del golpe, y el tamaño (1 es el normal). Falso si todavía no sale o ya terminó.
     */
    public boolean mueve(int trato, int n, float cuadro, int semilla, float[] o) {
        suma(trato, n, 0, semilla, o);
        float u = (cuadro / DURA - o[4]) / o[5];
        if (u < 0 || u > 1) return false;
        suma(trato, n, u, semilla, o);
        o[3] = Math.max(0, o[3]);
        return true;
    }

    private void suma(int trato, int n, float u, int semilla, float[] o) {
        o[0] = o[1] = o[2] = o[4] = 0;
        o[3] = 1;
        o[5] = 0;
        float i = n / (float) (SUELTOS - 1);
        for (Paso p : trato(trato).paso) {
            float v = p.por;
            for (int k = 0; k < p.signo.length; k++) {
                float a = p.num[k];
                v *= switch (p.signo[k]) {
                    case 'u' -> a > 0 ? (float) Math.pow(u, a) : u;
                    case 'v' -> 1 - u;
                    case 'i' -> i;
                    case 'a' -> (n & 1) * 2 - 1;
                    case 'k' -> n % 4 / 3F;
                    case 'l' -> n / 4 / 2F;
                    case 'r', 'q', 'w' -> azar(n * 31 + p.signo[k], semilla);
                    case 's' -> (float) Math.sin(2 * Math.PI * (a * u + i));
                    case 'z' -> 1 - 4 * Math.abs((a * u + .25F) % 1 - .5F);
                    case 'c' -> (float) Math.cos(2 * Math.PI * (a * u + i));
                    case 'e' -> Math.min(1, ((float) Math.floor(u * a) + Math.min(1, (u * a - (float) Math.floor(u * a)) * 4)) / a);
                    default -> Math.abs((float) Math.sin(Math.PI * a * u));
                };
            }
            o["xyzstd".indexOf(p.a)] += v;
        }
        if (o[5] <= 0) o[5] = 1;
    }

    private static float azar(int n, int semilla) {
        int h = n * 374761393 + semilla * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 32767.5F - 1;
    }

    /** «x:.5*u*s2 y:-.4*uu»: a qué se suma, cuánto y con qué señales. «uu» es u por u; «u5», elevado a cinco. */
    private static Paso[] lee(String s) {
        String[] t = s.split(" +");
        Paso[] r = new Paso[t.length];
        for (int j = 0; j < t.length; j++) {
            String[] f = t[j].substring(2).split("\\*");
            char[] c = new char[f.length - 1];
            float[] a = new float[f.length - 1];
            for (int k = 1; k < f.length; k++) {
                c[k - 1] = f[k].equals("par") ? 'a' : f[k].charAt(0);
                if ("uviaklrqwsczep".indexOf(c[k - 1]) < 0 || "xyzstd".indexOf(t[j].charAt(0)) < 0) throw new IllegalArgumentException(t[j]);
                a[k - 1] = f[k].equals("uu") ? 2 : f[k].equals("par") || f[k].length() < 2 ? 0 : Float.parseFloat(f[k].substring(1));
            }
            r[j] = new Paso(t[j].charAt(0), Float.parseFloat(f[0]), c, a);
        }
        return r;
    }

    // ---------------------------------------------------------------- menudencias

    private static byte[] cifras(String s, int n) throws IOException {
        if (s.length() != n) throw new IOException("materia: " + s.length() + " en vez de " + n);
        byte[] b = new byte[n];
        for (int i = 0; i < n; i++) b[i] = (byte) (s.charAt(i) - '0');
        return b;
    }

    private static int rgb(String s) { return Integer.parseInt(s, 16); }

    public static int mezcla(int a, int b, float t) {
        int r = 0;
        for (int s = 16; s >= 0; s -= 8) r |= Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t) << s;
        return r;
    }
}
