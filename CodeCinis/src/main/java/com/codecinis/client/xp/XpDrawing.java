package com.codecinis.client.xp;

import java.util.Locale;

/**
 * Lo que dice el texto que acompaña a cada dibujo de la barra de experiencia. Cuatro renglones:
 *
 * <pre>
 * id sin_clase
 * material experiencia polvo color=55555b,7e7e86,a9a9b1,d4d4da
 * gesto quema
 * numero fdba4d
 * </pre>
 *
 * El renglón «material» está en el formato de {@code nexo.materia.Materiales} y se le entrega tal cual. Los renglones que
 * empiezan con # son notas. Cualquier otra cosa es un error: así un archivo mal escrito no pasa inadvertido.
 */
public record XpDrawing(String id, String material, String family, int[] colors, Gesture gesture, int number) {
    /** El nombre que el material lleva dentro de la simulación. */
    public static final String MATERIAL = "experiencia";

    /** Lo que hace la barra al subir de nivel. */
    public enum Gesture {
        /** Arde y se apaga. */
        QUEMA,
        /** Corre al centro y sube al número. */
        SUBE,
        /** Una onda la vacía. */
        ONDA,
        /** Un destello la recorre. */
        RECORRE,
        /** Se deshace de a poco. */
        APAGA,
        /** Se da vuelta. */
        VOLTEA
    }

    public static XpDrawing read(String text) {
        String id = null;
        String material = null;
        String family = null;
        int[] colors = null;
        Gesture gesture = null;
        int number = -1;
        for (String raw : text.split("\r?\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] words = line.split("\\s+");
            switch (words[0]) {
                case "id" -> id = one(words, line);
                case "material" -> {
                    if (words.length < 4 || !words[1].equals(MATERIAL)) {
                        throw new IllegalArgumentException("el material debe llamarse «" + MATERIAL + "»: " + line);
                    }
                    material = line;
                    family = words[2];
                    if (!family.equals("polvo") && !family.equals("liquido") && !family.equals("gas")) {
                        throw new IllegalArgumentException("la experiencia es polvo, líquido o gas: " + line);
                    }
                    for (int i = 3; i < words.length; i++) {
                        if (words[i].startsWith("color=")) {
                            String[] list = words[i].substring(6).split(",");
                            colors = new int[list.length];
                            for (int j = 0; j < list.length; j++) {
                                colors[j] = hex(list[j], line);
                            }
                        }
                    }
                }
                case "gesto" -> {
                    try {
                        gesture = Gesture.valueOf(one(words, line).toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException e) {
                        throw new IllegalArgumentException("no conozco el gesto: " + line);
                    }
                }
                case "numero" -> number = hex(one(words, line), line);
                default -> throw new IllegalArgumentException("no entiendo: " + line);
            }
        }
        if (id == null || material == null || colors == null || colors.length == 0 || gesture == null || number < 0) {
            throw new IllegalArgumentException("faltan renglones: se esperan id, material con color, gesto y numero");
        }
        return new XpDrawing(id, material, family, colors, gesture, number);
    }

    private static String one(String[] words, String line) {
        if (words.length != 2) {
            throw new IllegalArgumentException("se espera una sola palabra: " + line);
        }
        return words[1];
    }

    private static int hex(String text, String line) {
        if (!text.matches("[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException("se espera un color rrggbb: " + line);
        }
        return Integer.parseInt(text, 16);
    }

    /** Si alguno de sus colores se pierde contra el fondo vacío: entonces su último borde se aclara. */
    public boolean dark() {
        for (int color : colors) {
            if (XpMath.dark(color)) {
                return true;
            }
        }
        return false;
    }
}
