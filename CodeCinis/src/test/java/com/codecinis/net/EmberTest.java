package com.codecinis.net;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class EmberTest {
    private static final int FIVE_MINUTES = 20 * 60 * 5;

    @Test
    void vuelveDeCeroACienEnCincoMinutos() {
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.setEmber(0, 1000);
        assertEquals(0, data.emberAt(1000));
        assertEquals(50, data.emberAt(1000 + FIVE_MINUTES / 2));
        assertEquals(99, data.emberAt(1000 + FIVE_MINUTES - 1));
        assertEquals(100, data.emberAt(1000 + FIVE_MINUTES));
        assertEquals(100, data.emberAt(1000 + FIVE_MINUTES * 50L));
        assertEquals(0, data.emberAt(10), "Si el mundo retrocede sus horas no cambia");
    }

    @Test
    void gastarSeguidoNoPierdeLoQueEstabaVolviendo() {
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.setEmber(50, 0);
        for (int cast = 1; cast <= 5; cast++) {
            data.spendEmber(5, cast * 40L);
        }
        assertEquals(50 - 25 + 3, data.emberAt(200), "Diez segundos devuelven tres puntos aunque se lance cada dos");
        assertEquals(0, data.debt());
    }

    @Test
    void laQueEstabaLlenaEmpiezaAVolverAlGastar() {
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.setEmber(100, 0);
        data.spendEmber(5, 1_000_000);
        assertEquals(95, data.emberAt(1_000_000));
        assertEquals(96, data.emberAt(1_000_060));
    }

    @Test
    void juntoALaFogataTardaLaMitad() {
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.setEmber(0, 0);
        int seconds = 0;
        while (data.emberAt(seconds * 20L) < 100) {
            seconds++;
            data.warm(20, seconds * 20L);
        }
        assertEquals(150, seconds, 1);
    }

    @Test
    void laFaltaYaNoSeAnotaSolaComoDeuda() {
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        data.setEmber(3, 0);
        data.spendEmber(10, 0);
        assertEquals(0, data.ember());
        assertEquals(0, data.debt(), "La Deuda nace solo cuando se recibe algo que importa: lo decide quien lanza");
        data.addDebt(7);
        assertEquals(7, data.debt());
        assertTrue(data.readyToCast(10, 5));
        assertFalse(data.readyToCast(14, 5));
        assertTrue(data.readyToCast(15, 5));
    }

    @Test
    void elEstadoLlegaIgualYEsPequeno() {
        CodeCinisPlayerData data = new CodeCinisPlayerData();
        CodeCinisColecciones.Entry book = new CodeCinisColecciones().of(UUID.randomUUID());
        book.sew(0);
        book.sew(1);
        FriendlyByteBuf first = new FriendlyByteBuf(Unpooled.buffer());
        BookState.of(data, book).write(first);
        assertTrue(first.readableBytes() < 64, "Al empezar: " + first.readableBytes() + " bytes");
        for (int page = 0; page < CodeCinisColecciones.PAGES; page++) {
            book.sew(page);
            book.setTorn(page, page % 3 == 0);
        }
        data.setBookmark(0, false, 1023);
        data.setBookmark(5, true, 0);
        data.setOpenPair(5);
        data.setEmber(41, 123_456_789L);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        BookState sent = BookState.of(data, book);
        sent.write(buffer);
        assertTrue(buffer.readableBytes() < 320, "Con todas las páginas: " + buffer.readableBytes() + " bytes");
        BookState got = BookState.read(buffer);
        assertEquals(0, buffer.readableBytes());
        assertArrayEquals(sent.bookmarks(), got.bookmarks());
        assertEquals(sent.torn(), got.torn());
        assertEquals(sent.pages(), got.pages());
        assertEquals(1023, got.bookmark(0, false));
        assertEquals(CodeCinisPlayerData.NO_PAGE, got.bookmark(0, true));
        assertArrayEquals(new int[] {0}, got.usablePairs());
        assertEquals(41, got.emberAt(123_456_789L));
        assertEquals(5, got.openPair());
    }
}
