package com.codecinis.client.interfaz;

import com.codecinis.CodeCinis;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.random.RandomGenerator;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * El menú principal: en vez del paisaje que gira, el libro de una clase cerrado sobre su material, que se abre un poco al pasar por
 * los botones. Solo se cambia el fondo: logo, botones y textos siguen siendo los de Minecraft. Si otro mod puso su propio menú
 * o su propio fondo, este se retira.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class MenuClase {
    /** La escena elegida, por el número de la clase. −1 es ninguna: se elige otra al volver de un mundo. */
    private static int escena = -1;
    private static float abre;
    private static long antes;

    private MenuClase() { }

    /**
     * La siguiente escena. Nunca repite la anterior. La propia sale una de cada tres veces: como no puede ir dos veces seguidas,
     * cuando la anterior fue otra le toca la mitad.
     *
     * @param visibles las que cualquiera puede ver
     */
    public static int elige(int[] visibles, int propia, int ultima, RandomGenerator azar) {
        if (propia >= 0 && propia != ultima && azar.nextBoolean()) return propia;
        int n = 0;
        for (int v : visibles) if (v != ultima && v != propia) n++;
        if (n == 0) return propia >= 0 ? propia : visibles.length > 0 ? visibles[0] : -1;
        int k = azar.nextInt(n);
        for (int v : visibles) if (v != ultima && v != propia && k-- == 0) return v;
        return -1;
    }

    public static int escena() { return escena; }
    /** Para pruebas y capturas. */
    public static void pon(int clase) { escena = clase; }
    public static float abierto() { return abre; }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void alAbrir(ScreenEvent.Opening e) {
        Screen s = e.getNewScreen();
        if (s == null || s.getClass() != TitleScreen.class || !Gustos.menu()) return;
        try {
            for (Field f : TitleScreen.class.getDeclaredFields()) {
                if (f.getType() != PanoramaRenderer.class || Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                Object ya = f.get(s);
                if (ya == null || ya.getClass() != PanoramaRenderer.class) return;
                f.set(s, new Fondo());
            }
        } catch (Throwable x) {
            LogUtils.getLogger().warn("Code Cinis: el menú principal queda como el de Minecraft.", x);
        }
    }

    /** Al entrar a un mundo se olvida la escena: a la vuelta sale otra. */
    static void olvida() { escena = -1; abre = 0; }

    private static final class Fondo extends PanoramaRenderer {
        Fondo() { super(TitleScreen.CUBE_MAP); }

        @Override
        public void render(float paso, float alfa) {
            Minecraft m = Minecraft.getInstance();
            if (!Gustos.menu() || Hoja.menu.length == 0 || m.level != null) { super.render(paso, alfa); return; }
            if (escena < 0) {
                int propia = Gustos.propia();
                escena = elige(Hoja.menu, Hoja.tiene(propia) ? propia : -1, Gustos.ultima(), new java.util.Random());
                Gustos.ultima(escena);
            }
            Hoja h = Hoja.de(escena);
            if (h == null) { super.render(paso, alfa); return; }
            pinta(m, h, m.getWindow().getGuiScaledWidth(), m.getWindow().getGuiScaledHeight(), alfa);
        }
    }

    private static boolean sobreAlgo(Screen s) {
        if (s != null) for (GuiEventListener c : s.children()) if (c instanceof AbstractWidget w && w.visible && w.isHoveredOrFocused()) return true;
        return false;
    }

    private static void pinta(Minecraft m, Hoja h, int w, int alto, float alfa) {
        long ya = Util.getMillis();
        abre = Mth.approach(abre, sobreAlgo(m.screen) ? 1 : 0, Math.min(100, ya - antes) / 260F);
        antes = ya;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, h.lugar);
        // El fondo: su material, con pixeles enteros y sin dejar bordes.
        int k = Math.max(Mth.positiveCeilDiv(w, Hoja.FONDO_W), Mth.positiveCeilDiv(alto, Hoja.FONDO_H));
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float x0 = (w - Hoja.FONDO_W * k) * .6F, y0 = (alto - Hoja.FONDO_H * k) / 2F;
        punto(b, x0, y0, 0, Hoja.FONDO_Y, 1, alfa); punto(b, x0, y0 + Hoja.FONDO_H * k, 0, Hoja.FONDO_Y + Hoja.FONDO_H, 1, alfa);
        punto(b, x0 + Hoja.FONDO_W * k, y0 + Hoja.FONDO_H * k, Hoja.FONDO_W, Hoja.FONDO_Y + Hoja.FONDO_H, 1, alfa); punto(b, x0 + Hoja.FONDO_W * k, y0, Hoja.FONDO_W, Hoja.FONDO_Y, 1, alfa);
        BufferUploader.drawWithShader(b.end());
        // El libro, a la derecha de los botones y bajo el logo. Si no hay lugar, solo queda el fondo.
        float izq = w / 2F + 130, der = w - 6, arriba = 88, abajo = alto - 16;
        if (h.libroW > 0 && der - izq >= 40 && abajo - arriba >= 50) {
            float e = Math.min(1.5F, Math.min((der - izq) / h.libroW, (abajo - arriba) / (h.libroH * 1.06F)));
            // Achicado va suave; agrandado, con sus pixeles.
            boolean suave = e * m.getWindow().getGuiScale() < 1;
            if (suave) h.textura.setFilter(true, false);
            libro(h, izq + (der - izq - h.libroW * e) / 2, Mth.clamp(alto / 4F + 90 - h.libroH * e / 2, arriba + h.libroH * e * .06F, abajo - h.libroH * e), e, abre * abre * (3 - 2 * abre), alfa);
            if (suave) h.textura.setFilter(false, false);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    /** Cerrado es una sola imagen. Al abrir, la tapa gira apenas sobre el lomo y debajo se ven las hojas. */
    private static void libro(Hoja h, float x, float y, float e, float a, float alfa) {
        float w = h.libroW, H = h.libroH;
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        float[] t = h.tapa;
        // Su sombra, corrida hacia abajo.
        cara(b, x - 5 * e, y + 8 * e, e, 0, null, alfa * .5F, 0, 0, 0, w, 0, w, H, 0, H);
        if (t == null || a <= 0) {
            float sube = t == null ? -4 * a * e : 0;
            cara(b, x, y + sube, e, 0, null, alfa, 1, 0, 0, w, 0, w, H, 0, H);
        } else {
            // Las tres esquinas: abajo del lomo, abajo a la derecha y arriba del lomo. Lo de la tapa sube según lo lejos que está del lomo.
            float cae = (t[3] - t[1]) / (t[2] - t[0]), borde = t[1] + cae * (w - t[0]), k = .13F * a;
            cara(b, x, y, e, 0, null, alfa, 1, t[0], t[1], w, borde, w, H, 0, H, 0, t[5], t[4], t[5]);
            BufferUploader.drawWithShader(b.end());
            hojas(b, t, x, y, e, k, alfa);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
            cara(b, x, y, e, k, t, alfa, 1, w, 0, w, borde, t[0], t[1], t[4], t[5], 0, t[5], 0, 0);
        }
        BufferUploader.drawWithShader(b.end());
    }

    /** Las hojas que asoman: papel, con tres rayas más oscuras que siguen a la tapa. */
    private static void hojas(BufferBuilder b, float[] t, float x, float y, float e, float k, float alfa) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float dx = t[4] - t[0], dy = t[5] - t[1], ancho = t[2] - t[0];
        papel(b, x + t[0] * e, y + t[1] * e, x + t[2] * e, y + t[3] * e, x + (t[2] + dx) * e, y + (t[3] + dy) * e, x + (t[0] + dx) * e, y + (t[1] + dy) * e, 0xE9D5B2, alfa);
        for (int i = 1; i <= 3; i++) {
            float s = k * ancho * i / 4;
            papel(b, x + t[0] * e, y + t[1] * e - .5F, x + t[2] * e, y + (t[3] - s) * e - .5F, x + t[2] * e, y + (t[3] - s) * e + .5F, x + t[0] * e, y + t[1] * e + .5F, 0xB89A72, alfa);
        }
        BufferUploader.drawWithShader(b.end());
    }

    private static void papel(BufferBuilder b, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int c, float alfa) {
        int r = c >> 16 & 255, g = c >> 8 & 255, z = c & 255, q = (int) (alfa * 255);
        b.vertex(x0, y0, 0).color(r, g, z, q).endVertex(); b.vertex(x1, y1, 0).color(r, g, z, q).endVertex();
        b.vertex(x2, y2, 0).color(r, g, z, q).endVertex(); b.vertex(x3, y3, 0).color(r, g, z, q).endVertex();
    }

    /** Un pedazo del libro, por sus esquinas en la imagen. Con {@code t}, sube según lo lejos que cada punto está del lomo. */
    private static void cara(BufferBuilder b, float x, float y, float e, float k, float[] t, float alfa, float luz, float... p) {
        for (int i = 2; i + 3 < p.length; i += 2) for (int j : new int[] {0, i, i + 2}) {
            float u = p[j], v = p[j + 1], sube = t == null ? 0 : k * (u - (t[0] + (t[4] - t[0]) * (v - t[1]) / (t[5] - t[1])));
            punto(b, x + u * e, y + (v - sube) * e, u, Hoja.LIBRO_Y + v, luz, alfa);
        }
    }

    private static void punto(BufferBuilder b, float x, float y, float u, float v, float luz, float alfa) {
        b.vertex(x, y, 0).uv(u / Hoja.ANCHO, v / Hoja.ALTO).color(luz, luz, luz, alfa).endVertex();
    }
}
