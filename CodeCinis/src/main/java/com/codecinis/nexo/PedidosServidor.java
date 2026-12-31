package com.codecinis.nexo;

import com.codecinis.CodeCinis;
import com.codecinis.core.herreria.Forjada;
import com.codecinis.core.nexo.Pedidos;
import com.codecinis.herreria.Fogon;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * El servidor decide los pedidos de las apps. La app solo dice qué quiere hacer el jugador; aquí se revisa que sea ese
 * jugador (es quien lo mandó), el lugar y los materiales, y se hace por el mismo camino que con el mando. Nunca ejecuta
 * comandos, ni da objetos fuera de ese camino, ni toca a otro jugador. Un pedido malo no tumba nada: se contesta o se descarta.
 *
 * <p>El límite y los números repetidos se llevan en memoria, por jugador, y se olvidan cuando sale. Nada va al guardado.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class PedidosServidor {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Solo se toca desde el hilo del servidor. */
    private static final Map<UUID, Pedidos> DE = new HashMap<>();

    private PedidosServidor() { }

    /** Llega un pedido de ese jugador. Desde el hilo del servidor. */
    static void atiende(ServerPlayer p, int numero, String clave, byte[] datos, long llego) {
        try {
            if (p.hasDisconnected()) return;
            byte respuesta = DE.computeIfAbsent(p.getUUID(), u -> new Pedidos()).atiende(numero, clave, datos, llego, RedPedidos.reloj(), new Pedidos.Juego() {
                @Override public byte forja(Forjada pieza) { return PedidosServidor.forja(p, pieza); }
                @Override public byte otro(String que, byte[] b) { return com.codecinis.mas.DeLaApp.atiende(p, que, b); }
            });
            if (respuesta != Pedidos.DESCARTA) RedPedidos.responde(p, numero, respuesta);
        } catch (Throwable e) {
            LOGGER.warn("Code Cinis: un pedido de una app falló y se dejó pasar.", e);
        }
    }

    /**
     * {@code forjar}: igual que templar en el Fogón con el mando. El Fogón es para todas las clases, así que no pide clase.
     * Cuesta lo mismo; con el mando el servidor no hace esperar, así que aquí tampoco.
     */
    private static byte forja(ServerPlayer p, Forjada pieza) {
        try {
            if (p.isSpectator()) return Pedidos.LUGAR;
            return switch (Fogon.forja(p, pieza)) {
                case Fogon.VALE -> Pedidos.ACEPTADO;
                case Fogon.MATERIALES -> Pedidos.MATERIALES;
                case Fogon.MALA -> Pedidos.MALA;
                default -> Pedidos.LUGAR;
            };
        } catch (Throwable e) {
            LOGGER.warn("Code Cinis: el pedido de forjar falló y se contestó que no.", e);
            return Pedidos.MALA;
        }
    }

    @SubscribeEvent
    public static void alSalirPedidos(PlayerEvent.PlayerLoggedOutEvent ev) { DE.remove(ev.getEntity().getUUID()); }
}
