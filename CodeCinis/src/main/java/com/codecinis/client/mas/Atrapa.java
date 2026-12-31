package com.codecinis.client.mas;

import com.codecinis.CodeCinis;
import com.codecinis.client.cuerpos.Grano;
import com.codecinis.hilo.Hilo;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Como atrapa cada clase. La regla es la misma para todas y la cuenta el servidor; aqui solo se ve: lo que le pasa a la criatura, como
 * se vuelve carta y como llega a quien la atrapo. A la fiera se la lleva entera; del animal, que se queda, sale su retrato.
 */
public final class Atrapa {
    private static final float PX = 1 / 16F; private static final int DURA = 52; /** Desde aqui ya es carta. */ private static final float CARTA = .70F;
    private static final class Una { LivingEntity q; int clase, de, t, luz; boolean queda; Vec3 en; float alto, ancho, giro, piso; }
    private static final List<Una> VAN = new ArrayList<>(); private static ClientLevel donde;
    /** Como queda la criatura: tamaño, corrimiento, vuelta y tinte. */
    private static final class Pose { float x = 1, y = 1, z = 1, dy, giro, r = 1, g = 1, b = 1; Vec3 va = Vec3.ZERO; }
    private Atrapa() { }

    static void conecta() { net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Atrapa.class); Hilo.escucha("atrapa", Atrapa::llega); }
    private static void llega(CompoundTag t) {
        ClientLevel l = Minecraft.getInstance().level; if (l == null || !(l.getEntity(t.getInt("ser")) instanceof LivingEntity q)) return; if (VAN.size() > 5) VAN.remove(0);
        Una u = new Una(); u.q = q; u.clase = t.getInt("clase"); u.de = t.getInt("de"); u.queda = t.getBoolean("queda"); u.en = q.position(); u.alto = q.getBbHeight(); u.ancho = q.getBbWidth(); u.giro = q.yBodyRot; u.luz = LevelRenderer.getLightColor(l, q.blockPosition().above()); net.minecraft.core.BlockPos b = net.minecraft.core.BlockPos.containing(u.en.x, u.en.y + .01, u.en.z); var f = l.getBlockState(b).getShape(l, b); /* sobre la nieve o una alfombra, lo del suelo va encima */ u.piso = f.isEmpty() || f.max(net.minecraft.core.Direction.Axis.Y) > .6 ? 0 : (float) Math.max(0, b.getY() + f.max(net.minecraft.core.Direction.Axis.Y) - u.en.y); VAN.add(u); suena(l, u, 0); if (u.queda && Minecraft.getInstance().player != null && u.de == Minecraft.getInstance().player.getId()) com.codecinis.mas.Cartas.RETRATADOS.add(q.getUUID());
    }

    // ---------------------------------------------------------------- lo que suena

    private static void toca(ClientLevel l, Una u, SoundEvent s, float v, float t) { l.playLocalSound(u.en.x, u.en.y + 1, u.en.z, s, SoundSource.PLAYERS, v, t * (.95F + l.random.nextFloat() * .1F), false); }
    private static void suena(ClientLevel l, Una u, int t) {
        switch (u.clase) {
            case 11 -> { if (t == 0) toca(l, u, SoundEvents.ROOTED_DIRT_BREAK, 1, .7F); if (t == 14) toca(l, u, SoundEvents.ROOTS_PLACE, 1, .8F); if (t == 30) toca(l, u, SoundEvents.CAVE_VINES_PLACE, 1, 1.2F); }
            case 22 -> { if (t == 0) toca(l, u, SoundEvents.BREWING_STAND_BREW, .8F, 1.3F); if (t == 26) toca(l, u, SoundEvents.BOTTLE_FILL, 1, 1.2F); if (t == 34) toca(l, u, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1, 1.4F); }
            case 14 -> { if (t == 4 || t == 11 || t == 18) toca(l, u, SoundEvents.LEASH_KNOT_PLACE, 1, .8F + t * .02F); if (t == 27) toca(l, u, SoundEvents.CROSSBOW_LOADING_END, 1, .8F); }
            case 18 -> { if (t == 0) toca(l, u, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, .7F); if (t == 20) toca(l, u, SoundEvents.IRON_DOOR_CLOSE, .8F, 1.4F); if (t == 32) toca(l, u, SoundEvents.AMETHYST_CLUSTER_PLACE, 1, .8F); }
            case 19 -> { if (t == 0) toca(l, u, SoundEvents.FIRECHARGE_USE, .6F, .7F); if (t == 16) toca(l, u, SoundEvents.BUCKET_EMPTY_LAVA, .9F, 1); if (t == 34) toca(l, u, SoundEvents.FIRE_EXTINGUISH, .6F, 1.3F); }
            case 16 -> { if (t == 2 || t == 9 || t == 16 || t == 23) toca(l, u, SoundEvents.CHAIN_PLACE, 1, .9F - t * .012F); if (t == 31) toca(l, u, SoundEvents.ANVIL_LAND, .4F, .7F); }
            case 3 -> { if (t < 28 && t % 5 == 0) toca(l, u, SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON, .8F, .7F + t * .02F); if (t == 31) toca(l, u, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1, .8F); }
            case 41 -> { if (t % 7 == 0 && t < 24) toca(l, u, SoundEvents.FUNGUS_PLACE, 1, .7F + t * .03F); if (t == 27) toca(l, u, SoundEvents.PUFFER_FISH_BLOW_OUT, .7F, .8F); }
            case 42 -> { if (t == 0) toca(l, u, SoundEvents.SCULK_SHRIEKER_SHRIEK, .35F, 1.5F); if (t == 12) toca(l, u, SoundEvents.SOUL_ESCAPE, 2, .6F); if (t == 30) toca(l, u, SoundEvents.ARMOR_EQUIP_NETHERITE, 1, .7F); }
            case 45 -> { if (t < 27 && t % 3 == 0) toca(l, u, SoundEvents.NOTE_BLOCK_CHIME.value(), .5F, .7F + (t * 7 % 11) * .08F); if (t == 30) toca(l, u, SoundEvents.AMETHYST_BLOCK_CHIME, 1, .7F); }
            default -> { if (t == 0) toca(l, u, SoundEvents.BOOK_PAGE_TURN, 1, .8F); if (t == 20) toca(l, u, SoundEvents.AMETHYST_BLOCK_CHIME, 1, .9F); }
        }
        if (t == (int) (DURA * CARTA)) toca(l, u, SoundEvents.BOOK_PAGE_TURN, 1, 1.3F); if (t == DURA - 1) toca(l, u, SoundEvents.BOOK_PUT, 1, 1.3F);
    }

    // ---------------------------------------------------------------- el paso del tiempo

    private static float de(float t, float a, float b) { float k = Mth.clamp((t - a) / (b - a), 0, 1); return k * k * (3 - 2 * k); }
    private static float dado(int i) { return Mth.frac(Mth.sin(i * 12.9898F + 4.1F) * 43758.547F); }
    private static Vec3 pecho(ClientLevel l, Una u, float pa) { Entity p = l.getEntity(u.de); return p == null ? u.en.add(0, 1.2, 0) : p.getPosition(pa).add(0, p.getBbHeight() * .62, 0); }
    /** Hacia donde queda quien atrapa, en el suelo. */
    private static Vec3 hacia(ClientLevel l, Una u) { Vec3 v = pecho(l, u, 1).subtract(u.en).multiply(1, 0, 1); return v.lengthSqr() < .01 ? new Vec3(0, 0, 1) : v.normalize(); }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || m.isPaused()) return; if (m.level != donde) { donde = m.level; VAN.clear(); } if (m.level == null || VAN.isEmpty()) return;
        for (Una u : VAN) { u.t++; suena(m.level, u, u.t); granos(m.level, u); } VAN.removeIf(u -> u.t >= DURA);
    }
    private static void suelta(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, int c, float cae, int dura, boolean luz) { Grano.suelta(l, x, y, z, vx, vy, vz, c, .06F, cae, dura, luz); }
    private static void granos(ClientLevel l, Una u) {
        float t = u.t / (float) DURA; var r = l.random; Vec3 o = u.en; int[] c = colores(u.clase);
        if (u.t == (int) (DURA * CARTA)) for (int i = 0; i < 14; i++) { double a = i * .449; suelta(l, o.x, o.y + sube(u), o.z, Math.cos(a) * .09, Math.sin(a) * .09, r.nextGaussian() * .03, c[i % 2], 0, 12, true); }
        if (u.t == DURA - 1) { Vec3 p = pecho(l, u, 1); for (int i = 0; i < 8; i++) suelta(l, p.x, p.y, p.z, r.nextGaussian() * .04, r.nextGaussian() * .04, r.nextGaussian() * .04, c[i % 3], 0, 10, true); }
        if (t > CARTA) return; double a = r.nextFloat() * Math.PI * 2, w = u.ancho * .6, h = r.nextFloat() * u.alto;
        switch (u.clase) {
            case 11 -> { if (u.t % 2 == 0) suelta(l, o.x + Math.cos(a) * w, o.y + .1, o.z + Math.sin(a) * w, Math.cos(a) * .05, .12, Math.sin(a) * .05, 0x6B4A2E, .5F, 14, false); }
            case 22 -> suelta(l, o.x + Math.cos(a) * w * (1 - t), o.y + h, o.z + Math.sin(a) * w * (1 - t), 0, .06, 0, r.nextBoolean() ? 0xFFB4C4 : 0xFFE0A0, -.04F, 14, true);
            case 19 -> suelta(l, o.x + Math.cos(a) * w, o.y + h * (1 - t), o.z + Math.sin(a) * w, 0, .05, 0, r.nextInt(3) == 0 ? 0xFFF0A8 : 0xFF9A2E, t < .4 ? .3F : -.03F, 14, true);
            case 16 -> { if (u.t == 2 || u.t == 9 || u.t == 16 || u.t == 23) for (int i = 0; i < 10; i++) { double b = i * .628; suelta(l, o.x, o.y + .1, o.z, Math.cos(b) * .14, .05, Math.sin(b) * .14, 0x8A8078, .4F, 12, false); } }
            case 41 -> { if (u.t == 27) for (int i = 0; i < 30; i++) suelta(l, o.x, o.y + u.alto * .5, o.z, r.nextGaussian() * .08, r.nextFloat() * .1, r.nextGaussian() * .08, i % 3 == 0 ? 0xE1D7B8 : 0x48C8B8, -.01F, 24, true); }
            default -> { }
        }
    }
    private static int[] colores(int clase) {
        return switch (clase) { case 3 -> new int[] {0xF7E3B9, 0x2F8A88, 0xC9372E}; case 11 -> new int[] {0x7CC850, 0xF0902C, 0x6B4A2E}; case 14 -> new int[] {0xE8D8B0, 0x8A3628, 0x3A2A1C}; case 16 -> new int[] {0xD0D0DA, 0xC0281C, 0x565660}; case 18 -> new int[] {0xFFFFFF, 0xBFEEE8, 0x3C8C94};
            case 19 -> new int[] {0xFFF0A8, 0xFF9A2E, 0x5A5258}; case 22 -> new int[] {0xFFB4C4, 0xEE6484, 0xFFE0A0}; case 41 -> new int[] {0x78F0E0, 0x2C9C90, 0xE1D7B8}; case 42 -> new int[] {0xE9A2FF, 0x7C2CA8, 0x26222F}; case 45 -> new int[] {0xFFF6CC, 0x8AB4F0, 0xC89A3C}; default -> new int[] {0xF4E8CC, 0xB8A888, 0x6B5A48}; };
    }

    // ---------------------------------------------------------------- lo que le pasa a la criatura

    private static float sube(Una u) { return Math.min(1.3F, u.alto * .5F + .35F); }
    private static Pose pose(ClientLevel l, Una u, float t) {
        Pose p = new Pose();
        switch (u.clase) {
            // Las raices la aprietan y la tierra se la lleva.
            case 11 -> { float a = de(t, .08F, .3F), h = de(t, .28F, .6F); p.x = p.z = 1 - .25F * a - .4F * h; p.dy = -u.alto * 1.05F * h; p.r = p.b = 1 - .25F * a; }
            // Se vuelve vapor que sube por un hilo.
            case 22 -> { float a = de(t, .05F, .4F), h = de(t, .32F, .5F); p.x = p.z = Mth.lerp(a, 1, .14F) * (1 - h); p.y = 1 + .9F * a; p.dy = .5F * a + h; p.g = 1 - .2F * a; p.b = 1 - .08F * a; }
            // Tres lazos, tres apretones; el ultimo tiron la trae.
            case 14 -> { float n = de(t, .10F, .15F) + de(t, .23F, .28F) + de(t, .36F, .41F), h = de(t, .5F, .66F); p.x = p.z = (1 - .17F * n) * (1 - .9F * h); p.y = (1 - .05F * n) * (1 - .85F * h); p.giro = Mth.sin(t * 60) * 5 * (n > 0 ? 1 - h : 0); p.va = hacia(l, u).scale(.9 * h); p.dy = sube(u) * h; }
            // Cuatro placas la aplanan: queda como un relieve.
            case 18 -> { float a = de(t, .26F, .44F), h = de(t, .5F, .68F); p.z = 1 - .95F * a; p.dy = .2F * a; p.x = 1 - .85F * h; p.y = 1 - .75F * h; p.dy += sube(u) * .8F * h; p.r = 1 - .2F * a; }
            // Se funde: se achata, se abre y corre al molde.
            case 19 -> { float a = de(t, 0, .22F), h = de(t, .2F, .5F); p.y = 1 - .96F * h; p.x = p.z = (1 + .55F * h) * (1 - de(t, .46F, .6F)); p.g = 1 - .4F * a; p.b = 1 - .8F * a; }
            // Cada cadena que se tensa la hunde un poco mas.
            case 16 -> { float n = de(t, .04F, .08F) + de(t, .17F, .21F) + de(t, .31F, .35F) + de(t, .44F, .48F), h = de(t, .54F, .64F); p.y = 1 - .17F * n - .32F * h; p.x = p.z = 1 + .05F * n - 1.2F * h; p.r = p.g = p.b = 1 - .14F * n; }
            // Las casillas se cierran. Ya no tiene donde ir: es una pieza mas.
            case 3 -> { float a = de(t, .08F, .52F), h = de(t, .54F, .66F); p.x = p.y = p.z = (1 - .55F * a) * (1 - h); p.r = 1 - .1F * a; p.dy = .06F * a; }
            // Le brotan hongos hasta que revienta en esporas.
            case 41 -> { float a = de(t, .1F, .48F), h = de(t, .5F, .56F); p.x = p.z = (1 + .16F * a) * (1 - h); p.y = (1 - .12F * a) * (1 - h); p.r = 1 - .35F * a; p.giro = Mth.sin(t * 90) * 2.5F * a; }
            // Se deshace hacia quien la mira.
            case 42 -> { float a = de(t, .12F, .66F); p.x = p.y = p.z = 1 - .92F * a; p.va = pecho(l, u, 1).subtract(u.en.add(0, u.alto * .5, 0)).scale(a * a * .75); p.dy = u.alto * .5F * a; p.giro = 40 * a * a; p.r = 1 - .35F * a; p.g = 1 - .65F * a; p.b = 1 - .2F * a; }
            // Se apaga y solo quedan sus estrellas.
            case 45 -> { float a = de(t, .02F, .3F); p.r = 1 - .8F * a; p.g = 1 - .7F * a; p.b = 1 - .35F * a; float h = de(t, .24F, .36F); p.x = p.y = p.z = 1 - h; p.dy = u.alto * .5F * h; }
            default -> { float a = de(t, .1F, .65F); p.x = p.y = p.z = 1 - a; p.dy = sube(u) * a; p.giro = 180 * a; }
        }
        p.x = Math.max(0, p.x); p.y = Math.max(0, p.y); p.z = Math.max(0, p.z); return p;
    }

    /** Lo que esta fijo en el modelo, con otro color encima. */
    private record Tinte(MultiBufferSource de, float r, float g, float b) implements MultiBufferSource {
        @Override public VertexConsumer getBuffer(RenderType t) {
            VertexConsumer v = de.getBuffer(t); return new VertexConsumer() {
                @Override public VertexConsumer vertex(double x, double y, double z) { v.vertex(x, y, z); return this; }
                @Override public VertexConsumer color(int a, int c, int d, int e) { v.color((int) (a * r), (int) (c * g), (int) (d * b), e); return this; }
                @Override public VertexConsumer uv(float a, float c) { v.uv(a, c); return this; }
                @Override public VertexConsumer overlayCoords(int a, int c) { v.overlayCoords(a, c); return this; }
                @Override public VertexConsumer uv2(int a, int c) { v.uv2(a, c); return this; }
                @Override public VertexConsumer normal(float a, float c, float d) { v.normal(a, c, d); return this; }
                @Override public void endVertex() { v.endVertex(); }
                @Override public void defaultColor(int a, int c, int d, int e) { v.defaultColor(a, c, d, e); }
                @Override public void unsetDefaultColor() { v.unsetDefaultColor(); }
            };
        }
    }

    @SubscribeEvent public static void alMundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || VAN.isEmpty()) return; Minecraft m = Minecraft.getInstance(); ClientLevel l = m.level; if (l == null) return; Vec3 c = e.getCamera().getPosition(); float pa = m.isPaused() ? 0 : e.getPartialTick(); PoseStack s = e.getPoseStack();
        MultiBufferSource.BufferSource bs = m.renderBuffers().bufferSource(); EntityRenderDispatcher d = m.getEntityRenderDispatcher();
        for (Una u : VAN) { float t = Math.min(1, (u.t + pa) / DURA); if (t < CARTA) ser(l, u, t, pa, s, bs, d, c); } bs.endBatch();
        BufferBuilder b = Tesselator.getInstance().getBuilder(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); for (Una u : VAN) dibuja(b, s.last().pose(), l, u, Math.min(1, (u.t + pa) / DURA), pa, c); var hecho = b.endOrDiscardIfEmpty();
        if (hecho != null) { RenderSystem.enableDepthTest(); RenderSystem.depthMask(true); RenderSystem.disableBlend(); RenderSystem.disableCull(); RenderSystem.setShader(GameRenderer::getPositionColorShader); RenderSystem.setShaderColor(1, 1, 1, 1); PoseStack v = RenderSystem.getModelViewStack(); v.pushPose(); v.setIdentity(); RenderSystem.applyModelViewMatrix(); BufferUploader.drawWithShader(hecho); v.popPose(); RenderSystem.applyModelViewMatrix(); RenderSystem.enableCull(); }
        for (Una u : VAN) { float t = Math.min(1, (u.t + pa) / DURA); if (t >= CARTA) carta(l, u, t, pa, s, bs, e.getCamera(), c); } bs.endBatch();
    }
    private static void ser(ClientLevel l, Una u, float t, float pa, PoseStack s, MultiBufferSource bs, EntityRenderDispatcher d, Vec3 c) {
        Pose p = pose(l, u, t); if (p.x < .02F || p.y < .02F) return; LivingEntity q = u.q; int golpe = q.hurtTime, muere = q.deathTime; if (!u.queda) { q.hurtTime = 0; q.deathTime = 0; }
        s.pushPose(); s.translate(u.en.x - c.x + p.va.x, u.en.y - c.y + p.dy + p.va.y, u.en.z - c.z + p.va.z); float f = u.queda ? 1.02F : 1; Vec3 h = hacia(l, u); boolean cara = u.clase == 18; float g = cara ? (float) Math.toDegrees(Math.atan2(h.x, h.z)) : 0;
        if (cara) s.mulPose(com.mojang.math.Axis.YP.rotationDegrees(g)); s.scale(Math.max(.02F, p.x) * f, Math.max(.02F, p.y) * f, Math.max(.02F, p.z) * f); if (cara) { s.mulPose(com.mojang.math.Axis.YP.rotationDegrees(u.giro)); } s.mulPose(com.mojang.math.Axis.YP.rotationDegrees(p.giro));
        d.setRenderShadow(false); try { d.render(q, 0, 0, 0, u.giro, u.queda ? pa : 1, s, new Tinte(bs, p.r, p.g, p.b), u.clase == 19 || u.clase == 45 ? LightTexture.FULL_BRIGHT : u.luz); } finally { d.setRenderShadow(true); s.popPose(); if (!u.queda) { q.hurtTime = golpe; q.deathTime = muere; } }
    }

    // ---------------------------------------------------------------- lo que dibuja cada clase

    private static BufferBuilder B; private static Matrix4f M; private static double ox, oy, oz;
    private static void c(double x, double y, double z, float g, int c) { if (g > .004F) cubo((float) (ox + x), (float) (oy + y), (float) (oz + z), g, g, g, c); }
    private static void placa(double x, double y, double z, float gx, float gy, float gz, int c) { cubo((float) (ox + x), (float) (oy + y), (float) (oz + z), gx, gy, gz, c); }
    private static void dibuja(BufferBuilder b, Matrix4f m, ClientLevel l, Una u, float t, float pa, Vec3 cam) {
        B = b; M = m; ox = u.en.x - cam.x; oy = u.en.y - cam.y + (u.clase == 42 ? 0 : u.piso); oz = u.en.z - cam.z; float w = Math.max(.45F, u.ancho * .5F), h = u.alto; int[] k = colores(u.clase); float fin = 1 - de(t, CARTA - .02F, CARTA + .12F); if (fin <= 0) return;
        switch (u.clase) {
            case 11 -> {
                float sale = de(t, 0, .28F), baja = de(t, .32F, .62F); for (int i = 0; i < 6; i++) for (int j = 0; j < 22; j++) { float f = j / 21F; if (f > sale) break; double a = i * 1.047 + f * 2.6, r = w * (1.25 - .5 * f) * (1 - .35 * de(t, .15F, .3F)); double y = f * h * 1.05 - baja * h * 1.15; if (y < -.05) continue; c(Math.cos(a) * r, y, Math.sin(a) * r, PX * (2.2F - f), j % 6 == 4 ? k[0] : j % 2 == 0 ? k[2] : 0x4A3220); }
                float brota = de(t, .56F, .7F); if (brota > 0) { for (int j = 0; j < 8; j++) if (j / 8F < brota) c(0, j * PX * 1.6, 0, PX * 1.5F * fin, 0x58A03C); for (int i = 0; i < 6; i++) { double a = i * 1.047; c(Math.cos(a) * .2 * brota, sube(u) * brota * .8, Math.sin(a) * .2 * brota, PX * 2.4F * fin * brota, i % 2 == 0 ? k[1] : 0xFFC04C); } }
            }
            case 22 -> {
                float a = de(t, .1F, .45F); for (int i = 0; i < 26; i++) { double g = i * 2.4 + t * 9, f = (i / 26. + t * .8) % 1, r = w * (1 - a) * (1.2 - f * .5) + .05; c(Math.cos(g) * r, f * (h * 1.4 + .4), Math.sin(g) * r, PX * (1.2F + dado(i)) * (1 - de(t, .44F, .54F)), k[i % 3]); }
                float cae = de(t, .46F, .62F); if (t > .44F) { double y = Mth.lerp(cae * cae, h * 1.4 + .6, sube(u)); c(0, y, 0, PX * 4 * fin, k[1]); c(0, y + PX * 3, 0, PX * 2 * fin, k[0]); c(.03, y + .05, .03, PX * 1.6F * fin, k[2]); } if (cae >= 1) for (int i = 0; i < 8; i++) { double g = i * .785, r = .15 + .5 * de(t, .62F, .74F); c(Math.cos(g) * r, sube(u), Math.sin(g) * r, PX * 1.8F * fin, k[i % 3]); }
            }
            case 14 -> {
                float tira = de(t, .5F, .66F); Vec3 p = pecho(l, u, pa).subtract(u.en), z = hacia(l, u).scale(.9 * tira); for (int j = 0; j < 3; j++) { float nace = .02F + j * .13F, a = de(t, nace, nace + .12F); if (a <= 0) continue; double r = Mth.lerp(a, 2.1, w * (1.05 - .13 * j)) * (1 - .9 * tira), y = Mth.lerp(a, h + 1.1, h * (.25 + .27 * j)) * (1 - tira) + sube(u) * tira; for (int i = 0; i < 26; i++) { double g = i * .2417; c(Math.cos(g) * r + z.x, y + Math.sin(g * 3) * .03, Math.sin(g) * r + z.z, PX * 1.5F * fin, i % 5 == 0 ? k[1] : i % 2 == 0 ? k[0] : 0xA89468); }
                    for (int i = 1; i < 16; i++) { double f = i / 16., q = Math.sin(f * Math.PI) * .25 * (1 - a); Vec3 d = new Vec3(z.x, y, z.z).lerp(p, f); if (f * a < .02 || f > a) continue; c(d.x, d.y - q, d.z, PX * 1.1F * fin, i % 2 == 0 ? k[0] : 0xA89468); } }
            }
            case 18 -> {
                float a = de(t, .02F, .4F), h2 = de(t, .5F, .68F), v = de(t, 0, .1F); Vec3 z = hacia(l, u), x = new Vec3(z.z, 0, -z.x); double alto = h * (1 - .75 * h2) + .2, lejos = Mth.lerp(a, 1.7, .07), an = w * (1 - .85 * h2) + .12, y0 = .2 * a + sube(u) * .8 * h2;
                for (int lado = -1; lado <= 1; lado += 2) { Vec3 n = z.scale(lado * lejos); int nx = 9, ny = 12; for (int i = 0; i <= nx; i++) for (int j = 0; j <= ny; j++) { boolean borde = i == 0 || j == 0 || i == nx || j == ny, signo = Math.abs(i - 4.5) + Math.abs(j - 6) * .8 > 2.6 && Math.abs(i - 4.5) + Math.abs(j - 6) * .8 < 3.9; if (!borde && !signo) continue; double e = (i / (double) nx - .5) * 2 * an, y = j / (double) ny * alto + y0; c(n.x + x.x * e, y, n.z + x.z * e, PX * (borde ? 1.7F : 1.2F) * v * fin, borde ? k[(i + j) % 2] : k[2]); } }
                for (int lado = -1; lado <= 1; lado += 2) { Vec3 n = x.scale(lado * (an + (1 - a) * 1.4)); for (int j = 0; j <= 12; j++) c(n.x, j / 12. * alto + y0, n.z, PX * 1.7F * v * fin, k[j % 2]); }
            }
            case 19 -> {
                float mo = de(t, .3F, .42F), corre = de(t, .4F, .66F), frio = de(t, .62F, .72F); Vec3 z = hacia(l, u); double cx = z.x * (w + .55), cz = z.z * (w + .55); Vec3 x = new Vec3(z.z, 0, -z.x); for (int i = -3; i <= 3; i++) for (int j = -4; j <= 4; j++) { boolean borde = Math.abs(i) == 3 || Math.abs(j) == 4; double px = cx + (x.x * i + z.x * j) * PX * 1.7, pz = cz + (x.z * i + z.z * j) * PX * 1.7; if (borde) placa(px, .07 * mo, pz, PX * 1.8F * fin, .14F * mo, PX * 1.8F * fin, 0x5A5258); else if ((j + 4) / 8F < corre) placa(px, .05, pz, PX * 1.75F * fin, .07F, PX * 1.75F * fin, mezcla((i + j) % 2 == 0 ? 0xFFD060 : 0xFF9A2E, 0x8C3A20, frio)); }
                if (corre > 0 && corre < 1) for (int i = 0; i < 12; i++) { double f = i / 12.; c(cx * f, .06, cz * f, PX * 2, (i + (int) (t * 40)) % 3 == 0 ? k[0] : k[1]); } float charco = de(t, .2F, .45F) * (1 - de(t, .46F, .64F)); for (int i = 0; i < 34; i++) { double a = i * 2.4, r = Math.sqrt(i / 34.) * w * 1.5 * charco; if (charco > .02F) placa(Math.cos(a) * r, .03, Math.sin(a) * r, PX * 3.4F, .05F, PX * 3.4F, k[i % 3 == 0 ? 0 : 1]); }
            }
            case 16 -> {
                for (int j = 0; j < 4; j++) { float nace = j * .135F, a = de(t, nace, nace + .09F); if (a <= 0) continue; double g = j * 1.571 + .785, r = 1.7; float tensa = 1 - .17F * (j + 1); double y1 = h * .62 * Math.max(.2, 1 - .17 * (de(t, .04F, .08F) + de(t, .17F, .21F) + de(t, .31F, .35F) + de(t, .44F, .48F)) - .32 * de(t, .54F, .64F)); for (int i = 0; i < 18; i++) { double f = i / 17.; if (f > a) break; double cu = Math.sin(f * Math.PI) * .18 * (1 - de(t, nace + .05F, nace + .1F)), x = Math.cos(g) * r * (1 - f), z = Math.sin(g) * r * (1 - f); boolean e = i % 2 == 0; placa(x, y1 * f - cu + .06, z, PX * (e ? 2.2F : 1.1F) * fin, PX * (e ? 1.1F : 2.2F) * fin, PX * (e ? 2.2F : 1.1F) * fin, e ? k[0] : 0x8A8A98); } placa(Math.cos(g) * r, .06, Math.sin(g) * r, .2F * fin, .14F * fin, .2F * fin, 0x3C3C44); }
                float se = de(t, .56F, .62F); if (se > 0) { double y = Mth.lerp(se, 1.8, .18); placa(0, y + .1, 0, .46F * fin, .2F * fin, .46F * fin, 0x3C3C44); placa(0, y, 0, .4F * fin, .06F * fin, .4F * fin, k[1]); placa(0, y + .3, 0, .14F * fin, .24F * fin, .14F * fin, 0x6B4A2E); }
            }
            case 3 -> {
                float cierra = de(t, .08F, .52F), dobla = de(t, .56F, .7F); float la = Math.max(.24F, w * .42F); int n = 5; for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) { int an = Math.max(Math.abs(i - 2), Math.abs(j - 2)); float nace = de(t, .01F * (i + j), .01F * (i + j) + .06F); if (nace <= 0) continue; boolean cl = (i + j) % 2 == 0, tomada = an > 0 && cierra * 2.2F > 2 - an + .25F * dado(i * 7 + j); double x = (i - 2) * la * (1 - dobla), z = (j - 2) * la * (1 - dobla), y = .03 + dobla * sube(u); placa(x, y, z, la * .96F * nace * fin * (1 - .6F * dobla), .05F, la * .96F * nace * fin * (1 - .6F * dobla), tomada ? cl ? 0xC9372E : 0x8C1F22 : cl ? k[0] : 0x24696B);
                    // En cada casilla tomada, una pieza suya.
                    if (tomada && (i == 2 || j == 2 || an == 1)) peon(x, y, z, la * (1 - dobla), cl ? 0x1F5F61 : 0xEED197, cl ? k[0] : 0x24696B); }
                // Jaque mate: el rey propio cae sobre la ultima casilla.
                float rey = de(t, .52F, .62F); if (rey > 0) { double y = Mth.lerp(rey, 2.1F, .06F) + dobla * sube(u); float g = .34F * fin; placa(0, y + g * .15, 0, g * 1.2F, g * .3F, g * 1.2F, k[0]); placa(0, y + g * .8, 0, g * .6F, g, g * .6F, k[0]); placa(0, y + g * 1.4, 0, g * .95F, g * .28F, g * .95F, 0xD8B46C); placa(0, y + g * 1.85, 0, g * .2F, g * .65F, g * .2F, k[2]); placa(0, y + g * 1.9, 0, g * .55F, g * .2F, g * .2F, k[2]); }
            }
            case 41 -> {
                float a = de(t, .02F, .2F); for (int i = 0; i < 9; i++) for (int j = 0; j < 9; j++) { float f = j / 8F; if (f > a) break; double g = i * .698 + Math.sin(f * 4 + i) * .3, r = Mth.lerp(f, 1.5F, w * .6F); placa(Math.cos(g) * r, .02, Math.sin(g) * r, PX * 1.3F * fin, .03F, PX * 1.3F * fin, (i + j + (int) (t * 30)) % 5 == 0 ? k[0] : k[2]); }
                float re = de(t, .5F, .55F); for (int i = 0; i < 11; i++) { float cr = de(t, .1F + i * .03F, .22F + i * .03F) * (1 - re); if (cr <= 0) continue; double g = i * 2.4, y = h * (.15 + .8 * dado(i)), r = w * 1.05; double x = Math.cos(g), z = Math.sin(g); float q = PX * (2.4F + 1.6F * dado(i + 9)) * cr; c(x * r, y, z * r, q * .6F, k[2]); placa(x * (r + q), y + q * .4, z * (r + q), q * 1.7F, q * .8F, q * 1.7F, i % 2 == 0 ? k[1] : 0x14383A); c(x * (r + q) + .02, y + q * .9, z * (r + q), q * .45F, k[0]); }
                float ju = de(t, .56F, .72F); if (t > .52F) for (int i = 0; i < 30; i++) { double g = i * 2.4 + t * 4, r = (.35 + .9 * dado(i)) * (1 - ju), y = Mth.lerp(ju, h * dado(i + 3) * 1.1F, sube(u)); c(Math.cos(g) * r, y, Math.sin(g) * r, PX * (1 + dado(i + 5)) * fin, k[i % 3]); }
            }
            case 42 -> {
                Vec3 p = pecho(l, u, pa).subtract(u.en); float a = de(t, .04F, .2F), z = 1 - de(t, .62F, .74F); Vec3 v = p.subtract(0, h * .5, 0).normalize(), n = v.cross(new Vec3(0, 1, 0)); n = n.lengthSqr() < .01 ? new Vec3(1, 0, 0) : n.normalize(); Vec3 arr = n.cross(v);
                for (int i = 0; i < 70; i++) { float f = Mth.frac(dado(i) + t * (1.6F + dado(i + 7))); double g = i * 2.4 + f * 5, r = (1 - f) * (w * .9 + .1) + .04; Vec3 o = new Vec3(0, h * (.15 + .7 * dado(i + 2)), 0).lerp(p, f * f).add(n.scale(Math.cos(g) * r)).add(arr.scale(Math.sin(g) * r)); c(o.x, o.y, o.z, PX * (2.1F - 1.7F * f) * a * z * Mth.clamp((1 - f) * 4, 0, 1), k[i % 4 == 0 ? 0 : i % 4 == 1 ? 1 : 2]); }
                // Los dedos: cinco que salen del pecho y se cierran.
                float cie = de(t, .1F, .4F); for (int i = 0; i < 5; i++) { double g = i * 1.257 + .3; for (int j = 5; j < 16; j++) { double f = j / 15.; if (f > a) break; double r = Math.sin(f * Math.PI) * (.75 - .5 * cie) + f * w * (1 - cie * .7); Vec3 o = p.lerp(new Vec3(0, h * .5, 0), f * (1 - .85 * de(t, .4F, .66F))).add(n.scale(Math.cos(g) * r * .8)).add(arr.scale(Math.sin(g) * r * .8)); c(o.x, o.y, o.z, PX * (.7F + .8F * (float) f) * z, j > 13 ? k[0] : j % 3 == 0 ? 0x47455A : k[2]); } }
            }
            case 45 -> {
                float na = de(t, .02F, .26F), ju = de(t, .4F, .66F); Vec3 z = hacia(l, u), x = new Vec3(z.z, 0, -z.x); double[][] s = new double[10][]; int[][] marco = {{-3, 5}, {0, 5}, {3, 5}, {3, 2}, {3, -2}, {3, -5}, {0, -5}, {-3, -5}, {-3, -2}, {-3, 2}}; for (int i = 0; i < 10; i++) { double a = i * 2.4 + t * 1.2, r = w * (.5 + .9 * dado(i)), y = h * (.05 + i * .11) + .5 * de(t, .2F, .5F); double fx = x.x * marco[i][0] * .058, fz = x.z * marco[i][0] * .058, fy = sube(u) + marco[i][1] * .062; s[i] = new double[] {Mth.lerp(ju, Math.cos(a) * r, fx), Mth.lerp(ju, y, fy), Mth.lerp(ju, Math.sin(a) * r, fz)}; }
                for (int i = 0; i < 10; i++) { float en = de(na, i * .08F, i * .08F + .2F); if (en <= 0) continue; float la = .8F + .3F * Mth.sin(t * 50 + i); c(s[i][0], s[i][1], s[i][2], PX * 2.6F * en * la * fin * (1 - .4F * ju), k[i % 3 == 1 ? 1 : 0]); if (ju < .6F) for (int d = 0; d < 4; d++) { double g = d * 1.571, q = .09 * en * (1 - ju); c(s[i][0] + x.x * Math.cos(g) * q, s[i][1] + Math.sin(g) * q, s[i][2] + x.z * Math.cos(g) * q, PX * .9F * en * fin, k[1]); }
                    int o = (i + 1) % 10; if (i == 9 && ju <= 0) continue; float une = de(t, .22F + i * .015F, .3F + i * .015F); for (int j = 1; j < 9; j++) { double f = j / 9.; if (f > une) break; c(Mth.lerp(f, s[i][0], s[o][0]), Mth.lerp(f, s[i][1], s[o][1]), Mth.lerp(f, s[i][2], s[o][2]), PX * .75F * fin, j % 2 == 0 ? k[2] : k[1]); } }
            }
            default -> { float a = de(t, 0, .2F), y = de(t, .1F, .65F); for (int i = 0; i < 28; i++) { double g = i * .2244 + t * 5, r = Mth.lerp(y, w * 1.5F, .12F); c(Math.cos(g) * r, Mth.lerp(y, .05F, sube(u)) + (i % 3) * .06, Math.sin(g) * r, PX * 1.6F * a * fin, k[i % 3]); } }
        }
    }
    /** Un peon: base, cuerpo, cuello y cabeza. */
    private static void peon(double x, double y, double z, float g, int c, int d) { placa(x, y + g * .1, z, g * .56F, g * .16F, g * .56F, c); placa(x, y + g * .34, z, g * .26F, g * .36F, g * .26F, c); placa(x, y + g * .54, z, g * .42F, g * .08F, g * .42F, d); placa(x, y + g * .7, z, g * .3F, g * .28F, g * .3F, c); }
    private static int mezcla(int a, int b, float k) { return (int) Mth.lerp(k, a >> 16 & 255, b >> 16 & 255) << 16 | (int) Mth.lerp(k, a >> 8 & 255, b >> 8 & 255) << 8 | (int) Mth.lerp(k, a & 255, b & 255); }
    private static void cubo(float x, float y, float z, float gx, float gy, float gz, int c) {
        float x0 = x - gx / 2, x1 = x + gx / 2, y0 = y - gy / 2, y1 = y + gy / 2, z0 = z - gz / 2, z1 = z + gz / 2; int s = mezcla(c, 0, .18F), t = mezcla(c, 0, .34F);
        cara(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, c); cara(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, t); cara(x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, s); cara(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, s); cara(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, t); cara(x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, t);
    }
    private static void cara(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int c) { v(ax, ay, az, c); v(bx, by, bz, c); v(cx, cy, cz, c); v(dx, dy, dz, c); }
    private static void v(float x, float y, float z, int c) { B.vertex(M, x, y, z).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex(); }

    // ---------------------------------------------------------------- la carta

    private static final Map<Integer, ResourceLocation> CARTAS = new HashMap<>();
    private static ResourceLocation de(int clase) { return CARTAS.computeIfAbsent(clase, n -> { ResourceLocation r = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, String.format(Locale.ROOT, "textures/gui/atrapa/n%02d.png", n)); return n >= 0 && Minecraft.getInstance().getResourceManager().getResource(r).isPresent() ? r : ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/item/carta_en_blanco.png"); }); }
    private static void carta(ClientLevel l, Una u, float t, float pa, PoseStack s, MultiBufferSource bs, net.minecraft.client.Camera cam, Vec3 c) {
        float nace = de(t, CARTA, CARTA + .07F), va = de(t, CARTA + .1F, 1); Vec3 z = hacia(l, u), a = u.en.add(0, sube(u), 0), b = pecho(l, u, pa); if (u.clase == 19) a = a.add(z.x * (Math.max(.45, u.ancho * .5) + .55), -sube(u) + .3 + .5 * nace, z.z * (Math.max(.45, u.ancho * .5) + .55)); Vec3 o = a.lerp(b, va * va).add(0, Math.sin(va * Math.PI) * .35, 0); float g = (.62F - .42F * va) * nace; if (g < .02F) return;
        s.pushPose(); s.translate(o.x - c.x, o.y - c.y, o.z - c.z); s.mulPose(cam.rotation()); s.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180 + 360 * va + (1 - nace) * 180)); s.scale(g, g, g); Matrix4f m = s.last().pose(); Matrix3f n = s.last().normal(); VertexConsumer v = bs.getBuffer(RenderType.entityCutoutNoCull(de(u.clase)));
        float[][] q = {{-.5F, -.5F, 0, 1}, {.5F, -.5F, 1, 1}, {.5F, .5F, 1, 0}, {-.5F, .5F, 0, 0}}; for (float[] f : q) v.vertex(m, f[0], f[1], 0).color(255, 255, 255, 255).uv(f[2], f[3]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 1, 0).endVertex(); s.popPose();
    }
}
