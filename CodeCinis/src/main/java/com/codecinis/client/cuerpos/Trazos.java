package com.codecinis.client.cuerpos;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Líneas, arcos y placas de la interfaz: circuito y runas, sin ninguna imagen. */
public final class Trazos {
    public static final int VIOLETA = 0xFFA86EFF, CLARO = 0xFFE6D2FF, CIAN = 0xFFB8F0FF, SOMBRA = 0x90100A1C, APAGADO = 0x60705E8C, AMBAR = 0xFFFFC878, ROJO = 0xFFFF5A48;
    private static final Style RUNA = Style.EMPTY.withFont(ResourceLocation.fromNamespaceAndPath("minecraft", "alt"));

    private Trazos() { }

    private static void empieza() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
    }

    private static void acaba(BufferBuilder b) {
        BufferUploader.drawWithShader(b.end());
        RenderSystem.enableCull();
    }

    /** Parte de un anillo: el ángulo 0 queda arriba y crece como el reloj. */
    public static void arco(GuiGraphics g, float x, float y, float adentro, float afuera, float desde, float hasta, int color) {
        Matrix4f m = g.pose().last().pose();
        empieza();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        int n = Math.max(2, (int) (Math.abs(hasta - desde) * afuera / 2.5F));
        for (int i = 0; i <= n; i++) {
            float a = Mth.lerp((float) i / n, desde, hasta) - Mth.HALF_PI, u = Mth.cos(a), v = Mth.sin(a);
            b.vertex(m, x + u * afuera, y + v * afuera, 0).color(color).endVertex();
            b.vertex(m, x + u * adentro, y + v * adentro, 0).color(color).endVertex();
        }
        acaba(b);
    }

    public static void raya(GuiGraphics g, float x0, float y0, float x1, float y1, float grueso, int color) {
        float dx = x1 - x0, dy = y1 - y0, l = Mth.sqrt(dx * dx + dy * dy);
        if (l < .01F) return;
        dx *= grueso / 2 / l;
        dy *= grueso / 2 / l;
        poligono(g, color, x0 - dy, y0 + dx, x1 - dy, y1 + dx, x1 + dy, y1 - dx, x0 + dy, y0 - dx);
    }

    public static void poligono(GuiGraphics g, int color, float... p) {
        Matrix4f m = g.pose().last().pose();
        empieza();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < p.length; i += 2) b.vertex(m, p[i], p[i + 1], 0).color(color).endVertex();
        acaba(b);
    }

    public static float[] hexagono(float x, float y, float r) {
        float[] p = new float[12];
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.PI / 3;
            p[i * 2] = x + Mth.cos(a) * r;
            p[i * 2 + 1] = y + Mth.sin(a) * r;
        }
        return p;
    }

    public static void borde(GuiGraphics g, float[] p, float grueso, int color) {
        for (int i = 0; i < p.length; i += 2) raya(g, p[i], p[i + 1], p[(i + 2) % p.length], p[(i + 3) % p.length], grueso, color);
    }

    /** Letras del alfabeto de la mesa de encantar, en círculo. Son adorno: no dicen nada que haga falta leer. */
    public static void runas(GuiGraphics g, float x, float y, float r, float giro, int n, String s, int color) {
        Font f = Minecraft.getInstance().font;
        for (int i = 0; i < n; i++) {
            float a = giro + i * Mth.TWO_PI / n;
            Component q = Component.literal(String.valueOf(s.charAt(i % s.length()))).withStyle(RUNA);
            g.pose().pushPose();
            g.pose().translate(x + Mth.sin(a) * r, y - Mth.cos(a) * r, 0);
            g.pose().scale(.55F, .55F, 1);
            g.pose().mulPose(Axis.ZP.rotation(a));
            g.drawString(f, q, -f.width(q) / 2, -4, color, false);
            g.pose().popPose();
        }
    }

    /** Una placa angular: el botón y qué hace. Devuelve su ancho. */
    public static int placa(GuiGraphics g, float x, float y, String boton, Component dice, int color) {
        Font f = Minecraft.getInstance().font;
        int b = f.width(boton) + 8, w = b + f.width(dice) + 12;
        poligono(g, SOMBRA, x + 5, y, x + w, y, x + w - 5, y + 14, x, y + 14);
        raya(g, x + 5, y, x + w, y, .8F, color);
        raya(g, x, y + 14, x + 12, y + 14, .8F, color);
        poligono(g, color, x + 5, y + 2, x + b + 4, y + 2, x + b, y + 12, x + 1, y + 12);
        g.drawString(f, boton, (int) x + 7, (int) y + 3, 0xFF140C20, false);
        g.drawString(f, dice, (int) x + b + 7, (int) y + 3, 0xFFF4ECFF, false);
        return w;
    }
}
