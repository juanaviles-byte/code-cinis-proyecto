package com.codecinis.client.mas;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.armadura.Traje;
import com.codecinis.client.armadura.CapaArmadura;
import com.codecinis.manos.Manos;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;

/** El diseño de la clase se mira en el libro, entero o por piezas. En el cuerpo solo se ve lo fabricado. */
final class PaginaTraje {
    private static final EquipmentSlot[] LUGAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final ItemStack[] BASE = {new ItemStack(Items.IRON_HELMET), new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Items.IRON_LEGGINGS), new ItemStack(Items.IRON_BOOTS)};
    private PaginaTraje() { }
    static void suma() { Cuaderno.suma("personaje", () -> clase() >= 0, PaginaTraje::hoja, null); }
    private static int clase() { LocalPlayer p = Minecraft.getInstance().player; return p == null ? -1 : CapaArmadura.clase(p); }

    private static List<Renglon> hoja() {
        List<Renglon> l = new ArrayList<>(); LocalPlayer p = Minecraft.getInstance().player; int c = clase(); if (p == null || c < 0) return l; int van = 0; for (EquipmentSlot q : LUGAR) if (Traje.lleva(p, q, c)) van++;
        l.add(renglon("codecinis.personaje.entero").color(EMBER).valor(van + "/4").dibujo((g, x, y, w, h, t) -> figura(g, x, y, w, h, t, c, -1)).dice(van == 4 ? "codecinis.personaje.listo" : "codecinis.personaje.dice")); l.get(0).altoDibujo = 72;
        for (int i = 0; i < 4; i++) { int k = i; boolean si = Traje.lleva(p, LUGAR[i], c); Renglon r = renglon("codecinis.personaje.pieza." + i).valor(si ? "✔" : "").color(si ? EMBER : INK).icono(BASE[i]).dibujo((g, x, y, w, h, t) -> figura(g, x, y, w, h, t, c, k)); if (si) r.dice("codecinis.traje.puesto"); else r.dice("codecinis.personaje.como", Manos.suyo(c).getHoverName(), Traje.material(c)); r.altoDibujo = 62; l.add(r); }
        l.add(renglon("codecinis.personaje.armadura").titulo());
        for (int i = 0; i < 4; i++) l.add(renglon("codecinis.personaje.pieza." + i).icono(p.getItemBySlot(LUGAR[i]).isEmpty() ? BASE[i] : p.getItemBySlot(LUGAR[i])).dice("codecinis.armadura.dice", Component.translatable("codecinis.armadura.cuando." + LUGAR[i].getName()), Component.translatable("codecinis.armadura.hace." + c)));
        if (net.minecraft.client.resources.language.I18n.exists("codecinis.carga.nombre." + c)) { l.add(renglon("codecinis.personaje.carga").titulo()); Renglon r = renglon("codecinis.carga.nombre." + c).dice("codecinis.carga.abre." + c); for (String k : new String[] {"ventaja", "costo", "gana"}) if (net.minecraft.client.resources.language.I18n.exists("codecinis.carga." + k + "." + c)) r.dice("codecinis.personaje." + k, Component.translatable("codecinis.carga." + k + "." + c)); l.add(r); }
        l.add(renglon("codecinis.aspecto").valor(Component.translatable(com.codecinis.client.aspecto.Aspecto.propio() ? "codecinis.aspecto.mod" : "codecinis.aspecto.cuenta")).dibujo((g, x, y, w, h, t) -> figura(g, x, y, w, h, t, -1, 9)).dice("codecinis.aspecto.dice").haz("codecinis.cuaderno.cambia", com.codecinis.client.aspecto.Aspecto::cambia));
        return l;
    }

    /** Para la tableta: qué piezas de su clase tiene, puestas o guardadas, de qué es su armadura y cómo va su carga. */
    static void paraNexo(java.util.Map<String, Object> m) {
        LocalPlayer p = Minecraft.getInstance().player; int c = clase(); StringBuilder t = new StringBuilder(), a = new StringBuilder();
        for (int i = 0; i < 4; i++) { boolean si = c >= 0 && Traje.lleva(p, LUGAR[i], c); if (c >= 0 && !si) for (ItemStack s : p.getInventory().items) if (Traje.de(s) == c && s.getItem() instanceof net.minecraft.world.item.ArmorItem q && q.getEquipmentSlot() == LUGAR[i]) si = true; t.append(si ? 1 : 0); a.append(i == 0 ? "" : ",").append(p.getItemBySlot(LUGAR[i]).getItem() instanceof net.minecraft.world.item.ArmorItem q ? q.getMaterial().getName() : ""); }
        m.put("traje", c < 0 ? "" : c + ":" + t); m.put("armadura", a.toString()); m.put("carga", com.codecinis.client.carga.VistaCarga.mia);
    }

    /** El propio jugador, vestido un momento solo para el dibujo. Pase lo que pase, su armadura vuelve a su lugar. */
    private static void figura(GuiGraphics g, int x, int y, int w, int h, float t, int clase, int sola) {
        LocalPlayer p = Minecraft.getInstance().player; if (p == null || h < 24) return; ItemStack[] antes = new ItemStack[4]; float a = p.yBodyRot, b = p.getYRot(), c = p.getXRot(), d = p.yHeadRotO, e = p.yHeadRot, f = p.yBodyRotO, o = p.yRotO, u = p.xRotO;
        for (int i = 0; i < 4; i++) antes[i] = p.getInventory().armor.get(3 - i);
        try {
            for (int i = 0; i < 4; i++) { ItemStack s = ItemStack.EMPTY; if (sola < 0 || sola == i) { s = BASE[i].copy(); s.getOrCreateTag().putInt(Traje.MARCA, clase); } p.getInventory().armor.set(3 - i, s); }
            float gira = 180 + 28 + (float) Math.sin(t / 45) * 150; p.yBodyRot = p.yBodyRotO = gira; p.setYRot(gira); p.yRotO = gira; p.setXRot(4); p.xRotO = 4; p.yHeadRot = p.yHeadRotO = gira;
            InventoryScreen.renderEntityInInventory(g, x + w / 2, y + h - 3, Math.max(10, (int) (h / 2.35F)), new Quaternionf().rotateZ((float) Math.PI), null, p);
        } finally { for (int i = 0; i < 4; i++) p.getInventory().armor.set(3 - i, antes[i]); p.yBodyRot = a; p.setYRot(b); p.setXRot(c); p.yHeadRotO = d; p.yHeadRot = e; p.yBodyRotO = f; p.yRotO = o; p.xRotO = u; }
    }
}
