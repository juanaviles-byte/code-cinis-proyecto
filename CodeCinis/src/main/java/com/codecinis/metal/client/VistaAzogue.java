package com.codecinis.metal.client;

import com.codecinis.client.granos.Nube;
import com.codecinis.metal.vivo.*;
import com.codecinis.metal.core.*;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;

/** Lo que este juego sabe del metal de cada jugador. Antes de dibujar a uno, se presta su estado al dibujo y despues se devuelve. */
public final class VistaAzogue {
    /** Lo que cambia de un jugador a otro. */
    static final class Est { boolean puesta, fuera; int t = 999, a = VistaViva.BLANCO, b = VistaViva.BLANCO, tc = 999, q = 999, enjambre = 100, tope = 100, metales; byte[] ordenes = new byte[6]; String que = "", receta = ""; List<Entity> presas = List.of(); Map<String, Object[]> cambia = new LinkedHashMap<>(); String cuerpo; int tcu = 99, cumplida = -1, tk = 99, tv; }
    /** A quienes cubre un rato: quien, cuanto queda y el color. */
    private static final List<int[]> VISTE = new ArrayList<>();
    private static final Map<Integer, Est> DE = new HashMap<>();
    static Est de(int id) { return DE.get(id); }
    public static Est mio() { var p = Minecraft.getInstance().player; return p == null ? null : DE.get(p.getId()); }

    public static void recibe(Red7.Esta m) {
        Est e = DE.computeIfAbsent(m.jugador(), i -> new Est()); if (m.puesto() && !e.puesta) { e.tv = 0; e.t = m.t(); } if (!m.puesto()) e.t = 0; else if (Math.abs(e.t - m.t()) > 12) e.t = m.t(); e.puesta = m.puesto(); e.enjambre = m.enjambre(); e.tope = m.tope(); e.metales = m.metales(); e.ordenes = m.ordenes(); e.receta = m.receta(); int apartado = 0; if (!m.partes().isEmpty()) for (String s : m.partes().split(";")) apartado += s.startsWith("cuerpo=") ? Enjambre.CUERPO : Enjambre.PARTE; e.fuera = m.tope() <= 100 - Enjambre.PRESTA - apartado;
        if (m.color() != e.b) { e.a = e.b; e.b = m.color(); e.tc = 0; }
        Map<String, String> n = new HashMap<>(); for (String s : m.partes().split(";")) { String[] p = s.split("="); if (p.length == 2) n.put(p[0], p[1]); } String cu = n.remove("cuerpo"); if (!Objects.equals(cu, e.cuerpo)) { e.cuerpo = cu; e.tcu = 0; } e.cambia.keySet().removeIf(k -> !n.containsKey(k)); int ahora = Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.tickCount; n.forEach((k, v) -> { Object[] o = e.cambia.get(k); if (o == null || !o[0].equals(v)) e.cambia.put(k, new Object[] {v, ahora}); });
    }
    public static void recibe(Red7.Hace m) {
        Est e = DE.computeIfAbsent(m.jugador(), i -> new Est()); var l = Minecraft.getInstance().level; if (l == null) return;
        switch (m.que()) { case "orden" -> { e.cumplida = m.a(); e.tk = 0; } case "sale", "come", "abre" -> { } case "viste" -> { VISTE.removeIf(z -> z[0] == m.a()); VISTE.add(new int[] {m.a(), m.b(), e.b}); } default -> { e.que = m.que(); e.q = m.que().equals("espada") ? new int[] {12, 32, 10}[Mth.clamp(m.b(), 0, 2)] : m.que().equals("brazos") ? 24 : 0; List<Entity> p = new ArrayList<>(); for (int i : new int[] {m.a(), m.que().equals("brazos") ? m.b() : -1}) { Entity x = i < 0 ? null : l.getEntity(i); if (x != null) p.add(x); } e.presas = p; } }
    }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { DE.clear(); VISTE.clear(); }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || mc.level == null || mc.player == null || mc.isPaused()) return; Est m = mio();
        for (Iterator<int[]> i = VISTE.iterator(); i.hasNext(); ) { int[] z = i.next(); Entity x = mc.level.getEntity(z[0]); if (--z[1] <= 0) { i.remove(); continue; } if (x == null || z[1] % 3 != 0) continue; float a = z[1] * .35F; for (int k = 0; k < 2; k++, a += Mth.PI) { double w = x.getBbWidth() * .62; com.codecinis.client.cuerpos.Grano.suelta(mc.level, x.getX() + Mth.cos(a) * w, x.getY() + (z[1] * .021 % 1) * x.getBbHeight(), x.getZ() + Mth.sin(a) * w, 0, 0, 0, k == 0 ? z[2] : 0xB2BCC7, .06F, 0, 18, k == 0); } }
        for (Est v : DE.values()) { v.t++; v.tc++; v.q++; v.tk++; v.tv++; v.tcu++; }
        // Trepar lo decide quien se mueve.
        if (m != null && m.puesta && ("arana".equals(m.cuerpo) || m.cambia.containsKey("patas") && "arana".equals(m.cambia.get("patas")[0])) && mc.player.horizontalCollision && mc.player.input.forwardImpulse > 0) { Vec3 d = mc.player.getDeltaMovement(); mc.player.setDeltaMovement(d.x, .20, d.z); mc.player.fallDistance = 0; }
    }

    // ------------------------------------------------------------------ dibujar
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void alDibujar(RenderPlayerEvent.Pre e) { Est v = DE.get(e.getEntity().getId()); if (e.isCanceled() || v == null || !v.puesta || e.getEntity().isInvisible() || e.getEntity().isSpectator()) return; VistaViva.presta(v); try { if (v.cuerpo != null && v.tcu >= 12) VistaViva.entera(e, v); else VistaViva.alDibujar(e); } finally { VistaViva.devuelve(); } }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void alDibujarMano(RenderHandEvent e) { Est v = mio(); if (e.isCanceled() || v == null || !v.puesta || !com.codecinis.manos.Manos.libre(Minecraft.getInstance().player) || !e.getItemStack().isEmpty() && (v.que.isEmpty() || v.q > 60)) return; VistaViva.presta(v); try { VistaViva.alDibujarMano(e); } finally { VistaViva.devuelve(); } }
    @SubscribeEvent public static void alMundo(RenderLevelStageEvent e) { if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return; var l = Minecraft.getInstance().level; if (l == null) return; for (var x : DE.entrySet()) if (x.getValue().puesta && !x.getValue().presas.isEmpty() && l.getEntity(x.getKey()) instanceof AbstractClientPlayer p) { VistaViva.presta(x.getValue()); try { VistaViva.gestos(e, p); } finally { VistaViva.devuelve(); } } }

    /** Si ese jugador es del metal vivo, con o sin el traje puesto. */
    public static boolean lleva(net.minecraft.world.entity.player.Player p) { return DE.containsKey(p.getId()) || p.isLocalPlayer() && com.codecinis.client.story.ClientStory.archetype() == 44; }
    static final class DibujaDoble extends EntityRenderer<Doble> {
        DibujaDoble(EntityRendererProvider.Context c) { super(c); shadowRadius = .5F; }
        @Override public ResourceLocation getTextureLocation(Doble d) { return com.codecinis.client.cuerpos.Piezas.dibujo("piel"); }
        @Override public void render(Doble d, float yaw, float pa, PoseStack s, MultiBufferSource b, int luz) { if (entityRenderDispatcher.camera != null && entityRenderDispatcher.camera.getPosition().distanceTo(d.getPosition(pa).add(0, 1.2, 0)) < 1.5) return; s.pushPose(); s.scale(d.escala(), d.escala(), d.escala()); VistaViva.criatura(s, d, pa, luz); s.popPose(); Nube.vuelca(b); super.render(d, yaw, pa, s, b, luz); }
    }
    static final class DibujaTerminal implements BlockEntityRenderer<Terminal.Percha> {
        DibujaTerminal(BlockEntityRendererProvider.Context c) { }
        @Override public void render(Terminal.Percha e, float pa, PoseStack s, MultiBufferSource b, int luz, int tapa) { float g = e.getBlockState().getValue(Terminal.Bloque.MIRA).toYRot(); int l = e.getLevel() == null ? luz : LevelRenderer.getLightColor(e.getLevel(), e.getBlockPos().above()); s.pushPose(); s.translate(.5, 0, .5); float edad = (e.getLevel() == null ? 0 : e.getLevel().getGameTime() % 72000) + pa; if (e.getBlockState().is(Terminal.PILA.get())) VistaViva.pilaEn(s, g, edad, l); else VistaViva.perchaEn(s, g, edad, l, e.guardado, e.color); Nube.vuelca(b); s.popPose(); }
        @Override public int getViewDistance() { return 40; }
    }

    // ------------------------------------------------------------------ el visor
    @SubscribeEvent public static void visor(RenderGuiEvent.Post e) { Minecraft mc = Minecraft.getInstance(); Est v = mio(); if (v == null || !v.puesta || mc.options.hideGui || mc.screen != null || VistaViva.tapando()) return; VistaViva.presta(v); try { e.getGuiGraphics().drawManaged(() -> VistaViva.visorReal(e, v)); } finally { VistaViva.devuelve(); } }
}
