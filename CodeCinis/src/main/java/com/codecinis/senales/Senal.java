package com.codecinis.senales;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/** Algo que paso y que el mundo lleva mas alla. {@code dato}: el pilar de un conjuro, el bloque, la especie. {@code fuerza}: de 0 a 1 al salir. */
public record Senal(Que que, Medio medio, BlockPos donde, float fuerza, String dato, @Nullable UUID quien, long cuando, int saltos) {
    /** Lo que se dice. Lo nuevo va al final. */
    public enum Que { HERIDA, CUIDADO, CAIDA, GOLPE, PASO, MUSICA, FUEGO, FORJA, CONJURO, MIEDO, ALEGRIA, PENA, LLAMADO, TEMBLOR }
    /** Por donde viaja: bloques por tick, y hasta donde llega una de fuerza 1. */
    public enum Medio {
        RAIZ(.5F, 48), AGUA(1, 64), PIEDRA(4, 56), AIRE(2, 40), GENTE(.2F, 32);
        public final float paso; public final int llega; Medio(float paso, int llega) { this.paso = paso; this.llega = llega; }
    }
    /** Lo que queda de ella a esa distancia. */ public float queda(double lejos) { double k = 1 - lejos / (medio.llega * Math.max(.05, fuerza)); return k <= 0 ? 0 : (float) (fuerza * k); }
    public int radio() { return Math.round(medio.llega * fuerza); }
}
