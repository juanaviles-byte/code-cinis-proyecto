package com.codecinis.nexo;

import com.codecinis.CodeCinis;
import com.codecinis.client.ClientBook;
import com.codecinis.client.ClientVoice;
import com.codecinis.client.LiveBook;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.net.BookState;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Lo que el juego deja leer a Nexo Arcano (la tablet), y nada más: es de solo lectura y no recibe pedidos. Nexo la busca
 * por su nombre, así ninguno de los dos mods necesita al otro. Mientras nadie la llame no hace nada: sin Nexo instalado no
 * se nota.
 * <p>
 * {@link #cambio()} sube cuando algo cambia; solo entonces vale la pena llamar a {@link #lee()}. Las dos se pueden llamar
 * desde cualquier hilo: devuelven una copia ya hecha, que el juego renueva dos veces por segundo.
 * <p>
 * Claves acordadas en el tablero (lo que todavía no existe en el juego no viene):
 * <ul>
 * <li>{@code libro}: identificador del libro que lleva, en minúsculas y sin tildes;</li>
 * <li>{@code aceptado}: si el libro ya aceptó a su portador;</li>
 * <li>{@code brasa}: de 0 a 1, en pasos de 0,05;</li>
 * <li>{@code mala}: si va por mala senda (hoy siempre falso: todavía no existe);</li>
 * <li>{@code hora}: de 0 a 23999; {@code clima}: 0 despejado, 1 lluvia, 2 tormenta; {@code lugar}: 0 superficie, 1 Nether,
 * 2 End; {@code tiempo}: si la hora corre.</li>
 * </ul>
 * Además van {@code clase} (su número, o −1), {@code par} (el par abierto) y {@code paginas} (cuántas tiene cosidas).
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class EstadoParaNexo {
    /** Cada cuántos ticks se renueva la copia cuando alguien la está mirando. */
    private static final int CADA = 10;
    /** La hora se avisa una vez por minuto, y de inmediato si salta (dormir, un comando). */
    static final int MINUTO = 1200;
    static final int SALTO = 60;

    private static volatile boolean alguienMira;
    private static volatile int cambio;
    private static volatile Map<String, Object> datos = Map.of();
    private static long horaAvisada = Long.MIN_VALUE;
    private static long tickAvisado;
    private static int ticks;

    private EstadoParaNexo() {
    }

    public static int version() {
        return 1;
    }

    /** Sube cuando algo cambia. Mientras sea el mismo número, {@link #lee()} devuelve lo mismo. */
    public static int cambio() {
        alguienMira = true;
        return cambio;
    }

    /** Los datos de ahora. No se puede modificar. Vacío si no hay partida. */
    public static Map<String, Object> lee() {
        alguienMira = true;
        return datos;
    }

    /** El nombre que usa el documento de Nexo para lo mismo. */
    public static Map<String, Object> estado() {
        return lee();
    }

    @SubscribeEvent
    public static void alPasarParaNexo(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !alguienMira || ++ticks % CADA != 0) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            if (!datos.isEmpty()) {
                datos = Map.of();
                horaAvisada = Long.MIN_VALUE;
                cambio++;
            }
            return;
        }
        BookState state = ClientBook.state();
        Map<String, Object> now = new LinkedHashMap<>();
        // El Ingeniero todavía no tiene libro propio en el juego: a las apps se les dice el suyo por su nombre.
        now.put("libro", com.codecinis.client.story.ClientStory.archetype() == com.codecinis.soberano.ClaseDePrueba.INGENIERO
                ? "ingeniero_de_lo_arcano" : LiveBook.book());
        now.put("aceptado", ClientVoice.stage() >= ClientVoice.ACEPTA);
        now.put("brasa", paso(state.emberAt(level.getGameTime()) / (float) CodeCinisPlayerData.MAX_EMBER));
        now.put("mala", false);
        long hora = Math.floorMod(level.getDayTime(), 24000L);
        boolean corre = corre(minecraft, level);
        // La hora cambia en cada tick: solo se da por cambiada una vez por minuto, o si salta.
        if (avisaLaHora(horaAvisada, hora, ticks - tickAvisado, corre)) {
            horaAvisada = hora;
            tickAvisado = ticks;
        }
        now.put("hora", horaAvisada);
        now.put("clima", level.isThundering() ? 2 : level.isRaining() ? 1 : 0);
        now.put("lugar", level.dimension() == Level.NETHER ? 1 : level.dimension() == Level.END ? 2 : 0);
        now.put("tiempo", corre);
        now.put("clase", com.codecinis.client.story.ClientStory.archetype());
        now.put("par", state.openPair());
        now.put("paginas", state.pages().cardinality());
        // Los metales de la herrería que lleva el jugador, para que la mesa de la tablet muestre solo esos: «número:cantidad»,
        // con el número del material (0 hierro, 1 cobre, 2 oro), separados por comas. Vacío si no lleva ninguno.
        StringBuilder metales = new StringBuilder();
        net.minecraft.world.item.Item[] lingote = com.codecinis.herreria.Fogon.LINGOTE;
        for (int i = 0; i < lingote.length; i++) {
            int cuantos = minecraft.player.getInventory().countItem(lingote[i]);
            if (cuantos > 0) metales.append(metales.length() > 0 ? "," : "").append(i).append(':').append(cuantos);
        }
        now.put("metales", metales.toString());
        com.codecinis.client.maestro.VistaMaestro.paraNexo(now);
        com.codecinis.client.interfaz.ParaNexo.pone(now);
        if (!now.equals(datos)) {
            datos = Collections.unmodifiableMap(now);
            cambio++;
        }
    }

    /** La Brasa en pasos de 0,05, de 0 a 1. */
    static float paso(float brasa) {
        return Math.round(Math.max(0, Math.min(1, brasa)) * 20) / 20F;
    }

    /**
     * Si toca avisar la hora de nuevo: la primera vez, al pasar un minuto, o si saltó más de lo que pudo correr sola.
     *
     * @param avisada la última hora avisada, o {@link Long#MIN_VALUE} si nunca
     * @param pasaron ticks del juego desde ese aviso
     */
    static boolean avisaLaHora(long avisada, long hora, long pasaron, boolean corre) {
        if (avisada == Long.MIN_VALUE || pasaron >= MINUTO) {
            return true;
        }
        long esperada = Math.floorMod(avisada + (corre ? pasaron : 0), 24000L);
        long lejos = Math.abs(hora - esperada);
        return Math.min(lejos, 24000 - lejos) > SALTO;
    }

    /** Si la hora del mundo corre. Solo se sabe con certeza jugando solo; con otros se da por cierto. */
    private static boolean corre(Minecraft minecraft, ClientLevel level) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        return server == null || server.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
    }
}
