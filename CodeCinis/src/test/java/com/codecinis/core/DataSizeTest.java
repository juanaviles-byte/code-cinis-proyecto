package com.codecinis.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;

class DataSizeTest {
    private static int bytes(CompoundTag tag) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        NbtIo.write(tag, new DataOutputStream(out));
        return out.size();
    }

    private static CodeCinisPlayerData fullPlayer() {
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.setArchetype(2);
        data.evolveTo(11, Pillar.ALQUIMIA.bit() | Pillar.OFICIO.bit());
        data.setTier(4);
        data.setEmber(37, 123_456_789L);
        data.setDebt(40, 987_654_321L);
        data.setBookmark(5, true, 1023);
        data.setOath(63, true);
        data.setSeal(new BlockPos(-1200, 64, 3400));
        return data;
    }

    @Test
    void losDatosDelJugadorCabenEn256Bytes() throws IOException {
        int size = bytes(fullPlayer().serializeNBT());
        System.out.println("Datos del jugador: " + size + " bytes");
        assertTrue(size < CodeCinisPlayerData.MAX_BYTES, "Ocupa " + size);
    }

    @Test
    void guardarYLeerNoCambiaNada() {
        CompoundTag saved = fullPlayer().serializeNBT();
        CodeCinisPlayerData loaded = new CodeCinisPlayerData();
        loaded.deserializeNBT(saved);
        assertEquals(saved, loaded.serializeNBT());
        assertEquals(1023, loaded.bookmark(5, true));
        assertEquals(new BlockPos(-1200, 64, 3400), loaded.seal());
        assertTrue(loaded.oath(63));
    }

    @Test
    void unPersonajeNuevoNoTieneClaseNiPaginasMarcadas() {
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.deserializeNBT(new CompoundTag());
        assertEquals(CodeCinisPlayerData.NO_ARCHETYPE, data.archetype());
        assertEquals(CodeCinisPlayerData.NO_ARCHETYPE, data.origin());
        assertEquals(CodeCinisPlayerData.NO_PAGE, data.bookmark(0, false));
        assertNull(data.seal());
    }

    @Test
    void cambiarDeClaseConservaElPasado() {
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.evolveTo(2, Pillar.ALQUIMIA.bit());
        data.evolveTo(8, Pillar.SOMBRAS.bit());
        assertEquals(8, data.archetype());
        assertEquals(2, data.origin());
        assertTrue(data.hasEcho(Pillar.ALQUIMIA));
        assertTrue(data.hasPillar(Pillar.SOMBRAS));
        assertFalse(data.hasPillar(Pillar.ALQUIMIA));
    }

    @Test
    void losDatosDanadosSeAcotan() {
        CompoundTag tag = new CompoundTag();
        tag.putShort("arch", (short) 999);
        tag.putByte("tier", (byte) 90);
        tag.putShort("debt", (short) -5);
        tag.putIntArray("mk", new int[] {5000 << 16 | 1024, 0, 0, 0, 0, 0, 0, 0});
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.deserializeNBT(tag);
        assertEquals(CodeCinisPlayerData.NO_ARCHETYPE, data.archetype());
        assertEquals(CodeCinisPlayerData.MAX_TIER, data.tier());
        assertEquals(0, data.debt());
        assertEquals(CodeCinisPlayerData.NO_PAGE, data.bookmark(0, false), "Una página imposible queda vacía");
        assertEquals(CodeCinisPlayerData.NO_PAGE, data.bookmark(0, true));
    }

    private static final int[] BORDERS = {0, 254, 255, 256, 1023};

    @Test
    void lasPaginasDeLosBordesSeMarcanSinTocarLaDeEnfrente() {
        for (int page : BORDERS) {
            CodeCinisPlayerData data = new CodeCinisPlayerData();
            data.setBookmark(0, false, page);
            assertEquals(CodeCinisPlayerData.NO_PAGE, data.bookmark(0, true), "Enfrente sigue vacío: " + page);
            data.setBookmark(0, true, 1023);
            data.setBookmark(3, true, page);
            CodeCinisPlayerData loaded = new CodeCinisPlayerData();
            loaded.deserializeNBT(data.serializeNBT());
            assertEquals(page, loaded.bookmark(0, false));
            assertEquals(1023, loaded.bookmark(0, true));
            assertEquals(page, loaded.bookmark(3, true));
            assertEquals(CodeCinisPlayerData.NO_PAGE, loaded.bookmark(3, false));
        }
        assertThrows(IllegalArgumentException.class, () -> new CodeCinisPlayerData().setBookmark(0, false, 1024));
    }

    @Test
    void lasPaginasDeLosBordesSeCosenYSeGuardan() {
        UUID player = UUID.randomUUID();
        CodeCinisColecciones data = new CodeCinisColecciones();
        for (int page : BORDERS) {
            assertTrue(data.of(player).sew(page));
        }
        data.of(player).setTorn(256, true);
        CodeCinisColecciones.Entry loaded = CodeCinisColecciones.load(data.save(new CompoundTag())).of(player);
        for (int page : BORDERS) {
            assertTrue(loaded.hasPage(page), "Página " + page);
        }
        assertEquals(BORDERS.length, loaded.pageCount(), "Ninguna de más");
        assertTrue(loaded.isTorn(256));
        assertFalse(loaded.isTorn(255));
        assertThrows(IllegalArgumentException.class, () -> loaded.sew(1024));
    }

    @Test
    void losMarcapaginasDeLaPrimeraEntregaSeConvierten() {
        CompoundTag old = new CodeCinisPlayerData().serializeNBT();
        byte[] bytes = new byte[12];
        java.util.Arrays.fill(bytes, (byte) 255);
        bytes[0] = (byte) 200;
        bytes[11] = 7;
        old.putByteArray("mk", bytes);
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.deserializeNBT(old);
        assertEquals(200, data.bookmark(0, false));
        assertEquals(7, data.bookmark(5, true));
        assertEquals(CodeCinisPlayerData.NO_PAGE, data.bookmark(0, true), "El 255 antiguo era «vacío»");
    }

    @Test
    void lasColeccionesLlenasDejanLugarParaLaDeLaClase() throws IOException {
        CodeCinisColecciones.Entry entry = new CodeCinisColecciones().of(UUID.randomUUID());
        entry.fillForTest();
        int size = bytes(entry.save());
        System.out.println("Colecciones llenas, sin la propia de la clase: " + size + " bytes");
        assertTrue(size < CodeCinisColecciones.MAX_BYTES_PER_PLAYER / 2, "Ocupa " + size);
    }

    @Test
    void lasColeccionesSeGuardanPorJugador() {
        UUID one = UUID.randomUUID();
        UUID two = UUID.randomUUID();
        CodeCinisColecciones data = new CodeCinisColecciones();
        assertTrue(data.of(one).sew(254));
        assertFalse(data.of(one).sew(254));
        data.of(one).setTorn(254, true);
        data.of(one).setTorn(3, true);
        data.of(one).reachRank(2, 3);
        data.of(one).reachRank(2, 1);
        data.of(one).addToAxis(Axis.COMPASION, -300);
        data.of(two);

        CodeCinisColecciones loaded = CodeCinisColecciones.load(data.save(new CompoundTag()));
        assertTrue(loaded.of(one).hasPage(254));
        assertTrue(loaded.of(one).isTorn(254));
        assertFalse(loaded.of(one).isTorn(3), "No se arranca una página que no se tiene");
        assertEquals(3, loaded.of(one).rank(2), "El rango alcanzado no retrocede");
        assertEquals(-1, loaded.of(one).rank(7));
        assertEquals(-100, loaded.of(one).axis(Axis.COMPASION));
        assertEquals(0, loaded.of(two).pageCount());
    }

    // Punto 5
    private static CompoundTag ownOf(int bytes) {
        CompoundTag own = new CompoundTag();
        own.putByteArray("almas", new byte[bytes]);
        return own;
    }

    @Test
    void laColeccionDeClaseNoPuedePasarElLimiteYNoSePierdeLoAnterior() {
        CodeCinisColecciones.Entry entry = new CodeCinisColecciones().of(UUID.randomUUID());
        entry.fillForTest();
        assertTrue(entry.setOwn(ownOf(1000)), "Mil bytes caben");
        assertTrue(entry.bytes() <= CodeCinisColecciones.MAX_BYTES_PER_PLAYER);

        assertFalse(entry.setOwn(ownOf(4000)), "Cuatro mil ya no caben");
        assertEquals(1000, entry.own().getByteArray("almas").length, "Se conserva lo que había");
        assertTrue(entry.hasPage(42), "Y el resto del progreso");
        assertTrue(entry.bytes() <= CodeCinisColecciones.MAX_BYTES_PER_PLAYER);
    }

    @Test
    void loQueSeEntregaDeLaColeccionEsUnaCopia() {
        CodeCinisColecciones.Entry entry = new CodeCinisColecciones().of(UUID.randomUUID());
        entry.own().putByteArray("trampa", new byte[5000]);
        assertTrue(entry.own().isEmpty(), "Cambiar la copia no cambia lo guardado ni esquiva el límite");
    }

    @Test
    void unosDatosViejosSobreElLimiteSeConservanEnterosYSoloPuedenBajar() {
        UUID player = UUID.randomUUID();
        CodeCinisColecciones.Entry big = new CodeCinisColecciones().of(player);
        big.sew(7);
        CompoundTag saved = big.save();
        saved.put("own", ownOf(5000));
        CompoundTag world = new CompoundTag();
        net.minecraft.nbt.ListTag players = new net.minecraft.nbt.ListTag();
        CompoundTag wrapper = new CompoundTag();
        wrapper.putUUID("id", player);
        wrapper.put("d", saved);
        players.add(wrapper);
        world.put("players", players);

        CodeCinisColecciones.Entry loaded = CodeCinisColecciones.load(world).of(player);
        assertEquals(5000, loaded.own().getByteArray("almas").length, "Cargar no recorta nada");
        assertTrue(loaded.hasPage(7));
        assertFalse(loaded.setOwn(ownOf(5001)), "No puede crecer");
        assertTrue(loaded.setOwn(ownOf(4500)), "Sí puede bajar, aunque siga sobre el límite");
        assertEquals(4500, loaded.own().getByteArray("almas").length);
    }
}
