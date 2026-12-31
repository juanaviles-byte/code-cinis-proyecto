package com.codecinis.client.mas;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.*;
import com.codecinis.client.cuerpos.Grano;
import com.codecinis.client.maestro.VistaMaestro;
import com.codecinis.core.micelio.Ramas;
import com.codecinis.hilo.Hilo;
import com.codecinis.maestro.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;

/** La rueda con ordenes y poderes, la hoja que explica como crecen, y las esporas a la vista sobre los enemigos. */
public final class Hongos {
    private static CompoundTag son = new CompoundTag();
    private Hongos() { }
    static void suma() { Hilo.escucha("micelio", t -> son = t); Cuaderno.suma("hongos", VistaMaestro::es, Hongos::hoja, () -> Hilo.pide("micelio")); }
    private static RuedaDeGestos.Gesto orden(String c, Item i, Maestro.Accion a) { return new RuedaDeGestos.Gesto("codecinis.micelio.r." + c, new ItemStack(i), 0, () -> true, () -> RedMaestro.pide(a)); }
    private static RuedaDeGestos.Gesto poder(String c, Item i, int brasa, int n) { return new RuedaDeGestos.Gesto("codecinis.micelio.r." + c, new ItemStack(i), brasa, () -> true, () -> Hilo.pide("micelio", "poder", n)); }
    public static void rueda() { RuedaDeGestos.abre("codecinis.maestro.rueda", 0xD8B070, List.of(orden("sigueme", Items.LEAD, Maestro.Accion.SIGUEME), poder("nube", Items.PUFFERFISH, 15, 0), orden("cuida", Items.SHIELD, Maestro.Accion.CUIDA), poder("anillo", Items.RED_MUSHROOM, 20, 1), orden("vuelve", Items.ENDER_PEARL, Maestro.Accion.VUELVE), poder("red", Items.COBWEB, 15, 2), orden("busca", Items.CHEST, Maestro.Accion.BUSCA), new RuedaDeGestos.Gesto("codecinis.micelio.r.hoja", new ItemStack(Items.BOOK), 0, () -> true, () -> BookScreen.capitulo("hongos", "")))); }

    private static List<Renglon> hoja() {
        List<Renglon> l = new ArrayList<>(); ListTag s = son.getList("son", Tag.TAG_COMPOUND); String[] orden = {"sigue", "cuida", "busca", "espera"};
        for (int i = 0; i < s.size(); i++) { CompoundTag q = s.getCompound(i); int e = q.getInt("etapa"), f = q.getInt("faltan"), va = q.getInt("lecciones"); Renglon r = renglon("codecinis.micelio.etapa." + Ramas.ETAPA[Mth.clamp(e, 0, 3)]).valor((int) q.getFloat("vida") + "/" + (int) q.getFloat("entera")).color(q.getBoolean("caido") ? 0xA82818 : INK).icono(new ItemStack(q.getInt("hongo") % 2 == 0 ? Items.BROWN_MUSHROOM : Items.RED_MUSHROOM)); r.dice(q.getBoolean("caido") ? "codecinis.micelio.caido" : "codecinis.micelio.orden." + orden[Mth.clamp(q.getInt("orden"), 0, 3)]); if (f > 0) r.dice("codecinis.micelio.lecciones", va, f); l.add(r); com.codecinis.client.maestro.VistaHongosGrandes.tamano(l, q); }
        l.add(renglon("codecinis.micelio.como").titulo()); for (String k : new String[] {"crece", "come", "cura", "queda", "esporas", "poderes", "siembra", "cae"}) l.add(renglon("codecinis.micelio.t." + k).dice("codecinis.micelio.t." + k + ".dice")); l.add(renglon("codecinis.maestro.mezclar").dice("codecinis.maestro.mezclar.dice")); return l;
    }
    /** Las esporas se ven: puntos claros pegados al enemigo, mas mientras mas lleva. */
    static void pasa() {
        Minecraft m = Minecraft.getInstance(); if (m.level == null) return; for (int id : VistaMaestro.conEsporas()) { int n = VistaMaestro.cuantas(id); Entity q = m.level.getEntity(id); if (q == null) continue; for (int i = 0; i < n; i++) if (m.level.random.nextInt(4) == 0) { float a = i * 1.05F + q.tickCount * .02F, w = q.getBbWidth() * .62F; Grano.suelta(m.level, q.getX() + Mth.cos(a) * w, q.getY() + q.getBbHeight() * (.25 + .12 * i), q.getZ() + Mth.sin(a) * w, 0, .004, 0, i % 2 == 0 ? 0xF0D890 : 0xE8A860, .06F, 0, 8, i % 3 == 0); } }
    }
}
