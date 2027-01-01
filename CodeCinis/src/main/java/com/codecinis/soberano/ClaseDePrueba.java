package com.codecinis.soberano;

import com.codecinis.book.BookSync;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.soberano.Propios;
import com.codecinis.core.Pillar;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.maestro.Maestro;
import com.codecinis.story.StoryNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * Entrar y salir de la clase nueva desde el Muestrario, solo para probarla. Al entrar se guarda una copia de lo que el
 * jugador era; al salir se le devuelve tal cual, sin dejar rastro de la prueba. Sin el Muestrario en el JAR, {@link #prueba} no hace nada.
 * Lo demás SÍ funciona siempre: por aquí pasan también las clases de verdad (el mundo que ya trae una, la sala y los caminos).
 */
public final class ClaseDePrueba {
    /** El número fijo de la clase. */
    public static final int NUMERO = 42;
    /** El Ingeniero de lo Arcano. Su número quedó decidido el 27-12-2026: el 43. */
    public static final int INGENIERO = 43;
    /** La del metal vivo. */
    public static final int METAL = 44;
    /** El número provisorio que usó en la actualización 3. Quien guardó con él pasa al 43 al entrar. */
    private static final int INGENIERO_ANTES = 90;
    private static final String ANTES = "codecinis_antes_de_probar";
    private static final boolean CON_MUESTRARIO = ClaseDePrueba.class.getResource("/com/codecinis/client/Muestrario.class") != null;

    private ClaseDePrueba() {
    }

    /** El numero de la clase que llevaba antes, o -1. */
    public static int antes(ServerPlayer jugador) {
        CompoundTag guardado = EnchufeDelJuego.guardado(jugador);
        return guardado.contains(ANTES) ? guardado.getCompound(ANTES).getShort("arch") : -1;
    }

    /** Su primera clase, de verdad: no queda nada anterior a lo que volver. */
    public static boolean primera(ServerPlayer jugador, int numero) { if (!com.codecinis.core.Edicion.ofrece(numero)) return false;
        CodeCinisPlayerData datos = jugador.getCapability(PlayerDataEvents.DATA).orElse(null);
        if (datos == null || datos.archetype() >= 0) return false;
        if (numero == com.codecinis.alchemy.GrandAlchemist.number() ? !com.codecinis.alchemy.GrandAlchemist.become(jugador) : !entraODeja(jugador, numero)) return false;
        sinHuecos(jugador, datos);
        EnchufeDelJuego.guardado(jugador).remove(ANTES);
        com.codecinis.core.CodeCinisColecciones todo = com.codecinis.core.CodeCinisColecciones.get(jugador.server);
        todo.of(jugador.getUUID()).reachRank(numero, 0);
        todo.setDirty();
        StoryNetwork.sendClass(jugador);
        BookSync.send(jugador);
        return true;
    }

    /** Cambia de clase para siempre, venga de donde venga: no queda prueba a la que volver. */
    public static boolean deVerdad(ServerPlayer jugador, int numero) { if (!com.codecinis.core.Edicion.ofrece(numero)) return false;
        CodeCinisPlayerData datos = jugador.getCapability(PlayerDataEvents.DATA).orElse(null);
        if (datos == null || datos.archetype() == numero) return false;
        if (datos.archetype() < 0) return primera(jugador, numero);
        com.codecinis.core.CodeCinisColecciones todo = com.codecinis.core.CodeCinisColecciones.get(jugador.server);
        todo.of(jugador.getUUID()).reachRank(datos.archetype(), datos.tier());
        if (!cambia(jugador, numero) || datos.archetype() != numero) return false;
        EnchufeDelJuego.guardado(jugador).remove(ANTES);
        todo.of(jugador.getUUID()).reachRank(numero, datos.tier());
        todo.setDirty();
        return true;
    }

    /** Vuelve a lo que era antes de la prueba. */
    private static void deja(ServerPlayer jugador, CodeCinisPlayerData datos) {
        CompoundTag guardado = EnchufeDelJuego.guardado(jugador);
        boolean nueva = datos.archetype() == NUMERO;
        if (datos.archetype() == Maestro.NUMERO) {
            // Los suyos se guardan como están y esperan.
            Maestro.deja(jugador);
        }
        if (datos.archetype() == METAL) com.codecinis.metal.Colada.deja(jugador);
        if (nueva) {
            // Antes de cambiar nada: lo que hundió vuelve a sus manos.
            Soberano.deja(jugador);
            quitaPropios(jugador);
        }
        if (guardado.contains(ANTES)) {
            datos.deserializeNBT(guardado.getCompound(ANTES));
            guardado.remove(ANTES);
        } else {
            datos.setArchetype(CodeCinisPlayerData.NO_ARCHETYPE);
        }
        if (nueva) RedSoberano.yaNoEs(jugador);
    }

    /** Sus cuatro conjuros. Se lanza la página de la izquierda, así que cada uno abre un par; enfrente va el que sigue, y ningún par se repite. */
    private static final int[][] PARES = {{Propios.PAGINA_MANO, Propios.PAGINA_COSTRA}, {Propios.PAGINA_COSTRA, Propios.PAGINA_PUERTA},
        {Propios.PAGINA_PUERTA, Propios.PAGINA_PLOMADA}, {Propios.PAGINA_PLOMADA, Propios.PAGINA_MANO}};

    private static void cose(ServerPlayer jugador, boolean pone) {
        CodeCinisColecciones todas = CodeCinisColecciones.get(jugador.server);
        CodeCinisColecciones.Entry libro = todas.of(jugador.getUUID());
        boolean cambio = false;
        for (int[] par : PARES) {
            cambio |= pone ? libro.sew(par[0]) : libro.unsew(par[0]);
        }
        if (cambio) {
            todas.setDirty();
        }
    }

    /**
     * Los cuatro propios quedan en los pares 1 a 4 y los dos primeros que ya había, Chispa y Candil, pasan al 5 y al 6. El
     * libro guarda seis pares. Al salir, los marcapáginas vuelven con la copia guardada y las cuatro páginas se descosen.
     */
    private static void ponePropios(ServerPlayer jugador, CodeCinisPlayerData datos) {
        cose(jugador, true);
        corre(datos, 0, PARES.length);
        for (int par = 0; par < PARES.length; par++) {
            marca(datos, par);
        }
        basicos(datos, 4);
        datos.setOpenPair(0);
    }

    /** Chispa y Candil siempre tienen su par: si no están en ninguno, ocupan los que queden libres desde ahí. */
    private static void basicos(CodeCinisPlayerData datos, int desde) {
        for (int k = 0; k < 2; k++) {
            boolean esta = false;
            for (int par = 0; par < CodeCinisPlayerData.BOOKMARK_PAIRS; par++) esta |= datos.bookmark(par, false) == k;
            for (int par = desde; par < CodeCinisPlayerData.BOOKMARK_PAIRS && !esta; par++) {
                if (vacio(datos, par) || desde > 0 && datos.bookmark(par, false) != 1 - k) { datos.setBookmark(par, false, k); datos.setBookmark(par, true, 1 - k); esta = true; }
            }
        }
    }

    /** Ninguna casilla queda apuntando a una página que ya no está en su libro. */
    public static void sinHuecos(ServerPlayer jugador, CodeCinisPlayerData datos) {
        CodeCinisColecciones.Entry libro = CodeCinisColecciones.get(jugador.server).of(jugador.getUUID());
        for (int par = 0; par < CodeCinisPlayerData.BOOKMARK_PAIRS; par++) {
            for (boolean der : new boolean[] {false, true}) { int q = datos.bookmark(par, der); if (q != CodeCinisPlayerData.NO_PAGE && !libro.hasPage(q)) datos.setBookmark(par, der, CodeCinisPlayerData.NO_PAGE); }
            if (datos.bookmark(par, false) == CodeCinisPlayerData.NO_PAGE && datos.bookmark(par, true) != CodeCinisPlayerData.NO_PAGE) { datos.setBookmark(par, false, datos.bookmark(par, true)); datos.setBookmark(par, true, CodeCinisPlayerData.NO_PAGE); }
        }
        basicos(datos, 0);
    }

    /** Desde ese par, corre los que siguen esa cantidad de lugares. */
    private static void corre(CodeCinisPlayerData datos, int desde, int cuantos) {
        for (int par = CodeCinisPlayerData.BOOKMARK_PAIRS - 1; par >= desde + cuantos; par--) {
            datos.setBookmark(par, false, datos.bookmark(par - cuantos, false));
            datos.setBookmark(par, true, datos.bookmark(par - cuantos, true));
        }
    }

    private static void marca(CodeCinisPlayerData datos, int par) {
        datos.setBookmark(par, false, PARES[par][0]);
        datos.setBookmark(par, true, PARES[par][1]);
    }

    private static void quitaPropios(ServerPlayer jugador) {
        cose(jugador, false);
    }

    private static boolean vacio(CodeCinisPlayerData datos, int par) {
        return datos.bookmark(par, false) == CodeCinisPlayerData.NO_PAGE && datos.bookmark(par, true) == CodeCinisPlayerData.NO_PAGE;
    }

    /**
     * Quien guardó con una versión anterior ya llevaba la clase, pero sin todos sus conjuros: se le ponen al entrar al mundo.
     * Con dos, los otros dos entran en los pares 3 y 4 y lo que había ahí pasa al 5 y al 6. Si esos no están libres, el
     * jugador ya ordenó su libro: solo se cosen las páginas y nada se mueve. No toca nada más de lo guardado.
     * Y quien guardó como Ingeniero con el número provisorio pasa al definitivo.
     */
    public static void alDia(ServerPlayer jugador) {
        CodeCinisPlayerData datos = jugador.getCapability(PlayerDataEvents.DATA).orElse(null);
        if (datos != null && datos.archetype() == INGENIERO_ANTES) {
            datos.setArchetype(INGENIERO);
            StoryNetwork.sendClass(jugador);
            BookSync.send(jugador);
        }
        if (datos == null || datos.archetype() != NUMERO) {
            return;
        }
        CodeCinisColecciones.Entry libro = CodeCinisColecciones.get(jugador.server).of(jugador.getUUID());
        if (!libro.hasPage(Propios.PAGINA_MANO)) {
            ponePropios(jugador, datos);
        } else if (!libro.hasPage(Propios.PAGINA_PUERTA)) {
            cose(jugador, true);
            if (vacio(datos, 4) && vacio(datos, 5)) {
                int abierto = datos.openPair();
                corre(datos, 2, 2);
                marca(datos, 2);
                marca(datos, 3);
                datos.setOpenPair(abierto >= 2 ? abierto + 2 : abierto);
            }
        } else {
            return;
        }
        BookSync.send(jugador);
    }

    /** Lo que pide el Muestrario por la red. Es la única puerta que se cierra en un JAR sin él: ahí nadie puede pedirse una clase. */
    public static boolean prueba(ServerPlayer jugador, int numero) { if (!com.codecinis.core.Edicion.ofrece(numero)) return false;
        return CON_MUESTRARIO && cambia(jugador, numero);
    }

    /** Si no la lleva, entra; si la lleva, vuelve a lo que era. Falso si no hizo nada. */
    public static boolean cambia(ServerPlayer jugador) {
        return cambia(jugador, NUMERO);
    }

    /** Lo mismo, para una de las dos clases de prueba. Si lleva la otra, primero la deja. */
    public static boolean cambia(ServerPlayer jugador, int numero) { if (!com.codecinis.core.Edicion.ofrece(numero)) return false;
        CodeCinisPlayerData antes = jugador.getCapability(PlayerDataEvents.DATA).orElse(null);
        if (antes != null && numero != antes.archetype() && (antes.archetype() == NUMERO || antes.archetype() == INGENIERO || antes.archetype() == METAL
                || antes.archetype() == Maestro.NUMERO || deBase(jugador, antes))) {
            deja(jugador, antes);
        }
        boolean si = entraODeja(jugador, numero);
        if (si && antes != null) {
            sinHuecos(jugador, antes);
            BookSync.send(jugador);
        }
        return si;
    }

    /** Lleva una clase de la base común, y entró desde el Muestrario. */
    private static boolean deBase(ServerPlayer jugador, CodeCinisPlayerData datos) {
        return com.codecinis.viva.Vivas.deBase(datos.archetype()) && EnchufeDelJuego.guardado(jugador).contains(ANTES);
    }

    private static boolean entraODeja(ServerPlayer jugador, int numero) {
        CodeCinisPlayerData datos = jugador.getCapability(PlayerDataEvents.DATA).orElse(null);
        if (datos == null) {
            return false;
        }
        if (numero == Maestro.NUMERO && datos.archetype() != numero && !Maestro.encendida()) {
            // Apagada no se entra; quien ya la llevaba sí puede salir.
            return false;
        }
        if (com.codecinis.viva.Vivas.deBase(numero) && (datos.archetype() == numero ? !deBase(jugador, datos) : com.codecinis.viva.Vivas.clase(numero) == null)) {
            // Es su clase de verdad, o no se puede elegir.
            return false;
        }
        CompoundTag guardado = EnchufeDelJuego.guardado(jugador);
        if (datos.archetype() != numero) {
            guardado.put(ANTES, datos.serializeNBT());
            if (numero == NUMERO) {
                datos.evolveTo(NUMERO, Pillar.OFICIO.bit() | Pillar.SOMBRAS.bit());
                ponePropios(jugador, datos);
            } else if (numero == Maestro.NUMERO) {
                datos.evolveTo(Maestro.NUMERO, Pillar.OFICIO.bit());
                Maestro.entra(jugador);
            } else if (com.codecinis.viva.Vivas.deBase(numero)) {
                datos.evolveTo(numero, com.codecinis.viva.Vivas.pilares(numero));
            } else if (numero == METAL) {
                datos.evolveTo(METAL, Pillar.OFICIO.bit() | Pillar.TEMPLE.bit());
                com.codecinis.metal.Colada.entra(jugador);
            } else {
                datos.evolveTo(INGENIERO, Pillar.OFICIO.bit() | Pillar.TEMPLE.bit());
            }
        } else {
            deja(jugador, datos);
        }
        StoryNetwork.sendClass(jugador);
        BookSync.send(jugador);
        return true;
    }
}
