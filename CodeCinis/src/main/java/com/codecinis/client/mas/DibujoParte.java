package com.codecinis.client.mas;

import com.codecinis.core.partes.Partes;
import com.codecinis.mas.ParteItem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.world.item.*;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** La parte en el inventario, en la mano y en el suelo: las mismas cajas que tenia la criatura, centradas y del tamaño de un objeto. */
public final class DibujoParte extends BlockEntityWithoutLevelRenderer {
    public static final IClientItemExtensions COMO = new IClientItemExtensions() { private DibujoParte d; @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return d == null ? d = new DibujoParte() : d; } };
    /** Por parte: el centro y cuanto mide. Se mide una vez, dibujandola en el aire. */
    private static final Map<String, float[]> MIDE = new HashMap<>();
    private DibujoParte() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }
    static void olvida() { MIDE.clear(); }

    private static void pinta(PoseStack s, MultiBufferSource b, String id, int luz, int tapa) {
        String[] r = new String[Partes.LUGARES]; Arrays.fill(r, ""); for (int i = 0; i < r.length; i++) if (Partes.calza(id, i)) { r[i] = id; break; }
        // Armado del todo: asi no salen las puntadas de una union que aqui no hay.
        Quimera.Pose p = new Quimera.Pose(); p.armado = 9999; Quimera.dibuja(s, b, r, Partes.Hecho.CARNE, "", p, luz, tapa);
    }
    @Override public void renderByItem(ItemStack q, ItemDisplayContext c, PoseStack s, MultiBufferSource b, int luz, int tapa) {
        String id = ParteItem.id(q); if (Partes.de(id) == null) return; float[] m = MIDE.computeIfAbsent(id, k -> { Mide x = new Mide(); pinta(new PoseStack(), t -> x, k, 0, 0); return x.da(); }); if (m[3] <= 0) return;
        s.pushPose(); s.translate(.5F, .5F, .5F); float k = 1 / m[3];
        // Lo que es casi plano, como un ala, en el casillero se inclina para que se vea de arriba.
        if (c == ItemDisplayContext.GUI && m[4] < m[3] * .4F) { s.mulPose(Axis.YP.rotationDegrees(-145)); s.mulPose(Axis.XP.rotationDegrees(45)); s.mulPose(Axis.YP.rotationDegrees(145)); k *= 1.2F; }
        s.scale(k, k, k); s.translate(-m[0], -m[1], -m[2]); pinta(s, b, id, luz, tapa); s.popPose();
    }

    /** No dibuja: solo mira hasta donde llega. */
    private static final class Mide implements VertexConsumer {
        private final float[] a = {9e9F, 9e9F, 9e9F}, z = {-9e9F, -9e9F, -9e9F};
        float[] da() { float g = Math.max(z[0] - a[0], Math.max(z[1] - a[1], z[2] - a[2])); return g < 0 ? new float[5] : new float[] {(a[0] + z[0]) / 2, (a[1] + z[1]) / 2, (a[2] + z[2]) / 2, g, z[1] - a[1]}; }
        @Override public VertexConsumer vertex(double x, double y, double w) { float[] v = {(float) x, (float) y, (float) w}; for (int i = 0; i < 3; i++) { a[i] = Math.min(a[i], v[i]); z[i] = Math.max(z[i], v[i]); } return this; }
        @Override public VertexConsumer color(int r, int g, int b, int t) { return this; }
        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float w) { return this; }
        @Override public void endVertex() { }
        @Override public void defaultColor(int r, int g, int b, int t) { }
        @Override public void unsetDefaultColor() { }
    }
}
