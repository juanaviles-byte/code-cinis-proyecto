package com.codecinis.client.mas;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.interfaz.Estado;
import com.codecinis.client.mascara.*;
import com.codecinis.core.mascara.Marcas;
import com.codecinis.hilo.Hilo;
import com.codecinis.manos.Manos;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;

/** Las marcas y la grieta. Este capítulo existe solo para quien ya la lleva. */
final class PaginaMascara {
    private static CompoundTag t = new CompoundTag();
    private PaginaMascara() { }
    static void suma() { Hilo.escucha("marcas", x -> t = x); Cuaderno.suma("rostro", () -> t.getBoolean("lleva"), PaginaMascara::hoja, () -> pide("mira", -1)); }
    static void olvida() { t = new CompoundTag(); }
    private static void pide(String hace, int c) { CompoundTag x = new CompoundTag(); x.putString("hace", hace); x.putInt("c", c); Hilo.pide("marcas", x); }
    private static Component de(int c) { return Component.translatable("codecinis.marca." + c); }

    private static List<Renglon> hoja() {
        List<Renglon> l = new ArrayList<>(); ListTag s = t.getList("son", Tag.TAG_COMPOUND); int g = t.getInt("grieta"), n = 0; List<Renglon> falta = new ArrayList<>(), tiene = new ArrayList<>(), casi = new ArrayList<>(); int[] v = new int[4];
        for (int i = 0; i < s.size(); i++) {
            CompoundTag x = s.getCompound(i); int c = x.getInt("c"); Marcas.Modo m = Marcas.Modo.values()[x.getInt("m")]; boolean p = x.getBoolean("p"); if (p && n < 4) v[n++] = m == Marcas.Modo.SUPERA ? -1 - c : 1 + c;
            switch (m) {
                case PENDIENTE -> falta.add(new Renglon(de(c)).color(EMBER).icono(Manos.suyo(c)).dice("codecinis.marca.de", com.codecinis.camino.Caminos.Vista.nombre(c), Component.translatable("codecinis.marca." + c + ".ve")).dice("codecinis.marca." + c + ".hace").dice("codecinis.marca.elige").haz("codecinis.marca.reconoce", () -> pide("reconoce", c)).otra("codecinis.marca.supera", () -> pide("supera", c)));
                case RECONOCE, SUPERA -> { Renglon r = new Renglon(de(c)).color(p ? EMBER : INK).valor(p ? "◆" : "").icono(Manos.suyo(c)).dice("codecinis.marca.de", com.codecinis.camino.Caminos.Vista.nombre(c), Component.translatable("codecinis.marca." + c + ".ve")).dice(m == Marcas.Modo.SUPERA ? "codecinis.marca.superada" : "codecinis.marca." + c + ".hace"); tiene.add(p ? r.haz("codecinis.marca.saca", () -> pide("saca", c)) : r.haz("codecinis.marca.pone", () -> pide("pone", c))); }
                default -> { if (x.getInt("v") > 0) casi.add(new Renglon(de(c)).valor(x.getInt("v") + "/" + Marcas.PELEAS).color(FADED).icono(Manos.suyo(c)).dice("codecinis.marca.falta", Manos.suyo(c).getHoverName())); }
            }
        }
        Renglon cara = renglon("codecinis.marca.cara").valor(n + "/4").color(EMBER).dibujo((q, x, y, w, h, e) -> VistaMascara.enLibro(q, x, y, w, h, v, g)).dice("codecinis.marca.grieta." + g); cara.altoDibujo = 70; l.add(cara); boolean ab = Abierta.es(net.minecraft.client.Minecraft.getInstance().player.getId()); l.add(renglon("codecinis.mascara.cara").valor(Component.translatable("codecinis.mascara." + (ab ? "abierta" : "cerrada")).getString()).dice("codecinis.mascara.cara.dice").dice("codecinis.mascara.cara.gesto").haz("codecinis.mascara." + (ab ? "cierra" : "abre"), () -> Hilo.pide("mascara_abre")));
        if (!falta.isEmpty()) { l.add(renglon("codecinis.marca.pendientes").titulo()); l.addAll(falta); } if (!tiene.isEmpty()) { l.add(renglon("codecinis.marca.tuyas").titulo()); l.addAll(tiene); } if (!casi.isEmpty()) { l.add(renglon("codecinis.marca.camino").titulo()); l.addAll(casi); }
        l.add(renglon("codecinis.marca.como").titulo()); l.add(renglon("codecinis.marca.ganar").dice("codecinis.marca.ganar.dice")); l.add(renglon("codecinis.marca.crece").dice("codecinis.marca.crece.dice")); return l;
    }
}
