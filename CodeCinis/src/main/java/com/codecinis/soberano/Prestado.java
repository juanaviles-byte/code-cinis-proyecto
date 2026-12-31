package com.codecinis.soberano;

import com.codecinis.core.soberano.Especie;
import net.minecraft.server.level.ServerPlayer;

/** Un corrupto para quien lleva la máscara sin ser de su clase. Dura lo suyo y se deshace solo. */
public final class Prestado {
    private Prestado() { }
    public static boolean llama(ServerPlayer p, int especie, float fuerza) { return Corrupto.de(p, Especie.de(especie), fuerza) != null; }
}
