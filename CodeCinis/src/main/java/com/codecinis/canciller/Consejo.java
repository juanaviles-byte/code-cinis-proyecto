package com.codecinis.canciller;

import com.codecinis.aldeas.*;
import java.util.*;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.npc.Villager;
import org.jetbrains.annotations.Nullable;

/** Lo que la Cancilleria necesita saber de una aldea entera. Lo contesta {@link Pueblo}; aqui solo se pregunta, y se puede poner otro para probar. */
public interface Consejo {
    @Nullable Villager alcalde(ServerLevel l); int nivel(int cosa); int falta(); List<String> sobran(); void aporta(ServerPlayer p, int cosa, int cuanto); int aprecio(ServerPlayer p);
    /** Solo para el banco de pruebas. */ class Prueba { @Nullable public static BiFunction<ServerLevel, BlockPos, Consejo> DE; private Prueba() { } }

    /** El de esa aldea, o nulo si no lleva cuenta de nada: entonces no hay con quien tratar por todos. */
    @Nullable static Consejo de(ServerLevel l, BlockPos b) {
        if (Prueba.DE != null) return Prueba.DE.apply(l, b); Pueblo q = Pueblo.de(l, b); if (q == null) return null; Cosa[] c = Cosa.values();
        return new Consejo() {
            @Override public Villager alcalde(ServerLevel l) { return q.alcalde(l); } @Override public int nivel(int k) { return q.nivel(c[k]); } @Override public int falta() { Cosa f = q.falta(); return f == null ? -1 : f.ordinal(); }
            @Override public List<String> sobran() { return q.sobran(); } @Override public void aporta(ServerPlayer p, int k, int n) { q.aporta(p, c[k], Math.max(1, Math.min(10, n))); } @Override public int aprecio(ServerPlayer p) { return q.aprecio(p); }
        };
    }
    static int[] niveles(Consejo q) { int[] n = new int[Cosa.values().length]; for (int i = 0; i < n.length; i++) n[i] = Math.max(0, Math.min(3, q.nivel(i))); return n; }
    /** Lo que mas falta; y si nada falta, lo que esta mas bajo. */
    static int peor(Consejo q) { int f = q.falta(); if (f >= 0) return f; int[] n = niveles(q); int m = 0; for (int i = 1; i < n.length; i++) if (n[i] < n[m]) m = i; return m; }
}
