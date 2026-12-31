package com.codecinis.client.herreria;

import com.codecinis.core.herreria.Forjada;
import com.codecinis.core.herreria.Hoja;
import com.codecinis.core.herreria.Moldes;
import com.codecinis.herreria.ArmaForjadaItem;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Dibuja el arma forjada: la pieza que lleva guardada, pintada con sus metales. El dibujo se arma una vez por pieza distinta
 * y se recuerda; nunca por cuadro. Se guardan hasta 48 y, al pasar de ahí, se suelta el que hace más tiempo no se usa.
 */
public final class DibujoForjada extends BlockEntityWithoutLevelRenderer {
    private static final int RECUERDA = 48;
    /** Ancho de la pieza si su alto es 1, y cuánto se agranda para llenar la casilla puesta en diagonal, como una espada. */
    private static final float ANCHO = Moldes.ANCHO / (float) Moldes.ALTO, TAMANO = 1.3F, GRUESO = .03F;
    private static DibujoForjada unico;
    private static int cuenta;
    private final Map<ByteBuffer, ResourceLocation> dibujos = new LinkedHashMap<>(32, .75F, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<ByteBuffer, ResourceLocation> e) {
            if (size() <= RECUERDA) return false;
            Minecraft.getInstance().getTextureManager().release(e.getValue());
            return true;
        }
    };

    private DibujoForjada() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static DibujoForjada unico() {
        if (unico == null) unico = new DibujoForjada();
        return unico;
    }

    /** La pieza fría, pintada. Cada punto de la hoja es un punto del dibujo. */
    public static NativeImage imagen(Forjada f) { return imagen(f, -1); }

    /** Con trato, sus pixeles son los del mineral tratado; {@code trato} es mineral por cien mas el trato. */
    public static NativeImage imagen(Forjada f, int trato) {
        NativeImage img = new NativeImage(Moldes.ANCHO, Moldes.ALTO, true);
        Hoja h = f.hoja();
        int[] metal = {f.metal(0), f.metal(1), f.metal(2)};
        for (int y = 0; y < Moldes.ALTO; y++) for (int x = 0; x < Moldes.ANCHO; x++) {
            if (!h.hay(x, y)) continue;
            int c = trato < 0 ? Metales.frio(h, metal, x, y) : com.codecinis.core.herreria.Materia.comun().frio(h, new int[] {trato / 100, metal[1], metal[2]}, trato % 100, 0, x, y);
            // El dibujo guarda los colores al revés: azul, verde y rojo.
            img.setPixelRGBA(x, y, 0xFF000000 | (c & 255) << 16 | c & 0xFF00 | c >> 16 & 255);
        }
        return img;
    }

    private ResourceLocation dibujo(Forjada f, int trato) {
        byte[] q = f.bytes(), con = java.util.Arrays.copyOf(q, q.length + 2);
        con[q.length] = (byte) (trato >> 8);
        con[q.length + 1] = (byte) trato;
        return dibujos.computeIfAbsent(ByteBuffer.wrap(con), k -> Minecraft.getInstance().getTextureManager().register("codecinis_forjada_" + cuenta++, new DynamicTexture(imagen(f, trato))));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext donde, PoseStack pila, MultiBufferSource b, int luz, int sobre) {
        Forjada f = ArmaForjadaItem.pieza(stack);
        if (f == null) return;
        VertexConsumer out = b.getBuffer(RenderType.entityCutoutNoCull(dibujo(f, com.codecinis.mas.Herreria.lee(stack))));
        pila.pushPose();
        // En diagonal, con la punta arriba a la derecha, como las espadas de Minecraft: así calzan las posturas de la mano.
        pila.translate(.5F, .5F, .5F);
        pila.mulPose(Axis.ZP.rotationDegrees(-45));
        pila.scale(TAMANO, TAMANO, 1);
        Matrix4f m = pila.last().pose();
        Matrix3f n = pila.last().normal();
        float w = ANCHO / 2;
        for (int cara = -1; cara <= 1; cara += 2) {
            float z = cara * GRUESO;
            punto(out, m, n, -w, -.5F, z, 0, 1, cara, luz, sobre);
            punto(out, m, n, w, -.5F, z, 1, 1, cara, luz, sobre);
            punto(out, m, n, w, .5F, z, 1, 0, cara, luz, sobre);
            punto(out, m, n, -w, .5F, z, 0, 0, cara, luz, sobre);
        }
        pila.popPose();
    }

    private static void punto(VertexConsumer out, Matrix4f m, Matrix3f n, float x, float y, float z, float u, float v, int cara, int luz, int sobre) {
        out.vertex(m, x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(sobre).uv2(luz).normal(n, 0, 0, cara).endVertex();
    }
}
