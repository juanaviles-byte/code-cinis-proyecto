package com.codecinis.client.tarot;

import com.codecinis.client.cuerpos.Grano;
import com.codecinis.core.tarot.Cielo.*;
import com.codecinis.grimorios.Portador;
import com.codecinis.hilo.Hilo;
import com.codecinis.viva.clases.Tarotista;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

/** Lo que se ve del Tarotista: las cartas clavadas con su estrella, las lineas que las unen, las tres que vienen y la tirada. Todo en pixeles planos. */
public final class VistaTarot {
    private static final ResourceLocation CARTAS = ResourceLocation.fromNamespaceAndPath("codecinis", "textures/gui/tarot.png"); private static final String T = "codecinis.viva.tarotista."; private static final float PX = 1 / 16F;
    /** luz, medio y sombra de cada casa: luna, sol, estrellas. */ private static final int[][] TONO = {{0xDCEBFF, 0x8AB4F0, 0x3F5696}, {0xFFF6CC, 0xFFB23E, 0xC8502C}, {0xFFFFFF, 0xECC964, 0x8C7AD8}};
    private static final class Una { final int de; final Vec3 v, desde; final Carta c; final boolean d; final int dura; int t; float giro; Una(int de, Vec3 desde, Vec3 v, Carta c, boolean d, int dura) { this.de = de; this.desde = desde; this.v = v; this.c = c; this.d = d; this.dura = dura; giro = (float) (Math.floorMod(v.hashCode(), 360) * Math.PI / 180); } }
    private static final class Junta { final double[][] p; final Figura f; final int k; int t; Junta(double[][] p, Figura f, int k) { this.p = p; this.f = f; this.k = k; } }
    private static final class Raya { final Vec3 a, b; final int k; int t; Raya(Vec3 a, Vec3 b, int k) { this.a = a; this.b = b; this.k = k; } }
    private static final List<Una> SON = new ArrayList<>(); private static final List<Junta> UNIDAS = new ArrayList<>(); private static final List<Raya> RAYAS = new ArrayList<>();
    private static int[] mano = {}, lee = {}; private static int doble, manda, leeT = -1, pregunta, guiaT = -1, entra; private static Vec3 guia = Vec3.ZERO; private static ClientLevel donde;
    private VistaTarot() { }
    public static void conecta() { MinecraftForge.EVENT_BUS.register(VistaTarot.class); Hilo.escucha(Tarotista.QUE, VistaTarot::llega); }
    private static Component tr(String k, Object... o) { return Component.translatable(T + k, o); }

    private static void llega(CompoundTag t) {
        Minecraft m = Minecraft.getInstance(); if (m.level == null || m.player == null) return; switch (t.getString("que")) {
            case "mano" -> { int[] c = t.getIntArray("c"); if (!Arrays.equals(c, mano)) entra = 6; mano = c; doble = t.getInt("d"); manda = t.getInt("m"); }
            case "estrella" -> { int de = t.getInt("de"), n = 0; var q = m.level.getEntity(de); Vec3 v = new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")); for (Una u : SON) if (u.de == de) n++; if (n >= 5) for (Iterator<Una> i = SON.iterator(); i.hasNext(); ) if (i.next().de == de) { i.remove(); break; } SON.add(new Una(de, q == null ? v : q.getEyePosition().add(0, -.3, 0), v, Carta.de(t.getInt("c")), t.getBoolean("d"), t.getInt("dura"))); }
            case "une" -> { int de = t.getInt("de"); SON.removeIf(u -> u.de == de); ListTag l = t.getList("p", Tag.TAG_DOUBLE); double[][] p = new double[l.size() / 3][3]; for (int i = 0; i < p.length * 3; i++) p[i / 3][i % 3] = l.getDouble(i); UNIDAS.add(new Junta(p, Figura.values()[Mth.clamp(t.getInt("f"), 0, 2)], Mth.clamp(t.getInt("k"), 0, 2))); }
            case "raya" -> RAYAS.add(new Raya(new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), new Vec3(t.getDouble("a"), t.getDouble("b"), t.getDouble("c")), Mth.clamp(t.getInt("k"), 0, 2)));
            case "tirada" -> { lee = t.getIntArray("c"); leeT = 0; pregunta = t.getInt("p"); } case "guia" -> { guia = new Vec3(t.getInt("x") + .5, t.getInt("y") + .5, t.getInt("z") + .5); guiaT = 0; }
            case "cielo" -> { Component c = t.contains("a") ? tr("cielo." + (t.getInt("duda") < 0 ? "ya" : "" + t.getInt("duda")), Portador.titulo(t.getInt("a")), Portador.titulo(t.getInt("b"))) : tr("cielo.nada", tr("casa." + Casa.values()[Mth.clamp(t.getInt("m"), 0, 2)].name().toLowerCase(Locale.ROOT))); m.player.displayClientMessage(c, true); arriba(m, t.getInt("m")); }
            case "fuera" -> { int de = t.getInt("de"); SON.removeIf(u -> u.de == de); if (de == m.player.getId()) { mano = new int[0]; leeT = guiaT = -1; } } default -> { }
        }
    }
    /** Al mirar el cielo, unas pocas estrellas bajan delante de los ojos. */
    private static void arriba(Minecraft m, int k) { var r = m.level.random; Vec3 o = m.player.getEyePosition(), v = m.player.getLookAngle().multiply(1, 0, 1).normalize(); for (int i = 0; i < 26; i++) Grano.suelta(m.level, o.x + v.x * 4 + r.nextGaussian() * 2, o.y + 1.5 + r.nextDouble() * 2, o.z + v.z * 4 + r.nextGaussian() * 2, 0, -.02, 0, TONO[Mth.clamp(k, 0, 2)][i % 3 == 0 ? 0 : 1], .06F, 0, 30 + r.nextInt(20), true); }

    @SubscribeEvent public static void pasa(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || m.isPaused()) return; if (m.level != donde) { donde = m.level; SON.clear(); UNIDAS.clear(); RAYAS.clear(); if (m.level == null) mano = new int[0]; leeT = guiaT = -1; } if (m.level == null) return; if (entra > 0) entra--;
        for (Una u : SON) { u.t++; if (u.t == vuela(u)) polvo(m.level, u.v, u.c.casa.ordinal(), 10, .07); else if (u.t % 9 == 0 && u.v.distanceToSqr(m.gameRenderer.getMainCamera().getPosition()) < 900) Grano.suelta(m.level, u.v.x + m.level.random.nextGaussian() * .2, u.v.y + .2, u.v.z + m.level.random.nextGaussian() * .2, 0, .02, 0, TONO[u.c.casa.ordinal()][1], .05F, 0, 20, true); } SON.removeIf(u -> u.t > u.dura); for (Raya r : RAYAS) r.t++; RAYAS.removeIf(r -> r.t > 12);
        for (Junta j : UNIDAS) { j.t++; int c = j.p.length * 3 + 3; if (j.t == c) for (double[] p : j.p) polvo(m.level, new Vec3(p[0], p[1], p[2]), j.k, 14, .14); if (j.t > c && j.t < c + 12) cae(m.level, j); } UNIDAS.removeIf(j -> j.t > j.p.length * 3 + 40); if (leeT >= 0 && ++leeT > 110) leeT = -1; if (guiaT >= 0 && ++guiaT > 160) guiaT = -1;
    }
    private static void polvo(ClientLevel l, Vec3 v, int k, int n, double f) { var r = l.random; for (int i = 0; i < n; i++) Grano.suelta(l, v.x, v.y + .15, v.z, r.nextGaussian() * f, .05 + r.nextDouble() * f, r.nextGaussian() * f, TONO[k][i % 3], .06F, .3F, 12 + r.nextInt(12), true); }
    /** La casa que manda se nota en lo que cae adentro de la figura. */
    private static void cae(ClientLevel l, Junta j) { var r = l.random; double x = 0, y = 0, z = 0; for (double[] p : j.p) { x += p[0] / j.p.length; y += p[1] / j.p.length; z += p[2] / j.p.length; } for (int i = 0; i < 10; i++) { double[] a = j.p[r.nextInt(j.p.length)], b = j.p[r.nextInt(j.p.length)]; double f = r.nextDouble(), g = r.nextDouble(); double px = Mth.lerp(g, x, Mth.lerp(f, a[0], b[0])), pz = Mth.lerp(g, z, Mth.lerp(f, a[2], b[2])); boolean sol = j.k == 1; Grano.suelta(l, px, y + (sol ? .1 : 2.6), pz, 0, sol ? .16 : j.k == 0 ? -.05 : -.22, 0, TONO[j.k][i % 3], .07F, 0, sol ? 14 : 18, true); } }
    private static int vuela(Una u) { return 2 + (int) (u.desde.distanceTo(u.v) / 5); }

    // ---------------------------------------------------------------- en el mundo

    private static BufferBuilder B; private static Matrix4f M; private static Vec3 C;
    @SubscribeEvent public static void alMundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || SON.isEmpty() && UNIDAS.isEmpty() && RAYAS.isEmpty() && guiaT < 0) return; Minecraft m = Minecraft.getInstance(); if (m.level == null || m.player == null) return; float pa = m.isPaused() ? 0 : e.getPartialTick(); C = e.getCamera().getPosition(); M = e.getPoseStack().last().pose(); B = Tesselator.getInstance().getBuilder(); B.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Una u : SON) una(u, u.t + pa); Map<Integer, Una> antes = new HashMap<>(); /* entre las que ya cayeron se adivina la linea */ for (Una u : SON) { Una a = antes.put(u.de, u); if (a != null && u.t > vuela(u)) puntos(a.v.add(0, .5, 0), u.v.add(0, .5, 0), .55, PX * .45F, TONO[u.c.casa.ordinal()][2], 1); }
        for (Junta j : UNIDAS) junta(j, j.t + pa); for (Raya r : RAYAS) { float f = (r.t + pa) / 12; puntos(r.a, r.b, .3, PX * 1.2F * (1 - f), TONO[r.k][r.t % 2], Math.min(1, f * 3)); } if (guiaT >= 0) guia(m, pa); var hecho = B.endOrDiscardIfEmpty(); if (hecho == null) return;
        RenderSystem.enableDepthTest(); RenderSystem.depthMask(true); RenderSystem.disableBlend(); RenderSystem.disableCull(); RenderSystem.setShader(GameRenderer::getPositionColorShader); RenderSystem.setShaderColor(1, 1, 1, 1); PoseStack v = RenderSystem.getModelViewStack(); v.pushPose(); v.setIdentity(); RenderSystem.applyModelViewMatrix(); BufferUploader.drawWithShader(hecho); v.popPose(); RenderSystem.applyModelViewMatrix(); RenderSystem.enableCull();
    }
    private static void una(Una u, float t) {
        int va = vuela(u); int[] k = TONO[u.c.casa.ordinal()]; if (t < va) { Vec3 v = u.desde.lerp(u.v, t / va); for (int i = 0; i < 4; i++) { Vec3 w = u.desde.lerp(u.v, Math.max(0, t / va - i * .06)); cubo(w.x, w.y, w.z, PX * (3 - i * .6F), PX * .5F, PX * (3 - i * .6F), i == 0 ? 0xF2E2BC : k[1]); } return; }
        float se = Math.min(1, (t - va) / 5), fin = Mth.clamp((u.dura - t) / 20, 0, 1), g = se * fin; if (g <= 0) return; double co = Math.cos(u.giro), si = Math.sin(u.giro);
        // la carta, acostada: borde claro, noche adentro y su casa en el centro. Invertida queda con la noche hacia afuera.
        for (int i = -3; i <= 3; i++) for (int j = -4; j <= 4; j++) { boolean borde = Math.abs(i) == 3 || Math.abs(j) == 4; int c = borde ? u.d ? 0xF2E2BC : 0xC89A3C : Math.abs(i) + Math.abs(j) < 2 ? k[1] : (i * 3 + j * 5) % 4 == 0 ? 0x26335F : 0x141B3C; cubo(u.v.x + (i * co - j * si) * PX * g, u.v.y + .03, u.v.z + (i * si + j * co) * PX * g, PX * g, PX * .5F, PX * g, c); }
        estrella(u.v.x, u.v.y + .5 + .03 * Mth.sin(t * .15F + u.giro), u.v.z, g * (.85F + .15F * Mth.sin(t * .4F)), k);
    }
    /** Una estrella de cinco pixeles, siempre quieta en su lugar. */
    private static void estrella(double x, double y, double z, float g, int[] k) { cubo(x, y, z, PX * 1.6F * g, PX * 1.6F * g, PX * 1.6F * g, k[0]); for (int i = 0; i < 6; i++) { double a = PX * 1.7 * g; float q = PX * g; cubo(x + (i == 0 ? a : i == 1 ? -a : 0), y + (i == 2 ? a : i == 3 ? -a : 0), z + (i == 4 ? a : i == 5 ? -a : 0), q, q, q, k[1]); } }
    private static void puntos(Vec3 a, Vec3 b, double cada, float g, int c, double hasta) { double l = a.distanceTo(b); int n = (int) Math.min(80, l / cada); for (int i = 1; i < n; i++) { double f = i / (double) n; if (f > hasta) return; Vec3 v = a.lerp(b, f); cubo(v.x, v.y, v.z, g, g, g, c); } }
    private static void junta(Junta j, float t) {
        int n = j.p.length, van = j.f == Figura.LANZA ? n - 1 : n, c = n * 3 + 3; float fin = 1 - Mth.clamp((t - c - 12) / 24, 0, 1), late = t > c ? 1 + Math.max(0, 1 - (t - c) / 6) : 1; int[] k = TONO[j.k]; if (fin <= 0) return;
        for (int i = 0; i < n; i++) estrella(j.p[i][0], j.p[i][1] + .5, j.p[i][2], 1.5F * fin * late, k); for (int i = 0; i < van; i++) { float f = Mth.clamp((t - i * 3) / 4, 0, 1); double[] a = j.p[i], b = j.p[(i + 1) % n]; for (int h = 0; h < (t > c ? 5 : 1); h++) puntos(new Vec3(a[0], a[1] + .5 + h * .28 * (t > c ? Math.min(1, (t - c) / 4) : 0), a[2]), new Vec3(b[0], b[1] + .5 + h * .28 * (t > c ? Math.min(1, (t - c) / 4) : 0), b[2]), .16 + h * .05, PX * (1.5F - h * .22F) * fin * late, k[(h + i) % 2], f); }
    }
    /** Doce estrellas en fila, delante de quien mira, hacia donde duerme. */
    private static void guia(Minecraft m, float pa) { Vec3 o = m.player.getPosition(pa).add(0, 2.2, 0), v = guia.subtract(o); double l = Math.max(1, v.length()); v = v.normalize(); float t = guiaT + pa, fin = Mth.clamp((160 - t) / 20, 0, 1); for (int i = 0; i < 12; i++) { double d = 2.5 + i * 1.6; if (d > l || t < i * 2) break; float la = (t * .12F - i * .5F) % 6 < 1 ? 1.4F : 1; estrella(o.x + v.x * d, o.y + v.y * d + .1 * i, o.z + v.z * d, fin * la * (1.1F - i * .05F), TONO[2]); } }
    private static int osc(int c, float k) { return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }
    private static void cubo(double px, double py, double pz, float gx, float gy, float gz, int c) {
        float x = (float) (px - C.x), y = (float) (py - C.y), z = (float) (pz - C.z), a = x - gx / 2, b = x + gx / 2, d = y - gy / 2, e = y + gy / 2, f = z - gz / 2, g = z + gz / 2; int s = osc(c, .86F), o = osc(c, .72F);
        cara(a, e, f, a, e, g, b, e, g, b, e, f, c); cara(a, d, f, b, d, f, b, d, g, a, d, g, o); cara(a, d, f, a, e, f, b, e, f, b, d, f, s); cara(a, d, g, b, d, g, b, e, g, a, e, g, s); cara(a, d, f, a, d, g, a, e, g, a, e, f, o); cara(b, d, f, b, e, f, b, e, g, b, d, g, o);
    }
    private static void cara(float a, float b, float c, float d, float e, float f, float g, float h, float i, float j, float k, float l, int t) { int r = t >> 16 & 255, v = t >> 8 & 255, z = t & 255; B.vertex(M, a, b, c).color(r, v, z, 255).endVertex(); B.vertex(M, d, e, f).color(r, v, z, 255).endVertex(); B.vertex(M, g, h, i).color(r, v, z, 255).endVertex(); B.vertex(M, j, k, l).color(r, v, z, 255).endVertex(); }

    // ---------------------------------------------------------------- en la pantalla

    private static void carta(GuiGraphics g, int c, int x, int y, float e, boolean dorso) { g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(e, e, 1); g.blit(CARTAS, 0, 0, (dorso ? 9 : c) * 16, 0, 16, 24, 160, 24); g.pose().popPose(); }
    @SubscribeEvent public static void alDibujar(RenderGuiEvent.Post e) {
        Minecraft m = Minecraft.getInstance(); if (mano.length != 3 || m.player == null || m.options.hideGui || m.player.isSpectator() || com.codecinis.client.story.ClientStory.archetype() != Tarotista.NUMERO) return; GuiGraphics g = e.getGuiGraphics(); int w = g.guiWidth(), h = g.guiHeight();
        if (m.screen == null) { /* las tres que vienen: la primera es la que sale */ int x = w / 2 - 178, y = h - 41; /* entre los dos lugares donde sale lo ultimo que se hizo */ for (int i = 2; i >= 0; i--) { int sube = i == 0 ? 3 + entra / 2 : 0; carta(g, mano[i], x + i * 14 + (i > 0 ? 3 : 0), y - sube, 1, false); if (doble > 0 && i == doble - 1) { g.fill(x + i * 14 + 6, y - sube - 4, x + i * 14 + 10, y - sube - 3, 0xFFECC964); g.fill(x + i * 14 + 7, y - sube - 5, x + i * 14 + 9, y - sube - 2, 0xFFFFF6CC); } } }
        if (leeT < 0 || lee.length != 3 || m.screen != null) return; float t = leeT + e.getPartialTick(), fin = Mth.clamp((110 - t) / 12, 0, 1); Font f = m.font; int an = 74, x0 = w / 2 - an * 3 / 2, y0 = (int) (16 - 90 * (1 - fin));
        for (int i = 0; i < 3; i++) { float a = Mth.clamp((t - i * 10) / 7, 0, 1); if (a <= 0) continue; int x = x0 + i * an + an / 2; boolean dorso = a < .5F; float an2 = Math.abs(a * 2 - 1); g.pose().pushPose(); g.pose().translate(x, y0, 0); g.pose().scale(Math.max(.05F, an2) * 2, 2, 1); g.blit(CARTAS, -8, 0, (dorso ? 9 : lee[i]) * 16, 0, 16, 24, 160, 24); g.pose().popPose(); if (a < 1) continue; g.drawCenteredString(f, tr("tirada." + i), x, y0 + 51, 0xC89A3C); g.drawCenteredString(f, tr("carta." + Carta.de(lee[i]).clave()), x, y0 + 61, 0xFFF6CC); }
        if (t > 34) g.drawCenteredString(f, tr("pregunta." + pregunta), w / 2, y0 + 76, 0x8AB4F0);
    }
}
