package com.codecinis.client.grimorios;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.client.mas.Cuaderno;
import com.codecinis.core.grimorios.*;
import com.codecinis.grimorios.Portador;
import com.mojang.blaze3d.platform.Lighting;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

/** El capitulo «Portadores»: a quien se conocio, donde suele estar, en que quedaron y como se pelea. Quien falta por conocer no aparece. */
final class PaginaPortadores {
    /** El que se estaba mirando: va primero. */ static int primero = -1;
    private PaginaPortadores() { }
    static void suma() { VistaAsunto.conecta(); Cuaderno.suma("portadores", () -> true, PaginaPortadores::renglones, () -> VistaGrimorios.pide("ve", -1)); }
    private static List<Integer> conocidos() { List<Integer> l = new ArrayList<>(); for (String k : VistaGrimorios.visto.getCompound("c").getAllKeys()) if (Portadores.TODOS.containsKey(Integer.parseInt(k))) l.add(Integer.parseInt(k)); l.sort(Comparator.comparing((Integer c) -> c != primero).thenComparing(c -> c)); return l; }
    private static List<Renglon> renglones() {
        List<Renglon> l = new ArrayList<>(); CompoundTag cs = VistaGrimorios.visto.getCompound("c"); String p = "codecinis.portador.";
        for (int c : conocidos()) {
            CompoundTag u = cs.getCompound("" + c); int t = u.getInt("trato"), g = u.getInt("g"), m = u.getInt("p"); Renglon r = new Renglon(Portador.titulo(c)).valor(Component.translatable(p + "corto." + (t < 0 ? "rival" : t > 0 ? "amigo" : "neutral"))).color(u.getBoolean("cerca") ? EMBER : INK).icono(com.codecinis.manos.Manos.suyo(c)); r.dice(p + "donde." + c); r.dice(g + m + u.getInt("e") == 0 ? p + "quedo.nada" : p + "quedo", g, m); if (u.contains("fin")) r.dice(p + "quedo." + u.getString("fin")); r.dice(p + "como." + c); r.dice(Component.translatable(p + "golpe.clase." + c).append(": ").append(Component.translatable(p + "golpe.clase." + c + ".que"))); l.add(r);
        }
        if (l.isEmpty()) l.add(renglon(p + "nadie").dice(p + "nadie.dice")); l.add(renglon(p + "ayuda").titulo()); for (String k : new String[] {"aguante", "aviso", "corta", "cruza", "dos", "premio"}) l.add(renglon(p + "ayuda." + k).dice(p + "ayuda." + k + ".dice")); for (Magia m : Magia.values()) if (conoce(m)) l.add(cruces(m)); return l;
    }
    private static boolean conoce(Magia m) { for (int c : conocidos()) if (Magia.primera(Portador.magias(c)) == m) return true; return false; }
    /** Con que conjuro comun se cruza lo de esa magia. Solo de las que ya se vieron. */
    private static Renglon cruces(Magia m) {
        Renglon r = renglon("codecinis.portador.cruces", Component.translatable("codecinis.portador.magia." + m.clave())); String[][] q = {{"chispa", "brasa"}, {"rocio", "agua"}, {"raiz", "madera"}, {"vaho", "vaho"}, {"brote", "espora"}}; for (String[] x : q) { String[] s = Portadores.cruce(x[1], m.materia); if (s != null) r.dice(Component.translatable("codecinis.page." + x[0]).append(" → ").append(Component.translatable("codecinis.portador.sale." + s[0]))); } return r;
    }
    /** Para el grimorio digital: solo los conocidos. clase|trato|ganados|perdidos */
    static void paraNexo(Map<String, Object> m) { StringBuilder b = new StringBuilder(); CompoundTag cs = VistaGrimorios.visto.getCompound("c"); for (int c : conocidos()) { CompoundTag u = cs.getCompound("" + c); b.append(b.length() == 0 ? "" : ";").append(c).append('|').append(u.getInt("trato")).append('|').append(u.getInt("g")).append('|').append(u.getInt("p")); } m.put("portadores", b.toString()); }
}
