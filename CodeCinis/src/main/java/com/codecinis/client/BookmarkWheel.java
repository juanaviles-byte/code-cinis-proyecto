package com.codecinis.client;

import com.codecinis.client.claro.Botones;
import com.codecinis.client.claro.Claro;
import com.codecinis.client.libro.Library;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.magic.Spells;
import com.codecinis.net.BookState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * La rueda de marcapáginas. No pausa. Se apunta y se confirma: nada se elige al soltar. Cada par se ve como un libro chico
 * abierto: a la izquierda el conjuro que se lanza, con su nombre debajo; a la derecha, a media luz, el que le ayuda. Abajo, lo
 * que hace el elegido y lo que le falta. Crece con el texto «Televisor» y nunca tapa el centro de la pantalla.
 *
 * <p>Se abre en plena pelea y el juego no se detiene, así que dibuja liviano: el papel y las páginas se buscan al abrir, y
 * todos los libros chicos van en una sola orden a la gráfica.
 */
public final class BookmarkWheel extends Screen implements ArcaneBridge.RoleScreen {
    /** Medidas en píxeles del dibujo, antes de agrandar: cada punto del dibujo de un conjuro ocupa dos. */
    private static final int DOT = 2;
    private static final int GLYPH = 12;
    private static final int PAGE_W = GLYPH * DOT + 6;
    private static final int PAGE_H = GLYPH * DOT + 8;
    /** Lo más cerca del centro que llega una página: ahí se mira al enemigo. */
    private static final int CLEAR = 46;
    private static final int INK = 0xFF3A2418;
    private static final int EMBER = 0xFFD9651E;
    private static final int SHADOW = 0x70000000;

    /** Lo que se dibuja de una página: se busca al abrir la rueda y se guarda, en vez de buscarlo en cada cuadro. */
    private static final class Slot {
        int index = CodeCinisPlayerData.NO_PAGE;
        boolean torn;
        String spell = "";
        int aspect;
        int rhythm = 1;
        /** El cuadro del dibujo que está guardado en {@link #dots}. */
        int frame = -1;
        int[] dots;
    }

    private final int[] pairs = ClientBook.state().usablePairs();
    private final Slot[] slots = new Slot[pairs.length * 2];
    /** El estado del libro y el libro con que se llenaron los {@link #slots}. */
    private BookState seen;
    private String book = "";
    private int paper;
    private int chosen;
    private int ticks;
    /** Lo que le falta al elegido, de qué página y hasta cuándo vale. */
    private String missing;
    private int missingFor = -1;
    private int missingAt;

    public BookmarkWheel() {
        super(Component.translatable("codecinis.wheel.title"));
        for (int i = 0; i < slots.length; i++) {
            slots[i] = new Slot();
        }
        for (int i = 0; i < pairs.length; i++) {
            if (pairs[i] == ClientBook.state().openPair()) {
                chosen = i;
            }
        }
    }

    @Override
    protected void init() {
        ArcaneBridge.focus(this);
    }

    @Override
    public void tick() {
        ticks++;
    }

    /** El primero a la izquierda y los demás en el sentido del reloj. */
    private double angle(int i) {
        return Math.PI + i * 2 * Math.PI / pairs.length;
    }

    /**
     * Mira otra vez el libro solo si algo cambió: lo que el servidor sabe de él o el libro que se lleva. Si no, cada cuadro
     * dibuja con lo que se buscó al abrir.
     */
    private void look() {
        BookState state = ClientBook.state();
        String carried = LiveBook.book();
        if (state == seen && carried.equals(book)) {
            return;
        }
        seen = state;
        book = carried;
        paper = Library.paper(carried);
        for (int i = 0; i < pairs.length; i++) {
            for (int side = 0; side < 2; side++) {
                Slot slot = slots[i * 2 + side];
                slot.index = state.bookmark(pairs[i], side == 1);
                slot.torn = slot.index != CodeCinisPlayerData.NO_PAGE && state.torn().get(slot.index);
                slot.spell = slot.index == CodeCinisPlayerData.NO_PAGE ? "" : Spells.page(slot.index).map(page -> page.id().toString()).orElse("");
                slot.aspect = Library.aspectOf(state.uses(pairs[i], side == 1));
                slot.rhythm = Library.rhythm(slot.spell);
                slot.frame = -1;
                slot.dots = null;
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        look();
        float grow = ClientPrefs.television() ? ClientPrefs.TV_LINE_SCALE : 1;
        // Todos los libros chicos van juntos en una sola orden a la gráfica: son rectángulos de color, sin imagen.
        graphics.drawManaged(() -> {
            for (int i = 0; i < pairs.length; i++) {
                boolean here = i == chosen;
                float size = grow * (here ? 1.15F : 1);
                PoseStack stack = graphics.pose();
                stack.pushPose();
                stack.translate(centerX(i, grow, size), centerY(i, grow, size), 0);
                stack.scale(size, size, 1);
                spread(graphics, i, here);
                stack.popPose();
            }
        });
        graphics.drawManaged(() -> {
            for (int i = 0; i < pairs.length; i++) {
                name(graphics, i, grow);
            }
        });
        if (chosen >= 0 && chosen < pairs.length) {
            explain(graphics, slots[chosen * 2]);
        }
        if (com.codecinis.client.pulso.VistaPulso.tiene()) {
            Component other = Component.translatable("codecinis.pulso.pasa", ArcaneBridge.controllerLive() ? "□" : "M");
            int half = font.width(other) / 2 + 5;
            graphics.fill(width / 2 - half, 10, width / 2 + half, 24, 0xD0180A0E);
            graphics.drawString(font, other, width / 2 - half + 5, 13, 0xF0A8A0, false);
        }
    }

    /** Bajo cada libro chico, el nombre de lo que se lanza con él. */
    private void name(GuiGraphics graphics, int i, float grow) {
        boolean here = i == chosen;
        float size = grow * (here ? 1.15F : 1);
        Component name = ClientBook.pageName(slots[i * 2].index);
        int half = font.width(name) / 2;
        PoseStack stack = graphics.pose();
        stack.pushPose();
        stack.translate(Mth.clamp(centerX(i, grow, size), (half + 4) * grow, width - (half + 4) * grow), centerY(i, grow, size) + (PAGE_H / 2F + 3) * size, 0);
        stack.scale(grow, grow, 1);
        graphics.fill(-half - 3, -1, half + 3, 10, here ? 0xD0100E14 : SHADOW);
        graphics.drawString(font, name, -half, 1, here ? 0xFFF4DC : 0xC8C0B0, false);
        stack.popPose();
    }

    /** Sobre la barra de objetos: qué hace el elegido, si le falta algo y con qué se elige. */
    private void explain(GuiGraphics graphics, Slot slot) {
        if (slot.spell.isEmpty()) {
            return;
        }
        String id = slot.spell.substring(slot.spell.indexOf(':') + 1);
        String does = Claro.hace(id);
        // Se mira cinco veces por segundo, no en cada cuadro.
        if (missingFor != slot.index || ticks >= missingAt) {
            missingFor = slot.index;
            missingAt = ticks + 4;
            missing = Claro.falta(slot.index);
        }
        String accept = "Elegir";
        int keys = Botones.ancho(font, "cruz") + font.width(accept) + 6;
        int wide = Math.max(font.width(does), (missing == null ? 0 : font.width(missing) + 12) + keys) + 12;
        float grow = Math.min(ClientPrefs.television() ? 1.5F : 1, (width - 8F) / wide);
        PoseStack stack = graphics.pose();
        stack.pushPose();
        stack.translate(width / 2F, height - 31 * grow, 0);
        stack.scale(grow, grow, 1);
        graphics.fill(-wide / 2, 0, wide / 2, 29, 0xE8100E14);
        graphics.fill(-wide / 2, 0, wide / 2, 1, EMBER);
        graphics.drawString(font, does, -font.width(does) / 2, 4, 0xFFF4DC, false);
        int x = -(keys + (missing == null ? 0 : font.width(missing) + 12)) / 2;
        if (missing != null) {
            graphics.drawString(font, missing, x, 17, 0xFFB35C, false);
            x += font.width(missing) + 12;
        }
        x += Botones.dibuja(graphics, font, "cruz", x, 15, true) + 4;
        graphics.drawString(font, accept, x, 17, 0xC8C0B0, false);
        stack.popPose();
    }

    /** Cada libro chico queda fuera de un círculo libre en el centro, también cuando crece. */
    private float centerX(int i, float grow, float size) {
        // Un poco más ancha que alta: así los nombres no se tocan. Con «Televisor» se queda dentro de la pantalla.
        float x = width / 2F + (float) Math.cos(angle(i)) * (CLEAR * 1.4F * grow + PAGE_W * size);
        return Mth.clamp(x, PAGE_W * size + 6, width - PAGE_W * size - 6);
    }

    private float centerY(int i, float grow, float size) {
        // Deja lugar abajo para lo que se explica, y arriba para no salirse.
        float y = height / 2F - 6 + (float) Math.sin(angle(i)) * (CLEAR * grow + PAGE_H * size / 2);
        return Mth.clamp(y, PAGE_H * size / 2 + 4, height - (PAGE_H * size / 2 + 13 * grow + 32));
    }

    /** Un libro chico abierto, centrado en el origen: dos páginas, el lomo al medio y el dibujo de cada conjuro. */
    private void spread(GuiGraphics graphics, int i, boolean here) {
        int left = -PAGE_W - 1;
        int top = -PAGE_H / 2;
        graphics.fill(left - 1, top + 2, PAGE_W + 3, top + PAGE_H + 2, SHADOW);
        graphics.fill(left - 1, top - 1, PAGE_W + 2, top + PAGE_H + 1, here ? EMBER : shade(paper, 0.45F));
        page(graphics, slots[i * 2], false, left, top);
        page(graphics, slots[i * 2 + 1], true, 1, top);
        // La de la derecha no se lanza: ayuda. Por eso va a media luz.
        graphics.fill(1, top, PAGE_W + 1, top + PAGE_H, 0x80100E14);
        // El lomo: una sombra angosta entre las dos páginas.
        graphics.fill(-1, top, 1, top + PAGE_H, shade(paper, 0.55F));
        if (!here) {
            graphics.fill(left - 1, top - 1, PAGE_W + 2, top + PAGE_H + 1, 0x58000000);
        }
    }

    private void page(GuiGraphics graphics, Slot slot, boolean right, int x, int y) {
        graphics.fill(x, y, x + PAGE_W, y + PAGE_H, slot.torn ? shade(paper, 0.7F) : paper);
        // El borde de afuera, un poco más oscuro: se lee como el canto de la hoja.
        graphics.fill(right ? x + PAGE_W - 1 : x, y, right ? x + PAGE_W : x + 1, y + PAGE_H, shade(paper, 0.8F));
        graphics.fill(x, y + PAGE_H - 1, x + PAGE_W, y + PAGE_H, shade(paper, 0.8F));
        if (slot.index == CodeCinisPlayerData.NO_PAGE) {
            return;
        }
        if (slot.torn) {
            // Arrancada: queda el papel roto, sin dibujo.
            for (int i = 0; i < PAGE_W - 6; i += 2) {
                graphics.fill(x + 3 + i, y + 6 + (i * 5 / 7) % 9, x + 5 + i, y + 8 + (i * 5 / 7) % 9, shade(paper, 0.5F));
            }
            return;
        }
        // El dibujo se pide de nuevo solo cuando cambia de cuadro, no en cada cuadro de pantalla.
        int frame = ticks / slot.rhythm;
        if (frame != slot.frame) {
            slot.frame = frame;
            slot.dots = Library.flat(book, slot.spell, slot.aspect, frame);
        }
        int[] dots = slot.dots;
        if (dots == null) {
            return;
        }
        int ox = x + (PAGE_W - GLYPH * DOT) / 2;
        int oy = y + (PAGE_H - GLYPH * DOT) / 2;
        for (int i = 0; i < dots.length; i++) {
            if (dots[i] != 0) {
                // Los puntos seguidos del mismo color en un renglón van en un solo rectángulo: se ve igual y son menos.
                int run = DotRuns.length(dots, i, GLYPH);
                int px = ox + i % GLYPH * DOT;
                int py = oy + i / GLYPH * DOT;
                graphics.fill(px, py, px + run * DOT, py + DOT, dots[i]);
                i += run - 1;
            }
        }
    }

    private static int shade(int color, float keep) {
        return 0xFF000000 | (int) ((color >> 16 & 0xFF) * keep) << 16 | (int) ((color >> 8 & 0xFF) * keep) << 8 | (int) ((color & 0xFF) * keep);
    }

    private void point(double x, double y) {
        double best = 0.5;
        for (int i = 0; i < pairs.length; i++) {
            double match = Math.cos(angle(i)) * x + Math.sin(angle(i)) * y;
            if (match > best) {
                best = match;
                chosen = i;
            }
        }
    }

    private void choose() {
        onClose();
        if (pairs.length > 0) {
            ClientBook.openPair(minecraft.player, pairs[chosen]);
        }
    }

    @Override
    public void pressRole(String role) {
        switch (role) {
            case "izquierda" -> point(-1, 0);
            case "derecha" -> point(1, 0);
            case "arriba" -> point(0, -1);
            case "abajo" -> point(0, 1);
            case "aceptar" -> choose();
            // Quien encontro el Libro del Pulso puede pasar a el desde aqui.
            case "secundaria" -> { if (com.codecinis.client.pulso.VistaPulso.tiene()) { onClose(); com.codecinis.client.pulso.VistaPulso.pasa(); } }
            case "volver", "abrir" -> onClose();
            default -> { }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (BookClient.BOOKMARK_WHEEL.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        String role = switch (keyCode) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> "izquierda";
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> "derecha";
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> "arriba";
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> "abajo";
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE -> "aceptar";
            case GLFW.GLFW_KEY_M -> "secundaria";
            default -> null;
        };
        if (role != null) {
            pressRole(role);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        double x = mouseX - width / 2.0;
        double y = mouseY - height / 2.0;
        double distance = Mth.length(x, y);
        if (distance > 12) {
            point(x / distance, y / distance);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            choose();
        } else {
            onClose();
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
