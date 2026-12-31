package com.codecinis.client;

import com.codecinis.CodeCinis;
import com.codecinis.PuenteCargador;
import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.network.ConnectionData;
import net.minecraftforge.network.NetworkHooks;

/** El número de versión en la esquina del menú, y cuándo abrir la ventana: solo en el menú, nunca dentro de una partida. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class AvisoVersion {
    private static final int CADA = 5;
    private static boolean llego, vistoSuelto, vistoVolvio, vistoHay, vistoLista, bajarSola;
    private static Connection conexion;
    /** La versión del otro jugador si es distinta; se muestra al volver al menú. */
    private static String deLaPartida = "";
    private static int tic;
    static Map<String, String> estado = Map.of();

    private AvisoVersion() { }

    static String version() { return ModList.get().getModContainerById(CodeCinis.ID).map(c -> c.getModInfo().getVersion().toString()).orElse("?"); }

    @SubscribeEvent
    public static void alMenu(ScreenEvent.Init.Post e) {
        if (!(e.getScreen() instanceof TitleScreen s)) return;
        e.addListener(new Numero(s));
        if (llego) return;
        llego = true;
        estado = PuenteCargador.pide("menu");
        // Con el aviso apagado no se pregunta nada por internet, salvo que quiera bajarlas solas.
        if (!"si".equals(estado.get("callado")) || "si".equals(estado.get("siempre"))) estado = PuenteCargador.pide("busca");
    }

    @SubscribeEvent
    public static void tic(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft m = Minecraft.getInstance();
        mira(m.screen);
        if (m.level != null || ++tic % CADA != 0 || !llego || m.getOverlay() != null || !PuenteCargador.hay()) return;
        estado = PuenteCargador.pide("estado");
        String fase = estado.getOrDefault("fase", "");
        if (fase.equals("hay") && "si".equals(estado.get("siempre")) && !bajarSola) {
            bajarSola = vistoHay = true;
            PuenteCargador.pide("baja");
        }
        if (!(m.screen instanceof TitleScreen) && !(m.screen instanceof JoinMultiplayerScreen)) return;
        VentanaVersion.Vista v = null;
        if (!estado.getOrDefault("aviso", "").isEmpty() && !vistoVolvio) { vistoVolvio = true; v = VentanaVersion.Vista.VOLVIO; }
        else if (estado.containsKey("suelto") && !vistoSuelto) { vistoSuelto = true; v = VentanaVersion.Vista.SUELTO; }
        else if (!deLaPartida.isEmpty()) v = VentanaVersion.Vista.DISTINTA;
        else if (fase.equals("lista") && !vistoLista) { vistoLista = true; v = VentanaVersion.Vista.LISTA; }
        else if (fase.equals("hay") && !vistoHay && !"si".equals(estado.get("callado"))) { vistoHay = true; v = VentanaVersion.Vista.OFRECE; }
        if (v == null) return;
        m.setScreen(new VentanaVersion(m.screen, v, deLaPartida));
        if (v == VentanaVersion.Vista.DISTINTA) deLaPartida = "";
    }

    /** El jugador ya la vio terminar en la ventana: no hace falta avisarle otra vez. */
    static void yaVioLista() { vistoLista = true; }
    static void yaVioHay() { vistoHay = true; }

    /** Mientras se conecta, guarda la conexión; al terminar, entre o no, Forge ya sabe qué versión tiene el otro. */
    private static void mira(Screen s) {
        if (s instanceof ConnectScreen c) {
            if (conexion == null) try {
                for (Field f : ConnectScreen.class.getDeclaredFields()) if (f.getType() == Connection.class) {
                    f.setAccessible(true);
                    conexion = (Connection) f.get(c);
                }
            } catch (ReflectiveOperationException | RuntimeException x) {
                // Sin esto solo se pierde el aviso de versiones distintas.
            }
        } else if (conexion != null) {
            ConnectionData d = conexion.channel() == null ? null : NetworkHooks.getConnectionData(conexion);
            conexion = null;
            var otro = d == null ? null : d.getModData().get(CodeCinis.ID);
            deLaPartida = otro == null || otro.getRight().equals(version()) ? "" : otro.getRight();
        }
    }

    /** Arriba a la izquierda: a la derecha otros mods ponen sus botones. Se toca, o se llega con Tab, y abre los ajustes de versión. */
    private static final class Numero extends AbstractButton {
        private final Screen menu;

        Numero(Screen menu) {
            super(0, 4, 10, 12, Component.empty());
            this.menu = menu;
            pon();
        }

        private void pon() {
            boolean lista = !estado.getOrDefault("siguiente", "").isEmpty();
            String s = "Code Cinis " + version() + (lista ? " · " + estado.get("siguiente") + " lista" : "hay".equals(estado.get("fase")) ? " · hay " + estado.get("version") : "bajando".equals(estado.get("fase")) ? " · bajando" : "");
            setMessage(Component.literal(s));
            setWidth(Minecraft.getInstance().font.width(s) + 8);
            setX(2);
        }

        @Override
        public void onPress() { Minecraft.getInstance().setScreen(new VentanaVersion(menu, VentanaVersion.Vista.AJUSTES, "")); }

        @Override
        protected void renderWidget(GuiGraphics g, int x, int y, float parcial) {
            pon();
            g.fill(getX(), getY(), getX() + getWidth(), getY() + height, isHoveredOrFocused() ? 0xC03A2418 : 0x70000000);
            if (isHoveredOrFocused()) g.fill(getX(), getY() + height - 1, getX() + getWidth(), getY() + height, 0xFFFF9A2E);
            g.drawString(Minecraft.getInstance().font, getMessage(), getX() + 4, getY() + 2, getMessage().getString().contains("·") ? 0xFFB45A : 0xF0DFB8);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput n) { defaultButtonNarrationText(n); }
    }

    /** También desde la lista de mods, en «Configurar». */
    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registro {
        private Registro() { }

        @SubscribeEvent
        public static void alPartir(FMLClientSetupEvent e) {
            ModList.get().getModContainerById(CodeCinis.ID).ifPresent(c -> c.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory((m, s) -> new VentanaVersion(s, VentanaVersion.Vista.AJUSTES, ""))));
        }
    }
}
