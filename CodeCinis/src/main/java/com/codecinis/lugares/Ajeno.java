package com.codecinis.lugares;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Lo que los demas sistemas pueden preguntar de un lugar: si ahi hay algo que alguien puso. Con cualquier duda, es de alguien. */
public final class Ajeno {
    private Ajeno() { }
    /** Alguien puso algo ahi, o muy cerca. */
    public static boolean puesto(ServerLevel l, BlockPos b) { return Lugares.de(l.getServer()).puesto(l, b); }
    /** Todo lo que rodea ese bloque es del mundo, y nadie construyo ahi. */
    public static boolean delMundo(ServerLevel l, BlockPos b, int r) { return !Lugares.de(l.getServer()).puesto(l, b) && Suelo.deNadie(l, b, r, r); }
}
