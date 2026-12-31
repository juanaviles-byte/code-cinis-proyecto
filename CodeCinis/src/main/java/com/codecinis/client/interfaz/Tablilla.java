package com.codecinis.client.interfaz;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

/** Un aviso hecho con el material de la clase: su fondo, el canto de su inventario, su casilla y su pieza. */
public final class Tablilla {
    public static final int ANCHO = 172, ALTO = 34;
    private Tablilla() { }

    /** @return falso si esa clase no tiene hoja: quien lo pide dibuja el de siempre. */
    public static boolean dibuja(GuiGraphics g, int w, int brillo) {
        Hoja h = Hoja.de(Estado.clase()); if (h == null) return false;
        g.flush(); RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); Matrix4f a = g.pose().last().pose(); BufferBuilder b = Tesselator.getInstance().getBuilder(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        int q = ALTO - 8, y = 4;
        for (int x = 4; x < w - 4; x += Hoja.FONDO_W) BarraClase.cuadro(b, a, x, y, Math.min(Hoja.FONDO_W, w - 4 - x), q, 0, Hoja.FONDO_Y + 34, false);
        // El canto: el borde de arriba y el de abajo de su inventario; a los lados, el lomo y el broche.
        int iy = Hoja.INV_Y + Hoja.IY; for (int x = 4; x < w - 2; x += 80) { int n = Math.min(80, w - 2 - x); BarraClase.cuadro(b, a, x, 0, n, 4, Hoja.IX + 10, iy, false); BarraClase.cuadro(b, a, x, ALTO - 4, n, 4, Hoja.IX + 10, iy + 162, false); }
        BarraClase.cuadro(b, a, 0, 0, 14, ALTO, Hoja.IX - 10, iy + 60, false); BarraClase.cuadro(b, a, w - 5, 0, 5, ALTO, Hoja.IX + 171, iy + 110, false);
        BarraClase.cuadro(b, a, 15, 6, Hoja.MANO, Hoja.MANO, Hoja.MANO_X, Hoja.MANO_Y, false); BarraClase.manda(b, h);
        // Piedras de luz: tantas como pesa el logro.
        for (int i = 0; i < brillo; i++) { int x = w - 10 - i * 5, c = 0xFF000000 | h.granos[i % h.granos.length]; g.fill(x, 5, x + 1, 8, c); g.fill(x - 1, 6, x + 2, 7, c); g.fill(x, 6, x + 1, 7, -1); }
        RenderSystem.disableBlend(); return true;
    }
    /** Un color de la clase que se lee sobre su fondo. */
    public static int color() { Hoja h = Hoja.de(Estado.clase()); return h == null || h.granos.length == 0 ? 0xFFE0A0 : h.granos[1 % h.granos.length]; }
    public static int clase() { return Estado.clase(); }
}
