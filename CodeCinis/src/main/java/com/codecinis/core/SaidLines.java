package com.codecinis.core;

import java.util.BitSet;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;

/**
 * Qué frases ha dicho el libro y cuáles son demasiado recientes para repetirse. Una frase dicha cuesta un bit para
 * siempre y, durante siete días de juego, dos bytes más con su día. Pasado ese plazo ya no importa qué día fue.
 */
public final class SaidLines {
    /** Frases posibles, numeradas desde 1. */
    public static final int MAX = 2047;
    public static final int DAYS = 7;
    private static final int DAY_BITS = 5;

    private final BitSet said = new BitSet();
    /** Número de frase → día en que se dijo por última vez, solo de los últimos {@link #DAYS} días. */
    private final TreeMap<Integer, Integer> recent = new TreeMap<>();

    public void say(int line, int day) {
        if (line < 1 || line > MAX) {
            throw new IllegalArgumentException("Frase fuera de 1.." + MAX + ": " + line);
        }
        forgetOld(day);
        said.set(line);
        recent.put(line, day);
    }

    public boolean wasSaid(int line) {
        return said.get(line);
    }

    /** Nunca dicha, o dicha hace siete días de juego o más. */
    public boolean canReturn(int line, int day) {
        Integer last = recent.get(line);
        return last == null || day - last >= DAYS || day < last;
    }

    /** Las frases dichas ese día, por su número. Con eso la cinta Hoy se arma de nuevo al entrar, sin guardar textos. */
    public int[] saidOn(int day) {
        return recent.entrySet().stream().filter(entry -> entry.getValue() == day).mapToInt(java.util.Map.Entry::getKey)
                .toArray();
    }

    private void forgetOld(int day) {
        recent.values().removeIf(last -> day - last >= DAYS || day < last);
    }

    void save(CompoundTag tag) {
        if (said.isEmpty()) {
            return;
        }
        tag.putByteArray("fs", said.toByteArray());
        if (recent.isEmpty()) {
            return;
        }
        int newest = recent.values().stream().mapToInt(Integer::intValue).max().orElseThrow();
        int base = Math.max(0, newest - DAYS + 1);
        byte[] packed = new byte[recent.size() * 2];
        int at = 0;
        for (var entry : recent.entrySet()) {
            if (entry.getValue() >= base) {
                int code = entry.getKey() << DAY_BITS | entry.getValue() - base;
                packed[at++] = (byte) (code >> 8);
                packed[at++] = (byte) code;
            }
        }
        tag.putInt("fd", base);
        tag.putByteArray("fr", java.util.Arrays.copyOf(packed, at));
    }

    void load(CompoundTag tag) {
        said.or(BitSet.valueOf(tag.getByteArray("fs")));
        byte[] packed = tag.getByteArray("fr");
        for (int at = 0; at + 1 < packed.length; at += 2) {
            int code = Byte.toUnsignedInt(packed[at]) << 8 | Byte.toUnsignedInt(packed[at + 1]);
            recent.put(code >> DAY_BITS, tag.getInt("fd") + (code & (1 << DAY_BITS) - 1));
        }
    }
}
