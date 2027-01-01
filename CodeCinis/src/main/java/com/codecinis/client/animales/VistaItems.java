package com.codecinis.client.animales;

import com.codecinis.CodeCinis;
import com.codecinis.client.calidad.Calidad;
import com.codecinis.client.vivo.Estados;
import com.codecinis.core.animales.Pelaje;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Lo que queda tirado es parte del lugar: se acuesta, levanta granos al caer, se cubre de arena, nieve o barro, se moja, flota y se ensucia
 * cerca de lo corrupto. Al recogerlo suelta lo que tenia pegado. El objeto no cambia en nada: no se le escribe ni se deja de juntar con otros.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class VistaItems extends EntityRenderer<ItemEntity> {
    private static final class Uno { float tapa, agua, mal, acuesta, antes; int color = 0x8A7A66; double cae; boolean aire = true, flota; }
    private static final Map<Integer, Uno> SON = new HashMap<>(); private static ClientLevel mundo; private static int presupuesto; private final ItemRenderer dibuja; private final ItemEntityRenderer siempre; private final RandomSource azar = RandomSource.create();
    private VistaItems(EntityRendererProvider.Context c) { super(c); dibuja = c.getItemRenderer(); siempre = new ItemEntityRenderer(c); shadowRadius = .15F; shadowStrength = .75F; }
    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD) public static final class Arranca { @SubscribeEvent public static void listo(EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(EntityType.ITEM, VistaItems::new); } }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return; Minecraft m = Minecraft.getInstance(); if (m.level != mundo) { mundo = m.level; SON.clear(); } if (m.level == null || m.player == null || m.isPaused() || !VistaAnimales.va()) return; presupuesto = Calidad.desde(Calidad.ALTO) ? 60 : 26; ClientLevel l = m.level; int n = 0;
        for (ItemEntity i : l.getEntitiesOfClass(ItemEntity.class, m.player.getBoundingBox().inflate(28))) { if (++n > 200) break; vive(l, i, SON.computeIfAbsent(i.getId(), k -> new Uno())); } if (m.player.tickCount % 100 == 0) SON.keySet().removeIf(k -> l.getEntity(k) == null);
    }
    private static void vive(ClientLevel l, ItemEntity i, Uno u) {
        RandomSource r = i.level().random; BlockPos b = i.blockPosition(); BlockState s = l.getBlockState(i.getOnPos()), en = l.getBlockState(b); if (en.is(BlockTags.SNOW)) s = en; boolean agua = i.isInWater(); u.antes = u.acuesta; u.flota = agua;
        if (agua) { u.agua = Math.min(1, u.agua + .1F); u.tapa = Math.max(0, u.tapa - .05F); u.acuesta += (.55F - u.acuesta) * .1F; if (u.aire && u.cae > .15) for (int k = 0; k < 8; k++) salta(l, i, k * .785, .07, .10, 0x9CC4E0, .5F); u.aire = false; u.cae = 0; return; }
        if (!i.onGround()) { u.aire = true; if (i.getDeltaMovement().y < 0) u.cae -= i.getDeltaMovement().y; u.acuesta += (0 - u.acuesta) * .25F; return; }
        int c = VistaAnimales.color(l, i.getOnPos(), s); boolean fino = s.is(BlockTags.SAND) || s.is(BlockTags.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.SOUL_SAND) || s.is(Blocks.GRAVEL) || s.is(Blocks.DIRT_PATH), lodo = s.is(Blocks.MUD) || s.is(Blocks.CLAY) || s.is(Blocks.SOUL_SOIL); boolean cielo = l.canSeeSky(b.above()); var q = l.getBiome(b).value().getPrecipitationAt(b); boolean llueve = l.isRaining() && cielo && q == Biome.Precipitation.RAIN, nieva = l.isRaining() && cielo && q == Biome.Precipitation.SNOW;
        if (u.aire) { if (u.cae > .12) { int n = (int) Math.min(12, 3 + u.cae * 5) + (fino ? 3 : 0); for (int k = 0; k < n; k++) salta(l, i, k * Math.PI * 2 / n + r.nextDouble() * .5, .03 + r.nextDouble() * .05, .05 + r.nextDouble() * .05, Pelaje.por(c, .8F + .36F * r.nextFloat()), fino ? .32F : .5F); if (fino || lodo) { cubre(u, c, .22F); } } u.aire = false; u.cae = 0; }
        u.acuesta += (1 - u.acuesta) * .22F; if (nieva) cubre(u, 0xF4F8FC, .0022F); else if (fino || lodo) { if (u.tapa < .55F) cubre(u, c, .0007F); } u.agua = llueve ? Math.min(1, u.agua + .01F) : Math.max(0, u.agua - .003F); if (llueve) { if (u.tapa > 0) u.tapa = Math.max(0, u.tapa - .002F); if (r.nextInt(14) == 0) salta(l, i, r.nextDouble() * 6.28, .03, .08, 0x9CC4E0, .5F); }
        boolean mal = i.tickCount % 20 == i.getId() % 20 ? Estados.corrupto(i.getX(), i.getY(), i.getZ()) : u.mal > 0 && u.mal < 1; if (i.tickCount % 20 == i.getId() % 20) u.mal = Math.max(0, Math.min(1, u.mal + (mal ? .05F : -.1F))); if (u.mal > .1F && r.nextInt(22) == 0) grano(l, i.getX() + r.nextGaussian() * .1, i.getY() + .08, i.getZ() + r.nextGaussian() * .1, 0, .02, 0, r.nextInt(3) == 0 ? 0x9A4CF0 : 0x241A30, -.01F, 34);
        if (Calidad.desde(Calidad.NORMAL) && r.nextInt(260) == 0 && l.dimension() == net.minecraft.world.level.Level.NETHER) cubre(u, 0x8E8A88, .08F);
    }
    private static void cubre(Uno u, int c, float k) { u.color = u.tapa < .06F ? c : Pelaje.mezcla(u.color, c, .08F); u.tapa = Math.min(1, u.tapa + k); }
    private static void salta(ClientLevel l, Entity i, double g, double k, double sube, int c, float cae) { grano(l, i.getX() + Math.cos(g) * .12, i.getY() + .04, i.getZ() + Math.sin(g) * .12, Math.cos(g) * k, sube, Math.sin(g) * k, c, cae, 22); }
    private static void grano(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, int c, float cae, int dura) { if (presupuesto-- > 0) com.codecinis.client.cuerpos.Grano.suelta(l, x, y, z, vx, vy, vz, VistaAnimales.deNoche(l, x, y, z, c), 1, cae, dura, false); }
    /** Lo que tenia pegado se queda donde estaba. */
    @SubscribeEvent public static void alIrse(EntityLeaveLevelEvent e) { if (!(e.getLevel() instanceof ClientLevel l) || !(e.getEntity() instanceof ItemEntity i)) return; Uno u = SON.remove(i.getId()); if (u == null || u.tapa < .15F || !VistaAnimales.va()) return; for (int k = 0, n = 3 + (int) (u.tapa * 9); k < n; k++) salta(l, i, l.random.nextDouble() * 6.28, .02, .05 + l.random.nextDouble() * .05, Pelaje.por(u.color, .85F + .3F * l.random.nextFloat()), .4F); }

    // ------------------------------------------------------------------ dibujo
    @Override public net.minecraft.resources.ResourceLocation getTextureLocation(ItemEntity e) { return TextureAtlas.LOCATION_BLOCKS; }
    @Override public void render(ItemEntity e, float giro, float pa, PoseStack s, MultiBufferSource b, int luz) {
        Uno u = VistaAnimales.va() ? SON.get(e.getId()) : null; if (u == null) { siempre.render(e, giro, pa, s, b, luz); return; } ItemStack k = e.getItem(); if (k.isEmpty()) return; BakedModel m = dibuja.getModel(k, e.level(), null, e.getId()); boolean bulto = m.isGui3d(); int n = bulto ? Math.min(3, cuantos(k)) : cuantos(k); azar.setSeed(Item.getId(k.getItem()) * 31L + e.getId()); float a = Mth.lerp(pa, u.antes, u.acuesta), edad = e.getAge() + pa; s.pushPose();
        float y0 = e.getId() * 137.5F % 360; /* en el barro y la arena de almas el suelo se ve mas alto de lo que se pisa */ if (e.onGround()) { BlockState q = e.level().getBlockState(e.getOnPos()); if (q.is(Blocks.MUD) || q.is(Blocks.SOUL_SAND)) s.translate(0, e.getOnPos().getY() + 1 - e.getY(), 0); } if (u.flota) { s.translate(0, .10F + .03F * Mth.sin(edad * .08F + e.bobOffs), 0); y0 += edad * .5F; } s.mulPose(Axis.YP.rotationDegrees(y0 + (1 - a) * edad * 9)); MultiBufferSource t = tinte(b, u);
        for (int i = 0; i < n; i++) {
            s.pushPose(); float g = azar.nextFloat() * 360, dx = i == 0 ? 0 : (azar.nextFloat() - .5F) * .22F, dz = i == 0 ? 0 : (azar.nextFloat() - .5F) * .22F;
            if (bulto) { s.translate(dx, .0F + i * .10F, dz); s.mulPose(Axis.YP.rotationDegrees(i * g * .3F)); s.mulPose(Axis.XP.rotationDegrees((1 - a) * 35)); float escala = m.getTransforms().getTransform(ItemDisplayContext.GROUND).scale.y(); s.translate(0, .5F * escala - m.getTransforms().getTransform(ItemDisplayContext.GROUND).translation.y() + .002F, 0); }
            else { s.translate(dx, .025F + i * .034F, dz); s.mulPose(Axis.YP.rotationDegrees(i * g)); /* apoyado en el suelo, un poco ladeado para que se vea */ s.mulPose(Axis.XP.rotationDegrees(-90 * a + 7 * a)); var w = m.getTransforms().getTransform(ItemDisplayContext.GROUND).translation; s.translate(0, -w.y() * a + (1 - a) * .18F, 0); }
            dibuja.render(k, ItemDisplayContext.GROUND, false, s, t, luz, OverlayTexture.NO_OVERLAY, m); if (i == n - 1 && u.tapa > .05F && Calidad.desde(Calidad.NORMAL) && !m.isCustomRenderer()) encima(s, b, luz, m, bulto, u, e.getId()); s.popPose();
        } s.popPose(); super.render(e, giro, pa, s, b, luz);
    }
    private static int cuantos(ItemStack k) { int c = k.getCount(); return c > 48 ? 5 : c > 32 ? 4 : c > 16 ? 3 : c > 1 ? 2 : 1; }
    /** Granitos sobre el dibujo del objeto, solo donde hay dibujo. */
    private static void encima(PoseStack s, MultiBufferSource b, int luz, BakedModel m, boolean bulto, Uno u, int id) {
        s.pushPose(); m.applyTransform(ItemDisplayContext.GROUND, s, false); s.translate(-.5F, -.5F, -.5F); VertexConsumer v = b.getBuffer(RenderType.entityCutoutNoCull(Pinturas.blanco())); Random r = new Random(id * 7919L); TextureAtlasSprite t = m.getParticleIcon(); int w = t.contents().width(), h = t.contents().height(), n = (int) (u.tapa * (bulto ? 46 : 58)); var p = s.last();
        for (int i = 0, q = 0; i < n && q < n * 4; q++) { int x = r.nextInt(16), y = r.nextInt(16); float k = .82F + .34F * r.nextFloat(), alto = .020F + .050F * r.nextFloat(); if (!bulto && (t.getPixelRGBA(0, x * w / 16, y * h / 16) >>> 24) < 60) continue; i++; int c = Pelaje.por(u.color, k); float X = x / 16F, Y = 1 - (y + 1) / 16F; if (bulto) caja(v, p, X, 1, Y, 1 / 16F, alto, 1 / 16F, c, luz, true); else caja(v, p, X, Y, .5F + 1 / 32F, 1 / 16F, 1 / 16F, alto, c, luz, false); } s.popPose();
    }
    private static void caja(VertexConsumer v, PoseStack.Pose p, float x, float y, float z, float a, float h, float d, int c, int luz, boolean alto) {
        float r = (c >> 16 & 255) / 255F, g = (c >> 8 & 255) / 255F, b = (c & 255) / 255F, X = x + a, Y = y + h, Z = z + d; if (alto) punta4(v, p, x, Y, z, x, Y, Z, X, Y, Z, X, Y, z, 0, 1, 0, r, g, b, luz); else punta4(v, p, x, y, Z, X, y, Z, X, Y, Z, x, Y, Z, 0, 0, 1, r, g, b, luz); r *= .84F; g *= .84F; b *= .84F; punta4(v, p, x, y, z, x, y, Z, x, Y, Z, x, Y, z, -1, 0, 0, r, g, b, luz); punta4(v, p, X, y, z, X, Y, z, X, Y, Z, X, y, Z, 1, 0, 0, r, g, b, luz);
        if (alto) { punta4(v, p, x, y, z, x, Y, z, X, Y, z, X, y, z, 0, 0, -1, r, g, b, luz); punta4(v, p, x, y, Z, X, y, Z, X, Y, Z, x, Y, Z, 0, 0, 1, r, g, b, luz); } else { punta4(v, p, x, y, z, X, y, z, X, y, Z, x, y, Z, 0, -1, 0, r, g, b, luz); punta4(v, p, x, Y, z, x, Y, Z, X, Y, Z, X, Y, z, 0, 1, 0, r, g, b, luz); }
    }
    private static void punta4(VertexConsumer v, PoseStack.Pose p, float a, float b, float c, float d, float e, float f, float g, float h, float i, float j, float k, float l, float nx, float ny, float nz, float R, float G, float B, int luz) { punta(v, p, a, b, c, nx, ny, nz, R, G, B, luz); punta(v, p, d, e, f, nx, ny, nz, R, G, B, luz); punta(v, p, g, h, i, nx, ny, nz, R, G, B, luz); punta(v, p, j, k, l, nx, ny, nz, R, G, B, luz); }
    private static void punta(VertexConsumer v, PoseStack.Pose p, float x, float y, float z, float nx, float ny, float nz, float r, float g, float b, int luz) { v.vertex(p.pose(), x, y, z).color(r, g, b, 1).uv(.5F, .5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(luz).normal(p.normal(), nx, ny, nz).endVertex(); }

    /** Mojado, mas oscuro. Corrupto, tirado a lo suyo. */
    private static MultiBufferSource tinte(MultiBufferSource b, Uno u) { if (u.agua < .05F && u.mal < .05F) return b; float o = 1 - .38F * u.agua, r = o * (1 - .52F * u.mal), g = o * (1 - .66F * u.mal), z = o * (1 - .30F * u.mal) * (1 + .06F * u.agua); return t -> new Tinte(b.getBuffer(t), r, g, Math.min(1, z)); }
    private record Tinte(VertexConsumer v, float r, float g, float b) implements VertexConsumer {
        @Override public void vertex(float x, float y, float z, float R, float G, float B, float A, float u, float w, int o, int l, float nx, float ny, float nz) { v.vertex(x, y, z, R * r, G * g, B * b, A, u, w, o, l, nx, ny, nz); }
        @Override public VertexConsumer vertex(double x, double y, double z) { v.vertex(x, y, z); return this; } @Override public VertexConsumer color(int R, int G, int B, int A) { v.color((int) (R * r), (int) (G * g), (int) (B * b), A); return this; } @Override public VertexConsumer uv(float u, float w) { v.uv(u, w); return this; } @Override public VertexConsumer overlayCoords(int u, int w) { v.overlayCoords(u, w); return this; } @Override public VertexConsumer uv2(int u, int w) { v.uv2(u, w); return this; } @Override public VertexConsumer normal(float x, float y, float z) { v.normal(x, y, z); return this; } @Override public void endVertex() { v.endVertex(); } @Override public void defaultColor(int R, int G, int B, int A) { v.defaultColor(R, G, B, A); } @Override public void unsetDefaultColor() { v.unsetDefaultColor(); }
    }
}
