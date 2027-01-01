package com.codecinis.client.libros;

import com.codecinis.client.*;
import com.codecinis.core.libros.Libros;
import com.codecinis.core.libros.Libros.Libro;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.*;
import org.lwjgl.glfw.GLFW;

/** Una hoja suelta sobre el mundo, con letra que se lee de lejos. Se pasa con el mando, el teclado o el raton. Al final, lo que Code Cinis anoto al margen. */
final class PantallaLibro extends Screen implements ArcaneBridge.RoleScreen {
    private static final int TINTA = 0x3A2418, GRIS = 0x8A7250, BRASA = 0xB5480F; private static final int[] PAPEL = {0xE9DCBE, 0xF0E8D2, 0xDFCDA6, 0xE4D2B2}, ORLA = {0xB79F72, 0xC9BB9A, 0x8C6B3C, 0x7C4A38};
    private record Linea(FormattedCharSequence t, int color, boolean centro) { }
    private final Libro l; private final List<Integer> partes; private final boolean delCuaderno; private final List<List<Linea>> hojas = new ArrayList<>(); private int hoja, x, y, w, h, clase; private float e; private boolean mando;

    PantallaLibro(Libro l, List<Integer> partes, boolean delCuaderno) { super(Component.translatable(l.clave() + ".titulo")); this.l = l; this.partes = partes; this.delCuaderno = delCuaderno; clase = Math.max(0, Libros.CLASES.indexOf(l.clase())); }
    @Override protected void init() {
        BookScreen.enfoca(this); mando = ArcaneBridge.controllerLive(); e = ClientPrefs.television() ? 1.25F : 1; w = Math.min(width - 24, 264); h = Math.min(height - 40, 214); x = (width - w) / 2; y = (height - h) / 2 - 6; compagina(); hoja = Math.min(hoja, hojas.size() - 1);
        if (hojas.isEmpty()) onClose(); else toca(1);
    }
    /** Reparte lo escrito en hojas. Un parrafo se corta solo si no cabe entero en una hoja nueva. */
    private void compagina() {
        hojas.clear(); int ancho = (int) ((w - 36) / e), caben = Math.max(5, (int) ((h - 34) / (10 * e))); List<Linea> va = new ArrayList<>();
        linea(va, title.copy().withStyle(ChatFormatting.BOLD), BRASA, true, ancho);
        for (int k = 0; k < partes.size(); k++) {
            int p = partes.get(k); if (k > 0) { cierra(va); va = new ArrayList<>(); } if (l.partes() > 1) linea(va, Component.translatable("codecinis.libro.parte_n", p + 1, Component.translatable(l.clave() + ".parte." + (p + 1))), GRIS, true, ancho); linea(va, Component.translatable(l.autor(p)), GRIS, true, ancho); hueco(va);
            for (String s : Component.translatable(l.texto(p)).getString().split("\n\n")) va = parrafo(va, Component.literal(s), TINTA, ancho, caben);
        }
        Component m = Component.translatable(l.clave() + ".margen").withStyle(ChatFormatting.ITALIC); va = parrafo(va, m, BRASA, ancho, caben);
        for (int n : l.choca()) if (PaginaLibros.leidos.algo(Libros.de(n))) { va = parrafo(va, Component.translatable("codecinis.libro.choca_con", PaginaLibros.titulo(Libros.de(n))).withStyle(ChatFormatting.ITALIC), BRASA, ancho, caben); break; }
        cierra(va);
    }
    private void linea(List<Linea> va, Component c, int color, boolean centro, int ancho) { for (FormattedCharSequence s : font.split(c, ancho)) va.add(new Linea(s, color, centro)); }
    private static void hueco(List<Linea> va) { if (!va.isEmpty()) va.add(new Linea(FormattedCharSequence.EMPTY, 0, false)); }
    private void cierra(List<Linea> va) { while (!va.isEmpty() && va.get(va.size() - 1).t == FormattedCharSequence.EMPTY) va.remove(va.size() - 1); if (!va.isEmpty()) hojas.add(va); }
    private List<Linea> parrafo(List<Linea> va, Component c, int color, int ancho, int caben) {
        List<FormattedCharSequence> q = font.split(c, ancho); if (va.size() + q.size() > caben && q.size() <= caben && va.size() > caben / 2) { cierra(va); va = new ArrayList<>(); }
        for (FormattedCharSequence s : q) { if (va.size() >= caben) { cierra(va); va = new ArrayList<>(); } va.add(new Linea(s, color, false)); } if (va.size() < caben) hueco(va); return va;
    }
    private void toca(float tono) { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, tono)); }
    private void pasa(int n) { int v = hoja + n; if (v < 0) return; if (v >= hojas.size()) { if (n > 0) onClose(); return; } hoja = v; toca(.95F + hoja % 3 * .05F); }
    @Override public void onClose() { if (delCuaderno) BookScreen.capitulo("libros", ""); else minecraft.setScreen(null); }
    @Override public void tick() { if (minecraft.player != null && minecraft.player.hurtTime > 0) minecraft.setScreen(null); }

    @Override public void render(GuiGraphics g, int mx, int my, float parcial) {
        renderBackground(g); papel(g); float yy = y + 14; if (hoja >= hojas.size()) return;
        for (Linea n : hojas.get(hoja)) { g.pose().pushPose(); g.pose().translate(n.centro ? x + w / 2F : x + 18, yy, 0); g.pose().scale(e, e, 1); g.drawString(font, n.t, n.centro ? -font.width(n.t) / 2 : 0, 0, n.color, false); g.pose().popPose(); yy += 10 * e; }
        if (hojas.size() > 1) { String c = hoja + 1 + " / " + hojas.size(); g.drawString(font, c, x + w / 2 - font.width(c) / 2, y + h - (clase >= 2 ? 18 : 14), GRIS, false); } // en tratados y tomos, sobre la linea del marco y no encima
        boolean fin = hoja == hojas.size() - 1; Component a = Component.literal(mando ? "✕ " : "R ").append(Component.translatable(fin ? "codecinis.libro.cierra" : "codecinis.libro.pasa")); g.drawString(font, a, width / 2 - font.width(a) / 2, y + h + 7, 0xE8DCC0, true);
    }
    /** El papel: planito y cuadrado, con el borde gastado de a pixeles. */
    private void papel(GuiGraphics g) {
        int u = 3, o = 0xFF000000 | ORLA[clase], p = 0xFF000000 | PAPEL[clase]; g.fill(x + 3, y + 4, x + w + 3, y + h + 4, 0x50000000); g.fill(x, y, x + w, y + h, p);
        for (int i = 0; i * u < w; i++) { if ((i * 7 + clase * 3) % 11 < 4) g.fill(x + i * u, y, x + i * u + u, y + u, o); if ((i * 5 + clase) % 9 < 4) g.fill(x + i * u, y + h - u, x + i * u + u, y + h, o); } for (int j = 0; j * u < h; j++) { if ((j * 5 + clase) % 7 < 3) g.fill(x, y + j * u, x + u, y + j * u + u, o); if ((j * 3 + clase * 5) % 8 < 3) g.fill(x + w - u, y + j * u, x + w, y + j * u + u, o); }
        if (clase == 0) for (int j = 0; y + 20 + j * 24 < y + h - 12; j++) g.fill(x + 8, y + 18 + j * 24, x + 11, y + 21 + j * 24, 0xFF6E5A3C); if (clase == 1) { g.fill(x + w - 30, y + h - 27, x + w - 15, y + h - 12, 0xFF9C3626); g.fill(x + w - 27, y + h - 24, x + w - 18, y + h - 15, 0xFFB84A34); } if (clase >= 2) { g.fill(x + 6, y + 6, x + w - 6, y + 7, o); g.fill(x + 6, y + h - 7, x + w - 6, y + h - 6, o); g.fill(x + 6, y + 6, x + 7, y + h - 6, o); g.fill(x + w - 7, y + 6, x + w - 6, y + h - 6, o); }
    }

    @Override public void pressRole(String p) { switch (p) { case "aceptar", "principal", "derecha", "abajo" -> pasa(1); case "izquierda", "arriba" -> pasa(-1); case "volver", "abrir" -> onClose(); default -> { } } }
    @Override public boolean keyPressed(int k, int c, int extra) { switch (k) { case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_R -> pasa(1); case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> pasa(-1); case GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_E -> onClose(); default -> { return super.keyPressed(k, c, extra); } } return true; }
    @Override public boolean mouseClicked(double a, double b, int n) { if (n != 0) onClose(); else pasa(a < x + w / 3.0 ? -1 : 1); return true; }
    @Override public boolean mouseScrolled(double a, double b, double d) { if (d > 0) pasa(-1); else if (hoja < hojas.size() - 1) pasa(1); return true; }
    @Override public boolean isPauseScreen() { return true; }
}
