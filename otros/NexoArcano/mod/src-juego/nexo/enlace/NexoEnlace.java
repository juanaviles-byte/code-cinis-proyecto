package nexo.enlace;

import com.mojang.logging.LogUtils;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import nexo.red.ClavesArchivo;
import nexo.red.Reparto;
import nexo.red.Tipos;

/** La única parte que toca Minecraft: escucha el ciclo del cliente y muestra el código de seis números. No registra bloques, objetos ni nada en el mundo. */
@Mod("nexoarcano_enlace")
public final class NexoEnlace {
    public NexoEnlace() { DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> Cliente::empezar); }

    static final class Cliente {
        private static Mensajero mensajero; private static volatile String codigo; private static int cuenta;
        /** Si Code Cinis no trae su clase, el mod se queda quieto: ni red ni avisos. */
        static void empezar() {
            // En una partida de una sola clase no hay tableta que buscar: no se pregunta nada a la red.
            if (Files.exists(net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("codecinis-edicion.txt"))) return;
            LectorCodeCinis lector = LectorCodeCinis.busca(NexoEnlace.class.getClassLoader(), LectorCodeCinis.CLASE); if (lector == null) { LogUtils.getLogger().info("Nexo Arcano: Code Cinis no ofrece sus datos; no hay nada que enviar."); return; }
            File casa = new File(System.getProperty("user.home"), ".nexoarcano"), entrega = new File(casa, "entrega"); Thread t = new Thread(() -> saca(entrega), "nexo-entrega"); t.setDaemon(true); t.start();
            try { ClavesArchivo c = new ClavesArchivo(new File(System.getProperty("user.home"), ".nexoarcano/juego.properties")); mensajero = new Mensajero(Entrega.con(lector, Entrega.nombres(casa)), PedidosCodeCinis.busca(NexoEnlace.class.getClassLoader(), PedidosCodeCinis.CLASE), new Reparto(entrega), new Mensajero.Pantalla() { public void codigo(String n) { codigo = n; } public void registro(String t) { LogUtils.getLogger().info("Nexo Arcano: {}", t); } }, c.id(), c, Integer.getInteger("nexo.udp", Tipos.PUERTO_UDP)).deAutor(Entrega.delAutor(casa)); }
            catch (IOException e) { LogUtils.getLogger().warn("Nexo Arcano: no pude abrir los vínculos guardados", e); return; }
            MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn e) -> mensajero.iniciar()); MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> mensajero.detener()); MinecraftForge.EVENT_BUS.addListener(Cliente::ciclo);
        }
        /** Fuera del hilo del juego: si Code Cinis trae una app, la deja lista para el teléfono. */
        private static void saca(File entrega) {
            try { var f = ModList.get().getModFileById("codecinis"); if (f == null) return; String q = Entrega.copia(n -> { Path p = f.getFile().findResource(Entrega.DENTRO, n); return Files.exists(p) ? Files.newInputStream(p) : null; }, entrega); if (!q.equals("nada")) LogUtils.getLogger().info("Nexo Arcano: la app que trae Code Cinis: {}", q); }
            catch (IOException | RuntimeException e) { LogUtils.getLogger().warn("Nexo Arcano: no pude dejar lista la app nueva", e); }
        }
        private static void ciclo(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return; Minecraft m = Minecraft.getInstance(); if (m.level == null) return; mensajero.pulso(System.nanoTime()); String c = codigo; if (c != null && cuenta++ % 20 == 0) m.gui.setOverlayMessage(Component.literal("Código para la tablet: " + c.substring(0, 3) + " " + c.substring(3)), false);
        }
    }
}
