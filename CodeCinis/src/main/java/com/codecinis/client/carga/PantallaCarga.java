package com.codecinis.client.carga;

import com.codecinis.carga.*;
import com.codecinis.client.armadura.Vetas;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** La misma pantalla para todas, con los colores y las vetas de cada clase. Todo en píxeles planos. */
public final class PantallaCarga extends AbstractContainerScreen<CargaMenu> {
    private record Boton(String k, int x, int w, int que) { }
    private final int a, b; private final List<Boton> botones = new ArrayList<>(); private final long nace = Util.getMillis(); private int modo; private EditBox busca;

    public PantallaCarga(CargaMenu m, Inventory v, Component t) {
        super(m, v, t); int c = m.clase; a = Vetas.hay(c) ? Vetas.color(c, false) : 0x5C4024; b = Vetas.hay(c) ? Vetas.color(c, true) : 0xC8A878; imageWidth = 176; imageHeight = 30 + m.filas() * 18 + 16 + 82; inventoryLabelY = 30 + m.filas() * 18 + 6;
    }
    @Override protected void init() {
        super.init(); botones.clear(); int x = 8; if (menu.ordena) x = pon("ordena", x, 1); if (menu.marca) x = pon("marca", x, 2); if (menu.condena) x = pon("condena", x, 3); if (menu.suelta) x = pon("suelta", x, 4);
        if (menu.rango >= 3) { busca = new EditBox(font, leftPos + 100, topPos + 30 + menu.filas() * 18 + 3, 70, 11, Component.translatable("codecinis.carga.busca")); busca.setHint(Component.translatable("codecinis.carga.busca").withStyle(ChatFormatting.DARK_GRAY)); busca.setMaxLength(24); addRenderableWidget(busca); }
    }
    private int pon(String k, int x, int que) { int w = font.width(Component.translatable("codecinis.carga." + k)) + 8; botones.add(new Boton(k, x, w, que)); return x + w + 3; }

    private static int mezcla(int p, int q, float k) { int r = 0; for (int s = 0; s < 24; s += 8) r |= (int) Mth.lerp(k, p >> s & 255, q >> s & 255) << s; return 0xFF000000 | r; }
    private int abre() { return (int) Math.min(100, (Util.getMillis() - nace) * 100 / Abre.dura(menu.clase)); }

    @Override protected void renderBg(GuiGraphics g, float parcial, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight, fondo = mezcla(a, 0x14121A, .72F), borde = mezcla(a, 0x08070C, .35F), claro = mezcla(a, b, .45F);
        g.fill(x - 4, y - 4, x + w + 4, y + h + 4, 0xFF08070C); g.fill(x - 2, y - 2, x + w + 2, y + h + 2, borde); g.fill(x, y, x + w, y + h, fondo);
        for (int i = 0; i < 4; i++) { int ex = i % 2 == 0 ? x - 4 : x + w, ey = i < 2 ? y - 4 : y + h; g.fill(ex, ey, ex + 4, ey + 4, mezcla(a, b, .8F)); }
        if (Vetas.hay(menu.clase)) { ResourceLocation t = Vetas.textura(menu.clase, 0, (Util.getMillis() / 50) % 1000000); RenderSystem.enableBlend(); g.setColor(1, 1, 1, .55F); for (int i = 0; i < 11; i++) g.blit(t, x + i * 16, y, 16, 24, i % 2 == 0 ? 20 : 32, 20, 8, 12, 64, 32); g.setColor(1, 1, 1, 1); RenderSystem.disableBlend(); } g.fill(x, y + 24, x + w, y + 25, claro);
        for (Slot q : menu.slots) if (q.isActive()) { boolean mio = q instanceof CargaMenu.Fila, pen = mio && q.getContainerSlot() >= CargaMenu.CASILLAS; int p = mio && !pen ? menu.parte[q.getContainerSlot()] : 0, base = pen ? 0xFF4A2020 : mio ? mezcla(mezcla(a, b, .12F + p % 4 * .16F), 0x0C0A10, .55F) : mezcla(a, 0x0C0A10, .84F); int qx = x + q.x, qy = y + q.y; g.fill(qx - 1, qy - 1, qx + 17, qy + 17, pen ? 0xFF8A3A30 : mio ? mezcla(mezcla(a, b, .2F + p % 4 * .2F), 0x100E14, .35F) : borde); g.fill(qx, qy, qx + 16, qy + 16, base); if (mio && q.hasItem()) marcas(g, q, q.getItem()); }
        for (Boton q : botones) { boolean si = modo == q.que, en = mx >= x + q.x && mx < x + q.x + q.w && my >= y - 14 && my < y - 3; g.fill(x + q.x - 1, y - 15, x + q.x + q.w + 1, y - 4, 0xFF08070C); g.fill(x + q.x, y - 14, x + q.x + q.w, y - 4, si ? mezcla(a, b, .7F) : en ? mezcla(a, b, .35F) : borde); g.drawString(font, Component.translatable("codecinis.carga." + q.k), x + q.x + 4, y - 13, si ? 0xFF14121A : 0xFFE8E2D4, false); }
    }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        if (abre() < 100) return; String c = "" + menu.clase; int w = font.width(title); g.fill(5, 2, 11 + w, 13, 0xC0100E14); g.drawString(font, title, 8, 4, 0xFF000000 | mezcla(b, 0xFFFFFF, .35F), false); Component t = Component.translatable("codecinis.carga.abre." + c); float e = Math.min(1, 160F / font.width(t)); g.fill(5, 13, 11 + (int) (font.width(t) * e), 23, 0xC0100E14); g.pose().pushPose(); g.pose().translate(8, 14 + (1 - e) * 4, 0); g.pose().scale(e, e, 1); g.drawString(font, t, 0, 0, 0xFFB8B0A4, false); g.pose().popPose();
        cuentas(g); g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0xFFB8B0A4, false); if (menu.pendientes() > 0) g.drawString(font, Component.translatable("codecinis.carga.pendiente"), 180, 20, 0xFFE0907A, true);
        // Todavía es la bolsa: qué hay que hacer para que tome la forma de la clase, y cuánto va.
        String[] m = VistaCarga.mia.split(":"); if (menu.clase < 0 && m.length == 3 && !m[0].startsWith("-")) { int de = com.codecinis.carga.Datos.de(Integer.parseInt(m[0])).gana().veces(); var ls = font.split(Component.translatable("codecinis.carga.aun", Component.translatable("codecinis.carga.gana." + m[0]), Math.min(Integer.parseInt(m[2]), de), de), 250); int y = -7 - 10 * ls.size(); for (var l : ls) { g.drawString(font, l, (imageWidth - font.width(l)) / 2, y, 0xFFFFC860, true); y += 10; } }
        String k = "codecinis.carga.costo." + c; if (!menu.recibe) { Component d = com.codecinis.carga.Datos.de(menu.clase).costo().equals("agua_no") ? Component.translatable("codecinis.carga.debe.agua") : Component.translatable("codecinis.carga.debe", Component.translatable(k)); int y = imageHeight + 8; for (var l : font.split(d, 176)) { g.drawString(font, l, 0, y, 0xFFE0907A, true); y += 10; } }
    }
    private void marcas(GuiGraphics g, Slot q, ItemStack i) { CompoundTag t = i.hasTag() ? i.getTag().getCompound("cc_carga") : new CompoundTag(); int x = leftPos + q.x, y = topPos + q.y; if (t.getBoolean("x")) g.fill(x, y, x + 16, y + 16, 0x90B03030); if (t.getBoolean("q")) g.fill(x, y, x + 16, y + 16, 0x80803090); if (t.getBoolean("m")) { g.fill(x - 1, y - 1, x + 17, y, 0xFF000000 | b); g.fill(x - 1, y - 1, x, y + 17, 0xFF000000 | b); g.fill(x, y, x + 4, y + 4, 0xFF000000 | b); } }
    /** Las cuentas de verdad: un cajón guarda más de un montón. */
    private void cuentas(GuiGraphics g) {
        g.pose().pushPose(); g.pose().translate(0, 0, 260); String z = busca == null ? "" : busca.getValue().toLowerCase(Locale.ROOT).trim();
        for (Slot q : menu.slots) { if (!(q instanceof CargaMenu.Fila) || !q.isActive() || !q.hasItem()) continue; int n = menu.cuantas(q.getContainerSlot()); String k = n > 999 ? n / 1000 + "." + n % 1000 / 100 + "k" : "" + n; if (n > 1) { if (font.width(k) > 18) { g.pose().pushPose(); g.pose().translate(q.x + 17, q.y + 11, 0); g.pose().scale(.6F, .6F, 1); g.drawString(font, k, -font.width(k), 0, 0xFFFFFFFF, true); g.pose().popPose(); } else g.drawString(font, k, q.x + 17 - font.width(k), q.y + 9, 0xFFFFFFFF, true); } if (!z.isEmpty() && !q.getItem().getHoverName().getString().toLowerCase(Locale.ROOT).contains(z)) g.fill(q.x, q.y, q.x + 16, q.y + 16, 0xC014121A); }
        g.pose().popPose();
    }
    @Override public void render(GuiGraphics g, int mx, int my, float parcial) { renderBackground(g); super.render(g, mx, my, parcial); if (abre() < 100) { Abre.tapa(g, menu.clase, Math.min(1F, (Util.getMillis() - nace) / (float) Abre.dura(menu.clase)), leftPos, topPos, imageWidth, imageHeight, a, b, (brillo, par) -> mezcla(mezcla(a, b, brillo / 100F), 0x0C0A10, par == 0 ? .25F : .36F)); return; } renderTooltip(g, mx, my);
        // Sobre el nombre: qué da y qué cuesta.
        if (abre() == 100 && mx >= leftPos + 4 && mx < leftPos + 172 && my >= topPos + 1 && my < topPos + 24) { List<net.minecraft.util.FormattedCharSequence> l = new ArrayList<>(); for (String k : new String[] {"ventaja", "costo"}) { String c = "codecinis.carga." + k + "." + menu.clase; if (net.minecraft.client.resources.language.I18n.exists(c)) l.addAll(font.split(Component.translatable("codecinis.personaje." + k, Component.translatable(c)), 170)); } if (menu.pendientes() > 0) l.addAll(font.split(Component.translatable("codecinis.carga.pendiente.dice"), 170)); if (!l.isEmpty()) g.renderTooltip(font, l, mx, my); } }
    @Override protected List<Component> getTooltipFromContainerItem(ItemStack i) {
        List<Component> l = new ArrayList<>(super.getTooltipFromContainerItem(i)); if (!(hoveredSlot instanceof CargaMenu.Fila) || !i.hasTag() || !i.getTag().contains("cc_carga")) return l; CompoundTag t = i.getTag().getCompound("cc_carga");
        if (t.contains("d")) l.add(Component.translatable("codecinis.carga.dia", t.getInt("d") + 1, Component.translatable(Util.makeDescriptionId("biome", new ResourceLocation(t.getString("b").isEmpty() ? "minecraft:plains" : t.getString("b"))))).withStyle(ChatFormatting.GRAY)); for (String[] q : new String[][] {{"m", "marcada"}, {"x", "condenada"}, {"q", "maldito"}}) if (t.getBoolean(q[0])) l.add(Component.translatable("codecinis.carga." + q[1]).withStyle(ChatFormatting.GOLD)); return l;
    }

    // ------------------------------------------------------------------ tocar

    private void manda(int q) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId, q); }
    @Override public boolean mouseClicked(double mx, double my, int boton) {
        for (Boton q : botones) if (mx >= leftPos + q.x && mx < leftPos + q.x + q.w && my >= topPos - 15 && my < topPos - 3) { minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, .4F)); if (q.que == 1) manda(CargaMenu.ORDENA); else if (q.que == 4) manda(CargaMenu.SUELTA); else modo = modo == q.que ? 0 : q.que; return true; } return super.mouseClicked(mx, my, boton);
    }
    @Override protected void slotClicked(Slot q, int k, int boton, ClickType tipo) { if (modo > 1 && q instanceof CargaMenu.Fila && k < CargaMenu.CASILLAS && q.hasItem()) { manda((modo == 2 ? CargaMenu.MARCA : CargaMenu.CONDENA) + k); return; } super.slotClicked(q, k, boton, tipo); }
    @Override protected boolean hasClickedOutside(double mx, double my, int x, int y, int boton) { return super.hasClickedOutside(mx, my, x, y, boton) && !(my < topPos && my > topPos - 18) && !(mx > leftPos + imageWidth && mx < leftPos + imageWidth + 26); }
    @Override public boolean keyPressed(int k, int scan, int mods) { if (busca != null && busca.isFocused() && k != GLFW.GLFW_KEY_ESCAPE) { busca.keyPressed(k, scan, mods); return true; } if (VistaCarga.ABRE.matches(k, scan)) { onClose(); return true; } return super.keyPressed(k, scan, mods); }
}
