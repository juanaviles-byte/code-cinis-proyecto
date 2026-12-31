package com.codecinis.client.pulso;

import com.codecinis.client.*;
import com.codecinis.client.libros.OtrosLibros;
import com.codecinis.core.pulso.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.pulso.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;

/** La magia del pulso: lo que solo existe en el juego de quien juega. Aqui estan los botones; lo que pasa lo decide el servidor. */
public final class VistaPulso {
    static CompoundTag es = new CompoundTag(); static int gesto; private static boolean apretado, avisado; private static int cambio;
    /** Hace cuanto salio el ultimo gesto, y si fue en el latido. */ static int salio = 99; static boolean bien;
    private VistaPulso() { }
    public static boolean tiene() { return es.getBoolean("tiene"); }
    public static boolean lleva() { return es.getBoolean("lleva"); }
    /** Lo lleva y se ve: con el Hueco en la mano, la pantalla y los botones son de ese. */
    static boolean manda() { return lleva() && !OtrosLibros.FALTA.equals(OtrosLibros.lleva()); }
    /** Medios corazones apartados por gestos y por Cuencos. */
    public static int prestados() { return es.getInt("aparte") + es.getInt("cuenco") + es.getInt("vraal"); }
    static long hora() { return Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime(); }
    static int periodo() { LocalPlayer p = Minecraft.getInstance().player; return p == null ? 24 : Latido.periodo(p.getHealth(), p.getMaxHealth()); }

    public static void conecta(IEventBus bus) {
        Hilo.escucha("pulso", t -> { boolean antes = lleva(); es = t; if (antes != lleva() || !avisado) { avisado = true; gesto = t.getInt("gesto"); } libro(); });
        Hilo.escucha("pulso_hebra", Hebras::llega); Hilo.escucha("pulso_tira", Hebras::tira); Hilo.escucha("pulso_tazas", Hebras::tazas);
        Hilo.escucha("pulso_dice", t -> BookLine.speak(Component.translatable(t.getString("c")).withStyle(s -> t.getString("c").contains(".cinis.") ? s : s.withColor(0xF0A8A0))));
        Hilo.escucha("pulso_sale", t -> { salio = 0; bien = t.getBoolean("bien"); });
        Hilo.escucha("pulso_nombres", t -> { List<RuedaDeGestos.Gesto> l = new ArrayList<>(); for (int n : t.getIntArray("n")) l.add(new RuedaDeGestos.Gesto("codecinis.pulso.nombre." + n, new ItemStack(Items.NAME_TAG), 0, () -> true, () -> { CompoundTag q = new CompoundTag(); q.putString("hace", "nombra"); q.putInt("n", n); Hilo.pide("pulso", q); })); Minecraft.getInstance().tell(() -> RuedaDeGestos.abre("codecinis.pulso.nombra", 0xC83048, l)); });
        bus.addListener((RegisterGuiOverlaysEvent e) -> e.registerAbove(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.PLAYER_HEALTH.id(), "corazones_prestados", BarraPulso::corazones));
        bus.addListener((RegisterGuiOverlaysEvent e) -> e.registerAbove(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR.id(), "par_del_pulso", BarraPulso::par));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Cosas.RUEDA_DATOS.get(), DibujoRueda::new));
        MinecraftForge.EVENT_BUS.register(VistaPulso.class); MinecraftForge.EVENT_BUS.register(Hebras.class); MinecraftForge.EVENT_BUS.register(BarraPulso.class);
        com.codecinis.client.interfaz.ParaNexo.SUMAN.add(VistaPulso::paraNexo);
    }
    /** Sus capitulos del Cuaderno. */
    public static void capitulos() { PaginaPulso.suma(); }
    /** Lo que se ve al costado: Kravhul, o el libro de siempre. */
    public static void libro() { /* El que falta va primero: al soltarlo, quien lo dibuja llama aqui. */ if (OtrosLibros.FALTA.equals(OtrosLibros.lleva())) return; if (lleva()) { OtrosLibros.lleva(OtrosLibros.KRAVHUL, es.getInt("etapa")); OtrosLibros.late(20F / periodo()); } else if (OtrosLibros.KRAVHUL.equals(OtrosLibros.lleva())) { OtrosLibros.lleva("", 1); OtrosLibros.late(-1); } }
    private static void paraNexo(Map<String, Object> m) { m.put("pulso", !tiene() ? "" : (lleva() ? "1" : "0") + "|" + Gesto.de(gesto).id + "|" + prestados() + "|" + es.getInt("etapa") + "|" + es.getList("tazas", 10).size()); }

    // ------------------------------------------------------------------ botones

    static void pide(String hace, Object... con) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); for (int i = 0; i < con.length; i += 2) if (con[i + 1] instanceof Integer n) t.putInt((String) con[i], n); else if (con[i + 1] instanceof Long n) t.putLong((String) con[i], n); else if (con[i + 1] instanceof Boolean b) t.putBoolean((String) con[i], b); Hilo.pide("pulso", t); }
    static void cambia(boolean si) { es.putBoolean("lleva", si); libro(); pide("lleva", "si", si); }
    /** Pasa a Kravhul en medio de lo que sea. */ public static void pasa() { cambia(true); }
    static void pone(int n) { gesto = Math.floorMod(n, Gesto.CUANTOS); cambio = 40; pide("gesto", "gesto", gesto); Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WOOL_PLACE, 1.4F, .4F)); if (!com.codecinis.client.claro.Ajustes.linea()) BookLine.say(Component.translatable("codecinis.pulso.gesto." + Gesto.de(gesto).id).append(": ").append(Component.translatable("codecinis.pulso.gesto." + Gesto.de(gesto).id + ".corto"))); }

    /** Antes que el Code Cinis: con Kravhul abierto, usar lanza el gesto. Lo que trabaja con hilo se usa igual, con cualquier libro. */
    @SubscribeEvent(priority = EventPriority.HIGH) public static void alUsar(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft m = Minecraft.getInstance(); if (!e.isUseItem() || !ClientBook.isActive() || m.player == null || m.gameMode == null || e.isCanceled()) return; Item i = m.player.getMainHandItem().getItem(); boolean suyo = i == Cosas.HUSO.get() || i == Cosas.CARRETE.get() || i == Cosas.VENDA.get() || i == Cosas.CAMPANILLA.get();
        if (suyo) { e.setCanceled(true); e.setSwingHand(false); if (e.getHand() != InteractionHand.MAIN_HAND || apretado) return; apretado = true; if (m.hitResult instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, h).consumesAction()) { m.player.swing(InteractionHand.MAIN_HAND); return; } m.gameMode.useItem(m.player, InteractionHand.MAIN_HAND); return; }
        if (!manda() || BookClient.isUsable(m.hitResult)) return; e.setCanceled(true); e.setSwingHand(false); if (e.getHand() != InteractionHand.MAIN_HAND || apretado) return; apretado = true; LocalPlayer p = m.player;
        // La mirada de este instante, como hace Minecraft al usar un objeto.
        p.connection.send(new ServerboundMovePlayerPacket.PosRot(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot(), p.onGround())); pide("lanza", "gesto", gesto, "hora", hora());
    }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void alGirar(InputEvent.MouseScrollingEvent e) { if (!manda() || !ClientBook.isActive() || Minecraft.getInstance().player == null || Minecraft.getInstance().screen != null || e.getScrollDelta() == 0) return; e.setCanceled(true); pone(gesto + (e.getScrollDelta() > 0 ? -1 : 1)); }

    /** Cruceta izquierda con el libro abierto. Con Kravhul es su rueda; con el Code Cinis, la de siempre, que ahora sabe pasar a Kravhul. */
    @SubscribeEvent public static void alAbrir(ScreenEvent.Opening e) { if (e.getNewScreen() instanceof BookmarkWheel && lleva()) { e.setCanceled(true); Minecraft.getInstance().tell(VistaPulso::rueda); } }
    static void rueda() {
        List<RuedaDeGestos.Gesto> l = new ArrayList<>(); Item[] cosas = {Items.STRING, Items.LEAD, Items.BELL, Items.ENDER_PEARL, Items.ECHO_SHARD}; for (Gesto g : Gesto.values()) l.add(new RuedaDeGestos.Gesto("codecinis.pulso.rueda." + g.id, new ItemStack(cosas[g.ordinal()]), 0, () -> true, () -> pone(g.ordinal())));
        l.add(new RuedaDeGestos.Gesto("codecinis.pulso.vuelve", new ItemStack(com.codecinis.CodeCinis.BOOK.get()), 0, () -> true, () -> cambia(false))); RuedaDeGestos.abre("codecinis.pulso.rueda", 0xC83048, l);
    }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END) return; if (!m.options.keyUse.isDown()) apretado = false; if (m.level == null || m.player == null || m.isPaused()) return; Hebras.pasa(); if (salio < 99) salio++; if (cambio > 0) cambio--;
        // El latido se oye bajito mientras el libro esta abierto. Lo marcan el sonido y la luz: el mando no vibra.
        if (manda() && ClientBook.isActive() && Latido.lejos(hora(), periodo()) == 0) m.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_HEARTBEAT, 1.1F, .16F));
    }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { es = new CompoundTag(); avisado = false; Hebras.olvida(); libro(); }
}
