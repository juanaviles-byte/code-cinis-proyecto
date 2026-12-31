package com.codecinis.client.mas;

import com.codecinis.core.duelo.Naipes;
import com.codecinis.core.partes.Partes;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** Lo que un capitulo escrito en otro lado puede pedirle a los del Cuaderno. */
public final class Capitulo {
    private Capitulo() { }
    public static void cuerpo(GuiGraphics g, int x, int y, int w, int a, float t, String[] r) { Capitulos.cuerpo(g, x, y, w, a, t, r, Partes.Hecho.METAL, ""); }
    public static CompoundTag cartas() { return Capitulos.cartasDe(); }
    public static Component nombre(String id) { Naipes.Naipe n = Naipes.TODAS.get(id); return Component.literal(n == null ? id : n.nombre()); }
}
