package com.codecinis.client.vacio;

import com.codecinis.client.*;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import org.lwjgl.glfw.GLFW;

/**
 * Una visita o una Vislumbre: un dibujo quieto, lo que se lee debajo y lo que se puede contestar. No decide nada: muestra lo que mando el
 * servidor y devuelve que se eligio. El dibujo se carga al abrir y se suelta al cerrar. Con el juego en pausa cuando se juega solo; entre
 * dos no hay pausa, y si algo toca a quien lee, se cierra sin perder nada.
 */
final class PantallaVacio extends Screen implements ArcaneBridge.RoleScreen {
    static final int W = 192, H = 108, MIRAR = 0, ESCUCHAR = 1, CERRAR = 2; private static final int[] COLOR = {0xB4ACA0, 0xEDE6D8, 0xFFFFFF, 0xDC9A5C, 0x8C8690};
    private CompoundTag t; private final List<Component> pasos = new ArrayList<>(), ops = new ArrayList<>(); private final List<Integer> tipos = new ArrayList<>(); private int paso, edad, enPaso, cual, vez, eligio; private float letras, abre, antes; private boolean mantiene, sello, contesto, mando; private ResourceLocation dibujo; private String dib = ""; private List<FormattedCharSequence> lineas = List.of(); private int largo, enAncho = -1;

    PantallaVacio(CompoundTag t) { super(Component.empty()); llega(t); }
    void llega(CompoundTag n) {
        t = n; pasos.clear(); ops.clear(); tipos.clear(); for (Tag x : n.getList("pasos", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) x; pasos.add(texto(q.getString("c"))); tipos.add(q.getInt("t")); } for (Tag x : n.getList("ops", Tag.TAG_STRING)) ops.add(texto(x.getAsString()));
        // La que Cuenta: del uno al nueve, y falta el que dice los cientos de pasos.
        if (n.contains("n")) { StringBuilder b = new StringBuilder(); String[] s = Component.translatable("codecinis.vacio.numeros.lista").getString().split("\\|"); for (int i = 1; i <= 9; i++) if (i != n.getInt("n")) b.append(b.length() == 0 ? "" : " ").append(s[i - 1]).append('.'); pasos.add(Component.literal(b.toString())); tipos.add(1); }
        paso = 0; enPaso = 0; letras = 0; cual = 0; vez = n.getInt("vez"); eligio = n.getInt("eligio"); contesto = false; enAncho = -1; boolean otro = !n.getString("dib").equals(dib); if (otro) { suelta(); dib = n.getString("dib"); dibujo = ResourceLocation.fromNamespaceAndPath("codecinis", "textures/vacio/" + dib + ".png"); edad = 0; } sello = n.getBoolean("sello"); abre = antes = 0; mantiene = false; mide();
        if (eligio == ESCUCHAR + 1 && !n.getBoolean("suave")) Escenas.suena(dib);
    }
    private static Component texto(String s) { Component c = Component.Serializer.fromJson(s); return c == null ? Component.empty() : c; }
    private void mide() { largo = pasos.isEmpty() ? 0 : pasos.get(paso).getString().replaceAll("§.", "").length(); enAncho = -1; }
    private void suelta() { if (dibujo != null) Minecraft.getInstance().getTextureManager().release(dibujo); }
    static void toca(SoundEvent s, float v, float tono) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, tono, v)); }

    @Override protected void init() { BookScreen.enfoca(this); mando = ArcaneBridge.controllerLive(); enAncho = -1; }
    /** Al abrir, el mundo pierde sus sonidos de a uno, y despues se detiene. */
    @Override public boolean isPauseScreen() { return edad > 52; }
    @Override public void removed() { suelta(); Escenas.calla(); if (!contesto) { CompoundTag q = new CompoundTag(); q.putString("hace", "deja"); q.putInt("vez", vez); if (minecraft != null && minecraft.getConnection() != null) Hilo.pide("vacio", q); } }
    void cierra() { contesto = true; Minecraft.getInstance().setScreen(null); }

    @Override public void tick() {
        edad++; if (!sello) enPaso++; if (edad % 20 == 0) mando = ArcaneBridge.controllerLive(); var s = Minecraft.getInstance().getSoundManager(); if (edad == 2) { s.stop(null, SoundSource.NEUTRAL); s.stop(null, SoundSource.AMBIENT); s.stop(null, SoundSource.RECORDS); } if (edad == 24) { s.stop(null, SoundSource.WEATHER); s.stop(null, SoundSource.MUSIC); } if (edad == 44) { s.stop(null, SoundSource.PLAYERS); s.stop(null, SoundSource.BLOCKS); s.stop(null, SoundSource.HOSTILE); }
        antes = abre; if (sello) { abre = Mth.clamp(abre + (mantiene ? 1 / 30F : -.08F), 0, 1); if (abre >= 1) { sello = false; enPaso = 0; } } else letras += 1.6F; if (!sello) Escenas.pasa(edad);
        if (minecraft.player != null && minecraft.player.hurtTime > 0 && !minecraft.hasSingleplayerServer()) onClose();
    }
    /** En que momento del silencio va: lo que ya se fue no vuelve a sonar hasta cerrar. */
    static boolean calla(SoundSource s) { return Minecraft.getInstance().screen instanceof PantallaVacio p && switch (s) { case NEUTRAL, AMBIENT, RECORDS -> true; case WEATHER, MUSIC -> p.edad > 24; case PLAYERS, BLOCKS, HOSTILE -> p.edad > 44; default -> false; }; }

    private boolean entero() { return letras >= largo; }
    private boolean eligiendo() { return !sello && paso == pasos.size() - 1 && entero() && !ops.isEmpty(); }
    private void sigue() {
        if (sello || contesto) return; if (!entero()) { letras = 9999; return; } if (paso < pasos.size() - 1) { paso++; enPaso = 0; letras = 0; mide(); return; } if (ops.isEmpty()) { onClose(); return; } if (enPaso < 8) return; responde(cual);
    }
    private void responde(int i) { contesto = true; CompoundTag q = new CompoundTag(); q.putString("hace", "responde"); q.putInt("vez", vez); q.putInt("op", i); Hilo.pide("vacio", q); }
    /** Volver: en una Vislumbre es cerrarla, que siempre es una buena respuesta. En una visita, irse sin contestar. */
    private void vuelve() { if (contesto) { onClose(); return; } if (!sello && t.getInt("voz") > 0 && !ops.isEmpty()) { if (!contesto) responde(CERRAR); } else onClose(); }
    @Override public void onClose() { minecraft.setScreen(null); }

    // ------------------------------------------------------------------ dibujar

    @Override public void render(GuiGraphics g, int mx, int my, float parcial) {
        float t0 = Mth.clamp((edad + parcial) / 12, 0, 1); g.fill(0, 0, width, height, (int) (t0 * 0xF4) << 24 | 0x07070B); int f = Math.max(1, Math.min((width - 40) / W, (int) (height * .62F) / H)), w = W * f, h = H * f, x = (width - w) / 2, y = Math.max(6, (int) (height * .035F) + 4); RenderDe.color(t0);
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(f, f, 1); if (sello) pegada(g, Mth.lerp(parcial, antes, abre)); else { g.blit(dibujo, 0, 0, 0, 0, W, H, W, H); RenderDe.color(1); boolean quieto = t.getBoolean("suave"); g.drawManaged(() -> Escenas.mueve(g, dib, quieto ? 40 : edad + parcial, eligio, t)); marco(g); } g.pose().popPose(); RenderDe.color(1);
        int yy = y + h + 9, ancho = Math.min(width - 48, 400); if (sello) { centro(g, Component.translatable("codecinis.vacio.manten", boton()), yy + 8, 0x8C8690, 1); return; } if (pasos.isEmpty()) return;
        boolean lista = t.getBoolean("lista") && eligiendo(); int alto = height - yy - (ops.isEmpty() || lista ? 18 : 34); float e = ClientPrefs.television() ? 1.25F : 1; if (enAncho != ancho) { lineas = font.split(pasos.get(paso), (int) (ancho / e)); while (e > .8F && lineas.size() * 10 * e > alto) { e -= .05F; lineas = font.split(pasos.get(paso), (int) (ancho / e)); } if (!lista) enAncho = ancho; escala = e; }
        if (lista) { lista(g, yy, width / 2, Math.max(3, (height - yy - 16) / 12)); return; } int tipo = tipos.get(paso), quedan = (int) letras; float ty = yy; for (FormattedCharSequence l : lineas) { int n = largoDe(l); if (quedan <= 0) break; g.pose().pushPose(); g.pose().translate(width / 2F, ty, 0); g.pose().scale(escala, escala, 1); int cabe = quedan; int[] van = {0}; FormattedCharSequence corta = quedan >= n ? l : s -> l.accept((i, estilo, c) -> van[0]++ >= cabe || s.accept(i, estilo, c)); g.drawString(font, corta, -font.width(l) / 2, 0, 0xFF000000 | COLOR[tipo], false); g.pose().popPose(); quedan -= n; ty += 10 * escala; }
        if (eligiendo()) tres(g, height - 25); else if (entero() && (edad / 12 & 1) == 0) centro(g, Component.literal(paso < pasos.size() - 1 || !ops.isEmpty() ? "▼" : boton()), height - 14, 0x6A6670, 1);
    }
    private float escala = 1;
    private static int largoDe(FormattedCharSequence l) { int[] n = {0}; l.accept((i, s, c) -> { n[0]++; return true; }); return n[0]; }
    private String boton() { return mando ? "✕" : "R"; }
    private void centro(GuiGraphics g, Component c, int y, int color, float e) { g.pose().pushPose(); g.pose().translate(width / 2F, y, 0); g.pose().scale(e, e, 1); g.drawString(font, c, -font.width(c) / 2, 0, 0xFF000000 | color, false); g.pose().popPose(); }
    private void tres(GuiGraphics g, int y) {
        int n = ops.size(), cada = Math.min(150, (width - 30) / n), x0 = width / 2 - cada * n / 2; for (int i = 0; i < n; i++) { Component c = ops.get(i); int w = font.width(c), x = x0 + i * cada + cada / 2; float e = Math.min(1, (cada - 8F) / w); boolean aqui = i == cual; if (aqui) { g.fill(x - (int) (w * e / 2) - 6, y - 4, x + (int) (w * e / 2) + 6, y + 12, 0x30B8AE9E); g.fill(x - (int) (w * e / 2) - 6, y + 11, x + (int) (w * e / 2) + 6, y + 12, 0xFFB8AE9E); } g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(e, e, 1); g.drawString(font, c, -w / 2, 0, aqui ? 0xFFF4EAD0 : 0xFF8C8690, false); g.pose().popPose(); }
    }
    private void lista(GuiGraphics g, int y, int x, int caben) { int n = ops.size(), d = Mth.clamp(cual - caben / 2, 0, Math.max(0, n - caben)); for (int i = d; i < Math.min(n, d + caben); i++) { Component c = ops.get(i); String s = font.plainSubstrByWidth(c.getString(), width - 60); int w = font.width(s), yy = y + (i - d) * 12; if (i == cual) g.fill(x - w / 2 - 6, yy - 2, x + w / 2 + 6, yy + 10, 0x30B8AE9E); g.drawString(font, s, x - w / 2, yy, i == cual ? 0xFFF4EAD0 : i == n - 1 ? 0xFF6A6670 : 0xFF9C948A, false); } if (d > 0) g.drawString(font, "▲", x + 190, y, 0xFF6A6670, false); if (d + caben < n) g.drawString(font, "▼", x + 190, y + (caben - 1) * 12, 0xFF6A6670, false); }

    /** El borde de papel. En las que saben de un cofre, mas oscuro del lado donde esta. */
    private void marco(GuiGraphics g) {
        boolean sabe = t.contains("x"); float a = sabe ? PaginaVacio.haciaDonde(t.getInt("x"), t.getInt("z")) : 0; int u = 4; g.drawManaged(() -> { for (int i = 0; i < W / u; i++) for (int j = 0; j < H / u; j++) { int b = Math.min(Math.min(i, W / u - 1 - i), Math.min(j, H / u - 1 - j)); if (b > (sabe ? 2 : 0)) continue; int gasto = (i * 7 + j * 13 + i * j) % 5; if (b == 0) g.fill(i * u, j * u, i * u + u, j * u + u, 0xFF000000 | (gasto == 0 ? 0x9C9282 : gasto < 3 ? 0xA89E8E : 0xB0A696)); if (sabe) { double dx = (i + .5) * u - W / 2.0, dy = (j + .5) * u - H / 2.0, q = Math.cos(Math.atan2(dx, -dy) - a); double o = Math.max(0, q - .6) * (b == 0 ? 2.4 : b == 1 ? 1.6 : .8); if (o > .02) g.fill(i * u, j * u, i * u + u, j * u + u, (int) (Math.min(.95, o) * 255) << 24 | 0x08070A); } } });
    }
    /** La hoja de encima se suelta de a pixeles, desde una esquina, y caen con su peso. */
    private void pegada(GuiGraphics g, float k) {
        int u = 6; RenderDe.color(.12F + .88F * k * k); g.blit(dibujo, 0, 0, 0, 0, W, H, W, H); RenderDe.color(1); g.drawManaged(() -> { for (int i = 0; i < W / u; i++) for (int j = 0; j < H / u; j++) { int r = (i * 73 + j * 151 + i * j * 7) % 17; float cuando = (i / (float) (W / u) * .5F + (H / u - j) / (float) (H / u) * .35F + r / 17F * .15F) * .86F, pasa = (k - cuando) * 9; int c = r < 3 ? 0xFFC0B49C : r < 9 ? 0xFFCDC1A9 : 0xFFD4C8B0; if (j == 0 || i == 0) c = 0xFFE2D8C2; if (i == W / u - 1 || j == H / u - 1) c = 0xFFA89A80; if (pasa <= 0) { g.fill(i * u, j * u, i * u + u, j * u + u, c); if (r == 4 && i % 5 != 0) g.fill(i * u + 1, j * u + 2, i * u + 5, j * u + 3, 0xFFB4A88E); } else if (pasa < 1) { float x = i * u + (r - 8) * pasa * .9F, y = j * u - 5 * pasa + 46 * pasa * pasa; int z = (int) (u * (1 - pasa * .5F)); if (y < H) g.fill((int) x, (int) y, (int) x + z, (int) y + z, c); } } });
        // Los bordes por donde esta pegada.
        if (k < .05F) for (int i = 0; i < 6; i++) { g.fill(W - 9, 10 + i * 16, W - 4, 16 + i * 16, 0xFF8E8068); g.fill(4, 10 + i * 16, 9, 16 + i * 16, 0xFF8E8068); }
    }
    /** El color de todo lo que sigue, para aparecer de a poco. */
    private static final class RenderDe { static void color(float k) { com.mojang.blaze3d.systems.RenderSystem.enableBlend(); com.mojang.blaze3d.systems.RenderSystem.setShaderColor(k, k, k, 1); } }

    // ------------------------------------------------------------------ botones

    @Override public void pressRole(String papel) {
        switch (papel) {
            case "aceptar", "principal" -> { if (sello) mantiene = true; else sigue(); }
            case "izquierda", "arriba" -> mueve(-1); case "derecha", "abajo" -> mueve(1);
            case "volver", "abrir" -> vuelve(); default -> { }
        }
    }
    @Override public void releaseRole(String papel) { if (papel.equals("aceptar") || papel.equals("principal")) mantiene = false; }
    @Override public void resetRoles() { if (mando) mantiene = false; }
    private void mueve(int n) { if (eligiendo()) cual = Math.floorMod(cual + n, ops.size()); }
    private static String papel(int k) { return switch (k) { case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> "izquierda"; case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> "derecha"; case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> "arriba"; case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> "abajo"; case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_R -> "aceptar"; case GLFW.GLFW_KEY_ESCAPE -> "volver"; default -> null; }; }
    @Override public boolean keyPressed(int k, int c, int extra) { String p = papel(k); if (p == null) return super.keyPressed(k, c, extra); pressRole(p); return true; }
    @Override public boolean keyReleased(int k, int c, int extra) { String p = papel(k); if (p != null) releaseRole(p); return super.keyReleased(k, c, extra); }
    @Override public boolean mouseClicked(double x, double y, int b) {
        if (b != 0) { vuelve(); return true; } if (sello) { mantiene = true; return true; } if (eligiendo() && !t.getBoolean("lista")) { int n = ops.size(), cada = Math.min(150, (width - 30) / n), i = (int) Math.floor((x - (width / 2.0 - cada * n / 2.0)) / cada); if (y > height - 36 && i >= 0 && i < n) { cual = i; sigue(); } return true; } sigue(); return true; }
    @Override public boolean mouseReleased(double x, double y, int b) { mantiene = false; return super.mouseReleased(x, y, b); }
    @Override public boolean mouseScrolled(double x, double y, double d) { mueve(d > 0 ? -1 : 1); return true; }
}
