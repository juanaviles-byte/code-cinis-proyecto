package com.codecinis.client.cuerpos;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Cubos de un solo color puestos en el mundo, todos en un envio: para lo que se dibuja a pixeles y dura mas que un grano. */
public final class Cubitos {
    private static BufferBuilder B; private static Matrix4f M; private static Vec3 C; private Cubitos() { }
    public static void abre(RenderLevelStageEvent e) { C = e.getCamera().getPosition(); M = e.getPoseStack().last().pose(); B = Tesselator.getInstance().getBuilder(); B.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); }
    public static void cierra() {
        var hecho = B.endOrDiscardIfEmpty(); if (hecho == null) return; RenderSystem.enableDepthTest(); RenderSystem.depthMask(true); RenderSystem.disableBlend(); RenderSystem.disableCull(); RenderSystem.setShader(GameRenderer::getPositionColorShader); RenderSystem.setShaderColor(1, 1, 1, 1); PoseStack v = RenderSystem.getModelViewStack(); v.pushPose(); v.setIdentity(); RenderSystem.applyModelViewMatrix(); BufferUploader.drawWithShader(hecho); v.popPose(); RenderSystem.applyModelViewMatrix(); RenderSystem.enableCull();
    }
    private static int osc(int c, float k) { return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }
    /** Con el centro en ese punto del mundo. */
    public static void cubo(double px, double py, double pz, float gx, float gy, float gz, int c) {
        if (gx < .003F || gy < .003F || gz < .003F) return; float x = (float) (px - C.x), y = (float) (py - C.y), z = (float) (pz - C.z), a = x - gx / 2, b = x + gx / 2, d = y - gy / 2, e = y + gy / 2, f = z - gz / 2, g = z + gz / 2; int s = osc(c, .86F), o = osc(c, .72F);
        cara(a, e, f, a, e, g, b, e, g, b, e, f, c); cara(a, d, f, b, d, f, b, d, g, a, d, g, o); cara(a, d, f, a, e, f, b, e, f, b, d, f, s); cara(a, d, g, b, d, g, b, e, g, a, e, g, s); cara(a, d, f, a, d, g, a, e, g, a, e, f, o); cara(b, d, f, b, e, f, b, e, g, b, d, g, o);
    }
    private static void cara(float a, float b, float c, float d, float e, float f, float g, float h, float i, float j, float k, float l, int t) { int r = t >> 16 & 255, v = t >> 8 & 255, z = t & 255; B.vertex(M, a, b, c).color(r, v, z, 255).endVertex(); B.vertex(M, d, e, f).color(r, v, z, 255).endVertex(); B.vertex(M, g, h, i).color(r, v, z, 255).endVertex(); B.vertex(M, j, k, l).color(r, v, z, 255).endVertex(); }
}
