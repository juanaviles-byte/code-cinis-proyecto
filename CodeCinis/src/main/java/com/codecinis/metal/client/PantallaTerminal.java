package com.codecinis.metal.client;

import com.codecinis.metal.vivo.*;
import com.codecinis.metal.core.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** La terminal. Dos hojas: las ordenes y la criatura. Se maneja con cuatro flechas y un boton, asi sirve igual con mando. */
public final class PantallaTerminal extends Screen implements com.codecinis.client.ArcaneBridge.RoleScreen {
    @Override protected void init() { com.codecinis.client.BookScreen.enfoca(this); }
    @Override public void pressRole(String papel) { int k = switch (papel) { case "izquierda" -> 263; case "derecha" -> 262; case "arriba" -> 265; case "abajo" -> 264; case "aceptar" -> 257; case "siguiente", "anterior", "cinta_siguiente", "cinta_anterior", "secundaria" -> 258; default -> 0; }; if (k == 0) onClose(); else keyPressed(k, 0, 0); }
    private static final String[] ZONAS = {"torso", "cabeza", "brazo_d", "brazo_i", "patas", "espalda"};
    private int hoja, fila, col; private float edad; private final int[] si = new int[3], haz = new int[3]; private Cuerpo6 c; private String aviso = ""; private int ta;
    private PantallaTerminal() { super(Component.translatable("codecinis.formas.azogue.terminal")); var m = VistaAzogue.mio(); if (m != null && m.ordenes.length == 6) for (int i = 0; i < 3; i++) { si[i] = m.ordenes[i]; haz[i] = m.ordenes[i + 3]; } Cuerpo6 r = m == null ? null : Cuerpo6.de(m.receta); c = r == null ? Cuerpo6.de("zombi,zombi,zombi,zombi,zombi,-") : r; }
    public static void abre(BlockPos p) { Minecraft.getInstance().setScreen(new PantallaTerminal()); }
    /** Solo del banco. */
    static void prueba(String q) { if (Minecraft.getInstance().screen instanceof PantallaTerminal t) for (char k : q.toCharArray()) t.keyPressed(switch (k) { case 'a' -> 263; case 'd' -> 262; case 'w' -> 265; case 's' -> 264; case 't' -> 258; default -> 257; }, 0, 0); else abre(null); }

    @Override public boolean isPauseScreen() { return false; } @Override public void tick() { edad++; ta++; }
    private int sabe() { var m = VistaAzogue.mio(); return m == null ? 1 : m.metales; }
    private static int gira(int v, int d, int n, java.util.function.IntPredicate ok) { for (int i = 0; i < n; i++) { v = Math.floorMod(v + d, n); if (ok.test(v)) return v; } return v; }
    private void mueve(int d) {
        if (hoja == 0) { if (col == 0) si[fila] = gira(si[fila], d, Orden.Si.values().length, i -> Orden.sabe(sabe(), Orden.Si.values()[i])); else haz[fila] = gira(haz[fila], d, Orden.Haz.values().length, i -> Orden.sabe(sabe(), Orden.Haz.values()[i])); }
        else { List<String> l = Cuerpo6.para(fila).stream().filter(VistaCartas::abre).toList(); c = c.con(fila, l.get(Math.floorMod(l.indexOf(c.parte(fila)) + d, l.size()))); }
    }
    private void manda() { if (hoja == 0) { for (int i = 0; i < 3; i++) Red7.pide("orden " + i + " " + si[i] + " " + haz[i]); di("guardado"); } else if (c.vale()) { Red7.pide("receta " + c); di("guardado"); } else di("sobra"); }
    private void di(String s) { aviso = s; ta = 0; }
    @Override public boolean keyPressed(int k, int s, int m) { switch (k) { case 263 -> mueve(-1); case 262 -> mueve(1); case 265 -> { if (hoja == 0) { int n = fila * 2 + col - 1; n = Math.floorMod(n, 6); fila = n / 2; col = n % 2; } else fila = Math.floorMod(fila - 1, 6); } case 264 -> { if (hoja == 0) { int n = Math.floorMod(fila * 2 + col + 1, 6); fila = n / 2; col = n % 2; } else fila = Math.floorMod(fila + 1, 6); } case 257, 335 -> manda(); case 258 -> { hoja = 1 - hoja; fila = col = 0; } default -> { return super.keyPressed(k, s, m); } } return true; }
    @Override public boolean mouseScrolled(double x, double y, double d) { mueve(d < 0 ? 1 : -1); return true; }
    @Override public boolean mouseClicked(double x, double y, int b) { int n = hoja == 0 ? 6 : 6; int i = (int) ((y - arriba()) / alto()); if (y < 34) { hoja = x < width / 2D ? 0 : 1; fila = col = 0; return true; } if (i >= 0 && i < n && x < width * .56) { if (hoja == 0) { boolean ya = fila == i / 2 && col == i % 2; fila = i / 2; col = i % 2; if (ya) mueve(b == 1 ? -1 : 1); } else { boolean ya = fila == i; fila = i; if (ya) mueve(b == 1 ? -1 : 1); } } else if (y > height - 34) manda(); return true; }
    private int arriba() { return 46; } private int alto() { return Math.min(24, (height - 96) / 6); }

    private static Component tr(String k) { return Component.translatable("codecinis.formas.azogue." + k); }
    @Override public void render(GuiGraphics g, int mx, int my, float pa) {
        float t = edad + pa; int blanco = 0xFFF0ECE4, gris = 0xFF9AA0AE, luz = VistaAzogue.mio() == null ? 0xFFE8E4DA : 0xFF000000 | VistaAzogue.mio().b; g.fill(0, 0, width, height, 0xD80E0F13);
        // El borde son pixeles que caminan.
        for (int i = 0; i < 90; i++) { float u = (i / 90F + t * .0012F) % 1, L = 2 * (width + height), d = u * L; int x = (int) (d < width ? d : d < width + height ? width - 3 : d < 2 * width + height ? 2 * width + height - d : 1), y = (int) (d < width ? 1 : d < width + height ? d - width : d < 2 * width + height ? height - 3 : L - d); g.fill(x, y, x + 2, y + 2, i % 7 == 0 ? luz : 0xFF3C3F47); }
        for (int i = 0; i < 2; i++) { Component n = tr(i == 0 ? "hoja.ordenes" : "hoja.criatura"); int x = i == 0 ? 20 : 20 + font.width(tr("hoja.ordenes")) + 18; g.drawString(font, n, x, 16, i == hoja ? blanco : gris, false); if (i == hoja) for (int k = 0; k < font.width(n); k += 3) g.fill(x + k, 27 + (Mth.sin(t * .2F + k) > .6F ? 1 : 0), x + k + 2, 29 + (Mth.sin(t * .2F + k) > .6F ? 1 : 0), luz); }
        int y = arriba(), h = alto();
        if (hoja == 0) for (int i = 0; i < 3; i++) for (int k = 0; k < 2; k++) { boolean on = fila == i && col == k; String v = k == 0 ? "si." + Orden.id(Orden.Si.values()[si[i]]) : "haz." + Orden.id(Orden.Haz.values()[haz[i]]); int yy = y + (i * 2 + k) * h, x = 20 + k * 14; linea(g, on, x, yy, h, luz, t); g.drawString(font, tr(k == 0 ? "si" : "haz"), x + 8, yy + 4, gris, false); g.drawString(font, tr(v), x + 34, yy + 4, on ? blanco : 0xFFC4C8D4, false); if (k == 1 && haz[i] > 1) g.drawString(font, "" + Orden.Haz.values()[haz[i]].cuesta, x + 40 + font.width(tr(v)), yy + 4, luz, false); }
        else {
            for (int i = 0; i < 6; i++) { boolean on = fila == i; linea(g, on, 20, y + i * h, h, luz, t); g.drawString(font, tr("zona." + ZONAS[i]), 28, y + i * h + 4, gris, false); g.drawString(font, c.parte(i).equals("-") ? tr("nada") : Component.translatable("codecinis.formas.parte." + c.parte(i)), 124, y + i * h + 4, on ? blanco : 0xFFC4C8D4, false); }
            int pu = c.puntos(); for (int i = 0; i < Math.max(Cuerpo6.TOPE, pu); i++) g.fill(20 + i * 7, height - 44, 25 + i * 7, height - 39, i < pu ? i < Cuerpo6.TOPE ? luz : 0xFFE8323C : 0xFF33363E); g.drawString(font, Component.translatable("codecinis.formas.azogue.puntos", pu, Cuerpo6.TOPE), 20 + Math.max(Cuerpo6.TOPE, pu) * 7 + 6, height - 45, pu > Cuerpo6.TOPE ? 0xFFE8323C : gris, false);
            g.drawString(font, Component.translatable("codecinis.formas.azogue.numeros", c.vida(), c.dano()), 20, height - 34, gris, false);
            g.pose().pushPose(); g.pose().translate(width * .77F, height * .74F, 200); float e = Math.min(height * .30F, width * .15F); g.pose().scale(e, e, e); g.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees(8)); g.pose().mulPose(com.mojang.math.Axis.YP.rotation(t * .025F)); g.pose().translate(0, -1.5F, 0); NubeViva.Aire w = new NubeViva.Aire(); w.edad = t; w.a = w.b = luz & 0xFFFFFF; w.repta = .6F; g.flush(); Quimera.dibuja(g.pose(), new Quimera.Receta(c.torso(), c.cabeza(), c.bd(), c.bi(), c.patas(), c.espalda()), w, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, t, 0, 0, 1); g.pose().popPose();
        }
        g.drawString(font, ta < 50 && !aviso.isEmpty() ? tr(aviso) : tr("ayuda"), 20, height - 20, ta < 50 && !aviso.isEmpty() ? luz : gris, false);
    }
    private static void linea(GuiGraphics g, boolean on, int x, int y, int h, int luz, float t) { if (!on) { g.fill(x, y + 4, x + 2, y + 12, 0xFF3C3F47); return; } g.fill(x, y + 1, x + 190, y + h - 5, 0x40FFFFFF & 0x30FFFFFF); for (int i = 0; i < 6; i++) { int d = Mth.sin(t * .3F + i) > .5F ? 1 : 0; g.fill(x + d, y + 1 + i * 2, x + 2 + d, y + 3 + i * 2, luz); } }
}
