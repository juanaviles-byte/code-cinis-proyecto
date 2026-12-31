package com.codecinis.core;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** Los seis ejes con los que el libro entiende a su dueño. El orden se guarda: no cambiarlo. */
public enum Axis implements StringRepresentable {
    COMPASION("compasion"),
    VALOR("valor"),
    PALABRA("palabra"),
    CURIOSIDAD("curiosidad"),
    AMBICION("ambicion"),
    NATURALEZA("naturaleza");

    public static final Codec<Axis> CODEC = StringRepresentable.fromEnum(Axis::values);

    private final String key;

    Axis(String key) {
        this.key = key;
    }

    @Override
    public String getSerializedName() {
        return key;
    }
}
