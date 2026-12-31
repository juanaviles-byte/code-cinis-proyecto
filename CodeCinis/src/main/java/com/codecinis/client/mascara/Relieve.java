package com.codecinis.client.mascara;

import com.codecinis.client.viva.DibujoVivo;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;

/**
 * Las marcas sobre el hierro y la grieta que lo cruza. Cada marca son pocas cajas, en píxeles de la cabeza: x hacia la izquierda de
 * quien la lleva, y hacia abajo. Reconocida, sobresale; superada, queda cortada y con luz adentro.
 */
public final class Relieve {
    /** De a cinco: x, y, ancho, alto, color. */
    private static final Map<Integer, float[]> DE = new HashMap<>();
    private static void m(int c, double... v) { float[] f = new float[v.length]; for (int i = 0; i < f.length; i++) f[i] = (float) v[i]; DE.put(c, f); }
    static {
        m(0, -4.4, -10.4, .9, 1.4, 0xFFD070, -2.4, -11, .9, 2, 0xFFD070, -.4, -11.6, .9, 2.6, 0xFFE8A0, 1.6, -11, .9, 2, 0xFFD070, 3.6, -10.4, .9, 1.4, 0xFFD070);
        m(1, -3.4, -6.4, 1.8, 2.6, 0x1A0C12, -3, -7.6, .9, 1.3, 0x1A0C12, -2.8, -5.2, .8, .9, 0xC8323A);
        m(2, 2.4, -2.6, 2, 2, 0xE88A32, 2.8, -3.2, 1, .7, 0xC77B4A);
        m(3, -3, -8.2, 6, .7, 0xA9D4F0, -.4, -9, .7, 2.4, 0xA9D4F0, 2, -8.8, .7, 1.8, 0xA9D4F0);
        m(4, -3.4, -7.6, 1.1, 1, 0xE0502A, -1.5, -7.6, 1.1, 1, 0xBFF4FF, .4, -7.6, 1.1, 1, 0x3E7FD8, 2.3, -7.6, 1.1, 1, 0xF0D040);
        m(5, .8, -7, 3.8, .7, 0xDDE3E8);
        m(6, 3.4, -6.6, .9, .9, 0xF4ECD0, 4.2, -5, .8, .8, 0xF4ECD0, 3.2, -3.8, .7, .7, 0xBFE4F4);
        m(7, -1.2, -10, 2.4, 1.6, 0x0E0B10);
        m(8, 1.6, -6.8, 2.8, 1, 0x5A6478, 2.2, -5, 2.4, .9, 0x4A5264, 1.6, -3.2, 2.8, 1, 0x5A6478, 2.4, -1.4, 2, .9, 0x4A5264);
        m(9, -3.6, -8.4, 7.2, 1.9, 0x9AA0A8, -3, -7.9, .8, .8, 0xC8CCD0, 2.2, -7.9, .8, .8, 0xC8CCD0);
        m(10, -4, -1.6, 4, 1.4, 0xF4ECD0, 0, -1.6, 4, 1.4, 0x26305C);
        m(11, .2, -5.4, .8, 2.2, 0x5A8A3A, 1, -5.8, 1.4, .9, 0x8CC26E, -1, -4.8, 1.2, .8, 0x8CC26E);
        m(12, 3.7, -8, .5, 1.6, 0x5A5E68, 3.1, -6.4, 1.7, 1.9, 0xFFB840);
        m(13, 3.2, -4.4, .9, 1.2, 0xBFF4FF, 2.4, -3.4, .9, 1.2, 0xBFF4FF, 3, -2.4, .9, 1.4, 0xBFF4FF);
        m(14, -4.8, -2, 1.1, 1.5, 0xF0E8D8, -4.6, -.5, .7, 1.3, 0xF0E8D8);
        m(15, -4, -4, 8, .7, 0xFFD070);
        m(16, -3.4, .2, 1.8, .9, 0x7A808C, -1, .1, 2, 1.1, 0xC9A24A, 1.6, .2, 1.8, .9, 0x7A808C);
        m(17, 2.8, -3.4, 1.3, 1.9, 0x4E9FE0, 3.1, -4.1, .7, .8, 0x9AD0F4);
        m(18, -4.9, -8.8, .5, 9, 0xB9C6D2, 4.4, -8.8, .5, 9, 0xB9C6D2, -4.4, -9.1, 8.8, .5, 0xB9C6D2);
        m(19, -3.2, -9.4, 1.1, .9, 0xC9743F, -2.1, -9.4, 1.1, .9, 0xB9C0C8, -1, -9.4, 1.1, .9, 0xC9743F, .1, -9.4, 1.1, .9, 0xB9C0C8, 1.2, -9.4, 1.1, .9, 0xC9743F, 2.3, -9.4, 1.1, .9, 0xB9C0C8);
        m(20, -4.4, -3.8, 2.2, 1.4, 0x3A3530, -3.8, -3.4, .8, .7, 0xFF7A30);
        m(21, 1.4, -5.4, 3, .5, 0xC9A24A, 2.6, -6.6, .5, 3, 0xC9A24A);
        m(22, -4.2, .2, .9, .9, 0xC8CCD0, -5, -.8, .9, .9, 0xD8DCE0);
        m(23, -1.1, -8, 2.2, 2.2, 0xA82434, -.5, -7.4, 1, 1, 0xD04858);
        m(24, -3.6, -5.6, 2.2, 1.1, 0x7FA0A8, 1.4, -5.6, 2.2, 1.1, 0x7FA0A8);
        m(43, 4.1, -6.4, 1.1, 3, 0xB98A4A, 3.6, -5.6, 2.1, 1.4, 0x8A6434);
    }
    /** La grieta, celda por celda desde la frente: cuántas hay en cada tamaño. */
    private static final float[][] CAMINO = {{.6F, -8.8F}, {.6F, -8}, {-.2F, -7.2F}, {-.2F, -6.4F}, {.6F, -5.6F}, {.6F, -4.8F}, {1.4F, -4}, {1.4F, -3.2F}, {.6F, -2.4F}, {-1, -7.2F}, {-1.8F, -6.4F}, {2.2F, -4}, {3, -3.2F}, {.6F, -1.6F}, {-.2F, -.8F}, {-2.6F, -5.6F}, {3, -2.4F}, {-.2F, 0}, {-3.4F, -4.8F}, {3.8F, -1.6F}};
    private static final int[] CUANTAS = {0, 4, 9, 14, 20};
    private static final RenderType TELA = RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath("codecinis", "textures/entity/veta.png"));
    /** La Brasa ilumina la grieta, sea cual sea la clase. */
    private static final int BRASA = 0xFFB048;
    private Relieve() { }
    /** La luz del juego apaga los colores de una caja: se compensa para que el oro se vea oro. */
    private static int claro(int c) { int r = Math.min(255, (c >> 16 & 255) * 4 / 3), g = Math.min(255, (c >> 8 & 255) * 4 / 3), b = Math.min(255, (c & 255) * 4 / 3); return 0xFF000000 | r << 16 | g << 8 | b; }

    /** Con la pila ya puesta en la cabeza. @param z dónde está el hierro, en píxeles hacia adelante */
    static void dibuja(PoseStack pila, MultiBufferSource b, int luz, int[] marcas, int grieta, int clase, float z, float edad) {
        VertexConsumer vc = b.getBuffer(TELA); float[] q = new float[6]; pila.pushPose(); pila.scale(1 / 16F, 1 / 16F, 1 / 16F);
        for (int k : marcas) {
            float[] v = DE.get(Math.abs(k) - 1); if (k == 0 || v == null) continue;
            for (int i = 0; i < v.length; i += 5) { int c = claro((int) v[i + 4]); if (k > 0) { pon(q, v[i], v[i + 1], z - .9F, v[i + 2], v[i + 3], .9F); caja(pila, vc, q, c, luz); } else { pon(q, v[i] - .25F, v[i + 1] - .25F, z - .15F, v[i + 2] + .5F, v[i + 3] + .5F, .15F); caja(pila, vc, q, 0xFF0C0A0E, luz); pon(q, v[i], v[i + 1], z - .3F, v[i + 2], v[i + 3], .15F); caja(pila, vc, q, c, LightTexture.FULL_BRIGHT); } }
        }
        int n = CUANTAS[Math.max(0, Math.min(4, grieta))], luzDe = BRASA; float late = .75F + .25F * (float) Math.sin(edad * .1F);
        for (int i = 0; i < n; i++) { pon(q, CAMINO[i][0] - .15F, CAMINO[i][1] - .1F, z - .2F, 1.1F, 1, .2F); caja(pila, vc, q, 0xFF0A080C, luz); pon(q, CAMINO[i][0], CAMINO[i][1], z - .35F, .8F, .8F, .15F); caja(pila, vc, q, 0xFF000000 | mezcla(luzDe, late), LightTexture.FULL_BRIGHT); }
        pila.popPose();
    }
    private static void pon(float[] q, float x, float y, float z, float w, float h, float d) { q[0] = x; q[1] = y; q[2] = z; q[3] = w; q[4] = h; q[5] = d; }
    private static void caja(PoseStack pila, VertexConsumer vc, float[] q, int c, int luz) { DibujoVivo.caja(vc, pila.last().pose(), pila.last().normal(), q, c, luz); }
    private static int mezcla(int c, float k) { return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }

    /** La cara de frente, plana, para el libro. @param u cuántos píxeles de pantalla mide uno de la cabeza */
    public static void plana(GuiGraphics g, int cx, int cy, float u, int[] marcas, int grieta, int clase) {
        for (int k : marcas) { float[] v = DE.get(Math.abs(k) - 1); if (k == 0 || v == null) continue; for (int i = 0; i < v.length; i += 5) { if (k < 0) cuadro(g, cx, cy, u, v[i] - .4F, v[i + 1] - .4F, v[i + 2] + .8F, v[i + 3] + .8F, 0xFF0C0A0E); cuadro(g, cx, cy, u, v[i], v[i + 1], v[i + 2], v[i + 3], 0xFF000000 | (int) v[i + 4]); } }
        int n = CUANTAS[Math.max(0, Math.min(4, grieta))], c = BRASA; for (int i = 0; i < n; i++) { cuadro(g, cx, cy, u, CAMINO[i][0] - .1F, CAMINO[i][1] - .1F, 1, 1, 0xFF0A080C); cuadro(g, cx, cy, u, CAMINO[i][0] + .15F, CAMINO[i][1] + .1F, .6F, .7F, 0xFF000000 | c); }
    }
    private static void cuadro(GuiGraphics g, int cx, int cy, float u, float x, float y, float w, float h, int c) { int a = Math.round(cx + x * u), b = Math.round(cy + (y + 4) * u); g.fill(a, b, Math.max(a + 1, Math.round(cx + (x + w) * u)), Math.max(b + 1, Math.round(cy + (y + 4 + h) * u)), c); }
}
