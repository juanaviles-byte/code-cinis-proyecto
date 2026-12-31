package com.codecinis.client.vacio;

import com.codecinis.client.*;
import com.codecinis.client.libro.Bars;
import com.codecinis.core.vacio.Calma;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * La Quietud: la barra de la clase, pero borrada. Un hueco negro con el borde color papel viejo, sin nada que se mueva. Se dibuja una vez
 * por clase, desde su mismo dibujo. Mientras se ve, la Brasa no se ve: es una a la vez.
 */
final class BarraQuietud {
    private static final int W = Bars.WIDTH, H = Bars.HEIGHT; private static String de = ""; private static DynamicTexture tela; private static ResourceLocation lugar; private static float ve; private static boolean tapo;
    private BarraQuietud() { }

    static void pasa(boolean lleva) { ve = Mth.clamp(ve + (lleva ? .1F : -.1F), 0, 1); if (lleva != tapo) { tapo = lleva; BrasaBar.hidden = lleva; } }
    static void olvida() { ve = 0; if (tapo) { tapo = false; BrasaBar.hidden = false; } suelta(); }
    private static void suelta() { if (lugar != null) Minecraft.getInstance().getTextureManager().release(lugar); lugar = null; tela = null; de = ""; }

    /** Arriba, el borde hasta donde llega; abajo, el mismo borde apagado. */
    private static boolean hay() {
        Bars.Bar b = Bars.of(LiveBook.barId()); if (b == null) return false; if (b.id().equals(de)) return lugar != null; suelta(); de = b.id(); var r = Minecraft.getInstance().getResourceManager().getResource(b.texture()); if (r.isEmpty()) return false;
        try (InputStream i = r.get().open(); NativeImage a = NativeImage.read(i)) {
            NativeImage n = new NativeImage(W, H * 2, true); for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { if (!lleno(a, x, y)) continue; boolean borde = !lleno(a, x - 1, y) || !lleno(a, x + 1, y) || !lleno(a, x, y - 1) || !lleno(a, x, y + 1); n.setPixelRGBA(x, y, borde ? 0xFFA8C3CF : 0xFF0A0605); n.setPixelRGBA(x, y + H, borde ? 0xFF48545A : 0xFF0A0605); }
            tela = new DynamicTexture(n); lugar = Minecraft.getInstance().getTextureManager().register("codecinis_quietud", tela); return true;
        } catch (IOException e) { return false; }
    }
    private static boolean lleno(NativeImage a, int x, int y) { return x >= 0 && y >= 0 && x < W && y < H && x < a.getWidth() && y < a.getHeight() && (a.getPixelRGBA(x, y) >>> 24) > 90; }

    static void dibuja(GuiGraphics g, int ancho, int alto) {
        if (ve <= .01F || Minecraft.getInstance().options.hideGui || !hay()) return; boolean izq = ClientPrefs.barLeft(); int[] q = BrasaBar.LAST_PLACE; float e = Math.min(ClientPrefs.barBig() ? 1.5F : 1, (ancho / 2F - 91 - 10) / W); if (e < .4F) return; float x = izq ? ancho / 2F - 91 - 8 - W * e : ancho / 2F + 91 + 8, y = alto - 1 - H * e;
        // Si la Brasa ya habia encontrado su lugar, es el mismo.
        if (q[2] > 0 && q[1] > alto / 2 && q[0] + q[2] <= ancho) { x = q[0]; y = q[1]; e = q[2] / (float) W; }
        int n = Math.round(W * Mth.clamp(VistaVacio.quietud / (float) Calma.TOPE, 0, 1)), ya = Math.round(W * ve); g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(e, e, 1); int a = Math.min(n, ya); if (a > 0) g.blit(lugar, 0, 0, a, H, 0, 0, a, H, W, H * 2); if (ya > a) g.blit(lugar, a, 0, ya - a, H, a, H, ya - a, H, W, H * 2);
        if (n > 0 && ve >= 1) g.fill(Mth.clamp(n - 1, 0, W - 1), 2, Mth.clamp(n, 1, W), H - 2, 0xFFF4EAD0); g.pose().popPose();
    }
}
