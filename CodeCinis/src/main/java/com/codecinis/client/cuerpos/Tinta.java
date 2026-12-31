package com.codecinis.client.cuerpos;

import com.codecinis.client.mas.Oficios;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Las vetas de la criatura, de la mascara y del traje toman el color de lo que las alimenta: el brebaje que bebio, o el mineral del arma. */
public final class Tinta {
    private static final Map<String, RenderType> GRIS = new HashMap<>();
    private Tinta() { }
    static void olvida() { GRIS.clear(); }
    /** El mismo dibujo de luz, sin color, para poder darle cualquiera. */
    private static RenderType gris(String n) {
        return GRIS.computeIfAbsent(n, k -> { ResourceLocation r = Piezas.dibujo(n + "_luz"); try (var in = Minecraft.getInstance().getResourceManager().open(r)) { NativeImage m = NativeImage.read(in); for (int y = 0; y < m.getHeight(); y++) for (int x = 0; x < m.getWidth(); x++) { int c = m.getPixelRGBA(x, y), v = Math.min(255, 70 + Math.max(c & 255, Math.max(c >> 8 & 255, c >> 16 & 255))); m.setPixelRGBA(x, y, ((c >>> 24) < 26 || v < 100 ? 0 : 0xFF000000) | v << 16 | v << 8 | v); } return RenderType.entityTranslucentEmissive(Minecraft.getInstance().getTextureManager().register("codecinis_tinta", new DynamicTexture(m))); } catch (Exception e) { return RenderType.eyes(r); } });
    }
    public static void luz(Piezas c, ModelPart l, PoseStack pila, MultiBufferSource b, int ser, float r, float g, float a) {
        int t = Oficios.tinte(ser); float m = t < 0 ? 0 : Oficios.bebido(ser) ? .92F : .72F + .24F * Mth.sin(Minecraft.getInstance().level.getGameTime() % 2400 * .10F);
        if (m < 1) l.render(pila, b.getBuffer(c.luz), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r * (1 - m), g * (1 - m), a * (1 - m), 1); if (m <= 0) return; float k = .55F + .45F * Math.max(r, Math.max(g, a));
        l.render(pila, b.getBuffer(gris(c.titulo)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, k * (t >> 16 & 255) / 255F, k * (t >> 8 & 255) / 255F, k * (t & 255) / 255F, m);
    }
}
