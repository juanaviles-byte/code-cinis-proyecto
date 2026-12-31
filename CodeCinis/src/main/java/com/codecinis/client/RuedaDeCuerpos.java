package com.codecinis.client;

import static com.codecinis.client.cuerpos.Trazos.*;

import com.codecinis.client.cuerpos.HudCuerpos;
import com.codecinis.client.cuerpos.Piezas;
import com.codecinis.client.cuerpos.VistaCuerpos;
import com.codecinis.core.cuerpos.Cambio.Fase;
import com.codecinis.core.cuerpos.Cuerpo;
import com.codecinis.cuerpos.RedCuerpos;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Una sola rueda para los dos usos de la arena: a la izquierda, a quién llamar; a la derecha, en qué convertirse. Se maneja
 * como la de bestias: no pausa, se apunta con el stick o la cruceta y se confirma. Nada se elige al soltar.
 */
public final class RuedaDeCuerpos extends Screen implements ArcaneBridge.RoleScreen {
    /** Los que esa clase puede llamar. Lo pone la clase; sin nadie, la izquierda queda vacía. */
    public interface Corte {
        int cuantos();
        Component nombre(int i);
        int punados(int i);
        void llama(int i);
        void dibuja(int i, PoseStack pila, MultiBufferSource b, int luz, float t);
        /** Alto del dibujo, en bloques. */
        float alto(int i);
    }

    @Nullable public static Corte corte;
    private static final int LADO = 3, FALTA = 0xFF8C7A9C;
    /** 0 a 2, a la izquierda de arriba abajo; 3 a 5, a la derecha. Se recuerda mientras dure el juego. */
    private static int cual = 3;
    /** Los cuerpos no caben de una vez: a la derecha se ven tres y el resto corre al bajar o subir. */
    private static int corre;
    private static Cuerpo elegido(int i) { return i < LADO ? null : Cuerpo.de(i - LADO + corre); }
    private float edad;

    public RuedaDeCuerpos() { super(Component.translatable("codecinis.cuerpos.rueda")); }

    @Override protected void init() { ArcaneBridge.focus(this); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() { edad++; }

    private static boolean hay(int i) { return i < LADO ? corte != null && i < corte.cuantos() : elegido(i) != null; }
    private static int punados(int i) { return i < LADO ? corte.punados(i) : elegido(i).punados; }

    /** Ya tiene otro cuerpo: el lado derecho sirve para volver. */
    private static boolean cambiado() {
        VistaCuerpos.V v = VistaCuerpos.mia();
        return v != null && v.fase() == Fase.DENTRO;
    }

    private static boolean alcanza(int i) { return i >= LADO && cambiado() || HudCuerpos.libres.getAsInt() >= punados(i); }

    /** Cada lugar en el anillo, de arriba abajo: 42, 90 y 138 grados a la derecha, y los mismos a la izquierda. */
    private static float angulo(int i) { return (i < LADO ? 318 - i * 48 : 42 + (i - LADO) * 48) * Mth.DEG_TO_RAD; }

    private float radio() { return Math.min(height * .34F, 100); }

    @Override public void render(GuiGraphics g, int mx, int my, float parcial) {
        float t = edad + parcial, a = Mth.clamp(t / 5, 0, 1), k = 1 - (1 - a) * (1 - a), x = width / 2F, y = height / 2F - 14, r = radio() * k;
        g.fill(0, 0, width, height, (int) (a * 0x90) << 24 | 0x0A0614);
        Cuerpo c = elegido(cual);
        int luz = c == null ? VIOLETA : 0xFF000000 | c.brillo;
        arco(g, x, y, r - .5F, r + .5F, 0, Mth.TWO_PI, 0x90A86EFF);
        arco(g, x, y, r * .56F, r * .56F + .8F, 0, Mth.TWO_PI, 0x70A86EFF);
        for (int i = 0; i < 48; i++) {
            float q = i * Mth.TWO_PI / 48 + t * .004F;
            arco(g, x, y, r * .60F, r * (i % 4 == 0 ? .66F : .63F), q, q + .02F, 0x80B8F0FF);
        }
        runas(g, x, y, r * .50F, -t * .008F, 14, "codecinisgrimo", 0x90C8A0FF);
        titulo(g, "codecinis.cuerpos.llamar", x - r * .92F, y - r * .98F, cual < LADO, true);
        titulo(g, "codecinis.cuerpos.ser", x + r * .92F, y - r * .98F, cual >= LADO, false);
        // Hay mas arriba o mas abajo: una punta a cada lado y donde va de los que hay.
        float fx = x + r * 1.42F;
        if (corre > 0) poligono(g, CLARO, fx - 5, y - r * .60F, fx, y - r * .60F - 6, fx, y - r * .60F - 6, fx + 5, y - r * .60F);
        if (corre < Cuerpo.cuantos() - LADO) poligono(g, CLARO, fx - 5, y + r * .60F, fx + 5, y + r * .60F, fx, y + r * .60F + 6, fx, y + r * .60F + 6);
        for (int i = 0; i < Cuerpo.cuantos(); i++) { float py = y - r * .42F + i * r * .84F / (Cuerpo.cuantos() - 1); int m = i >= corre && i < corre + LADO ? CLARO : APAGADO; g.fill((int) fx - 1, (int) py - 1, (int) fx + 2, (int) py + 2, m); }
        for (int i = 0; i < LADO * 2; i++) if (hay(i)) lugar(g, i, x, y, r, k, t, luz);
        if (hay(cual)) {
            dibuja(g, cual, x, y + r * .36F, r * .74F, t * .03F, t, 160);
            datos(g, x, y + r, luz);
        }
    }

    private void titulo(GuiGraphics g, String clave, float x, float y, boolean aqui, boolean derecha) {
        Component c = Component.translatable(clave);
        g.drawString(font, c, (int) (derecha ? x - font.width(c) : x), (int) y, aqui ? CLARO : FALTA, true);
    }

    private void lugar(GuiGraphics g, int i, float x, float y, float r, float k, float t, int luz) {
        boolean aqui = i == cual, puede = alcanza(i);
        float q = angulo(i), s = Mth.sin(q), c = Mth.cos(q), px = x + s * r, py = y - c * r, n = (aqui ? 25 : 21) * k;
        int borde = aqui ? luz : puede ? VIOLETA : APAGADO;
        raya(g, x + s * r * .68F, y - c * r * .68F, x + s * (r - n), y - c * (r - n), 1, borde);
        float[] h = hexagono(px, py, n);
        poligono(g, aqui ? 0xF0342250 : 0xE0160F24, h);
        borde(g, h, aqui ? 1.6F : .9F, borde);
        dibuja(g, i, px, py + n * .60F, n * 1.25F, aqui ? .5F + Mth.sin(t * .05F) * .3F : .45F, t, 60);
        // Lo que cuesta, en puñados: una marca por cada uno, bajo el hexágono.
        int p = punados(i);
        for (int j = 0; j < p; j++) g.fill((int) (px - p * 2 + j * 4), (int) (py + n + 1), (int) (px - p * 2 + j * 4 + 3), (int) (py + n + 4), puede ? 0xFFDECEA8 : ROJO);
    }

    private void datos(GuiGraphics g, float x, float abajo, int luz) {
        Cuerpo c = elegido(cual);
        Component nombre, dice;
        if (c == null) {
            nombre = corte.nombre(cual);
            dice = Component.translatable("codecinis.cuerpos.llama");
        } else if (cambiado()) {
            nombre = Component.translatable("codecinis.cuerpos.volver");
            dice = Component.translatable("codecinis.cuerpos.volver.dice");
        } else {
            String id = "codecinis.cuerpos." + c.id();
            nombre = Component.translatable(id);
            dice = Component.translatable(id + ".l2");
        }
        Component avisa = c != null && cambiado() ? null
                : !alcanza(cual) ? Component.translatable("codecinis.cuerpos.no.sin_arena") : c == null ? null : Component.translatable("codecinis.cuerpos.duele." + VistaCuerpos.confianza(c));
        int y = (int) Math.min(abajo + 4, height - 36), w = Math.max(font.width(nombre), Math.max(font.width(dice), avisa == null ? 0 : font.width(avisa))) / 2 + 10;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        poligono(g, 0xD0100A1C, x - w + 6, y - 3, x + w, y - 3, x + w - 6, y + (avisa == null ? 21 : 32), x - w, y + (avisa == null ? 21 : 32));
        raya(g, x - w + 6, y - 3, x + w, y - 3, 1, luz);
        centra(g, nombre, x, y, 0xFFFFFFFF);
        centra(g, dice, x, y + 11, 0xFFE8DEF4);
        if (avisa != null) centra(g, avisa, x, y + 22, AMBAR);
        g.pose().popPose();
    }

    private void centra(GuiGraphics g, Component c, float x, int y, int color) {
        FormattedCharSequence s = c.getVisualOrderText();
        g.drawString(font, s, (int) (x - font.width(s) / 2F), y, color, false);
    }

    private static float alto(int i) { return i < LADO ? corte.alto(i) : switch (elegido(i)) { case YUNQUE -> 2.9F; case ESCRIBA -> 1.6F; case TORRE -> 3.1F; case ENJAMBRE, RASTRO -> 2.2F; default -> 2.5F; }; }

    /** El modelo, dentro de la interfaz y sin crear ningún ser. {@code cabe}: el alto que puede ocupar. */
    private static void dibuja(GuiGraphics g, int i, float x, float y, float cabe, float giro, float t, float z) {
        float k = cabe / alto(i);
        PoseStack p = g.pose();
        p.pushPose();
        p.translate(x, y, z);
        p.scale(k, k, -k);
        p.mulPose(Axis.XP.rotation(.12F));
        p.mulPose(Axis.YP.rotation(giro));
        p.translate(0, -1.5F, 0);
        g.flush();
        Lighting.setupForEntityInInventory();
        MultiBufferSource.BufferSource b = g.bufferSource();
        if (i < LADO) {
            corte.dibuja(i, p, b, LightTexture.FULL_BRIGHT, t);
        } else {
            Piezas c = Piezas.de(elegido(i).id());
            c.limpia();
            c.gira("brazo_d", 0, 0, .1F + Mth.sin(t * .09F) * .03F);
            c.gira("brazo_i", 0, 0, -.1F - Mth.sin(t * .09F) * .03F);
            c.todo.render(p, b.getBuffer(c.tipo), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            c.brillo.render(p, b.getBuffer(c.luz), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        g.flush();
        Lighting.setupFor3DItems();
        p.popPose();
    }

    // ---------------------------------------------------------------- elegir

    private static void ve(int i) { if (i >= 0 && i < LADO * 2 && hay(i)) cual = i; }

    private void confirma() {
        if (!hay(cual)) return;
        if (cual < LADO) corte.llama(cual);
        else RedCuerpos.pide(cambiado() ? RedCuerpos.VUELVE : cual - LADO + corre);
        onClose();
    }

    @Override public void pressRole(String papel) {
        int fila = cual % LADO;
        switch (papel) {
            case "arriba" -> { if (fila > 0) ve(cual - 1); else if (cual >= LADO && corre > 0) corre--; }
            case "abajo" -> { if (fila < LADO - 1) ve(cual + 1); else if (cual >= LADO && corre < Cuerpo.cuantos() - LADO) corre++; }
            case "izquierda" -> ve(fila);
            case "derecha" -> ve(fila + LADO);
            case "aceptar" -> confirma();
            case "volver", "abrir" -> onClose();
            default -> { }
        }
    }

    @Override public boolean keyPressed(int tecla, int codigo, int extra) {
        if (BookClient.BOOKMARK_WHEEL.matches(tecla, codigo)) {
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
        double x = mx - width / 2.0, y = my - height / 2.0 + 14;
        if (x * x + y * y < 34 * 34) return;
        double a = Mth.atan2(x, -y), mejor = 9;
        int va = cual;
        for (int i = 0; i < LADO * 2; i++) {
            double d = Math.abs(Math.IEEEremainder(a - angulo(i), Math.PI * 2));
            if (hay(i) && d < mejor) {
                mejor = d;
                va = i;
            }
        }
        cual = va;
    }

    @Override public boolean mouseScrolled(double x, double y, double d) { cual = Math.max(cual, LADO); corre = Mth.clamp(corre - (int) Math.signum(d), 0, Cuerpo.cuantos() - LADO); return true; }

    @Override public boolean mouseClicked(double x, double y, int boton) {
        if (boton == 0) confirma(); else onClose();
        return true;
    }

    /** Si el libro está abierto, lo guarda. */
    public static void guardaElLibro() { if (ClientBook.isActive()) ClientBook.toggle(Minecraft.getInstance().player); }

    /** Abre la rueda si la clase toma cuerpos y no se está cambiando justo ahora. */
    public static boolean abre() {
        VistaCuerpos.V v = VistaCuerpos.mia();
        if (HudCuerpos.libres.getAsInt() < 0 || v != null && v.fase() != Fase.DENTRO) return false;
        if (!hay(cual)) cual = LADO;
        Minecraft.getInstance().setScreen(new RuedaDeCuerpos());
        return true;
    }
}
