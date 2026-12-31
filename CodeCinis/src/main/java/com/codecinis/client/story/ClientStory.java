package com.codecinis.client.story;

import com.codecinis.client.libro.Library;
import com.codecinis.core.CodeCinisPlayerData;

/** Lo que el juego de quien juega sabe de su historia: hoy, su clase. */
public final class ClientStory {
    private static int archetype = CodeCinisPlayerData.NO_ARCHETYPE;
    private static String book = Library.FIRST;
    private static int bookFor = -1;

    private ClientStory() {
    }

    public static void acceptClass(int number) {
        archetype = number;
        bookFor = -1;
    }

    public static int archetype() {
        return archetype;
    }

    /** El libro de la clase de quien juega, o el inicial. Se busca de nuevo solo si cambió la clase o se recargaron los libros. */
    public static String book() {
        if (bookFor != Library.generation()) {
            book = Library.bookOf(archetype);
            bookFor = Library.generation();
        }
        return book;
    }

    /** Al salir del mundo no queda nada del anterior. */
    public static void forget() {
        acceptClass(CodeCinisPlayerData.NO_ARCHETYPE);
    }
}
