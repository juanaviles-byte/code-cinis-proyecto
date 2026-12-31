package com.codecinis.metal.client;

import com.codecinis.client.ArcaneBridge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** El mazo abierto se maneja con el mando sin pausar: izquierda y derecha eligen, un boton llama y otro transforma. No dibuja nada: las cartas estan en el brazo. */
public final class PantallaMazo extends Screen implements ArcaneBridge.RoleScreen {
    PantallaMazo() { super(Component.translatable("codecinis.formas.almacen.abre")); }
    @Override protected void init() { com.codecinis.client.BookScreen.enfoca(this); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void render(GuiGraphics g, int x, int y, float t) { VistaCartas.rotuloEn(g, width, height); }
    @Override public void tick() { if (!VistaCartas.abierto()) minecraft.setScreen(null); }
    @Override public void removed() { if (VistaCartas.abierto()) VistaCartas.alterna(); }
    @Override public void pressRole(String papel) { switch (papel) { case "izquierda", "abajo" -> VistaCartas.mueve(-1); case "derecha", "arriba" -> VistaCartas.mueve(1); case "aceptar" -> VistaCartas.elige("invoca"); case "accion", "secundaria", "principal" -> VistaCartas.elige("cuerpo"); case "volver", "abrir" -> onClose(); default -> { } } }
    @Override public boolean keyPressed(int k, int c, int e) { String p = switch (k) { case 263, 65 -> "izquierda"; case 262, 68 -> "derecha"; case 257, 335, 69 -> "aceptar"; case 82, 77 -> "accion"; case 256 -> "volver"; default -> null; }; if (p == null) return super.keyPressed(k, c, e); pressRole(p); return true; }
    @Override public boolean mouseScrolled(double x, double y, double d) { VistaCartas.mueve(d < 0 ? 1 : -1); return true; }
    @Override public boolean mouseClicked(double x, double y, int b) { VistaCartas.elige(b == 0 ? "invoca" : "cuerpo"); return true; }
}
