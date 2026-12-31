package com.codecinis.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/**
 * La línea breve del libro sobre la barra de objetos. Es propia, y no la del juego, para poder agrandarla con el texto
 * «Televisor» y partirla en varias líneas por palabras enteras cuando no cabe: nunca corta una palabra.
 */
public final class BookLine {
    private static final int SHOWN_TICKS = 60;
    /** Cuando es el libro el que habla, la línea dura unos seis segundos. */
    private static final int SPOKEN_TICKS = 120;
    private static final int FADE_TICKS = 20;
    private static Component text = Component.empty();
    private static int left;
    /** Lo que se ve es una frase del libro, y no un aviso: va sin recuadro. */
    private static boolean spoken;
    /** Una frase del libro que espera a que termine el aviso que está a la vista: nunca lo tapa. */
    @org.jetbrains.annotations.Nullable
    private static Component waiting;

    private BookLine() {
    }

    /** Un aviso corto: el nombre del par, «Esta página está rota». Pasa por delante de lo que diga el libro. */
    public static void say(Component line) {
        // Si el libro estaba hablando, cede el lugar: su frase sigue en la cinta Hoy.
        text = line;
        left = SHOWN_TICKS;
        spoken = false;
    }

    /** El libro habla: unos seis segundos, sin recuadro. Si hay un aviso a la vista, espera a que termine. */
    public static void speak(Component line) {
        if (!spoken && left > 0) {
            waiting = line;
            return;
        }
        text = line;
        left = com.codecinis.client.vacio.VistaVacio.callado() ? SPOKEN_TICKS * 3 / 2 : SPOKEN_TICKS;
        spoken = true;
    }

    static void tick() {
        if (left > 0) {
            left--;
        }
        if (left == 0 && waiting != null) {
            Component next = waiting;
            waiting = null;
            speak(next);
        }
    }

    /** Hay algo escrito a la vista: la ayuda espera su turno. */
    public static boolean busy() {
        return left > 0;
    }

    /** Verdadero si lo que está a la vista es una frase del libro. Lo usan las pruebas. */
    public static boolean speaking() {
        return spoken && left > 0;
    }

    /** Las líneas en que queda un texto a ese ancho, sin cortar palabras. Lo usan también las pruebas. */
    public static List<FormattedCharSequence> wrap(Font font, Component line, int screenWidth, float scale) {
        return font.split(line, Math.max(40, (int) (screenWidth * 0.86F / scale)));
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (left <= 0 || minecraft.options.hideGui) {
            return;
        }
        float scale = ClientPrefs.television() ? ClientPrefs.TV_LINE_SCALE : 1;
        Font font = minecraft.font;
        List<FormattedCharSequence> lines = wrap(font, text, width, scale);
        int alpha = Mth.clamp((int) ((left - partialTick) * 255 / FADE_TICKS), 0, 255);
        if (alpha <= 8) {
            return;
        }
        graphics.pose().pushPose();
        // Queda sobre los corazones, y crece hacia arriba cuando son varias líneas.
        graphics.pose().translate(width / 2F, height - 59 - 4, 0);
        graphics.pose().scale(scale, scale, 1);
        int y = -lines.size() * 10;
        for (FormattedCharSequence line : lines) {
            int half = font.width(line) / 2;
            if (!spoken) {
                graphics.fill(-half - 2, y - 1, half + 2, y + 9, (int) (alpha * 0.35F) << 24);
            }
            // Con quien termino callando, el libro habla mas bajo: sin sombra, color papel, y se queda mas rato.
            boolean bajo = spoken && com.codecinis.client.vacio.VistaVacio.callado();
            graphics.drawString(font, line, -half, y, (bajo ? 0xB8AE9E : 0xFFF4DC) | alpha << 24, !bajo);
            y += 10;
        }
        graphics.pose().popPose();
    }
}
