package com.codecinis.core;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** Los siete pilares. La posición es el bit de {@code pMask} y {@code echo}: no cambiar el orden. */
public enum Pillar implements StringRepresentable {
    ALQUIMIA("alquimia"),
    VIGILIA("vigilia"),
    SOMBRAS("sombras"),
    CORRUPCION("corrupcion"),
    VIRTUD("virtud"),
    OFICIO("oficio"),
    TEMPLE("temple");

    public static final Codec<Pillar> CODEC = StringRepresentable.fromEnum(Pillar::values);

    private final String key;

    Pillar(String key) {
        this.key = key;
    }

    /**
     * El nombre interno de un pilar tal como venga escrito en un archivo. El séptimo se llamó «naturaleza» en los primeros
     * datos de la Brasa: se sigue leyendo, y vale lo mismo que «oficio». En pantalla se escribe «Oficio y Naturaleza».
     */
    public static String key(String written) {
        return "naturaleza".equals(written) ? OFICIO.key : written;
    }

    public int bit() {
        return 1 << ordinal();
    }

    @Override
    public String getSerializedName() {
        return key;
    }
}
