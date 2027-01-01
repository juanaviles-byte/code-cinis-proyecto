package com.codecinis.core;

import static org.junit.jupiter.api.Assertions.*;
import com.codecinis.viva.Lista;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

/** La partida de una sola clase: el archivo manda, y sin el nada cambia. */
class EdicionTest {
    private static final Map<String, Integer> CLASES = new HashMap<>(); static { for (Lista l : Lista.values()) CLASES.put(l.name().toLowerCase(Locale.ROOT), l.numero); }
    @AfterEach void vuelve() { Edicion.pon(-1); }

    @Test void sinArchivoTodoSigueIgual(@TempDir Path d) {
        Edicion.lee(d); assertFalse(Edicion.hay());
        for (int i = 0; i < 46; i++) { assertTrue(Edicion.ofrece(i)); assertTrue(Edicion.existe(i)); }
        for (String n : CLASES.keySet()) assertFalse(Edicion.esconde(n, CLASES)); assertFalse(Edicion.esconde("mesa_de_costura", CLASES)); assertTrue(Edicion.capitulo("cuerpos")); assertTrue(Edicion.nota("cuerpos"));
    }
    @Test void elArchivoDiceCual(@TempDir Path d) throws Exception {
        Files.writeString(d.resolve("codecinis-edicion.txt"), "# una nota\n Clase = 3 \r\n"); Edicion.lee(d); assertEquals(3, Edicion.clase());
        for (int i = 0; i < 46; i++) assertEquals(i == 3, Edicion.ofrece(i));
    }
    @Test void unArchivoRaroNoRompeNada(@TempDir Path d) throws Exception {
        for (String s : List.of("", "clase=", "clase=tres", "clase=-1", "clase=99", "hola")) { Files.writeString(d.resolve("codecinis-edicion.txt"), s); Edicion.lee(d); assertFalse(Edicion.hay(), s); }
        Files.write(d.resolve("codecinis-edicion.txt"), new byte[] {(byte) 0xFF, (byte) 0xFE, 0, 1, (byte) 0xC3}); Edicion.lee(d); assertFalse(Edicion.hay());
    }
    /** Un archivo no abre lo que esta cerrado. */
    @Test void noAbreLoCerrado() { for (Lista l : Lista.values()) if (Lista.cerrada(l.numero)) assertEquals(-1, Edicion.de(List.of("clase=" + l.numero))); for (int n = 40; n < 45; n++) assertEquals(-1, Edicion.de(List.of("clase=" + n))); }
    @Test void quedaLoSuyoYLosVecinos() {
        Edicion.pon(3);
        for (Lista l : Lista.values()) { String n = l.name().toLowerCase(Locale.ROOT); assertEquals(l.numero != 3, Edicion.esconde(n, CLASES), n); if (Lista.cerrada(l.numero)) assertFalse(Activas.es(l.numero)); }
        int vecinos = 0; for (int i = 0; i < 46; i++) if (Activas.es(i) && i != 3) vecinos++; assertTrue(vecinos >= 5, "el mundo necesita a los demas: " + vecinos);
        assertFalse(Edicion.esconde("mano_3", CLASES)); assertTrue(Edicion.esconde("mano_12", CLASES)); assertFalse(Edicion.esconde("pedestal_de_resonancia", CLASES)); assertFalse(Edicion.esconde("mazo", CLASES));
        for (String c : List.of("ahora", "caminos", "mapa", "portadores", "cartas", "logros", "lugares")) assertTrue(Edicion.capitulo(c)); assertFalse(Edicion.capitulo("cuerpos"));
    }
}
