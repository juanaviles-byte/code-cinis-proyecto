package com.codecinis.client.vacio;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.world.item.*;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix4f;

/**
 * El Hueco. En el casillero es un agujero: el borde dice la etapa, y lo de adentro va pegado a la pantalla y no al objeto, asi que al
 * moverlo se queda quieto, como al mirar por una ventana. Con el en la mano, el libro que acompana es el Libro que Falta.
 */
public final class DibujoHueco extends BlockEntityWithoutLevelRenderer {
    public static final IClientItemExtensions COMO = new IClientItemExtensions() { private DibujoHueco d; @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return d == null ? d = new DibujoHueco() : d; } };
    /** El borde en cada etapa. Al reves que cualquier libro: primero una esquina, despues entero, y despues empieza a faltar. */
    private static final String[][] BORDE = {
        {"................", "..aabb..........", "..abb...........", "..ab............", "..b.............", "..b.............", "................", "................", "................", "................", "................", "................", "................", "................", "................", "................"},
        {"................", "..aaabbaabbaaa..", "..abbbbbbbbbba..", "..ab########ba..", "..bb########bb..", "..ab########ba..", "..ab########bc..", "..bb########bcc.", "..ab########bcc.", "..ab########bc..", "..bb########bb..", "..ab########ba..", "..ab########ba..", "..abbbbbbbbbba..", "..aabbaaabbaaa..", "................"},
        {"................", "..aaabbaabbaaa..", "..abbbbbbbbbba..", "..ab########ba..", "..b##########b..", "..a##########a..", "..a##########c..", "..b##########cc.", "..a##########cc.", "..a##########c..", "..b##########b..", "..a##########a..", "..ab########ba..", "..abbbbbbbbbba..", "..aabbaaabbaaa..", "................"},
        {"................", "..aaab..bb..aa..", "..abb#######ba..", "..a##########...", "..b#############", "..a##########a..", "...##########c..", "...##########cc.", "..a##########cc.", "..a##########c..", "..b###########..", "...##########...", "..a#########b...", "..abb######b....", "..aab...bb......", "................"},
        {"................", "................", "................", "................", "................", ".............c..", "..b..........cc.", "..bb.........cc.", "..b..........c..", "..b.............", "..............b.", ".............bb.", "..............b.", "................", "................", "................"}};
    private DibujoHueco() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }

    @Override public void renderByItem(ItemStack s, ItemDisplayContext c, PoseStack p, MultiBufferSource b, int luz, int capa) {
        int e = Math.max(1, Math.min(5, s.hasTag() ? s.getTag().getInt("etapa") : 1)); // En la mano no hay nada que ver: el libro esta donde siempre va el libro.
        if (c != ItemDisplayContext.GUI) return;
        Matrix4f m = p.last().pose(); VertexConsumer q = b.getBuffer(RenderType.gui()); int px = Math.round(m.m30()), py = Math.round(m.m31()); String[] f = BORDE[e - 1];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { char k = f[y].charAt(x); if (k == '.') continue; int color = switch (k) { case 'a' -> 0xFFB8AE9E; case 'b' -> 0xFF8C8690; case 'c' -> 0xFF5E5A66; default -> fondo(px + x, py + y, x, y, e); }; float X = x / 16F, Y = 1 - (y + 1) / 16F, u = 1 / 16F; q.vertex(m, X, Y, .5F).color(color).endVertex(); q.vertex(m, X + u, Y, .5F).color(color).endVertex(); q.vertex(m, X + u, Y + u, .5F).color(color).endVertex(); q.vertex(m, X, Y + u, .5F).color(color).endVertex(); }
    }
    /** Lo de atras: casi nada. Unos puntos claros que estan en la pantalla, y desde la tercera etapa, paginas dentro de paginas. */
    private static int fondo(int px, int py, int x, int y, int e) {
        if (e >= 3) { int d = Math.min(Math.min(x - 3, 12 - x), Math.min(y - 3, 12 - y)); if (d >= 0 && d % 2 == 0 && d < 5) return 0xFF000000 | (0x24 - d * 5) * 0x010101 + 0x000004; }
        int h = (px * 73856093 ^ py * 19349663) >>> 3 & 63; return h == 0 ? 0xFFDCE8FF : h == 1 ? 0xFF4A5068 : 0xFF020206;
    }
}
