package com.codecinis.core;

import java.util.Set;
import net.minecraft.nbt.CompoundTag;

/**
 * Versión del formato de los datos guardados. Sube solo cuando cambia el significado de algo ya guardado; agregar una
 * clave no la cambia. Quien la suba debe convertir aquí o al leer lo de las versiones anteriores.
 *
 * <ul>
 *   <li>0: sin número. Todo lo guardado antes del 25-12-2026.</li>
 *   <li>1: la primera numerada. Mismo formato que la 0, con espacio para 128 clases.</li>
 *   <li>2: suma las manchas de las páginas y los gremios. Lo anterior se lee igual. Sube porque la 1 borraría esas
 *       claves al guardar; desde la 2, una clave desconocida se conserva.</li>
 * </ul>
 */
public final class DataVersion {
    public static final String KEY = "v";
    public static final int CURRENT = 2;

    private DataVersion() {
    }

    public static int of(CompoundTag tag) {
        return tag.getByte(KEY);
    }

    static void write(CompoundTag tag) {
        tag.putByte(KEY, (byte) CURRENT);
    }

    /** Lo que este mod no reconoce, para devolverlo igual al guardar. */
    static CompoundTag unknown(CompoundTag tag, Set<String> known) {
        CompoundTag rest = tag.copy();
        known.forEach(rest::remove);
        rest.remove(KEY);
        return rest;
    }

    static boolean isNewer(CompoundTag tag) {
        return of(tag) > CURRENT;
    }
}
