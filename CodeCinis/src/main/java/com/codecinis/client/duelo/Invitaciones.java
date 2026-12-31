package com.codecinis.client.duelo;

import com.codecinis.client.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.mas.Registro;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;

/** L2 frente a otra persona, los dos mirandose y en calma: abre la rueda de duelos. Si esa persona ya invito, el mismo boton acepta. */
public final class Invitaciones {
    private static int quien = -1, queda, edad; private static String nombre = ""; private static boolean apretado, libros; private static int juntos, calla;
    private Invitaciones() { }
    public static void conecta() { Hilo.escucha("contienda", Invitaciones::llega); MinecraftForge.EVENT_BUS.register(Invitaciones.class); }
    private static void llega(CompoundTag t) {
        switch (t.getString("que")) { case "llega" -> { quien = t.getInt("ser"); nombre = t.getString("nombre"); queda = t.getInt("dura"); libros = t.getBoolean("libros"); edad = 0; } case "vence" -> queda = 0; case "empieza" -> { queda = 0; PantallaContienda.deDos(t); } default -> PantallaContienda.deDos(t); }
    }
    private static String boton() { return ArcaneBridge.controllerLive() ? "L2" : Minecraft.getInstance().options.keyUse.getTranslatedKeyMessage().getString(); }
    /** La mano no trae algo que se use: comida, un bloque, un arco. */
    private static boolean libre(ItemStack s) { return s.isEmpty() || BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("codecinis") && !(s.getItem() instanceof BlockItem) || s.getUseDuration() == 0 && !(s.getItem() instanceof BlockItem) && !(s.getItem() instanceof BucketItem) && !(s.getItem() instanceof SpawnEggItem); }
    /** A quien tengo enfrente, si tambien me mira. */
    private static Player frente() {
        // Con el libro activo, el boton es para lanzar. Aceptar una invitacion si se puede.
        if (com.codecinis.client.ClientBook.isActive() && queda <= 0) return null;
        Minecraft m = Minecraft.getInstance(); Player yo = m.player, r = null; /* a quien ya invito se le contesta con solo mirarlo */ boolean toca = queda > 0; if (com.codecinis.client.grimorios.VistaGrimorios.enDuelo()) return null; if (yo == null || m.level == null || m.screen != null || yo.isSpectator() || yo.isShiftKeyDown() || yo.hurtTime > 0) return null; double mejor = toca ? 5.8 : 4.2;
        for (Player p : m.level.players()) { if (p == yo || p.isSpectator() || p.isInvisible() || !p.isAlive()) continue; Vec3 v = p.getEyePosition().subtract(yo.getEyePosition()); double d = v.length(); if (d > mejor || d < .2) continue; v = v.scale(1 / d); if (toca && p.getId() == quien && yo.getViewVector(1).dot(v) > .75) return p; if (d > 4.2 || yo.getViewVector(1).dot(v) < .88 || Vec3.directionFromRotation(p.getXRot(), p.getYHeadRot()).dot(v.scale(-1)) < .7 || !yo.hasLineOfSight(p)) continue; mejor = d; r = p; }
        if (r == null || !m.level.getEntitiesOfClass(Mob.class, yo.getBoundingBox().inflate(9), q -> q instanceof Enemy && q.isAlive()).isEmpty()) return null; return r;
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true) public static void aprieta(InputEvent.InteractionKeyMappingTriggered e) {
        if (!e.isUseItem()) return; Player p = frente(); if (p == null || !libre(Minecraft.getInstance().player.getMainHandItem())) return; e.setCanceled(true); e.setSwingHand(false); if (e.getHand() != InteractionHand.MAIN_HAND || apretado) return; apretado = true;
        if (queda > 0 && p.getId() == quien) { queda = 0; pide("acepta", -1, ""); return; } int id = p.getId();
        RuedaDeGestos.abre("codecinis.contienda.modo", 0xFFB040, List.of(new RuedaDeGestos.Gesto("codecinis.contienda.modo.invocadores", new ItemStack(Registro.MAZO.get()), 0, () -> true, () -> pide("invita", id, "invocadores")), new RuedaDeGestos.Gesto(com.codecinis.grimorios.Encuentros.PERSONAS ? "codecinis.contienda.modo.grimorios" : "codecinis.contienda.modo.grimorios.falta", new ItemStack(Items.WRITABLE_BOOK), 0, () -> com.codecinis.grimorios.Encuentros.PERSONAS, () -> pide("invita", id, "grimorios"))));
    }
    private static void pide(String hace, int ser, String modo) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); if (ser >= 0) { t.putInt("ser", ser); t.putString("modo", modo); } Hilo.pide("contienda", t); }
    @SubscribeEvent public static void pasa(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END) return; if (apretado && !m.options.keyUse.isDown()) apretado = false; if (calla > 0) calla--; if (m.player != null && queda <= 0 && calla == 0 && m.player.tickCount % 10 == 0) { Player p = m.level.players().size() < 2 ? null : frente(); juntos = p == null ? 0 : juntos + 1; if (juntos == 3) { calla = 1200; juntos = 0; m.player.displayClientMessage(Component.translatable("codecinis.contienda.puedes", boton(), p.getGameProfile().getName()), true); } } if (queda <= 0 || m.player == null) return; queda--;
        if (edad % 40 == 0) { m.player.displayClientMessage(Component.translatable(libros ? "codecinis.contienda.llega.libros" : "codecinis.contienda.llega", nombre, boton()), true); if (edad == 0) { Arena.suena(SoundEvents.BELL_BLOCK, .7F, 1.4F); Arena.suena(SoundEvents.BOOK_PAGE_TURN, 1, 1); } } edad++;
    }
    @SubscribeEvent public static void sale(ClientPlayerNetworkEvent.LoggingOut e) { queda = 0; }
}
