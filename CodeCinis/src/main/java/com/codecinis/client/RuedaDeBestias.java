package com.codecinis.client;

import com.codecinis.maestro.Maestro.Accion;
import com.codecinis.maestro.RedMaestro;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * La rueda de bestias, con cuatro órdenes. Se maneja igual que la de marcapáginas: no pausa, se apunta con el stick o la cruceta
 * y se confirma; nada se elige al soltar. Nunca tapa el centro. Hoy la usan los esbirros; las bestias pueden sumarse aquí.
 */
public final class RuedaDeBestias extends Screen implements ArcaneBridge.RoleScreen {
    private static final Accion[] ORDENES = {Accion.SIGUEME, Accion.CUIDA, Accion.VUELVE, Accion.BUSCA};
    private static final String[] CLAVES = {"sigueme", "cuida", "vuelve", "busca"};
    /** Arriba, derecha, abajo, izquierda. */
    private static final int[][] LADO = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
    private static final int LEJOS_X = 74, LEJOS_Y = 46, FONDO = 0xE0241F1B, ELEGIDO = 0xF01C6F6A, TINTA = 0xFFF4DC;
    /** Se recuerda la última mientras dure el juego. */
    private static int elegida;

    public RuedaDeBestias() { super(Component.translatable("codecinis.maestro.rueda")); }

    @Override protected void init() { ArcaneBridge.focus(this); }

    @Override public void render(GuiGraphics g, int x, int y, float parcial) {
        float crece = ClientPrefs.television() ? ClientPrefs.TV_LINE_SCALE : 1;
        g.pose().pushPose();
        // Los avisos del juego salen sobre la barra de objetos, a 68 de abajo: la rueda sube lo justo para no quedar debajo.
        g.pose().translate(width / 2F, Math.min(height / 2F, height - 68 - 16 - (LEJOS_Y + 10) * crece), 0);
        g.pose().scale(crece, crece, 1);
        for (int i = 0; i < ORDENES.length; i++) {
            Component c = Component.translatable("codecinis.maestro.rueda." + CLAVES[i]);
            int medio = Math.max(26, font.width(c) / 2 + 8), cx = LADO[i][0] * LEJOS_X, cy = LADO[i][1] * LEJOS_Y;
            g.fill(cx - medio, cy - 10, cx + medio, cy + 10, i == elegida ? ELEGIDO : FONDO);
            g.drawString(font, c, cx - font.width(c) / 2, cy - 4, TINTA, false);
        }
        g.pose().popPose();
    }

    private void apunta(double x, double y) {
        double mejor = .5;
        for (int i = 0; i < LADO.length; i++) {
            double va = LADO[i][0] * x + LADO[i][1] * y;
            if (va > mejor) {
                mejor = va;
                elegida = i;
            }
        }
    }

    private void confirma() {
        RedMaestro.pide(ORDENES[elegida]);
        onClose();
    }

    @Override public void pressRole(String papel) {
        switch (papel) {
            case "arriba" -> apunta(0, -1);
            case "derecha" -> apunta(1, 0);
            case "abajo" -> apunta(0, 1);
            case "izquierda" -> apunta(-1, 0);
            case "aceptar" -> confirma();
            case "volver", "abrir" -> onClose();
            default -> { }
        }
    }

    @Override public boolean keyPressed(int tecla, int codigo, int extra) {
        if (com.codecinis.client.story.StoryClient.BEASTS.matches(tecla, codigo)) {
            onClose();
            return true;
        }
        String papel = switch (tecla) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> "izquierda";
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> "derecha";
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> "arriba";
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> "abajo";
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE -> "aceptar";
            default -> null;
        };
        if (papel == null) return super.keyPressed(tecla, codigo, extra);
        pressRole(papel);
        return true;
    }

    @Override public void mouseMoved(double mx, double my) {
        double x = mx - width / 2.0, y = my - height / 2.0, d = Mth.length(x, y);
        if (d > 12) apunta(x / d, y / d);
    }

    @Override public boolean mouseClicked(double x, double y, int boton) {
        if (boton == 0) confirma(); else onClose();
        return true;
    }

    @Override public boolean isPauseScreen() { return false; }
}
