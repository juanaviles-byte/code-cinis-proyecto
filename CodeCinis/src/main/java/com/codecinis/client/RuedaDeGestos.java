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

    private static final java.util.Map<String, Integer> RECUERDA = new java.util.HashMap<>();
    private final List<Gesto> gestos;
    private final String clave;
    private final int color;
    private int cual;
    private float edad;

    private RuedaDeGestos(String clave, int color, List<Gesto> gestos) {
        super(Component.translatable(clave));
        this.clave = clave;
        this.color = 0xFF000000 | color;
        this.gestos = gestos;
        cual = Math.min(gestos.size() - 1, RECUERDA.getOrDefault(clave, 0));
    }

    public static void abre(String clave, int color, List<Gesto> gestos) {
        if (gestos.isEmpty()) return;
        Minecraft.getInstance().setScreen(new RuedaDeGestos(clave, color, gestos));
    }

    @Override protected void init() { ArcaneBridge.focus(this); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() { edad++; }

    private float angulo(int i) { return i * Mth.TWO_PI / gestos.size(); }

    @Override public void render(GuiGraphics g, int mx, int my, float parcial) {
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
        RECUERDA.put(clave, cual);
        Gesto q = gestos.get(cual);
        onClose();
        q.haz.run();
    }

    @Override public void pressRole(String papel) {
        switch (papel) {
            case "arriba" -> hacia(0, -1);
            case "abajo" -> hacia(0, 1);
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
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE -> "aceptar";
            default -> null;
        };
        if (papel != null) { pressRole(papel); return true; }
        return super.keyPressed(tecla, codigo, extra);
    }

    @Override public void mouseMoved(double x, double y) {
        double dx = x - width / 2.0, dy = y - (height / 2.0 - 14);
        if (dx * dx + dy * dy > 300) { double l = Math.sqrt(dx * dx + dy * dy); hacia((float) (dx / l), (float) (dy / l)); }
    }

    @Override public boolean mouseClicked(double x, double y, int boton) {
        if (boton == 0) confirma(); else onClose();
        return true;
    }
}
