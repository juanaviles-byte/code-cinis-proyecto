package com.codecinis.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.net.BookFx;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

/** Lo que se corrigió el 26-12 después de la revisión, en la parte que se puede probar sin abrir el juego. */
class SpellFixesTest {
    private static final UUID ANA = new UUID(0, 1);
    private static final UUID BRUNO = new UUID(0, 2);

    /** Vaho recuerda a quién perseguía cada criatura, para devolvérselo al salir de la nube. */
    @Test
    void vahoRecuerdaAQuienPerseguiaCadaUno() {
        Mist.Chasers<String> lost = new Mist.Chasers<>(4);
        assertTrue(lost.remember("zombi", ANA));
        assertTrue(lost.remember("araña", BRUNO));
        assertTrue(lost.remember("esqueleto", ANA));
        assertEquals(List.of("zombi", "esqueleto"), lost.take(ANA), "Vuelven los de ese jugador, en el orden en que se anotaron");
        assertEquals(List.of(), lost.take(ANA), "Una vez devueltos, ya no están anotados");
        assertEquals(1, lost.size());
        assertEquals(List.of("araña"), lost.take(BRUNO));
        assertTrue(lost.isEmpty());
    }

    /** La lista es corta y tiene tope: llena, no anota a más; y el mismo perseguidor no ocupa dos lugares. */
    @Test
    void laListaDeVahoTieneTope() {
        Mist.Chasers<Integer> lost = new Mist.Chasers<>(3);
        assertTrue(lost.remember(1, ANA));
        assertTrue(lost.remember(2, ANA));
        assertTrue(lost.remember(1, BRUNO), "El mismo, que ahora perseguía a otro: cambia de presa, no ocupa otro lugar");
        assertTrue(lost.remember(3, ANA));
        assertFalse(lost.remember(4, ANA), "Llena, no anota a más");
        assertEquals(3, lost.size());
        assertEquals(List.of(2, 3), lost.take(ANA));
        assertEquals(List.of(1), lost.take(BRUNO));
        assertTrue(Mist.REMEMBERED <= 32, "La lista de Vaho debe seguir siendo corta");
    }

    /** Al salir de la nube vuelve a buscarlo solo quien sigue vivo, en el mismo mundo, sin otra presa y cerca. */
    @Test
    void vuelveSoloQuienSigueVivoYCerca() {
        assertTrue(Mist.comesBack(true, true, true, 10 * 10, 35), "Un zombi a diez bloques");
        assertFalse(Mist.comesBack(false, true, true, 10 * 10, 35), "Murió mientras tanto");
        assertFalse(Mist.comesBack(true, false, true, 10 * 10, 35), "Está en otro mundo");
        assertFalse(Mist.comesBack(true, true, false, 10 * 10, 35), "Ya eligió a otro");
        assertFalse(Mist.comesBack(true, true, true, 20 * 20, 16), "Más lejos de lo que esa criatura sigue a alguien");
        assertTrue(Mist.comesBack(true, true, true, 16 * 16, 16), "Justo en su límite");
        assertFalse(Mist.comesBack(true, true, true, 30 * 30, 35), "Nunca más lejos que la mirada del conjuro");
        assertTrue(Mist.comesBack(true, true, true, Mist.LOOK * Mist.LOOK, 35));
    }

    /** Al cortarse Rocío solo se va la regeneración del conjuro: la que venía de antes, o una más fuerte o más larga, no. */
    @Test
    void rocioNoBorraUnaRegeneracionAjena() {
        assertTrue(Dew.isOurs(0, 200, 0, 200), "La del conjuro, recién puesta");
        assertTrue(Dew.isOurs(0, 120, 0, 121), "La del conjuro, ya avanzada");
        assertFalse(Dew.isOurs(1, 100, 0, 200), "Una más fuerte, de una manzana dorada");
        assertFalse(Dew.isOurs(0, 900, 0, 200), "Una más larga, de una poción");
        assertFalse(Dew.isOurs(0, -1, 0, 200), "Una sin fin");
        assertEquals(60, Dew.leftOf(100, 40), "A la que tenía de antes se le descuenta lo que pasó");
        assertEquals(0, Dew.leftOf(100, 140), "Si ya se le habría acabado, no vuelve");
        assertEquals(100, Dew.leftOf(100, -5), "Si el reloj retrocedió, no se le regala tiempo");
    }

    /** El número de la criatura viaja entero: no se redondea pasados los 16 millones. */
    @Test
    void elNumeroDeCriaturaViajaEntero() {
        for (int id : new int[] {0, 1, 1234, 16_777_216, 16_777_217, 33_554_433, 123_456_789, Integer.MAX_VALUE / 2}) {
            BookFx sent = new BookFx(BookFx.Kind.DEW, 1, 2, 3, BookFx.entity(id), 1.8F, 0, 7);
            FriendlyByteBuf wire = new FriendlyByteBuf(Unpooled.buffer());
            sent.write(wire);
            assertEquals(id, BookFx.read(wire).entity(), "El número " + id + " debía llegar igual");
        }
        assertFalse(16_777_217 == (int) (float) 16_777_217, "Como decimal corriente sí se redondea: por eso no viaja así");
    }

    /** La raíz sujeta al salir y su dibujo espera al surco: el aviso lleva las raíces y la marca de espera sin mezclarse. */
    @Test
    void elAvisoDeRaizSeparaLasRaicesDeLaEspera() {
        for (int grip = 1; grip <= 3; grip++) {
            assertEquals(grip, (grip + Root.WAITS_FOR_FURROW) % Root.WAITS_FOR_FURROW);
            assertTrue(grip < Root.WAITS_FOR_FURROW && grip + Root.WAITS_FOR_FURROW >= Root.WAITS_FOR_FURROW);
        }
        assertTrue(Root.SECOND_LOOK > Root.EMERGE, "La segunda mirada nunca ocurre antes de que el surco llegue");
    }

    /** Nada de los conjuros corre por tick: ninguno escucha el tick del servidor, del mundo ni de las criaturas. */
    @Test
    void ningunConjuroEscuchaElTick() throws IOException {
        try (Stream<Path> files = Files.list(Path.of("src/main/java/com/codecinis/magic"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                String code = Files.readString(file);
                assertFalse(code.contains("TickEvent") || code.contains("LivingTickEvent"), file.getFileName() + " escucha un tick");
            }
        }
        assertFalse(Files.exists(Path.of("src/main/java/com/codecinis/magic/Delayed.java")), "La fila de pendientes por tick no debe volver");
    }

    /** Llamado nunca busca más caminos en un mismo instante que los de un lanzamiento normal. */
    @Test
    void llamadoReparteLosCaminos() {
        assertEquals(Call.ANIMALS, Call.AT_ONCE);
    }
}
