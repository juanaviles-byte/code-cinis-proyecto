package com.codecinis.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class MissionSlotsTest {
    @Test
    void unaMisionEmpiezaAvanzaSeGuardaYTermina() {
        UUID player = UUID.randomUUID();
        CodeCinisColecciones data = new CodeCinisColecciones();
        CodeCinisColecciones.Entry entry = data.of(player);
        assertEquals(-1, entry.missionStep(1));
        assertTrue(entry.setMission(1, 0, 0));
        assertTrue(entry.setMission(2, 3, 200));
        assertTrue(entry.setMission(1, 2, 7));
        CodeCinisColecciones.Entry loaded = CodeCinisColecciones.load(data.save(new CompoundTag())).of(player);
        assertEquals(2, loaded.missionStep(1));
        assertEquals(7, loaded.missionProgress(1));
        assertEquals(3, loaded.missionStep(2));
        assertEquals(200, loaded.missionProgress(2));
        loaded.closeMission(1, 3);
        assertEquals(3, loaded.missionOutcome(1));
        assertEquals(-1, loaded.missionStep(1));
        assertFalse(loaded.setMission(1, 0, 0), "Una misión terminada no vuelve a empezar");
        assertEquals(3, loaded.missionStep(2));
    }

    @Test
    void soloCabenTresMisionesALaVez() {
        CodeCinisColecciones.Entry entry = new CodeCinisColecciones().of(UUID.randomUUID());
        assertTrue(entry.setMission(1, 0, 0) && entry.setMission(2, 0, 0) && entry.setMission(3, 0, 0));
        assertFalse(entry.setMission(4, 0, 0));
        entry.closeMission(2, 1);
        assertTrue(entry.setMission(4, 0, 0));
    }
}
