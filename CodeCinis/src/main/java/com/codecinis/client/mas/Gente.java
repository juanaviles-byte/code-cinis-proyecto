package com.codecinis.client.mas;

import static com.codecinis.client.mas.Cuaderno.*;

import com.codecinis.hilo.Hilo;
import com.codecinis.mas.Pueblos;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;

/** El capitulo de los pueblos. */
final class Gente {
    private static CompoundTag son = new CompoundTag();
    private Gente() { }
    static void suma() { Hilo.escucha("pueblos", t -> son = t); Cuaderno.suma("pueblos", () -> true, Gente::hoja, () -> Hilo.pide("pueblos")); com.codecinis.client.interfaz.ParaNexo.SUMAN.add(Gente::paraNexo); }
    /** El encargo que lleva. */ static Renglon ahora() { if (!son.contains("encargo")) return null; CompoundTag x = son.getCompound("encargo"); String[] e = Pueblos.ENCARGOS.get(Math.floorMod(x.getInt("n"), Pueblos.ENCARGOS.size())), p = Pueblos.de(x.getString("en")); int van = x.getInt("van"), de = Integer.parseInt(e[3]); return renglon("codecinis.pueblos.encargo").valor(van + "/" + de).barra((g, a, b, w, h, t) -> PaginaAhora.barra(g, a, b, w, 100 * van / Math.max(1, de))).dice(Component.literal(e[4])).dice("codecinis.pueblos.para", p == null ? "" : p[2]); }
    static void olvida() { son = new CompoundTag(); }
    private static void pide(String hace, String id) { CompoundTag t = new CompoundTag(); t.putString("hace", hace); t.putString("id", id); Hilo.pide("pueblos", t); }
    private static ItemStack cosa(String id) { return new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(id))); }
    private static List<Renglon> hoja() {
        List<Renglon> l = new ArrayList<>(); CompoundTag v = son.getCompound("vistos"); String aqui = son.getString("aqui"); boolean libre = son.getBoolean("libre");
        if (son.contains("encargo")) { CompoundTag x = son.getCompound("encargo"); String[] e = Pueblos.ENCARGOS.get(Math.floorMod(x.getInt("n"), Pueblos.ENCARGOS.size())), p = Pueblos.de(x.getString("en")); l.add(renglon("codecinis.pueblos.encargo").color(EMBER).valor(x.getInt("van") + "/" + e[3]).dice(Component.literal(e[4])).dice("codecinis.pueblos.para", p == null ? "" : p[2]).haz("codecinis.pueblos.entrega", () -> pide("entrega", "")).otra("codecinis.pueblos.deja", () -> pide("deja", ""))); }
        else l.add(renglon("codecinis.pueblos.pide").puede(!aqui.isEmpty()).dice(aqui.isEmpty() ? "codecinis.pueblos.lejos" : "codecinis.pueblos.pide.dice").haz("codecinis.pueblos.toma", () -> pide("toma", "")));
        l.add(renglon("codecinis.pueblos.unherrero").dice("codecinis.pueblos.unherrero.dice").icono(new ItemStack(Items.ANVIL)));
        if (son.contains("aldea")) aldea(l, son.getCompound("aldea"));
        for (String[] s : Pueblos.SON) { boolean ya = v.contains(s[0]); if (!ya && !libre) continue; CompoundTag q = v.getCompound(s[0]); Renglon r = tal(s[2]).color(s[0].equals(aqui) ? EMBER : ya ? INK : FADED).valor(s[0].equals(aqui) ? "◆" : ya && q.getInt("hechos") > 0 ? "×" + q.getInt("hechos") : "").icono(cosa(s[6])).dice(Component.literal(s[3])).dice(Component.literal(s[4])); if (ya) r.dice("codecinis.pueblos.cuantas", q.getInt("veces"), q.getInt("hechos")); if (Arrays.asList(s[5].split(",")).contains(String.valueOf(son.getInt("clase")))) r.dice("codecinis.pueblos.encasa"); if (q.getIntArray("como").length == 5 && !s[0].equals(aqui)) r.barra(niveles(q.getIntArray("como"))); if (libre) r.haz("codecinis.pueblos.ir", () -> { pide("ir", s[0]); Minecraft.getInstance().setScreen(null); }); l.add(r); }
        l.add(renglon("codecinis.pueblos.tratar").titulo()); for (String k : new String[] {"habla", "estado", "duele", "obra"}) l.add(renglon("codecinis.pueblos.t_" + k).dice("codecinis.pueblos.t_" + k + ".dice")); return l;
    }
    // ------------------------------------------------------------------ la aldea donde uno esta

    private static final int[] TONO = {0xFF3F7FA8, 0xFFB5782F, 0xFF8A5A3A, 0xFF5E6B73, 0xFFB4483E};
    /** Cinco cuentas de tres cuadros: agua, comida, abrigo, seguridad y animo. */
    private static Cuaderno.Dibujo niveles(int[] n) { return (g, x, y, w, h, t) -> { int paso = Math.min(30, (w - 4) / 5); for (int i = 0; i < 5; i++) for (int k = 0; k < 3; k++) g.fill(x + i * paso + k * 8, y + 1, x + i * paso + k * 8 + 7, y + 6, k < n[i] ? TONO[i] : 0x509A8260); }; }
    private static Component cosas(String s) { var c = Component.empty(); String[] q = s.split(","); for (int i = 0; i < q.length; i++) c.append(i == 0 ? "" : ", ").append(cosa(q[i]).getHoverName()); return c; }
    private static void aldea(List<Renglon> l, CompoundTag a) {
        int[] n = a.getIntArray("nivel"); if (n.length != 5) return; int q = a.getInt("aprecio"); Renglon r = renglon("codecinis.pueblos.esta").color(EMBER).icono(new ItemStack(Items.BELL)).barra(niveles(n)); for (int i = 0; i < 5; i++) r.dice(Component.translatable("codecinis.aldea.cosa." + i).append(": ").append(Component.translatable("codecinis.aldea.nivel." + n[i]))); r.dice(a.getString("manda").isEmpty() ? "codecinis.pueblos.manda.nadie" : "codecinis.pueblos.manda", a.getString("manda")).dice("codecinis.pueblos.somos", a.getInt("son")).dice("codecinis.pueblos.quieren." + (q <= -12 ? "mal" : q < 10 ? "nada" : q < 45 ? "bien" : "mucho")); if (!a.getString("sobra").isEmpty()) r.dice("codecinis.pueblos.lessobra", cosas(a.getString("sobra"))); if (!a.getString("falta").isEmpty()) r.dice("codecinis.pueblos.lesfalta", cosas(a.getString("falta")));
        if (a.contains("ultimo")) { CompoundTag u = a.getCompound("ultimo"); ListTag x = u.getList("a", Tag.TAG_STRING); Object[] o = new Object[x.size()]; for (int i = 0; i < o.length; i++) o[i] = x.getString(i).startsWith("@") ? Component.translatable(x.getString(i).substring(1)) : x.getString(i); r.dice("codecinis.pueblos.ultimo", Component.translatable(u.getString("c"), o)); } l.add(r);
        ListTag g = a.getList("conoces", Tag.TAG_COMPOUND); l.add(renglon("codecinis.pueblos.conoces").titulo()); if (g.isEmpty()) l.add(renglon("codecinis.pueblos.nadie").color(FADED)); for (Tag x : g) { CompoundTag z = (CompoundTag) x; String c = z.getString("como"); l.add(tal(z.getString("nombre")).color(c.equals("dolida") ? 0xFF9A3B2E : c.equals("deoidas") ? FADED : INK).dice(Component.translatable("codecinis.vecino.rol.a_" + z.getString("rol"))).dice("codecinis.pueblos." + c)); }
    }
    private static void paraNexo(Map<String, Object> m) { StringBuilder s = new StringBuilder(); CompoundTag v = son.getCompound("vistos"); for (String[] p : Pueblos.SON) if (v.contains(p[0])) s.append(s.length() == 0 ? "" : ";").append(p[0]).append('|').append(v.getCompound(p[0]).getInt("veces")).append('|').append(v.getCompound(p[0]).getInt("hechos")).append('|').append(p[0].equals(son.getString("aqui")) ? 1 : 0); m.put("pueblos", s.toString()); CompoundTag al = son.getCompound("aldea"); int[] nv = al.getIntArray("nivel"); m.put("aldea", nv.length != 5 ? "" : al.getString("tipo") + "|" + nv[0] + nv[1] + nv[2] + nv[3] + nv[4] + "|" + com.codecinis.client.interfaz.ParaNexo.limpio(al.getString("manda")) + "|" + al.getInt("aprecio")); if (!son.contains("encargo")) { m.put("encargo", ""); return; } CompoundTag x = son.getCompound("encargo"); String[] e = Pueblos.ENCARGOS.get(Math.floorMod(x.getInt("n"), Pueblos.ENCARGOS.size())); m.put("encargo", x.getString("en") + "|" + x.getInt("van") + "|" + e[3] + "|" + e[4]); }
}
