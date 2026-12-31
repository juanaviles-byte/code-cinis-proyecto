package com.codecinis.client.lugares;

import com.codecinis.CodeCinis;
import com.codecinis.client.cuerpos.Grano;
import com.codecinis.maestro.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.*;

/** El que echo raices: tallo, sombrero ancho, cara y raices, en cajas. Respira, pestanea y crece con los dias. */
public final class DibujoAbuelo implements BlockEntityRenderer<AbueloEntidad> {
    private static final ResourceLocation PIXEL = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/duelo/pixel.png");
    /** Sus tamanos, y el dia en que llega a cada uno. */ private static final float[] PORTE = {1.1F, 1.8F, 2.55F, 3.3F}; private static final int[] CUANDO = {0, 3, 6, 9};
    public DibujoAbuelo(BlockEntityRendererProvider.Context c) { }
    static int etapa(int dias) { int e = 0; while (e < 3 && dias >= CUANDO[e + 1]) e++; return e; }
    static float porte(AbueloEntidad a) { return PORTE[etapa(VistaLugares.hoy() - a.nacio())]; }
    @Override public boolean shouldRenderOffScreen(AbueloEntidad a) { return true; } @Override public int getViewDistance() { return 96; }
    @Override public void render(AbueloEntidad a, float pa, PoseStack s, MultiBufferSource b, int luz, int o) {
        float t = (a.getLevel() == null ? 0 : a.getLevel().getGameTime() % 72000) + pa + (a.getBlockPos().asLong() & 255), k = porte(a), r = Mth.sin(t * .045F); int cap = Hongo.COLOR[Math.floorMod(a.hongo(), Hongo.COLOR.length)], hondo = tono(cap, .72F), claro = tono(cap, 1.22F), tallo = 0xE8DCC0, piel = 0xCDB994, raiz = 0x8A6A48; VertexConsumer v = b.getBuffer(RenderType.entityCutoutNoCull(PIXEL)); int l = Math.max(luz, LightTexture.pack(7, 0));
        s.pushPose(); s.translate(.5, 0, .5); s.mulPose(Axis.YP.rotationDegrees(a.mira() + 180)); s.scale(k, k, k); PoseStack.Pose m = s.last();
        for (int i = 0; i < 6; i++) { float g = i * Mth.TWO_PI / 6 + .3F, x = Mth.cos(g), z = Mth.sin(g), w = .07F; for (int j = 0; j < 4; j++) { float d = .20F + j * .12F, h = .13F - j * .03F + (j == 1 ? .01F * Mth.sin(t * .06F + i) : 0); caja(m, v, x * d - w, 0, z * d - w, w * 2, h, w * 2, j % 2 == 0 ? raiz : 0x9C7A54, l); } }
        float an = .23F + .008F * r; caja(m, v, -an, .02F, -an, an * 2, .30F, an * 2, piel, l); caja(m, v, -an + .02F, .30F, -an + .02F, an * 2 - .04F, .24F + .01F * r, an * 2 - .04F, tallo, l);
        boolean cierra = (t % 130) < 5; for (int i = -1; i <= 1; i += 2) { caja(m, v, i * .105F - .045F, cierra ? .40F : .365F, -an - .001F, .09F, cierra ? .02F : .11F, .02F, 0x241812, l); if (!cierra) caja(m, v, i * .105F - .015F, .425F, -an - .008F, .035F, .035F, .02F, 0xFFF4DC, l); } caja(m, v, -.05F, .27F, -an + .012F, .10F, .025F, .02F, 0x6A4A38, l); for (int i = 0; i < 3; i++) caja(m, v, -.12F + i * .09F, .13F - (i == 1 ? .05F : 0), -an - .012F, .06F, .13F + (i == 1 ? .05F : 0), .02F, 0xF4ECDA, l);
        s.pushPose(); s.translate(0, .54F + .012F * r, 0); s.mulPose(Axis.ZP.rotation(.035F * Mth.sin(t * .03F))); s.mulPose(Axis.XP.rotation(.03F * Mth.cos(t * .026F))); m = s.last();
        caja(m, v, -.36F, -.03F, -.36F, .72F, .05F, .72F, 0xDCC9A0, l); caja(m, v, -.52F, .0F, -.42F, 1.04F, .10F, .84F, hondo, l); caja(m, v, -.42F, .0F, -.52F, .84F, .10F, 1.04F, hondo, l); caja(m, v, -.44F, .10F, -.44F, .88F, .11F, .88F, cap, l); caja(m, v, -.33F, .21F, -.33F, .66F, .09F, .66F, cap, l); caja(m, v, -.19F, .30F, -.19F, .38F, .06F, .38F, claro, l);
        float[][] p = {{-.30F, .21F, .10F, .12F}, {.14F, .21F, -.36F, .13F}, {.20F, .21F, .16F, .10F}, {-.10F, .30F, -.27F, .09F}, {-.38F, .10F, -.30F, .10F}}; for (float[] q : p) caja(m, v, q[0], q[1], q[2], q[3], .025F, q[3], 0xFFF6E2, l);
        for (int i = 0; i < 5; i++) { float g = i * 1.257F + .5F, x = Mth.cos(g) * .40F, z = Mth.sin(g) * .40F, h = .05F + .02F * Mth.sin(t * .07F + i * 2); caja(m, v, x - .02F, -.03F - h, z - .02F, .04F, h, .04F, i % 2 == 0 ? 0xF0E0B0 : claro, LightTexture.FULL_BRIGHT); }
        // Los que asoman a sus pies: mas, mientras mas dias lleva.
        s.popPose(); m = s.last(); int hijos = etapa(VistaLugares.hoy() - a.nacio()) + 1; for (int i = 0; i < hijos; i++) { float g = i * 2.4F + 1.1F, x = Mth.cos(g) * .62F, z = Mth.sin(g) * .62F, h = .10F + .02F * Mth.sin(t * .08F + i * 1.7F); caja(m, v, x - .03F, 0, z - .03F, .06F, h, .06F, tallo, l); caja(m, v, x - .07F, h, z - .07F, .14F, .05F, .14F, i % 2 == 0 ? cap : hondo, l); caja(m, v, x - .04F, h + .05F, z - .04F, .08F, .025F, .08F, claro, l); }
        s.popPose();
    }
    static void respira(AbueloEntidad a, RandomSource r) { Minecraft mc = Minecraft.getInstance(); if (mc.level == null) return; float k = porte(a); int c = Hongo.COLOR[Math.floorMod(a.hongo(), Hongo.COLOR.length)]; for (int i = 0; i < 2; i++) { double x = a.getBlockPos().getX() + .5 + (r.nextDouble() - .5) * k, z = a.getBlockPos().getZ() + .5 + (r.nextDouble() - .5) * k; Grano.suelta(mc.level, x, a.getBlockPos().getY() + k * .5, z, (r.nextDouble() - .5) * .02, -.004, (r.nextDouble() - .5) * .02, r.nextBoolean() ? 0xF4E6B8 : c, .06F, .02F, 60 + r.nextInt(40), r.nextInt(3) == 0); } }
    static int tono(int c, float k) { return Math.min(255, (int) ((c >> 16 & 255) * k)) << 16 | Math.min(255, (int) ((c >> 8 & 255) * k)) << 8 | Math.min(255, (int) ((c & 255) * k)); }
    static void caja(PoseStack.Pose m, VertexConsumer v, float x, float y, float z, float a, float h, float f, int c, int l) {
        float X = x + a, Y = y + h, Z = z + f; cara(m, v, c, l, 0, 1, 0, a, f, x, Y, z, x, Y, Z, X, Y, Z, X, Y, z); cara(m, v, c, l, 0, -1, 0, a, f, x, y, Z, x, y, z, X, y, z, X, y, Z); cara(m, v, c, l, 0, 0, -1, a, h, X, y, z, x, y, z, x, Y, z, X, Y, z); cara(m, v, c, l, 0, 0, 1, a, h, x, y, Z, X, y, Z, X, Y, Z, x, Y, Z); cara(m, v, c, l, -1, 0, 0, f, h, x, y, z, x, y, Z, x, Y, Z, x, Y, z); cara(m, v, c, l, 1, 0, 0, f, h, X, y, Z, X, y, z, X, Y, z, X, Y, Z);
    }
    private static void cara(PoseStack.Pose m, VertexConsumer v, int c, int l, float nx, float ny, float nz, float an, float al, float... q) { float u = (c * 7 & 15) / 16F, w = (c * 13 & 15) / 16F; float[] U = {u, u + an, u + an, u}, W = {w + al, w + al, w, w}; for (int i = 0; i < 4; i++) v.vertex(m.pose(), q[i * 3], q[i * 3 + 1], q[i * 3 + 2]).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).uv(U[i], W[i]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(m.normal(), nx, ny, nz).endVertex(); }
}
