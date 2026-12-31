package com.codecinis.client.interfaz;

import com.codecinis.CodeCinis;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * La barra de objetos de la clase, en el lugar y con las medidas de la de Minecraft: nueve casillas de 16, la mano libre y el
 * indicador de ataque donde siempre. El lomo va del lado de la mano libre y la pieza del otro, así que con zurdos se refleja.
 * Marco, broche y mano libre van juntos en una sola orden a la gráfica. Encima, los objetos, igual que siempre.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class BarraClase {
    private static final ResourceLocation ICONOS = new ResourceLocation("textures/gui/icons.png");
    private static final int MITAD = 91, HUECO = 8, CORRE = 14, BRASA = 96;

    /** Para medir: con {@code mide}, suma lo que tarda lo nuestro y cuenta los cuadros. */
    public static boolean mide;
    public static long nanos, nanosTic, nanosChispas, nanosGrafica;
    public static int cuadros;
    private static boolean dibujada;

    private BarraClase() { }

    /** Si en este cuadro la barra es la de la clase. */
    public static boolean puesta() { return dibujada; }

    private static boolean zurdo() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && p.getMainArm() == HumanoidArm.LEFT;
    }

    /**
     * Cuánto se corre la barra de Brasa para dejarle su lugar a la pieza: 14, o nada si va del lado del lomo, si ya la corrió el
     * indicador de ataque o si la pantalla es angosta. En esos dos últimos casos la pieza se ve solo por encima de la barra.
     */
    public static int corre(boolean izquierda, int tomado, int ancho) {
        return !dibujada || izquierda != zurdo() || tomado > 0 || !cabe(ancho) ? 0 : CORRE;
    }

    private static boolean cabe(int ancho) { return ancho / 2 - MITAD - HUECO - CORRE - 2 >= BRASA; }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void alDibujar(RenderGuiOverlayEvent.Pre e) {
        if (e.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;
        dibujada = false;
        Minecraft m = Minecraft.getInstance();
        if (!Gustos.barra() || m.options.hideGui || m.gameMode == null || m.gameMode.getPlayerMode() == GameType.SPECTATOR
                || !(m.getCameraEntity() instanceof Player p) || p != m.player) return;
        long t = mide ? System.nanoTime() : 0;
        Hoja h = Hoja.de(Estado.clase());
        if (h == null) return;
        e.setCanceled(true);
        dibujada = true;
        h.barra(Estado.ahora());
        GuiGraphics g = e.getGuiGraphics();
        ((ForgeGui) m.gui).setupOverlayRenderState(true, false);
        int ancho = e.getWindow().getGuiScaledWidth(), alto = e.getWindow().getGuiScaledHeight();
        marco(m, g, h, p, ancho, alto);
        if (mide) { nanos += System.nanoTime() - t; cuadros++; }
        objetos(m, g, p, e.getPartialTick(), ancho, alto);
    }

    private static void marco(Minecraft m, GuiGraphics g, Hoja h, Player p, int ancho, int alto) {
        boolean zurdo = p.getMainArm() == HumanoidArm.LEFT;
        boolean corta = m.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR
                || com.codecinis.client.ClientPrefs.barLeft() == zurdo && !cabe(ancho);
        int x = ancho / 2 - MITAD, y = alto - 22;
        g.pose().pushPose();
        g.pose().translate(0, 0, -90);
        Matrix4f a = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        int cuerpo = Hoja.BX + 182, resto = Hoja.BARRA_W - cuerpo;
        parte(b, a, x, y, 0, cuerpo, 0, Hoja.BARRA_H, zurdo);
        parte(b, a, x, y, cuerpo, resto, 0, corta ? Hoja.BY : Hoja.BARRA_H, zurdo);
        if (!p.getOffhandItem().isEmpty()) cuadro(b, a, zurdo ? x + 182 + 7 : x - 29, y, Hoja.MANO, Hoja.MANO, Hoja.MANO_X, Hoja.MANO_Y, false);
        cuadro(b, a, x + 20 * p.getInventory().selected - 1 - 4, y - 1 - 8, Hoja.BROCHE_W, Hoja.BROCHE_H, 0, Hoja.BROCHE_Y, false);
        manda(b, h);
        g.pose().popPose();
    }

    /** Un trozo de la hoja de la barra, derecho o reflejado. {@code x, y} es la esquina de la barra de Minecraft. */
    private static void parte(BufferBuilder b, Matrix4f a, int x, int y, int u, int w, int v, int alto, boolean espejo) {
        int lx = u - Hoja.BX;
        cuadro(b, a, espejo ? x + 182 - lx - w : x + lx, y - Hoja.BY + v, w, alto, u, v, espejo);
    }

    static void cuadro(BufferBuilder b, Matrix4f a, float x, float y, float w, float h, int u, int v, boolean espejo) {
        float u0 = u / (float) Hoja.ANCHO, u1 = (u + w) / Hoja.ANCHO, v0 = v / (float) Hoja.ALTO, v1 = (v + h) / Hoja.ALTO;
        if (espejo) { float q = u0; u0 = u1; u1 = q; }
        b.vertex(a, x, y, 0).uv(u0, v0).endVertex();
        b.vertex(a, x, y + h, 0).uv(u0, v1).endVertex();
        b.vertex(a, x + w, y + h, 0).uv(u1, v1).endVertex();
        b.vertex(a, x + w, y, 0).uv(u1, v0).endVertex();
    }

    static void manda(BufferBuilder b, Hoja h) {
        long t = mide ? System.nanoTime() : 0;
        RenderSystem.setShaderTexture(0, h.lugar);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        BufferUploader.drawWithShader(b.end());
        if (mide) nanosGrafica += System.nanoTime() - t;
    }

    /** Los objetos, con las mismas cuentas de Minecraft: aquí no hay nada nuestro. */
    private static void objetos(Minecraft m, GuiGraphics g, Player p, float parcial, int ancho, int alto) {
        int x = ancho / 2 - MITAD, y = alto - 19, n = 1;
        for (int i = 0; i < 9; i++) objeto(m, g, p, p.getInventory().items.get(i), x + 3 + 20 * i, y, parcial, n++);
        ItemStack otra = p.getOffhandItem();
        boolean zurdo = p.getMainArm() == HumanoidArm.LEFT;
        if (!otra.isEmpty()) objeto(m, g, p, otra, zurdo ? x + 182 + 10 : x - 26, y, parcial, n);
        RenderSystem.enableBlend();
        if (m.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
            float f = m.player.getAttackStrengthScale(0);
            if (f < 1) {
                int l = (int) (f * 19), ix = zurdo ? x - 22 : x + 182 + 6;
                g.blit(ICONOS, ix, alto - 20, 0, 94, 18, 18);
                g.blit(ICONOS, ix, alto - 20 + 18 - l, 18, 112 - l, 18, l);
            }
        }
        RenderSystem.disableBlend();
    }

    private static void objeto(Minecraft m, GuiGraphics g, Player p, @Nullable ItemStack s, int x, int y, float parcial, int semilla) {
        if (s == null || s.isEmpty()) return;
        float f = s.getPopTime() - parcial;
        if (f > 0) {
            float k = 1 + f / 5;
            g.pose().pushPose();
            g.pose().translate(x + 8, y + 12, 0);
            g.pose().scale(1 / k, (k + 1) / 2, 1);
            g.pose().translate(-(x + 8), -(y + 12), 0);
        }
        g.renderItem(p, s, x, y, semilla);
        if (f > 0) g.pose().popPose();
        g.renderItemDecorations(m.font, s, x, y);
    }
}
