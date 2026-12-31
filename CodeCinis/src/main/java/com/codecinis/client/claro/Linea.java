package com.codecinis.client.claro;

import com.codecinis.CodeCinis;
import com.codecinis.client.BookLine;
import com.codecinis.client.ClientBook;
import com.codecinis.client.ClientPrefs;
import com.codecinis.client.LiveBook;
import com.codecinis.client.libro.Bars;
import com.codecinis.client.libro.Library;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sobre la barra de Brasa, los dos conjuros del par: botón, dibujo, nombre y, en calma, qué hace. Encendido si sirve sobre lo
 * que se mira; apagado y con lo que falta, si no. En pelea quedan dos renglones. Al centro, abajo, una pista a la vez.
 */
public final class Linea {
    private static final int ALTO = 14, LADO = 12;
    private static final int CLARO = 0xFFFFF4DC, TENUE = 0xFFB4AC9C, QUE_HACE = 0xFFE2D8C0, FALTA = 0xFFFFB35C, NO = 0xFFFF6A55;
    private static boolean mide;
    private static long nanos;

    private Linea() { }

    /** Solo para medir: suma lo que tarda dibujar la ayuda. */
    static boolean mide(boolean si) { nanos = 0; return mide = si; }
    static long empieza() { return mide ? System.nanoTime() : 0; }
    static void suma(long de) { if (mide) nanos += System.nanoTime() - de; }
    static long tomaNanos() { long n = nanos; nanos = 0; return n; }

    public static void render(ForgeGui gui, GuiGraphics g, float parcial, int ancho, int alto) {
        Minecraft m = Minecraft.getInstance();
        if (!Ajustes.ENCENDIDA || m.options.hideGui || m.player == null || m.screen != null) return;
        boolean libro = ClientBook.isActive() && !com.codecinis.client.pulso.VistaPulso.lleva() && Ajustes.linea() && !Claro.IZQUIERDA.id.isEmpty();
        if (!libro) panelIzquierda = Float.MAX_VALUE;
        if (!libro && Claro.pista == null) return;
        long de = empieza();
        // Todo en una sola orden: rectángulos y letras.
        panelIzquierda = Float.MAX_VALUE;
        g.drawManaged(() -> {
            if (libro) par(g, m.font, parcial, ancho, alto);
            if (Claro.pista != null) pista(g, m.font, parcial, ancho, alto);
        });
        suma(de);
    }

    // ---------------------------------------------------------------- los dos conjuros

    /** Dónde quedó el panel en este cuadro, para que la pista no se meta debajo. Sin panel, la izquierda queda fuera de la pantalla. */
    private static float panelIzquierda = Float.MAX_VALUE, panelArriba;
    /** Donde empieza el panel de los conjuros, si se ve. */ static float arriba() { return panelIzquierda == Float.MAX_VALUE ? Float.MAX_VALUE : panelArriba; }

    private static void par(GuiGraphics g, Font f, float parcial, int ancho, int alto) {
        float crece = ClientPrefs.television() ? ClientPrefs.TV_LINE_SCALE : 1;
        boolean pelea = Claro.enPelea();
        // Junto a la barra de Brasa cabe lo que sobra a la derecha de la barra de objetos. Más grande, sube sobre los corazones.
        float lugar = ancho / 2F - 91 - 4;
        float barra = Bars.HEIGHT * (ClientPrefs.barBig() ? 1.5F : 1) + 3;
        boolean sube = lugar / crece < 100;
        int cabe = (int) ((sube ? ancho * .44F : lugar) / crece);
        float abajo = sube ? alto - 52 : ClientPrefs.barLeft() ? alto - 4 : alto - barra;
        if (sube && BookLine.busy()) abajo -= 12 * crece;
        int altos = alto(f, Claro.IZQUIERDA, pelea, cabe) + 2 + alto(f, Claro.DERECHA, pelea, cabe);
        panelIzquierda = ancho - 1 - cabe * crece;
        panelArriba = abajo - altos * crece;
        g.pose().pushPose();
        g.pose().translate(ancho - 1 - cabe * crece, abajo - altos * crece, 0);
        g.pose().scale(crece, crece, 1);
        int y = fila(g, f, Claro.IZQUIERDA, true, pelea, cabe, 0, parcial);
        if (!Claro.DERECHA.id.isEmpty() && !Claro.DERECHA.boton.isEmpty()) fila(g, f, Claro.DERECHA, false, pelea, cabe, y + 2, parcial);
        g.pose().popPose();
    }

    /** Lo que hace se lee en calma mientras no se sepa, y siempre por un momento al cambiar de par. */
    private static boolean explica(Claro.Fila q, boolean pelea) { return !pelea && (!q.sabido || Claro.recien()); }

    private static int alto(Font f, Claro.Fila q, boolean pelea, int cabe) {
        if (q.id.isEmpty() || q.boton.isEmpty()) return 0;
        return ALTO + (explica(q, pelea) ? partido(f, q, cabe).size() * 10 : 0) + (q == Claro.IZQUIERDA && q.falta != null && !pelea ? 10 : 0);
    }

    /** El texto de cada fila partido a su ancho. Se parte de nuevo solo si cambió. */
    private static final String[] TEXTO = new String[2];
    private static final int[] ANCHO = new int[2];
    @SuppressWarnings("unchecked") private static final List<FormattedCharSequence>[] PARTIDO = new List[2];

    private static List<FormattedCharSequence> partido(Font f, Claro.Fila q, int cabe) {
        int i = q == Claro.IZQUIERDA ? 0 : 1;
        if (!q.hace.equals(TEXTO[i]) || ANCHO[i] != cabe) {
            TEXTO[i] = q.hace;
            ANCHO[i] = cabe;
            PARTIDO[i] = f.split(FormattedText.of(q.hace), cabe - 6);
        }
        return PARTIDO[i];
    }

    private static int fila(GuiGraphics g, Font f, Claro.Fila q, boolean primera, boolean pelea, int cabe, int y, float parcial) {
        int alto = alto(f, q, pelea, cabe), x = 0;
        boolean prende = !q.apagado;
        Fichas.Conjuro c = Fichas.conjuro(q.id);
        int color = 0xFF000000 | (c == null ? 0xFFFFFF : c.color());
        float no = Claro.desdeFallo() + parcial;
        boolean falla = primera && no < Claro.ROJO;
        if (falla && no < 8) x += Math.round(Mth.sin(no * 2.4F) * 3 * (1 - no / 8));
        boolean sale = primera && Claro.desdeSalio() < 10;
        g.fill(x, y, x + cabe, y + alto, falla ? 0xA8451410 : sale ? 0xB0403A20 : 0x90100E14);
        g.fill(x, y, x + 2, y + alto, falla ? NO : prende ? color : 0xFF55525A);
        int en = x + 4;
        en += Botones.dibuja(g, f, q.boton, en, y + 1, prende || !primera) + 3;
        dibujo(g, q, en, y + 1, prende);
        en += LADO + 3;
        boolean corto = pelea && primera && q.falta != null;
        // En pelea, lo que falta toma el lugar del nombre: el dibujo ya dice cuál es.
        if (corto) {
            float angosta = Math.min(1, (x + cabe - en - 1F) / f.width(q.falta));
            g.pose().pushPose();
            g.pose().translate(en, y + 3, 0);
            g.pose().scale(angosta, 1, 1);
            g.drawString(f, q.falta, 0, 0, falla ? NO : FALTA, true);
            g.pose().popPose();
        } else {
            // Un nombre largo se angosta lo justo: nunca se sale ni se corta.
            float angosta = Math.min(1, (x + cabe - en - 1F) / f.width(q.nombre));
            g.pose().pushPose();
            g.pose().translate(en, y + 3, 0);
            g.pose().scale(angosta, 1, 1);
            g.drawString(f, q.nombre, 0, 0, prende ? primera ? CLARO : TENUE : 0xFF8E8A92, true);
            g.pose().popPose();
        }
        int linea = y + ALTO;
        if (explica(q, pelea)) for (FormattedCharSequence s : partido(f, q, cabe)) {
            g.drawString(f, s, x + 5, linea, primera ? QUE_HACE : TENUE, true);
            linea += 10;
        }
        if (primera && q.falta != null && !pelea) g.drawString(f, q.falta, x + 4, linea, falla ? NO : FALTA, true);
        return y + alto;
    }

    // ---------------------------------------------------------------- el dibujo del conjuro

    /** El dibujo de doce por doce, sobre un cuadro del papel de su libro. Vivo si se puede; quieto y a oscuras si no. */
    private static void dibujo(GuiGraphics g, Claro.Fila q, int x, int y, boolean prende) {
        dibujo(g, q.dibujo, q.usos, x, y, 1, prende);
        long queda = q.lista - Minecraft.getInstance().level.getGameTime();
        if (queda > 0 && q.descansa > 0) g.fill(x, y, x + LADO, y + Math.min(LADO, Mth.ceil(LADO * queda / (float) q.descansa)), 0xB0100E14);
    }

    private static final java.util.Map<String, Integer> FIGURA = new java.util.HashMap<>();

    /** El cuadro que mejor cuenta el dibujo cuando está quieto: el que tiene más tinta. El primero a veces está casi vacío. */
    static int figura(String libro, String conjuro) {
        return FIGURA.computeIfAbsent(libro + conjuro, k -> {
            int mejor = 0, tinta = -1;
            for (int i = 0; i < 12; i++) {
                int[] a = Library.flat(libro, conjuro, 0, i);
                int n = 0;
                if (a != null) for (int c : a) if (c != 0) n++;
                if (n > tinta) {
                    tinta = n;
                    mejor = i;
                }
            }
            return mejor;
        });
    }

    public static void dibujo(GuiGraphics g, String conjuro, int usos, int x, int y, int punto, boolean prende) {
        String libro = LiveBook.book();
        g.fill(x, y, x + LADO * punto, y + LADO * punto, Library.paper(libro));
        int[] a = Library.flat(libro, conjuro, Library.aspectOf(usos), prende ? Claro.ticks / Library.rhythm(conjuro) : figura(libro, conjuro));
        if (a != null) for (int i = 0; i < a.length; i++) {
            if (a[i] == 0) continue;
            int n = 1;
            while ((i + n) % LADO != 0 && a[i + n] == a[i]) n++;
            int px = x + i % LADO * punto, py = y + i / LADO * punto;
            g.fill(px, py, px + n * punto, py + punto, a[i]);
            i += n - 1;
        }
        if (!prende) g.fill(x, y, x + LADO * punto, y + LADO * punto, 0x90100E14);
    }

    // ---------------------------------------------------------------- la pista

    private static void pista(GuiGraphics g, Font f, float parcial, int ancho, int alto) {
        List<String> p = Claro.pista;
        // Se lee en unos segundos y se va: no se queda tapando.
        if (Claro.ticks - Claro.pistaDesde > 130) return;
        float crece = ClientPrefs.television() ? ClientPrefs.TV_LINE_SCALE : 1;
        int a = Botones.ancho(f, p);
        crece = Math.min(crece, (ancho - 12F) / a);
        float entra = Mth.clamp((Claro.ticks + parcial - Claro.pistaDesde) / 5, 0, 1);
        g.pose().pushPose();
        // Nunca al centro: abajo a la izquierda, al lado de los objetos. Si no cabe, se achica; y si aun no cabe, sube a la orilla.
        float hueco = ancho / 2F - 91 - 34, quiere = (a + 14) * crece;
        boolean abajo = quiere * .72F <= hueco && !ClientPrefs.barLeft();
        if (abajo && quiere > hueco) crece *= hueco / quiere;
        else if (!abajo) crece = Math.min(crece, .85F * ancho * .4F / Math.max(ancho * .4F, a + 14F));
        float medio = (a / 2F + 5) * crece + 3, y = alto - (Botones.ALTO + 3) * crece - (abajo ? 4 : 44) - (com.codecinis.metal.client.ConectaMetal.visor() ? 46 : 0);
        g.pose().translate(medio, y + (1 - entra) * 6, 0);
        g.pose().scale(crece, crece, 1);
        g.fill(-a / 2 - 5, -3, a / 2 + 5, Botones.ALTO + 3, 0xA0100E14);
        g.fill(-a / 2 - 5, Botones.ALTO + 2, a / 2 + 5, Botones.ALTO + 3, 0xFFD9651E);
        Botones.dibuja(g, f, p, -a / 2, 0, CLARO);
        g.pose().popPose();
    }

    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class Conecta {
        private Conecta() { }

        @SubscribeEvent
        static void alPonerCapas(RegisterGuiOverlaysEvent e) { e.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "ayuda_del_libro", Linea::render); }

        @SubscribeEvent
        static void alCargar(RegisterClientReloadListenersEvent e) { e.registerReloadListener(new Fichas()); }
    }
}
