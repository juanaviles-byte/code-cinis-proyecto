package com.codecinis.core;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/**
 * La mancha con que llega una página. Cada página guarda una o dos en un solo byte. El número es fijo, igual que los de
 * {@link FixedNumbers}: no cambiarlo ni reutilizarlo.
 */
public enum PageMark implements StringRepresentable {
    HOLLIN(1),
    BARRO(2),
    ESCARCHA(3),
    SANGRE_SECA(4),
    CENIZA(5),
    SAVIA(6),
    ESPINAS(7),
    LANA(8),
    CERA(9),
    TIERRA_HUMEDA(10),
    POLEN(11),
    PASTO(12),
    PATA(13);

    /** Tipos de mancha que caben: con más, las parejas ya no entrarían en un byte. */
    public static final int MAX = 22;
    public static final Codec<PageMark> CODEC = StringRepresentable.fromEnum(PageMark::values);

    private final int number;

    PageMark(int number) {
        this.number = number;
    }

    public int number() {
        return number;
    }

    /** Sin orden: «hollín y polen» es lo mismo que «polen y hollín». Agregar manchas nuevas no cambia lo guardado. */
    static byte pack(PageMark one, @Nullable PageMark other) {
        int high = other == null ? one.number : Math.max(one.number, other.number);
        int low = other == null ? one.number : Math.min(one.number, other.number);
        return (byte) (high * (high - 1) / 2 + low);
    }

    /** Ninguna, una o dos. Una mancha que esta versión no conoce se omite aquí, pero sigue guardada. */
    static List<PageMark> unpack(byte packed) {
        int code = Byte.toUnsignedInt(packed);
        int high = 0;
        while (high * (high + 1) / 2 < code) {
            high++;
        }
        int low = code - high * (high - 1) / 2;
        List<PageMark> found = new ArrayList<>(2);
        if (high > MAX) {
            return found; // 254 y 255 no los escribe ninguna versión
        }
        for (PageMark mark : values()) {
            if (code != 0 && (mark.number == high || mark.number == low)) {
                found.add(mark);
            }
        }
        return found;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
