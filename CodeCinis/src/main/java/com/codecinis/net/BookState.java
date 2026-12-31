package com.codecinis.net;

import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import java.util.BitSet;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Lo que el libro dibuja, del servidor al jugador: al entrar, al reaparecer, al cambiar de dimensión y cuando algo cambia.
 * La Brasa viaja con su hora: el cliente calcula solo cuánto ha vuelto.
 */
public record BookState(int ember, long emberTime, int debt, int openPair, int[] bookmarks, BitSet pages, BitSet torn,
        boolean kept, byte[] uses) {
    public static final BookState EMPTY = new BookState(CodeCinisPlayerData.MAX_EMBER, 0, 0, 0, new int[0], new BitSet(),
            new BitSet(), false, new byte[0]);

    public static BookState of(CodeCinisPlayerData data, CodeCinisColecciones.Entry book) {
        int[] bookmarks = new int[CodeCinisPlayerData.BOOKMARK_PAIRS];
        for (int pair = 0; pair < bookmarks.length; pair++) {
            bookmarks[pair] = data.bookmark(pair, false) << 16 | data.bookmark(pair, true);
        }
        // Cuánto se ha lanzado cada conjuro con marcapáginas: dos por par, en el mismo orden. Solo cambia su dibujo.
        byte[] uses = new byte[bookmarks.length * 2];
        for (int pair = 0; pair < bookmarks.length; pair++) {
            uses[pair * 2] = (byte) book.uses(data.bookmark(pair, false));
            uses[pair * 2 + 1] = (byte) book.uses(data.bookmark(pair, true));
        }
        return new BookState(data.ember(), data.emberTime(), data.debt(), data.openPair(), bookmarks, book.pages(),
                book.tornPages(), book.keptBook() != null, uses);
    }

    public void write(FriendlyByteBuf out) {
        out.writeByte(ember);
        out.writeVarLong(emberTime);
        out.writeByte(debt);
        out.writeByte(openPair);
        out.writeVarIntArray(bookmarks);
        out.writeByteArray(pages.toByteArray());
        out.writeByteArray(torn.toByteArray());
        out.writeBoolean(kept);
        out.writeByteArray(uses);
    }

    public static BookState read(FriendlyByteBuf in) {
        return new BookState(in.readByte(), in.readVarLong(), in.readByte(), in.readByte(),
                in.readVarIntArray(CodeCinisPlayerData.BOOKMARK_PAIRS), BitSet.valueOf(in.readByteArray(128)),
                BitSet.valueOf(in.readByteArray(128)), in.readBoolean(), in.readByteArray(64));
    }

    /** Brasa a esta hora, con lo que ha vuelto desde el último cambio. */
    public int emberAt(long gameTime) {
        return CodeCinisPlayerData.emberAt(ember, emberTime, gameTime);
    }

    /** Veces que se ha lanzado el conjuro de ese lado del par, hasta 255. */
    public int uses(int pair, boolean right) {
        int index = pair * 2 + (right ? 1 : 0);
        return index < uses.length ? uses[index] & 0xFF : 0;
    }

    /** Página de un par, o {@link CodeCinisPlayerData#NO_PAGE}. */
    public int bookmark(int pair, boolean right) {
        return pair >= bookmarks.length ? CodeCinisPlayerData.NO_PAGE : right ? bookmarks[pair] & 0xFFFF : bookmarks[pair] >>> 16;
    }

    /** Pares con algo que lanzar, en orden. */
    public int[] usablePairs() {
        return java.util.stream.IntStream.range(0, bookmarks.length)
                .filter(pair -> bookmark(pair, false) != CodeCinisPlayerData.NO_PAGE).toArray();
    }
}
