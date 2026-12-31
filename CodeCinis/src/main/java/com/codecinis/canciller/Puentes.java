package com.codecinis.canciller;

import com.codecinis.core.canciller.Episodios;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Los episodios del puente y la posta, guardados con el mundo: {@code data/codecinis_posta.dat}. */
final class Puentes extends SavedData {
    private static final String QUE = "codecinis_posta";
    /** Nulo si los escribio una version mas nueva: entonces se guardan tal como estaban. */ final Episodios son; private final byte[] eran;
    private Puentes(byte[] b) { son = Episodios.lee(b); eran = b; }
    static Puentes de(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(t -> new Puentes(t.getByteArray("b")), () -> new Puentes(new byte[0]), QUE); }
    @Override public CompoundTag save(CompoundTag t) { t.putByteArray("b", son == null ? eran : son.escribe()); return t; }
}
