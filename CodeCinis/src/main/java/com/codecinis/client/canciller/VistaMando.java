package com.codecinis.client.canciller;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.canciller.Mando;
import com.codecinis.core.guerra.Batalla.Cual;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/** Lo de la mesa de mando que va en el libro, y lo que se conecta de este lado. */
public final class VistaMando {
    private static final String T = "codecinis.guerra."; private static CompoundTag son = new CompoundTag(); private static boolean seguro; private VistaMando() { }
    static void conecta(IEventBus bus) { bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(Mando.TROPA.get(), DibujoTropa::new)); Hilo.escucha("guerra", t -> { if (t.getString("que").equals("son")) { son = t; seguro = false; } else MesaMando.llega(t); }); }
    static void sale() { son = new CompoundTag(); }
    static void pide(String que, boolean practica) { CompoundTag t = new CompoundTag(); t.putString("hace", que); t.putBoolean("p", practica); Hilo.pide("guerra", t); }
    private static void abre(boolean practica) { MesaMando.delLibro = true; Minecraft.getInstance().setScreen(null); pide("abre", practica); }

    static List<Renglon> hoja() {
        List<Renglon> l = new ArrayList<>(); l.add(renglon(T + "titulo").titulo()); if (son.getBoolean("viene")) { Component r = Component.translatable("codecinis.canciller.rumbo." + son.getInt("rumbo")); boolean va = son.getBoolean("empezo"); l.add(renglon(T + (va ? "h.sigue" : "h.viene")).color(EMBER).chico(new ItemStack(Items.IRON_SWORD)).valor(va ? Component.translatable(T + "h.jornada", son.getInt("j")) : Component.empty()).dice(Component.translatable(T + (va ? "h.sigue.dice" : "h.viene.dice"), r)).haz(T + "h.abre", () -> abre(false)).otra(T + (seguro ? "h.seguro" : "h.retira"), () -> { if (seguro) pide("rinde", false); seguro = !seguro; })); }
        else l.add(renglon(T + "h.nadie").color(INK).chico(new ItemStack(Items.IRON_SWORD)).dice(T + "h.nadie.dice"));
        l.add(renglon(T + "h.practica").chico(new ItemStack(Items.FILLED_MAP)).dice(T + "h.practica.dice").haz(T + (son.getBoolean("practica") ? "h.continua" : "h.abre"), () -> abre(true)).otra(T + "h.otra", () -> { MesaMando.delLibro = true; Minecraft.getInstance().setScreen(null); pide("practica", true); }));
        if (son.getBoolean("aqui")) { int[] v = son.getIntArray("leva"), m = son.getIntArray("malos"); Renglon r = renglon(T + "h.leva").valor("" + v.length).alto(22).dibujo((g, x, y, w, h, t) -> fila(g, x, y, w, v, m)).dice(T + (son.getBoolean("jurados") ? "h.leva.trato" : "h.leva.dice")); if (m.length > 0) r.dice(Component.translatable(T + (m.length == 1 ? "h.herido" : "h.heridos"), m.length)); l.add(r); }
        if (son.getInt("ganadas") + son.getInt("perdidas") > 0) l.add(renglon(T + "h.van").valor(son.getInt("ganadas") + " / " + son.getInt("perdidas")).color(FADED).dice(T + "h.van.dice")); return l;
    }
    /** La gente que saldria hoy; los que se estan curando, apagados. */
    private static void fila(GuiGraphics g, int x, int y, int w, int[] v, int[] m) { int n = v.length + m.length, p = Math.min(18, w / Math.max(1, n)); int a = x + (w - n * p) / 2; for (int i = 0; i < n; i++) { int e = i < v.length ? v[i] : m[i - v.length]; if (e >= Cual.values().length) continue; if (i >= v.length) g.setColor(.6F, .5F, .45F, .55F); com.mojang.blaze3d.systems.RenderSystem.enableBlend(); g.blit(MesaMando.HOJA, a + i * p, y + 2, 16, 16, e * 16, 0, 16, 16, 128, 64); g.setColor(1, 1, 1, 1); } }
    /** Lo primero que dice el libro al abrirlo, si viene alguien. */ public static Renglon ahora() { boolean va = son.getBoolean("empezo"); return !son.getBoolean("viene") ? null : renglon(T + (va ? "h.sigue" : "h.viene")).chico(new ItemStack(Items.IRON_SWORD)).dice(Component.translatable(T + (va ? "h.sigue.dice" : "h.viene.dice"), Component.translatable("codecinis.canciller.rumbo." + son.getInt("rumbo")))); }
    static List<Renglon> como() { List<Renglon> l = new ArrayList<>(); l.add(renglon(T + "c.titulo").titulo()); for (String k : new String[] {"ordena", "postura", "puestos", "aguante", "ver", "cortar", "gente"}) l.add(renglon(T + "c." + k).dice(T + "c." + k + ".dice")); return l; }
}
