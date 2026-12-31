package com.codecinis.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** Las manchas de las páginas, el espacio de los gremios y lo que este mod no reconoce. */
class GrowthTest {
    private static final UUID PLAYER = UUID.randomUUID();

    private static CodeCinisColecciones.Entry again(CodeCinisColecciones data) {
        return CodeCinisColecciones.load(data.save(new CompoundTag())).of(PLAYER);
    }

    @Test
    void cadaManchaYCadaParejaSeDistinguenEnUnByte() {
        Set<Byte> codes = new HashSet<>();
        for (PageMark one : PageMark.values()) {
            assertEquals(List.of(one), PageMark.unpack(PageMark.pack(one, null)));
            for (PageMark other : PageMark.values()) {
                assertEquals(EnumSet.of(one, other), EnumSet.copyOf(PageMark.unpack(PageMark.pack(one, other))));
                codes.add(PageMark.pack(one, other));
            }
        }
        int kinds = PageMark.values().length;
        assertEquals(kinds * (kinds + 1) / 2, codes.size());
        assertTrue(PageMark.MAX * (PageMark.MAX + 1) / 2 <= 255, "Con todas las que caben sigue siendo un byte");
        assertEquals(List.of(), PageMark.unpack((byte) 0));
        assertEquals(List.of(), PageMark.unpack((byte) 253), "Una pareja de manchas futuras no es un error");
    }

    @Test
    void lasManchasSeGuardanConSuPaginaAunqueSeCosanDespuesOtras() {
        CodeCinisColecciones data = new CodeCinisColecciones();
        CodeCinisColecciones.Entry book = data.of(PLAYER);
        assertFalse(book.setMarks(5, PageMark.BARRO, null), "No se mancha una página que no se tiene");
        for (int page : new int[] {1023, 5, 300}) {
            book.sew(page);
        }
        assertTrue(book.setMarks(1023, PageMark.HOLLIN, PageMark.POLEN));
        assertTrue(book.setMarks(5, PageMark.PATA, null));
        book.sew(0);
        CodeCinisColecciones.Entry loaded = again(data);
        assertEquals(List.of(PageMark.HOLLIN, PageMark.POLEN), loaded.marks(1023));
        assertEquals(List.of(PageMark.PATA), loaded.marks(5));
        assertEquals(List.of(), loaded.marks(300));
        assertEquals(List.of(), loaded.marks(0));
    }

    @Test
    void lasManchasRespetanElLimiteSinPerderNada() {
        CodeCinisColecciones.Entry full = new CodeCinisColecciones().of(PLAYER);
        full.fillForTest();
        System.out.println("Colecciones llenas, con gremios y sin manchas: " + full.bytes() + " bytes");
        for (int page = 0; page < CodeCinisColecciones.PAGES; page++) {
            assertTrue(full.setMarks(page, PageMark.LANA, PageMark.BARRO), "Página " + page);
        }
        System.out.println("Colecciones llenas, con gremios y todas las manchas: " + full.bytes() + " bytes");
        assertTrue(full.bytes() <= CodeCinisColecciones.MAX_BYTES_PER_PLAYER);

        CodeCinisColecciones.Entry crowded = new CodeCinisColecciones().of(PLAYER);
        crowded.fillForTest();
        CompoundTag own = new CompoundTag();
        own.putByteArray("almas", new byte[CodeCinisColecciones.MAX_BYTES_PER_PLAYER - crowded.bytes() - 20]);
        assertTrue(crowded.setOwn(own));
        assertFalse(crowded.setMarks(900, PageMark.CERA, null), "Ya no cabe");
        assertEquals(List.of(), crowded.marks(900));
        assertTrue(crowded.hasPage(900) && crowded.own().getByteArray("almas").length > 1000, "Lo demás sigue");
    }

    @Test
    void losGremiosTienenEspacio() {
        CodeCinisColecciones data = new CodeCinisColecciones();
        CodeCinisColecciones.Entry book = data.of(PLAYER);
        assertFalse(book.save().contains("gt") || book.save().contains("ga"), "Sin gremios no ocupa nada");
        book.setGuild(5);
        book.setGuildTrust(1, 40);
        book.setGuildTrust(16, 300);
        book.setGuildGrade(5, 2);
        book.finishGuildTask(1);
        book.finishGuildTask(128);
        CodeCinisColecciones.Entry loaded = again(data);
        assertEquals(5, loaded.guild());
        assertEquals(40, loaded.guildTrust(1));
        assertEquals(100, loaded.guildTrust(16));
        assertEquals(2, loaded.guildGrade(5));
        assertTrue(loaded.isGuildTaskDone(1) && loaded.isGuildTaskDone(128));
        assertFalse(loaded.isGuildTaskDone(2));
    }

    @Test
    void lasMisionesTerminadasLosEncargosYLosRecuerdosSeGuardan() {
        CodeCinisColecciones data = new CodeCinisColecciones();
        CodeCinisColecciones.Entry book = data.of(PLAYER);
        book.finishMission(1, 3);
        book.finishMission(2, 1);
        book.finishMission(256, 15);
        book.setActiveTask(0, 128, 70_000);
        book.setActiveTask(2, 1, 0);
        byte[] memory = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, -12};
        book.setMemory(23, memory);
        CodeCinisColecciones.Entry loaded = again(data);
        assertEquals(List.of(3, 1, 0, 15), List.of(loaded.missionOutcome(1), loaded.missionOutcome(2),
                loaded.missionOutcome(3), loaded.missionOutcome(256)));
        assertEquals(List.of(128, 70_000, 0, 1), List.of(loaded.activeTask(0), loaded.taskProgress(0),
                loaded.activeTask(1), loaded.activeTask(2)));
        assertArrayEquals(memory, loaded.memory(23));
    }

    @Test
    void unaFraseVuelveSoloDespuesDeSieteDiasYNoSeOlvidaQueSeDijo() {
        CodeCinisColecciones data = new CodeCinisColecciones();
        SaidLines lines = data.of(PLAYER).lines();
        lines.say(1, 100);
        lines.say(1500, 103);
        SaidLines loaded = again(data).lines();
        assertTrue(loaded.wasSaid(1) && loaded.wasSaid(1500) && !loaded.wasSaid(2));
        assertTrue(loaded.canReturn(2, 100), "Nunca dicha");
        assertFalse(loaded.canReturn(1, 106));
        assertTrue(loaded.canReturn(1, 107));
        assertFalse(loaded.canReturn(1500, 109));
        assertTrue(loaded.canReturn(1500, 110));
        lines.say(7, 500);
        assertTrue(again(data).lines().wasSaid(1), "Lo viejo sigue contando como dicho");
        assertTrue(again(data).lines().canReturn(1, 500));
        assertTrue(lines.canReturn(7, 20), "Si el mundo retrocede sus días, la frase no queda bloqueada");
    }

    @Test
    void cuantoOcupanLasFrases() {
        for (int[] many : new int[][] {{301, 28}, {301, 70}, {1500, 70}}) {
            CodeCinisColecciones.Entry book = new CodeCinisColecciones().of(PLAYER);
            int empty = book.bytes();
            for (int line = 1; line <= many[0]; line++) {
                int left = many[0] - line;
                book.lines().say(line, left >= many[1] ? 1 : 56 - left * 7 / many[1]);
            }
            System.out.println("Frases: " + many[0] + " dichas, " + many[1] + " esta semana: " + (book.bytes() - empty) + " bytes");
            int recent = 0;
            for (int line = 1; line <= many[0]; line++) {
                recent += book.lines().canReturn(line, 56) ? 0 : 1;
            }
            assertEquals(many[1], recent, "La medida cuenta todas las de la semana");
        }
    }

    @Test
    void loDesconocidoSeConserva() {
        CompoundTag player = new CodeCinisPlayerData().serializeNBT();
        player.putString("algo", "x");
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.deserializeNBT(player);
        assertFalse(data.isFromNewerVersion());
        data.setDebt(9, 1L);
        assertEquals("x", data.serializeNBT().getString("algo"));
        assertEquals(9, data.serializeNBT().getShort("debt"), "Y lo demás se sigue guardando");

        CodeCinisColecciones source = new CodeCinisColecciones();
        source.of(PLAYER).sew(3);
        CompoundTag world = source.save(new CompoundTag());
        world.putString("algo", "x");
        CompoundTag entry = world.getList("players", 10).getCompound(0).getCompound("d");
        entry.putIntArray("otro", new int[] {1, 2});
        entry.putByteArray("mc", new byte[] {(byte) 254});
        CodeCinisColecciones loaded = CodeCinisColecciones.load(world);
        assertEquals(List.of(), loaded.of(PLAYER).marks(3));
        loaded.of(PLAYER).sew(4);
        CompoundTag saved = loaded.save(new CompoundTag());
        CompoundTag kept = saved.getList("players", 10).getCompound(0).getCompound("d");
        assertEquals("x", saved.getString("algo"));
        assertArrayEquals(new int[] {1, 2}, kept.getIntArray("otro"));
        assertArrayEquals(new byte[] {(byte) 254}, kept.getByteArray("mc"), "Una mancha futura tampoco se pierde");
        assertTrue(loaded.of(PLAYER).hasPage(4));
    }
}
