package com.codecinis.client.pulso;

import com.codecinis.client.*;
import com.codecinis.client.libro.Bars;
import com.codecinis.core.pulso.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** El pulso en la pantalla: el hilo de diez nudos en el lugar de la Brasa, y los corazones prestados al final de la vida. */
public final class BarraPulso {
    private static final int FONDO = 0xE0180A0E, BORDE = 0xFF3A1820, HILO = 0xFF8E2036, VIVO = 0xFFE0304A, CLARO = 0xFFFFC4B4, HUESO = 0xFFE2CFAC, APAGADO = 0xFF4A2A30;
    private static int alto = 39; /** Para medir lo que cuesta todo lo de la pantalla. */ public static long nanos; public static int cuadros;
    private BarraPulso() { }

    /** Diez nudos, uno por corazon. La onda corre hacia la marca de la derecha, y toca la marca justo en el latido. */
    /** Todo en una sola orden a la grafica. */
    public static void dibuja(GuiGraphics g, float x, float y, float escala, float parcial, float brasa, float asoma) { long ya = System.nanoTime(); g.drawManaged(() -> barra(g, x, y, escala, parcial, brasa, asoma)); nanos += System.nanoTime() - ya; }
    private static void barra(GuiGraphics g, float x, float y, float escala, float parcial, float brasa, float asoma) {
        LocalPlayer p = Minecraft.getInstance().player; if (p == null || !VistaPulso.manda()) return; g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(escala, escala, 1); int W = Bars.WIDTH, H = Bars.HEIGHT, m = H / 2 - 1, ancho = Math.round(W * asoma);
        g.fill(0, 2, ancho, H - 3, BORDE); g.fill(1, 3, ancho - 1, H - 4, FONDO); if (asoma < .99F) { g.pose().popPose(); return; }
        int per = VistaPulso.periodo(), v = Latido.ventana(p.getHealth(), p.getMaxHealth(), VistaPulso.es.getBoolean("oye")); float hora = VistaPulso.hora() % per + parcial, corre = W - 13, frente = 5 + hora / per * corre; boolean dentro = Math.abs(Latido.lejos(VistaPulso.hora(), per)) <= v; float golpe = Latido.fuerza(hora, per);
        // La ventana en que todavia vale, y la marca del latido.
        int desde = Math.round(5 + corre * (per - v) / per); g.fill(desde, 4, W - 7, H - 5, dentro ? 0x80E0304A : 0x40A02838); g.fill(W - 8, 4, W - 6, H - 5, dentro ? CLARO : HUESO); g.fill(2, 4, Math.round(5 + corre * v / per), H - 5, dentro && hora < per / 2F ? 0x60E0304A : 0x20A02838);
        // El hilo: un pixel por columna, levantado donde va la onda.
        float base = (float) p.getAttributeValue(Attributes.MAX_HEALTH), vida = p.getHealth(); int prestados = VistaPulso.prestados();
        for (int i = 3, antes = 0; i < W - 8; i++) { float d = i - frente; int u = d > -5 && d < 4 ? Math.round(onda(d)) : 0; boolean cerca = Math.abs(d) < 6; g.fill(i, m - Math.max(u, antes), i + 1, m - Math.min(u, antes) + 1, cerca ? VIVO : HILO); antes = u; }
        for (int i = 0; i < 10; i++) {
            int nx = 6 + i * 8; float d = nx - frente; int s = d > -5 && d < 4 ? Math.round(onda(d)) : 0, yy = m - s; float lleno = vida - i * 2; boolean esta = i * 2 < base, suelto = !esta && i * 2 < base + prestados; int c = esta ? lleno >= 1 ? Hebras.mezcla(VIVO, 0xFF9A90, golpe * .7F) | 0xFF000000 : APAGADO : suelto ? HUESO : 0xFF2A1418;
            // Los seis primeros no se prestan: van con el nudo cerrado. Los demas, sueltos, son lo que queda para gestos.
            if (suelto) { g.fill(nx - 1, yy - 1, nx + 2, yy, c); g.fill(nx - 1, yy + 1, nx + 2, yy + 2, c); g.fill(nx - 1, yy, nx, yy + 1, c); g.fill(nx + 1, yy, nx + 2, yy + 1, c); g.fill(nx, yy + 2, nx + 1, yy + 5, HILO); }
            else { g.fill(nx - 1, yy - 1, nx + 2, yy + 2, c); if (i < 6) { g.fill(nx - 1, yy + 2, nx + 2, yy + 3, esta ? HILO : 0xFF2A1418); g.fill(nx, yy - 2, nx + 1, yy - 1, esta ? HILO : 0xFF2A1418); } }
        }
        if (VistaPulso.salio < 12) { int a = 255 - VistaPulso.salio * 20, c = VistaPulso.bien ? 0xFFF0E0 : 0xB04050; g.fill(1, 3, W - 1, 4, a << 24 | c); g.fill(1, H - 5, W - 1, H - 4, a << 24 | c); }
        // La Brasa, guardada: una linea fina con lo que queda.
        g.fill(0, H - 2, W, H - 1, 0xFF2A1810); g.fill(0, H - 2, Math.round(W * Mth.clamp(brasa, 0, 1)), H - 1, 0xFFE8862E); g.pose().popPose();
    }
    /** Doce por doce: que hace cada gesto, en tinta. */
    private static final String[][] FIGURA = {
        {"            ","            ","  ##    ##  "," ####  #### "," ####  #### ","  ##    ##  ","  +      +  ","   +    +   ","    ++++    ","            ","            ","            "},
        {"            ","   ++++++   ","  +      +  "," +   ##   + "," +  ####  + "," +  ####  + "," +   ##   + ","  +      +  ","   ++++++   ","     ++     ","    +  +    ","            "},
        {"            "," ##      ## "," ##      ## ","   +    +   ","    +  +    ","     ##     ","     ##     ","    +  +    ","   +    +   "," ##      ## "," ##      ## ","            "},
        {"            ","    ++++    ","   +    +   ","  +     +++ ","         +  "," ##      ## "," ##      ## ","  +         "," +++     +  ","   +    +   ","    ++++    ","            "},
        {"            "," ++++++++   "," +      +   "," + +++++++  "," + +     +  "," + + ##  +  "," + + ##  +  "," + +     +  "," ++ ++++++  ","   +        ","            ","            "}};
    /** Los dos gestos del par, donde van los del Code Cinis: el que sale con L2 y el que sigue con R1. En pelea, solo sus nombres. */
    static void par(ForgeGui gui, GuiGraphics g, float parcial, int ancho, int largo) { long ya = System.nanoTime(); g.drawManaged(() -> panel(gui, g, parcial, ancho, largo)); nanos += System.nanoTime() - ya; }
    private static void panel(ForgeGui gui, GuiGraphics g, float parcial, int ancho, int largo) {
        Minecraft m = Minecraft.getInstance(); if (!VistaPulso.manda() || !ClientBook.isActive() || m.options.hideGui || m.player == null || m.screen != null || m.player.isSpectator() || !com.codecinis.client.claro.Ajustes.linea()) return;
        float crece = ClientPrefs.television() ? ClientPrefs.TV_LINE_SCALE : 1, lugar = ancho / 2F - 95, barra = Bars.HEIGHT * (ClientPrefs.barBig() ? 1.5F : 1) + 3; boolean sube = lugar / crece < 100, calma = !com.codecinis.client.claro.Claro.enPelea(); int cabe = (int) ((sube ? ancho * .44F : lugar) / crece); float abajo = sube ? largo - 52 : ClientPrefs.barLeft() ? largo - 4 : largo - barra;
        var f = m.font; Gesto a = Gesto.de(VistaPulso.gesto), b = Gesto.de(VistaPulso.gesto + 1); var dice = calma ? f.split(net.minecraft.network.chat.Component.translatable("codecinis.pulso.panel." + a.id), cabe - 8) : java.util.List.<net.minecraft.util.FormattedCharSequence>of(); boolean falta = !Fondo.alcanza(m.player.getMaxHealth(), 1); int alto = 14 + dice.size() * 10 + 2 + 14;
        g.pose().pushPose(); g.pose().translate(ancho - 1 - cabe * crece, abajo - alto * crece, 0); g.pose().scale(crece, crece, 1); int y = fila(g, f, a, "L2", true, falta, cabe, 0, 14 + dice.size() * 10); for (int i = 0; i < dice.size(); i++) g.drawString(f, dice.get(i), 5, 14 + i * 10, falta ? 0xFFFFB35C : 0xFFE2D8C0, true); fila(g, f, b, "R1", false, falta, cabe, y + 2, 14); g.pose().popPose();
    }
    private static int fila(GuiGraphics g, net.minecraft.client.gui.Font f, Gesto q, String boton, boolean primera, boolean falta, int cabe, int y, int alto) {
        boolean sale = primera && VistaPulso.salio < 10; g.fill(0, y, cabe, y + alto, sale ? VistaPulso.bien ? 0xC0602028 : 0xB0402024 : 0x90100E14); g.fill(0, y, 2, y + alto, primera ? VIVO : HILO); int x = 4 + com.codecinis.client.claro.Botones.dibuja(g, f, boton, 4, y + 1, true) + 3;
        g.fill(x, y + 1, x + 12, y + 13, 0xFFE2CFAC); String[] d = FIGURA[q.ordinal()]; for (int j = 0; j < 12; j++) for (int i = 0; i < 12; i++) { char c = d[j].charAt(i); if (c != ' ') g.fill(x + i, y + 1 + j, x + i + 1, y + 2 + j, c == '#' ? 0xFF4A2F22 : 0xFFB02038); } if (!primera || falta) g.fill(x, y + 1, x + 12, y + 13, 0x60100E14);
        g.drawString(f, net.minecraft.network.chat.Component.translatable("codecinis.pulso.gesto." + q.id), x + 15, y + 3, primera && !falta ? 0xFFFFF4DC : 0xFFB4AC9C, true); return y + alto;
    }
    /** La forma de un latido: sube, cae de mas y vuelve. */
    private static float onda(float d) { return d < -3 ? 1.5F : d < -1 ? -3 : d < 1.5F ? 6 : 2; }

    @SubscribeEvent public static void antes(RenderGuiOverlayEvent.Pre e) { if (e.getOverlay() == VanillaGuiOverlay.PLAYER_HEALTH.type() && Minecraft.getInstance().gui instanceof ForgeGui g) alto = g.leftHeight; }
    /** Los apartados se ven donde estaban: un corazon de hueso atado con hilo. No faltan: estan prestados. */
    static void corazones(ForgeGui gui, GuiGraphics g, float parcial, int ancho, int largo) { long ya = System.nanoTime(); g.drawManaged(() -> vida(gui, g, parcial, ancho, largo)); nanos += System.nanoTime() - ya; cuadros++; }
    private static void vida(ForgeGui gui, GuiGraphics g, float parcial, int ancho, int largo) {
        Minecraft m = Minecraft.getInstance(); LocalPlayer p = m.player; if (p == null || m.options.hideGui || !gui.shouldDrawSurvivalElements()) return; int prestados = VistaPulso.prestados(); boolean late = VistaPulso.manda() && ClientBook.isActive(); if (prestados == 0 && !late) return;
        int max = Mth.ceil(p.getMaxHealth()), filas = Mth.ceil((max + p.getAbsorptionAmount()) / 20F), paso = Math.max(10 - (filas - 2), 3), x0 = ancho / 2 - 91, y0 = largo - alto; float golpe = Latido.fuerza(VistaPulso.hora() % VistaPulso.periodo() + parcial, VistaPulso.periodo());
        if (late && golpe > .05F) for (int i = 0; i < Mth.ceil(p.getHealth() / 2) && i < 20; i++) { int x = x0 + i % 10 * 8, y = y0 - i / 10 * paso, a = (int) (golpe * 200) << 24; g.fill(x + 2, y + 1, x + 4, y + 2, a | 0xFFE0D8); g.fill(x + 1, y + 2, x + 2, y + 4, a | 0xFFE0D8); g.fill(x + 4, y + 7, x + 5, y + 8, a | 0xFF6A70); }
        if (p.getAbsorptionAmount() > 0 && max + prestados > 20) return;
        for (int h = max; h < max + prestados && h < 40; h++) { int i = h / 2, x = x0 + i % 10 * 8, y = y0 - i / 10 * paso; boolean der = h % 2 == 1, entero = !der && h + 1 < max + prestados; if (der && h > max) continue; corazon(g, x, y, der ? 5 : 0, entero || der ? 9 : 5, golpe); }
    }
    private static final String[] FORMA = {" ## ## ", "#######", "#######", " ##### ", "  ###  ", "   #   "};
    private static void corazon(GuiGraphics g, int x, int y, int de, int a, float golpe) {
        for (int j = 0; j < FORMA.length; j++) for (int i = 0; i < 7; i++) { if (FORMA[j].charAt(i) != '#' || i + 1 < de || i + 1 >= a) continue; boolean borde = j == 0 || i == 0 || i == 6 || FORMA[j].charAt(Math.max(0, i - 1)) == ' ' || FORMA[j].charAt(Math.min(6, i + 1)) == ' ' || j == 5; g.fill(x + 1 + i, y + 1 + j, x + 2 + i, y + 2 + j, borde ? 0xFF2E1014 : 0xFF5C3A3A); }
        // El hilo que lo ata, cruzado, y el nudo.
        for (int i = 0; i < 7; i++) if (i + 1 >= de && i + 1 < a) { int j = 1 + i / 2; g.fill(x + 1 + i, y + 1 + j, x + 2 + i, y + 2 + j, Hebras.mezcla(0xA82840, 0xFF9A90, golpe) | 0xFF000000); } if (de <= 4 && a > 5) g.fill(x + 4, y + 3, x + 5, y + 5, HUESO);
    }
}
