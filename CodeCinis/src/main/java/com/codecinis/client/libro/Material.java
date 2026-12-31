package com.codecinis.client.libro;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;

/**
 * Un material del libro: pocos tonos y una forma de repartirlos, para que cada cara tenga píxeles visibles como un bloque
 * de Minecraft. Si brilla, sus píxeles se encienden con la Brasa.
 */
record Material(int[] colors, Pattern pattern, boolean glows, int[] lit) {
    enum Pattern {
        LISO, RUIDO, MANCHAS, VETAS
    }

    static final Material MISSING = new Material(new int[] {0xFFFF00FF, 0xFF000000}, Pattern.RUIDO, false, null);

    static Material read(JsonObject json) {
        int[] colors = colors(GsonHelper.getAsJsonArray(json, "colores"));
        Pattern pattern = Pattern.valueOf(GsonHelper.getAsString(json, "patron", "manchas").toUpperCase(java.util.Locale.ROOT));
        boolean lights = json.has("encendido");
        return new Material(colors, pattern, GsonHelper.getAsBoolean(json, "brilla", lights),
                lights ? colors(GsonHelper.getAsJsonArray(json, "encendido")) : null);
    }

    private static int[] colors(JsonArray list) {
        int[] colors = new int[list.size()];
        for (int i = 0; i < colors.length; i++) {
            colors[i] = 0xFF000000 | Integer.parseInt(list.get(i).getAsString().substring(1), 16);
        }
        return colors;
    }

    /** Color de ese mismo píxel cuando está encendido. */
    int litColor(int x, int y, int seed) {
        return lit == null ? color(x, y, seed) : new Material(lit, pattern, true, null).color(x, y, seed);
    }

    /** Color del píxel, opaco. El primer tono es el más común y los demás van apareciendo cada vez menos. */
    int color(int x, int y, int seed) {
        if (colors.length == 1 || pattern == Pattern.LISO) {
            return colors[0];
        }
        int hash = switch (pattern) {
            case MANCHAS -> hash((x + (hash(y, 7, seed) & 1)) >> 1, (y + (hash(x, 13, seed) & 1)) >> 1, seed);
            case VETAS -> hash((x + (hash(y, 3, seed) & 3)) >> 2, y, seed);
            default -> hash(x, y, seed);
        };
        int roll = (hash >>> 8) % 100;
        int index = roll < 46 ? 0 : roll < 74 ? 1 : roll < 90 ? 2 : 3;
        return colors[Math.min(index, colors.length - 1)];
    }

    private static int hash(int x, int y, int seed) {
        int h = seed * 0x9E3779B1 + x * 0x85EBCA6B + y * 0xC2B2AE35;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return h & 0x7FFFFFFF;
    }
}
