package com.codecinis.soberano;

import com.codecinis.book.BookSync;
import com.codecinis.book.CodeCinisItem;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Lo que la clase nueva sabe del resto del mod, sobre los datos de Code Cinis. La grieta y el día van en lo que el juego
 * guarda del jugador y conserva al morir: dos números, sin textos.
 */
public final class EnchufeDelJuego implements Enchufe {
    private static final String GRIETA = "codecinis_grieta";
    private static final String DIA = "codecinis_dia_del_engano";

    private static CodeCinisPlayerData datos(ServerPlayer jugador) {
        return jugador.getCapability(PlayerDataEvents.DATA).orElse(null);
    }

    /** Lo que se conserva al morir. */
    static CompoundTag guardado(ServerPlayer jugador) {
        CompoundTag propio = jugador.getPersistentData();
        if (!propio.contains(Player.PERSISTED_NBT_TAG)) {
            propio.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return propio.getCompound(Player.PERSISTED_NBT_TAG);
    }

    @Override
    public boolean esSoberano(ServerPlayer jugador) {
        CodeCinisPlayerData datos = datos(jugador);
        return datos != null && datos.archetype() == ClaseDePrueba.NUMERO;
    }

    @Override
    public int rango(ServerPlayer jugador) {
        CodeCinisPlayerData datos = datos(jugador);
        return datos == null ? 0 : Math.max(0, Math.min(4, datos.tier()));
    }

    @Override
    public int brasa(ServerPlayer jugador) {
        CodeCinisPlayerData datos = datos(jugador);
        return datos == null ? 0 : datos.emberAt(jugador.level().getGameTime());
    }

    @Override
    public void gastaBrasa(ServerPlayer jugador, int cuanta) {
        CodeCinisPlayerData datos = datos(jugador);
        if (datos != null && cuanta > 0) {
            datos.spendEmber(cuanta, jugador.level().getGameTime());
            BookSync.send(jugador);
        }
    }

    @Override
    public boolean tieneLibro(ServerPlayer jugador) {
        return CodeCinisItem.isCarriedBy(jugador);
    }

    @Override
    public int grieta(ServerPlayer jugador) {
        return guardado(jugador).getByte(GRIETA) & 0xFF;
    }

    @Override
    public void guardaGrieta(ServerPlayer jugador, int grieta) {
        guardado(jugador).putByte(GRIETA, (byte) Math.max(0, Math.min(100, grieta)));
    }

    @Override
    public int diaDelEngano(ServerPlayer jugador) {
        CompoundTag guardado = guardado(jugador);
        return guardado.contains(DIA) ? guardado.getInt(DIA) : -1;
    }

    @Override
    public void guardaDiaDelEngano(ServerPlayer jugador, int dia) {
        guardado(jugador).putInt(DIA, dia);
    }
}
