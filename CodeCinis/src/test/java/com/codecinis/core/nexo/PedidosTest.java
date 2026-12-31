package com.codecinis.core.nexo;

import static org.junit.jupiter.api.Assertions.*;

import com.codecinis.core.herreria.Forjada;
import com.codecinis.core.herreria.Martillo;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Las reglas de la entrada para los pedidos de las apps: nada se cae, nada se hace dos veces y nada malo llega al juego. */
class PedidosTest {
    /** Un juego de mentira: cuenta cuántas veces le tocó forjar y contesta lo que se le diga. */
    private static final class Cuenta implements Pedidos.Juego {
        int veces;
        byte dice = Pedidos.ACEPTADO;
        boolean falla;

        @Override public byte forja(Forjada pieza) {
            assertNotNull(pieza);
            veces++;
            if (falla) throw new IllegalStateException("el juego falló");
            return dice;
        }
    }

    /** Una pieza que vale, sin golpes: 10 bytes. */
    private static byte[] lisa() {
        return Forjada.de(0, 1, 2, 0, 1, 2, new byte[0]).bytes();
    }

    /** Una pieza que vale, con un golpe: 12 bytes. */
    private static byte[] golpeada() {
        Martillo m = new Martillo(0, 0, 0, Forjada.GRANOS);
        assertTrue(m.golpea(16, 12, Martillo.ANCHA));
        return Forjada.de(0, 0, 0, 0, 0, 0, m.golpes()).bytes();
    }

    @Test
    void forjarBuenoSeHaceUnaSolaVez() {
        Pedidos p = new Pedidos();
        Cuenta juego = new Cuenta();
        assertEquals(10, lisa().length);
        assertEquals(Pedidos.ACEPTADO, p.atiende(7, "forjar", lisa(), 0, 0, juego));
        assertEquals(1, juego.veces);
        // El mismo número: la misma respuesta, sin hacerlo de nuevo, aunque ahora traiga otra cosa o el juego diga otra.
        juego.dice = Pedidos.MATERIALES;
        assertEquals(Pedidos.ACEPTADO, p.atiende(7, "forjar", lisa(), 300, 300, juego));
        assertEquals(Pedidos.ACEPTADO, p.atiende(7, "otra", new byte[3], 600, 600, juego));
        assertEquals(1, juego.veces);
        // Otro número sí se hace, y lo que el juego contesta llega tal cual.
        assertEquals(Pedidos.MATERIALES, p.atiende(8, "forjar", golpeada(), 900, 900, juego));
        juego.dice = Pedidos.LUGAR;
        assertEquals(Pedidos.LUGAR, p.atiende(9, "forjar", golpeada(), 1200, 1200, juego));
        assertEquals(3, juego.veces);
        assertEquals(Pedidos.MATERIALES, p.atiende(8, "forjar", golpeada(), 1500, 1500, juego));
        assertEquals(3, juego.veces);
    }

    @Test
    void cuatroPorSegundoYElRestoSeDescarta() {
        Pedidos p = new Pedidos();
        Cuenta juego = new Cuenta();
        for (int i = 0; i < 4; i++) assertEquals(Pedidos.ACEPTADO, p.atiende(i, "forjar", lisa(), i * 100, i * 100, juego));
        assertEquals(Pedidos.DESCARTA, p.atiende(4, "forjar", lisa(), 400, 400, juego));
        assertEquals(Pedidos.DESCARTA, p.atiende(5, "forjar", lisa(), 999, 999, juego));
        // Ni siquiera uno repetido pasa por encima del límite.
        assertEquals(Pedidos.DESCARTA, p.atiende(0, "forjar", lisa(), 999, 999, juego));
        assertEquals(4, juego.veces);
        // Pasado el segundo vuelve a entrar, y el número que se descartó no quedó anotado: ahora sí se hace.
        assertEquals(Pedidos.ACEPTADO, p.atiende(4, "forjar", lisa(), 1000, 1000, juego));
        assertEquals(5, juego.veces);
        // Cada jugador lleva su cuenta.
        assertEquals(Pedidos.ACEPTADO, new Pedidos().atiende(4, "forjar", lisa(), 1001, 1001, juego));
    }

    @Test
    void laListaDeLlegadas() {
        long[] l = Pedidos.nuevas();
        assertEquals(Pedidos.POR_SEGUNDO, l.length);
        for (int i = 0; i < 4; i++) assertTrue(Pedidos.cabe(l, 5000));
        assertFalse(Pedidos.cabe(l, 5000));
        assertFalse(Pedidos.cabe(l, 5999));
        // Al segundo justo ya salieron las cuatro: entran otras cuatro y ni una más.
        for (int i = 0; i < 4; i++) assertTrue(Pedidos.cabe(l, 6000));
        assertFalse(Pedidos.cabe(l, 6500));
        assertTrue(Pedidos.cabe(l, 7000));
        // Con el reloj en negativo o al revés tampoco se rompe ni se queda trabado.
        long[] otra = Pedidos.nuevas();
        assertTrue(Pedidos.cabe(otra, -9_000_000_000L));
        assertTrue(Pedidos.cabe(otra, Long.MAX_VALUE));
        assertTrue(Pedidos.cabe(otra, Long.MIN_VALUE + 1));
        for (int i = 0; i < 4; i++) assertTrue(Pedidos.cabe(otra, 1000));
        assertFalse(Pedidos.cabe(otra, 1000));
        assertTrue(Pedidos.cabe(otra, 500));
    }

    @Test
    void muyLargoSeDescartaSinRespuesta() {
        Pedidos p = new Pedidos();
        Cuenta juego = new Cuenta();
        assertEquals(Pedidos.DESCARTA, p.atiende(1, "forjar", new byte[Pedidos.TOPE + 1], 0, 0, juego));
        assertEquals(Pedidos.DESCARTA, p.atiende(2, "forjar", new byte[40_000], 2000, 2000, juego));
        assertEquals(Pedidos.DESCARTA, p.atiende(3, "forjar", null, 4000, 4000, juego));
        // Justo en el tope entra; para forjar es demasiado y la pieza es mala.
        assertEquals(Pedidos.MALA, p.atiende(4, "forjar", new byte[Pedidos.TOPE], 6000, 6000, juego));
        assertEquals(Pedidos.LUGAR, p.atiende(5, "otra", new byte[Pedidos.TOPE], 8000, 8000, juego));
        // Lo descartado no quedó anotado.
        assertEquals(Pedidos.ACEPTADO, p.atiende(1, "forjar", lisa(), 10_000, 10_000, juego));
        assertEquals(1, juego.veces);
    }

    @Test
    void claveQueNoSeConoceEsLugar() {
        Pedidos p = new Pedidos();
        Cuenta juego = new Cuenta();
        String[] claves = {"moldear", "", null, "FORJAR", "forjar ", "guardar_esbirro", "sellar", "x".repeat(500)};
        for (int i = 0; i < claves.length; i++) assertEquals(Pedidos.LUGAR, p.atiende(i, claves[i], lisa(), i * 1000L, i * 1000L, juego), "clave " + claves[i]);
        assertEquals(0, juego.veces);
    }

    @Test
    void forjarConBytesMalosEsMala() {
        Pedidos p = new Pedidos();
        Cuenta juego = new Cuenta();
        long t = 0;
        int n = 0;
        // El largo: de 10 a 34, y par.
        for (int largo : new int[] {0, 1, 9, 11, 35, 36, 200}) assertEquals(Pedidos.MALA, p.atiende(n++, "forjar", new byte[largo], t += 1000, t, juego), "largo " + largo);
        // Otra familia, un molde que el Fogón no tiene, un metal mezclado, un metal que el Fogón no tiene y un golpe fuera de la hoja.
        byte[] familia = lisa(), molde = lisa(), mezcla = lisa(), metal = lisa(), golpe = java.util.Arrays.copyOf(lisa(), 12);
        familia[0] = 1;
        molde[1] = 4;
        mezcla[5] = 1;
        metal[4] = 0x10;
        metal[5] = 0x63;
        golpe[10] = 16;
        golpe[11] = 40;
        for (byte[] mala : new byte[][] {familia, molde, mezcla, metal, golpe}) assertEquals(Pedidos.MALA, p.atiende(n++, "forjar", mala, t += 1000, t, juego));
        assertEquals(0, juego.veces);
        // Y las mismas piezas sin tocar sí valen.
        assertEquals(Pedidos.ACEPTADO, p.atiende(n++, "forjar", lisa(), t += 1000, t, juego));
        assertEquals(Pedidos.ACEPTADO, p.atiende(n, "forjar", golpeada(), t += 1000, t, juego));
        assertEquals(2, juego.veces);
    }

    @Test
    void siTardoMasDeDosSegundosYMedioNoGastaNada() {
        Pedidos p = new Pedidos();
        Cuenta juego = new Cuenta();
        assertEquals(Pedidos.DESCARTA, p.atiende(1, "forjar", lisa(), 0, Pedidos.TARDE + 1, juego));
        assertEquals(Pedidos.DESCARTA, p.atiende(2, "forjar", lisa(), 5000, 99_000, juego));
        assertEquals(0, juego.veces);
        // El número quedó libre: si la app insiste a tiempo, se hace.
        assertEquals(Pedidos.ACEPTADO, p.atiende(1, "forjar", lisa(), 100_000, 100_000 + Pedidos.TARDE, juego));
        assertEquals(1, juego.veces);
    }

    @Test
    void recuerdaLosUltimosTreintaYDos() {
        Pedidos p = new Pedidos();
        Cuenta juego = new Cuenta();
        long t = 0;
        for (int i = 0; i <= Pedidos.RECUERDA; i++) assertEquals(Pedidos.ACEPTADO, p.atiende(100 + i, "forjar", lisa(), t += 300, t, juego));
        assertEquals(Pedidos.RECUERDA + 1, juego.veces);
        juego.dice = Pedidos.MATERIALES;
        // El segundo todavía se recuerda; el primero ya se olvidó y se atiende como nuevo.
        assertEquals(Pedidos.ACEPTADO, p.atiende(101, "forjar", lisa(), t += 300, t, juego));
        assertEquals(Pedidos.RECUERDA + 1, juego.veces);
        assertEquals(Pedidos.MATERIALES, p.atiende(100, "forjar", lisa(), t += 300, t, juego));
        assertEquals(Pedidos.RECUERDA + 2, juego.veces);
    }

    @Test
    void siElJuegoFallaNoSeCae() {
        Pedidos p = new Pedidos();
        Cuenta juego = new Cuenta();
        juego.falla = true;
        assertEquals(Pedidos.MALA, p.atiende(1, "forjar", lisa(), 0, 0, juego));
        // Quedó anotado: no se intenta de nuevo con el mismo número.
        juego.falla = false;
        assertEquals(Pedidos.MALA, p.atiende(1, "forjar", lisa(), 1000, 1000, juego));
        assertEquals(1, juego.veces);
        // Sin juego, o con un juego que contesta cualquier cosa, tampoco.
        assertEquals(Pedidos.MALA, p.atiende(2, "forjar", lisa(), 2000, 2000, null));
        juego.dice = 9;
        assertEquals(Pedidos.DESCARTA, p.atiende(3, "forjar", lisa(), 3000, 3000, juego));
        juego.dice = Pedidos.DESCARTA;
        assertEquals(Pedidos.DESCARTA, p.atiende(4, "forjar", lisa(), 4000, 4000, juego));
        juego.dice = Pedidos.ACEPTADO;
        assertEquals(Pedidos.ACEPTADO, p.atiende(4, "forjar", lisa(), 5000, 5000, juego));
    }

    @Test
    void losNombresDeLasRespuestas() {
        assertEquals("aceptado", Pedidos.nombre(Pedidos.ACEPTADO));
        assertEquals("materiales", Pedidos.nombre(Pedidos.MATERIALES));
        assertEquals("lugar", Pedidos.nombre(Pedidos.LUGAR));
        assertEquals("mala", Pedidos.nombre(Pedidos.MALA));
        assertNull(Pedidos.nombre(Pedidos.DESCARTA));
        assertNull(Pedidos.nombre(4));
        assertNull(Pedidos.nombre(-128));
    }

    /** Datos al azar, muy largos, repetidos y con la clave equivocada: nada lanza una excepción y al juego solo le llega lo que vale. */
    @Test
    void alAzarNadaSeCaeNiSeGasta() {
        Random r = new Random(27);
        String[] claves = {"forjar", "forjar", "forjar", "forjar", "forjar", "forjar", "moldear", "", null, "cuidar", "\u0000", "forjar\n"};
        byte[][] buenas = {lisa(), golpeada()};
        Pedidos[] jugadores = {new Pedidos(), new Pedidos(), new Pedidos()};
        Cuenta juego = new Cuenta();
        long t = 0;
        int contestados = 0, aceptados = 0, malas = 0, lugares = 0, descartados = 0, antes;
        for (int i = 0; i < 6000; i++) {
            byte[] datos;
            switch (r.nextInt(8)) {
                case 0 -> datos = null;
                case 1 -> datos = new byte[r.nextInt(3) == 0 ? 1101 + r.nextInt(40_000) : r.nextInt(1101)];
                case 2 -> datos = new byte[10 + 2 * r.nextInt(13)];
                case 3, 4 -> {
                    // Una pieza buena con un byte cambiado.
                    datos = buenas[r.nextInt(2)].clone();
                    datos[r.nextInt(datos.length)] = (byte) r.nextInt(256);
                }
                case 5 -> datos = java.util.Arrays.copyOf(buenas[r.nextInt(2)], r.nextInt(40));
                default -> datos = buenas[r.nextInt(2)].clone();
            }
            if (datos != null && r.nextInt(4) == 0) r.nextBytes(datos);
            // El reloj casi siempre avanza poco; a veces salta, se queda o va al revés.
            t += r.nextInt(20) == 0 ? r.nextInt(5000) : r.nextInt(100);
            long llego = r.nextInt(50) == 0 ? r.nextLong() : t, ahora = r.nextInt(50) == 0 ? r.nextLong() : llego + (r.nextInt(10) == 0 ? r.nextInt(6000) : r.nextInt(30));
            int numero = r.nextInt(3) == 0 ? r.nextInt() : r.nextInt(200);
            String clave = claves[r.nextInt(claves.length)];
            juego.dice = (byte) (r.nextInt(12) == 0 ? r.nextInt(256) : r.nextInt(3));
            juego.falla = r.nextInt(15) == 0;
            Pedidos p = jugadores[r.nextInt(jugadores.length)];
            antes = juego.veces;
            byte[] copia = datos == null ? null : datos.clone();
            byte respuesta;
            try {
                respuesta = p.atiende(numero, clave, copia, llego, ahora, juego);
            } catch (Throwable e) {
                throw new AssertionError("se cayó en la vuelta " + i, e);
            }
            assertTrue(respuesta >= Pedidos.DESCARTA && respuesta <= Pedidos.MALA, "respuesta " + respuesta);
            // No tocó lo que le dieron.
            if (datos != null) assertArrayEquals(datos, copia);
            // Al juego solo se llega con «forjar», a tiempo y con una pieza que vale; y a lo sumo una vez.
            assertTrue(juego.veces - antes <= 1);
            if (juego.veces > antes) {
                assertEquals("forjar", clave);
                assertNotNull(Forjada.lee(datos));
                assertTrue(ahora - llego >= 0 && ahora - llego <= Pedidos.TARDE);
            }
            if (respuesta == Pedidos.DESCARTA) descartados++;
            else contestados++;
            if (respuesta == Pedidos.ACEPTADO) aceptados++;
            if (respuesta == Pedidos.MALA) malas++;
            if (respuesta == Pedidos.LUGAR) lugares++;
        }
        // La prueba pasó por todos los caminos.
        assertTrue(contestados > 500 && descartados > 500 && aceptados > 10 && malas > 100 && lugares > 100,
                contestados + " contestados, " + descartados + " descartados, " + aceptados + " aceptados, " + malas + " malas, " + lugares + " lugares");
        assertTrue(juego.veces > 30, "al juego llegaron " + juego.veces);
    }
}
