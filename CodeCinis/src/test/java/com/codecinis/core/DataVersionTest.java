package com.codecinis.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;

/** Los datos guardados llevan número de versión: los antiguos se convierten y los de una versión más nueva no se dañan. */
class DataVersionTest {
    private static final UUID PLAYER = UUID.fromString("380df991-f603-344c-a090-369bad2a924a");

    /** Mundos guardados por el juego el 25-12-2026: uno anterior a la primera versión numerada y otro con la 1. */
    private static CompoundTag oldFile(String world, String name) throws IOException {
        try (InputStream in = DataVersionTest.class.getResourceAsStream("/" + world + "/" + name)) {
            return NbtIo.readCompressed(in);
        }
    }

    @Test
    void loQueSeGuardaLlevaLaVersionActual() {
        assertEquals(DataVersion.CURRENT, DataVersion.of(new CodeCinisPlayerData().serializeNBT()));
        assertEquals(DataVersion.CURRENT, DataVersion.of(new CodeCinisColecciones().save(new CompoundTag())));
        assertEquals(0, DataVersion.of(new CompoundTag()), "Sin número: anterior a la primera versión");
    }

    @Test
    void losMundosRealesDeVersionesAnterioresSeConservanYQuedanNumerados() throws IOException {
        conserved("mundo_sin_version", 0);
        conserved("mundo_version_1", 1);
        conserved("mundo_version_2", 2);
    }

    private static void conserved(String world, int version) throws IOException {
        CompoundTag player = oldFile(world, "jugador.dat").getCompound("ForgeCaps").getCompound("codecinis:player");
        assertEquals(version, DataVersion.of(player));
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.deserializeNBT(player);
        assertEquals(11, data.archetype());
        assertEquals(2, data.origin());
        assertEquals(17, data.debt());
        assertTrue(data.hasEcho(Pillar.ALQUIMIA));
        assertEquals(1023, data.bookmark(5, true));
        assertFalse(data.isFromNewerVersion());
        CompoundTag expected = player.copy();
        expected.putByte(DataVersion.KEY, (byte) DataVersion.CURRENT);
        assertEquals(expected, data.serializeNBT(), "Solo se agrega la versión");

        CodeCinisColecciones all = CodeCinisColecciones.load(oldFile(world, "colecciones.dat").getCompound("data"));
        for (int page : new int[] {254, 255, 256, 1023}) {
            assertTrue(all.of(PLAYER).hasPage(page), "Página " + page);
        }
        assertEquals(4, all.of(PLAYER).pageCount());
        assertTrue(all.of(PLAYER).isTorn(1023));
        assertEquals(DataVersion.CURRENT, DataVersion.of(all.save(new CompoundTag())));
    }

    @Test
    void losDatosDelJugadorDeUnaVersionMasNuevaNoSeDanan() {
        CompoundTag future = new CodeCinisPlayerData().serializeNBT();
        future.putByte(DataVersion.KEY, (byte) (DataVersion.CURRENT + 1));
        future.putShort("arch", (short) 500);
        future.putString("algo_nuevo", "x");
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.deserializeNBT(future.copy());
        assertTrue(data.isFromNewerVersion());
        data.setDebt(50, 1L);
        assertEquals(future, data.serializeNBT(), "Se devuelve tal como estaba");

        CodeCinisPlayerData afterDeath = new CodeCinisPlayerData();
        afterDeath.deserializeNBT(data.serializeNBT());
        assertEquals(future, afterDeath.serializeNBT(), "También después de morir");
        data.deserializeNBT(new CodeCinisPlayerData().serializeNBT());
        assertFalse(data.isFromNewerVersion(), "Leer otros datos lo olvida");
    }

    @Test
    void lasColeccionesDeUnaVersionMasNuevaNoSeDanan() {
        CodeCinisColecciones source = new CodeCinisColecciones();
        source.of(PLAYER).sew(7);
        CompoundTag future = source.save(new CompoundTag());
        future.putByte(DataVersion.KEY, (byte) (DataVersion.CURRENT + 1));
        future.putString("algo_nuevo", "x");
        CodeCinisColecciones data = CodeCinisColecciones.load(future.copy());
        assertTrue(data.isFromNewerVersion());
        assertTrue(data.of(PLAYER).hasPage(7), "Lo que se entiende se puede leer");
        data.of(PLAYER).sew(8);
        assertEquals(future, data.save(new CompoundTag()), "Se devuelve tal como estaba");
    }

    @Test
    void cabenMasDeCuarentaClases() {
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.evolveTo(40, 0);
        data.evolveTo(127, 0);
        CodeCinisPlayerData loaded = new CodeCinisPlayerData();
        loaded.deserializeNBT(data.serializeNBT());
        assertEquals(127, loaded.archetype());
        assertEquals(40, loaded.origin());

        CodeCinisColecciones all = new CodeCinisColecciones();
        all.of(PLAYER).reachRank(39, 2);
        all.of(PLAYER).reachRank(127, 4);
        CodeCinisColecciones.Entry again = CodeCinisColecciones.load(all.save(new CompoundTag())).of(PLAYER);
        assertEquals(2, again.rank(39));
        assertEquals(4, again.rank(127));
        assertEquals(-1, again.rank(40));
    }
}
