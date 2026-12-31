package com.codecinis.client;

import static com.codecinis.client.cuerpos.Trazos.*;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * Una rueda corta para lo que no tiene boton propio. No pausa, se apunta con el stick o la cruceta y se confirma. Se maneja
 * igual que las otras ruedas. Quien la abre dice que hay en cada lugar.
 */
public final class RuedaDeGestos extends Screen implements ArcaneBridge.RoleScreen {
    /** @param clave texto del nombre; el de abajo es la misma con «.dice» */
    public record Gesto(String clave, ItemStack icono, int brasa, BooleanSupplier puede, Runnable haz) { }

    /** Lo que se eligio la ultima vez, por su nombre: la misma rueda no siempre trae las mismas opciones en el mismo orden. */
    private static final java.util.Map<String, String> RECUERDA = new java.util.HashMap<>();
    private final List<Gesto> gestos;
    private final String clave;
    private final int color;
    private int cual;
    private float edad;
    /** Con quien se conversa. Si hay alguien, no es una rueda: es su globo, chico y sobre su cabeza. */
    private net.minecraft.world.entity.Entity quien;
    private List<Component> titulo = List.of();
    private int[] globo = new int[4];

    private RuedaDeGestos(String clave, int color, List<Gesto> gestos) {
        super(Component.translatable(clave));
        this.clave = clave;
        this.color = 0xFF000000 | color;
        this.gestos = gestos;
        String era = RECUERDA.getOrDefault(clave, "");
        for (int i = 0; i < gestos.size(); i++) if (gestos.get(i).clave.equals(era)) cual = i;
    }

    public static void abre(String clave, int color, List<Gesto> gestos) {
        if (gestos.isEmpty()) return;
        Minecraft.getInstance().setScreen(new RuedaDeGestos(clave, color, gestos));
    }

    /** Conversar con alguien: las opciones van en un globo sobre su cabeza y la pantalla no se oscurece. */
    public static void conversa(String clave, int color, List<Gesto> gestos, int ser, List<Component> titulo) {
        if (gestos.isEmpty()) return;
        Minecraft m = Minecraft.getInstance();
        RuedaDeGestos r = new RuedaDeGestos(clave, color, gestos);
        r.quien = m.level == null ? null : m.level.getEntity(ser);
        r.titulo = titulo;
        m.setScreen(r);
    }

    private static final int POR_FILA = 8, CASILLA = 18;

    private void globo(GuiGraphics g) {
        int al = (int) (255 * Mth.clamp((edad + 1) / 4, 0, 1)), filas = (gestos.size() + POR_FILA - 1) / POR_FILA, brasa = ClientBook.ember();
        float e = com.codecinis.client.claro.Globo.escala();
        int aire = com.codecinis.client.claro.Globo.AIRE, tope = 170;
        // El porte no cambia al pasar de una opcion a otra: se mide con la mas larga.
        int an = Math.min(gestos.size(), POR_FILA) * CASILLA, hondo = 0;
        List<net.minecraft.util.FormattedCharSequence> arriba = new java.util.ArrayList<>();
        for (Component c : titulo) arriba.addAll(font.split(c, tope));
        for (var s : arriba) an = Math.max(an, font.width(s));
        for (Gesto q : gestos) {
            an = Math.max(an, font.width(Component.translatable(q.clave)));
            var l = font.split(Component.translatable(q.clave + ".dice"), tope);
            hondo = Math.max(hondo, l.size());
            for (var s : l) an = Math.max(an, font.width(s));
        }
        int y1 = aire + arriba.size() * 10 + 1, y2 = y1 + filas * CASILLA + 2, alto = Mth.ceil((y2 + 10 + hondo * 10 + aire - 2) * e), ancho = Mth.ceil((an + aire * 2) * e);
        globo = com.codecinis.client.claro.Globo.lugar(quien, ancho, alto, width, height);
        com.codecinis.client.claro.Globo.papel(g, globo, ancho, alto, color, al);
        g.pose().pushPose();
        g.pose().translate(globo[0], globo[1], 0);
        g.pose().scale(e, e, 1);
        for (int i = 0; i < arriba.size(); i++) g.drawString(font, arriba.get(i), aire, aire + i * 10, al << 24 | 0xFFFFFF, false);
        for (int i = 0; i < gestos.size(); i++) {
            int x = aire + i % POR_FILA * CASILLA, y = y1 + i / POR_FILA * CASILLA;
            if (i == cual) {
                g.fill(x, y, x + CASILLA, y + CASILLA, 0xFF000000 | color);
                g.fill(x + 1, y + 1, x + CASILLA - 1, y + CASILLA - 1, 0xFF3A2A1C);
            }
            g.renderItem(gestos.get(i).icono, x + 1, y + 1);
            if (!gestos.get(i).puede.getAsBoolean() || gestos.get(i).brasa > brasa) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(x + 1, y + 1, x + CASILLA - 1, y + CASILLA - 1, 0xA0140E0A);
                g.pose().popPose();
            }
        }
        Gesto q = gestos.get(cual);
        g.drawString(font, Component.translatable(q.clave), aire, y2, al << 24 | color & 0xFFFFFF, false);
        var l = font.split(Component.translatable(q.clave + ".dice"), tope);
        for (int i = 0; i < l.size(); i++) g.drawString(font, l.get(i), aire, y2 + 10 + i * 10, al << 24 | 0xE4D8C4, false);
        g.pose().popPose();
        y = Math.round(globo[1] + y1 * e);
        paso = CASILLA * e;
        x = Math.round(globo[0] + aire * e);
    }

    /** Donde empiezan las casillas del globo y cuanto mide cada una, para el raton. */
    private int x, y;
    private float paso;

    @Override protected void init() { ArcaneBridge.focus(this); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() { edad++; }

    private float angulo(int i) { return i * Mth.TWO_PI / gestos.size(); }

    @Override public void render(GuiGraphics g, int mx, int my, float parcial) {
        if (!titulo.isEmpty() || quien != null) { globo(g); return; }
        float t = edad + parcial, a = Mth.clamp(t / 5, 0, 1), k = 1 - (1 - a) * (1 - a), x = width / 2F, y = height / 2F - 14, r = Math.min(height * .30F, 84) * k;
        g.fill(0, 0, width, height, (int) (a * 0x80) << 24 | 0x0A0806);
        int tenue = color & 0xFFFFFF | 0x80000000;
        arco(g, x, y, r - .5F, r + .5F, 0, Mth.TWO_PI, tenue);
        arco(g, x, y, r * .46F, r * .46F + .8F, 0, Mth.TWO_PI, tenue);
        runas(g, x, y, r * .54F, -t * .008F, 14, "codecinisgrimo", tenue);
        int brasa = ClientBook.ember();
        for (int i = 0; i < gestos.size(); i++) {
            Gesto q = gestos.get(i);
            boolean aqui = i == cual, puede = q.brasa <= brasa && q.puede.getAsBoolean();
            float s = Mth.sin(angulo(i)), c = Mth.cos(angulo(i)), px = x + s * r, py = y - c * r, n = (aqui ? 21 : 17) * k;
            float[] h = hexagono(px, py, n);
            poligono(g, aqui ? 0xF03A2A1C : 0xE0181210, h);
            borde(g, h, aqui ? 1.6F : .9F, aqui ? color : puede ? tenue : APAGADO);
            g.pose().pushPose();
            g.pose().translate(px, py, 0);
            float e = aqui ? 1.25F : 1;
            g.pose().scale(e, e, 1);
            g.renderItem(q.icono, -8, -8);
            g.pose().popPose();
        }
        Gesto q = gestos.get(cual);
        Component nombre = Component.translatable(q.clave), dice = Component.translatable(q.clave + ".dice");
        Component falta = q.brasa > brasa ? Component.translatable("codecinis.gestos.falta", q.brasa) : q.brasa > 0 ? Component.translatable("codecinis.gestos.cuesta", q.brasa) : null;
        int yy = (int) Math.min(y + r + 26, height - 36), w = Math.max(font.width(nombre), Math.max(font.width(dice), falta == null ? 0 : font.width(falta))) / 2 + 10, alto = falta == null ? 22 : 33;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        poligono(g, 0xD0140E0A, x - w + 6, yy - 3, x + w, yy - 3, x + w - 6, yy + alto, x - w, yy + alto);
        raya(g, x - w + 6, yy - 3, x + w, yy - 3, 1, color);
        g.drawCenteredString(font, nombre, (int) x, yy, 0xFFFFFFFF);
        g.drawCenteredString(font, dice, (int) x, yy + 11, 0xFFF0E4D4);
        if (falta != null) g.drawCenteredString(font, falta, (int) x, yy + 22, q.brasa > brasa ? ROJO : AMBAR);
        g.pose().popPose();
    }

    private void ve(int i) { cual = Math.floorMod(i, gestos.size()); }

    /** El lugar que queda mas cerca de ese lado. */
    private void hacia(float x, float y) {
        int mejor = cual;
        float cuanto = -2;
        for (int i = 0; i < gestos.size(); i++) {
            float d = Mth.sin(angulo(i)) * x - Mth.cos(angulo(i)) * y;
            if (d > cuanto) { cuanto = d; mejor = i; }
        }
        ve(mejor);
    }

    private void confirma() {
        Gesto q = gestos.get(cual);
        RECUERDA.put(clave, q.clave);
        onClose();
        q.haz.run();
    }

    @Override public void pressRole(String papel) {
        switch (papel) {
            case "arriba" -> { if (titulo.isEmpty()) hacia(0, -1); else ve(cual - (gestos.size() > POR_FILA ? POR_FILA : 1)); }
            case "abajo" -> { if (titulo.isEmpty()) hacia(0, 1); else ve(cual + (gestos.size() > POR_FILA ? POR_FILA : 1)); }
            case "izquierda" -> ve(cual - 1);
            case "derecha" -> ve(cual + 1);
            case "aceptar" -> confirma();
            case "volver", "abrir" -> onClose();
            default -> { }
        }
    }

    @Override public boolean keyPressed(int tecla, int codigo, int extra) {
        if (BookClient.BOOKMARK_WHEEL.matches(tecla, codigo)) { onClose(); return true; }
        String papel = switch (tecla) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> "izquierda";
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> "derecha";
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> "arriba";
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> "abajo";
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> "aceptar";
            default -> null;
        };
        if (papel != null) { pressRole(papel); return true; }
        return super.keyPressed(tecla, codigo, extra);
    }

    @Override public void mouseMoved(double x, double y) {
        if (!titulo.isEmpty()) {
            int c = (int) Math.floor((x - this.x) / paso), f = (int) Math.floor((y - this.y) / paso), i = f * POR_FILA + c;
            if (c >= 0 && c < POR_FILA && f >= 0 && i < gestos.size()) cual = i;
            return;
        }
        double dx = x - width / 2.0, dy = y - (height / 2.0 - 14);
        if (dx * dx + dy * dy > 300) { double l = Math.sqrt(dx * dx + dy * dy); hacia((float) (dx / l), (float) (dy / l)); }
    }

    @Override public boolean mouseClicked(double x, double y, int boton) {
        if (boton == 0) confirma(); else onClose();
        return true;
    }
}
