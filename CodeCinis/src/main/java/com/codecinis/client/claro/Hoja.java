package com.codecinis.client.claro;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

/** «Qué puedo hacer»: la primera vista del libro. A la izquierda, los botones con el libro guardado; a la derecha, con el libro abierto. */
public final class Hoja {
    private static final int TINTA = 0x3A2418, TITULO = 0xB5480F, TENUE = 0x86704E;

    private Hoja() { }

    /** @param abajo hasta dónde se puede escribir */
    public static void dibuja(GuiGraphics g, Font f, int izquierda, int derecha, int y, int ancho, int abajo) {
        Fichas.Clase c = Claro.suya(), t = Fichas.comun();
        pagina(g, f, "Libro guardado", c.cerrado, c == t ? List.of() : t.cerrado, c.nota, izquierda, y, ancho, abajo);
        pagina(g, f, "Libro abierto", c.abierto, c == t ? List.of() : t.abierto, c.notaAbierto.isEmpty() ? t.notaAbierto : c.notaAbierto, derecha, y, ancho, abajo - camino(g, f, derecha, ancho, abajo));
    }

    /** Al pie, cuánto cuesta llegar a esta clase, en una palabra. Devuelve el alto que ocupa: nada en las que no lo dicen, como las ocultas. */
    private static int camino(GuiGraphics g, Font f, int x, int ancho, int abajo) {
        int n = com.codecinis.client.story.ClientStory.archetype();
        com.codecinis.viva.Lista l = com.codecinis.viva.Lista.de(n);
        String c = com.codecinis.core.viva.Niveles.camino(l != null ? l.name().toLowerCase(java.util.Locale.ROOT)
                : n == com.codecinis.soberano.ClaseDePrueba.INGENIERO ? com.codecinis.ingeniero.Ingeniero.NOMBRE : "");
        if (c.isEmpty()) return 0;
        g.fill(x, abajo - 13, x + ancho, abajo - 12, 0x40B5480F);
        g.drawString(f, "Camino " + c.toLowerCase(java.util.Locale.ROOT), x, abajo - 9, TINTA, false);
        return 16;
    }

    private static void pagina(GuiGraphics g, Font f, String titulo, List<Fichas.Boton> suyos, List<Fichas.Boton> comunes, String nota, int x, int y, int ancho, int abajo) {
        g.drawString(f, titulo, x, y, TITULO, false);
        g.fill(x, y + 10, x + ancho, y + 11, 0x40B5480F);
        y += 14;
        // A tamaño normal si cabe. Las clases con mucho que hacer achican un poco la letra antes de callarse algo.
        float mide = 1;
        while (mide > .7F && escribe(null, f, suyos, comunes, nota, (int) (ancho / mide)) * mide > abajo - y) mide -= .1F;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(mide, mide, 1);
        escribe(g, f, suyos, comunes, nota, (int) (ancho / mide));
        g.pose().popPose();
    }

    /** Escribe la lista desde el origen y devuelve su alto. Sin dónde escribir, solo mide. */
    private static int escribe(@Nullable GuiGraphics g, Font f, List<Fichas.Boton> suyos, List<Fichas.Boton> comunes, String nota, int ancho) {
        int y = 0;
        for (int i = 0; i < suyos.size() + comunes.size(); i++) {
            Fichas.Boton b = i < suyos.size() ? suyos.get(i) : comunes.get(i - suyos.size());
            if (!b.hoja() || i >= suyos.size() && yaEsta(suyos, b)) continue;
            int sangra = Math.max(18, Botones.ancho(f, b) + 4);
            List<FormattedCharSequence> l = f.split(FormattedText.of(Botones.dice(b)), ancho - sangra);
            if (g != null) {
                Botones.dibuja(g, f, b, 0, y, TINTA, true);
                int en = y + (l.size() == 1 ? 2 : 0);
                for (FormattedCharSequence s : l) {
                    g.drawString(f, s, sangra, en, TINTA, false);
                    en += 9;
                }
            }
            y += Math.max(12, l.size() * 9 + 1) + 3;
        }
        if (nota.isEmpty()) return y;
        for (FormattedCharSequence s : f.split(FormattedText.of(nota), ancho)) {
            if (g != null) g.drawString(f, s, 0, y + 1, TENUE, false);
            y += 9;
        }
        return y;
    }

    /** La clase ya dice qué hace ese botón: manda lo suyo. */
    private static boolean yaEsta(List<Fichas.Boton> l, Fichas.Boton b) {
        for (Fichas.Boton o : l) if (o.nombre().equals(b.nombre()) && o.mantiene() == b.mantiene() && o.agachado() == b.agachado()) return true;
        return false;
    }
}
