package com.codecinis.client.claro;

import com.codecinis.client.ArcaneBridge;
import com.codecinis.client.BookClient;
import com.codecinis.client.story.StoryClient;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.Nullable;

/**
 * Los botones, dibujados. Con el mando se ven los del mando, donde el jugador los haya puesto; con teclado y ratón, sus
 * teclas de verdad. En los textos van entre llaves: {@code Guarda el libro {abajo} y llama con {L2}}.
 */
public final class Botones {
    public static final int ALTO = 11;
    private static final int FONDO = 0xFF26262E, FILO = 0xFFB9BCC8, TINTA = 0xFFFFFFFF, APAGADO = 0xFF6C6C74;
    private static final int TECLA = 0xFFE9E4D8, CANTO = 0xFF8C867A, LETRA = 0xFF26221C, BRASA = 0xFFFF9A2E;

    /** Cómo se ve: un texto en su tapa, una cruceta con un brazo encendido, una figura, el panel o el ratón. */
    private enum Tipo { TAPA, CRUCETA, FIGURA, PANEL, TECLA, RATON }
    private record Dibujo(Tipo tipo, String texto, int lado) { }

    private static final Map<String, Dibujo> VISTOS = new HashMap<>();
    private static boolean mando;
    /** Solo para las capturas y las pruebas: «mando», «teclado» o nulo, que es lo de verdad. */
    @Nullable private static String prueba;

    private Botones() { }

    public static void prueba(@Nullable String cual) {
        prueba = cual;
        refresca();
    }

    /** Dos veces por segundo: si hay un mando mandando y dónde están sus botones. */
    static void refresca() {
        mando = prueba != null ? prueba.equals("mando") : ArcaneBridge.controllerLive();
        VISTOS.clear();
    }

    public static boolean mando() { return mando; }

    @Nullable
    static KeyMapping tecla(String nombre) {
        Options o = Minecraft.getInstance().options;
        return switch (nombre) {
            case "R2" -> o.keyAttack;
            case "L2" -> o.keyUse;
            case "izquierda" -> BookClient.BOOKMARK_WHEEL;
            case "derecha" -> StoryClient.BEASTS;
            case "abajo" -> BookClient.ACTIVATE_BOOK;
            case "panel" -> BookClient.OPEN_BOOK;
            case "agachado" -> o.keyShift;
            case "carga" -> com.codecinis.client.carga.VistaCarga.ABRE;
            default -> null;
        };
    }

    private static Dibujo de(String nombre) {
        Dibujo d = VISTOS.get(nombre);
        if (d == null) VISTOS.put(nombre, d = mando ? delMando(nombre) : delTeclado(nombre));
        return d;
    }

    private static Dibujo delMando(String nombre) {
        KeyMapping t = tecla(nombre);
        // Donde el jugador lo tenga puesto. Si el puente no contesta, el lugar de siempre.
        String b = t == null ? null : ArcaneBridge.boton(t.getName());
        if (b == null) b = nombre;
        return switch (b.toUpperCase(java.util.Locale.ROOT)) {
            case "ARRIBA", "DPAD_UP" -> new Dibujo(Tipo.CRUCETA, "", 0);
            case "DERECHA", "DPAD_RIGHT" -> new Dibujo(Tipo.CRUCETA, "", 1);
            case "ABAJO", "DPAD_DOWN" -> new Dibujo(Tipo.CRUCETA, "", 2);
            case "IZQUIERDA", "DPAD_LEFT" -> new Dibujo(Tipo.CRUCETA, "", 3);
            case "CRUZ", "CROSS" -> new Dibujo(Tipo.FIGURA, "", 0);
            case "CIRCULO", "CIRCLE" -> new Dibujo(Tipo.FIGURA, "", 1);
            case "CUADRADO", "SQUARE" -> new Dibujo(Tipo.FIGURA, "", 2);
            case "TRIANGULO", "TRIANGLE" -> new Dibujo(Tipo.FIGURA, "", 3);
            case "PANEL", "TOUCHPAD" -> new Dibujo(Tipo.PANEL, "", 0);
            case "AGACHADO" -> new Dibujo(Tipo.TAPA, "R3", 0);
            case "CARGA" -> new Dibujo(Tipo.TAPA, "Share", 0);
            default -> new Dibujo(Tipo.TAPA, b, 0);
        };
    }

    private static Dibujo delTeclado(String nombre) {
        KeyMapping t = tecla(nombre);
        if (t != null) {
            InputConstants.Key k = t.getKey();
            if (k.getType() == InputConstants.Type.MOUSE && k.getValue() < 3) return new Dibujo(Tipo.RATON, "", k.getValue());
            String s = t.getTranslatedKeyMessage().getString();
            return new Dibujo(Tipo.TECLA, s.length() == 1 ? s.toUpperCase(java.util.Locale.ROOT) : s, 0);
        }
        return switch (nombre) {
            case "L1" -> new Dibujo(Tipo.RATON, "", 3);
            case "R1" -> new Dibujo(Tipo.RATON, "", 4);
            case "cruz" -> new Dibujo(Tipo.TECLA, "Intro", 0);
            case "circulo" -> new Dibujo(Tipo.TECLA, "Esc", 0);
            case "triangulo" -> new Dibujo(Tipo.TECLA, "R", 0);
            default -> new Dibujo(Tipo.TECLA, nombre, 0);
        };
    }

    public static int ancho(Font f, String nombre) {
        Dibujo d = de(nombre);
        return switch (d.tipo) {
            case TAPA, TECLA -> Math.max(ALTO, f.width(d.texto) + 5);
            case PANEL -> 16;
            case RATON -> 9;
            default -> ALTO;
        };
    }

    /** Dibuja el botón y devuelve su ancho. Mide {@link #ALTO} de alto. */
    public static int dibuja(GuiGraphics g, Font f, String nombre, int x, int y, boolean encendido) {
        Dibujo d = de(nombre);
        int a = ancho(f, nombre), filo = encendido ? FILO : APAGADO, tinta = encendido ? TINTA : 0xFFA0A0A6;
        switch (d.tipo) {
            case TAPA -> {
                tapa(g, x, y, a, ALTO, FONDO, filo);
                g.drawString(f, d.texto, x + (a - f.width(d.texto) + 1) / 2, y + 2, tinta, false);
            }
            case TECLA -> {
                tapa(g, x, y, a, ALTO, encendido ? TECLA : 0xFF9C988E, CANTO);
                g.fill(x + 1, y + ALTO - 2, x + a - 1, y + ALTO - 1, CANTO);
                g.drawString(f, d.texto, x + (a - f.width(d.texto) + 1) / 2, y + 1, LETRA, false);
            }
            case CRUCETA -> {
                g.fill(x + 3, y, x + 8, y + 11, filo);
                g.fill(x, y + 3, x + 11, y + 8, filo);
                g.fill(x + 4, y + 1, x + 7, y + 10, FONDO);
                g.fill(x + 1, y + 4, x + 10, y + 7, FONDO);
                int c = encendido ? BRASA : tinta;
                switch (d.lado) {
                    case 0 -> g.fill(x + 4, y + 1, x + 7, y + 5, c);
                    case 1 -> g.fill(x + 6, y + 4, x + 10, y + 7, c);
                    case 2 -> g.fill(x + 4, y + 6, x + 7, y + 10, c);
                    default -> g.fill(x + 1, y + 4, x + 5, y + 7, c);
                }
            }
            case FIGURA -> {
                tapa(g, x, y, ALTO, ALTO, FONDO, filo);
                figura(g, d.lado, x + 3, y + 3);
            }
            case PANEL -> {
                tapa(g, x, y + 1, a, 9, FONDO, filo);
                g.fill(x + 7, y + 4, x + 9, y + 6, encendido ? BRASA : tinta);
            }
            case RATON -> {
                tapa(g, x, y, 9, ALTO, TECLA, CANTO);
                g.fill(x + 1, y + 5, x + 8, y + 6, CANTO);
                g.fill(x + 4, y + 1, x + 5, y + 5, CANTO);
                switch (d.lado) {
                    case 0 -> g.fill(x + 1, y + 1, x + 4, y + 5, 0xFFD9651E);
                    case 1 -> g.fill(x + 5, y + 1, x + 8, y + 5, 0xFFD9651E);
                    case 2 -> g.fill(x + 3, y + 1, x + 6, y + 5, 0xFFD9651E);
                    default -> {
                        // La rueda: una flecha hacia arriba o hacia abajo.
                        int en = d.lado == 3 ? y + 1 : y + 3;
                        g.fill(x + 4, y + 1, x + 5, y + 5, 0xFFD9651E);
                        g.fill(x + 3, en, x + 6, en + 1, 0xFFD9651E);
                    }
                }
            }
        }
        return a;
    }

    private static void tapa(GuiGraphics g, int x, int y, int a, int h, int fondo, int filo) {
        g.fill(x + 1, y, x + a - 1, y + h, filo);
        g.fill(x, y + 1, x + a, y + h - 1, filo);
        g.fill(x + 1, y + 1, x + a - 1, y + h - 1, fondo);
    }

    private static void figura(GuiGraphics g, int cual, int x, int y) {
        switch (cual) {
            case 0 -> { for (int i = 0; i < 5; i++) { g.fill(x + i, y + i, x + i + 1, y + i + 1, 0xFF8FB4F0); g.fill(x + 4 - i, y + i, x + 5 - i, y + i + 1, 0xFF8FB4F0); } }
            case 1 -> { g.fill(x + 1, y, x + 4, y + 1, 0xFFF08A8A); g.fill(x + 1, y + 4, x + 4, y + 5, 0xFFF08A8A); g.fill(x, y + 1, x + 1, y + 4, 0xFFF08A8A); g.fill(x + 4, y + 1, x + 5, y + 4, 0xFFF08A8A); }
            case 2 -> { g.fill(x, y, x + 5, y + 5, 0xFFE8A0D0); g.fill(x + 1, y + 1, x + 4, y + 4, FONDO); }
            default -> { g.fill(x + 2, y, x + 3, y + 2, 0xFF7EDCB0); g.fill(x + 1, y + 2, x + 2, y + 4, 0xFF7EDCB0); g.fill(x + 3, y + 2, x + 4, y + 4, 0xFF7EDCB0); g.fill(x, y + 4, x + 5, y + 5, 0xFF7EDCB0); }
        }
    }

    // ---------------------------------------------------------------- el botón de una ficha: con agachado y mantener

    public static int ancho(Font f, Fichas.Boton b) { return (b.agachado() ? ancho(f, "agachado") + 8 : 0) + ancho(f, b.nombre()); }

    public static int dibuja(GuiGraphics g, Font f, Fichas.Boton b, int x, int y, int tinta, boolean encendido) {
        int de = x;
        if (b.agachado()) {
            x += dibuja(g, f, "agachado", x, y, encendido);
            g.drawString(f, "+", x + 2, y + 2, tinta, false);
            x += 8;
        }
        int a = dibuja(g, f, b.nombre(), x, y, encendido);
        // Mantener: una raya de Brasa bajo el botón, además de la palabra.
        if (b.mantiene()) g.fill(x + 1, y + ALTO, x + a - 1, y + ALTO + 1, BRASA);
        return x + a - de;
    }

    /** Lo que se lee junto al botón: «Mantén: suelta la marea». */
    public static String dice(Fichas.Boton b) {
        return b.mantiene() ? "Mantén: " + Character.toLowerCase(b.hace().charAt(0)) + b.hace().substring(1) : b.hace();
    }

    // ---------------------------------------------------------------- textos con botones adentro

    /** El texto partido: en los lugares pares va lo escrito y en los impares, el nombre de un botón. */
    static List<String> parte(String texto) {
        List<String> r = new ArrayList<>();
        int de = 0;
        for (int a = texto.indexOf('{'); a >= 0; a = texto.indexOf('{', de)) {
            int b = texto.indexOf('}', a);
            if (b < 0) break;
            r.add(texto.substring(de, a));
            r.add(texto.substring(a + 1, b));
            de = b + 1;
        }
        r.add(texto.substring(de));
        return r;
    }

    static int ancho(Font f, List<String> partes) {
        int a = 0;
        for (int i = 0; i < partes.size(); i++) a += (i & 1) == 0 ? f.width(partes.get(i)) : ancho(f, partes.get(i));
        return a;
    }

    static void dibuja(GuiGraphics g, Font f, List<String> partes, int x, int y, int color) {
        for (int i = 0; i < partes.size(); i++) {
            if ((i & 1) == 0) {
                g.drawString(f, partes.get(i), x, y + 2, color, true);
                x += f.width(partes.get(i));
            } else {
                x += dibuja(g, f, partes.get(i), x, y, true);
            }
        }
    }
}
