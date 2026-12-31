package com.codecinis.aldeas.hogar;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Las casas ya amuebladas de un mundo. Los nombres de bloque van una sola vez, en una lista; cada casa guarda numeros. */
final class Guarda extends SavedData {
    final Map<Long, Hogar> casas = new HashMap<>(); private final List<String> nombres = new ArrayList<>(); private final Map<String, Integer> numero = new HashMap<>();
    static Guarda de(ServerLevel l) { return l.getDataStorage().computeIfAbsent(Guarda::lee, Guarda::new, "codecinis_hogares"); }
    int numero(String b) { return numero.computeIfAbsent(b, k -> { nombres.add(k); return nombres.size() - 1; }); }
    String nombre(int n) { return n >= 0 && n < nombres.size() ? nombres.get(n) : "air"; }
    /** Lo que ya se uso en esa aldea, para no repetirlo en la casa de al lado. */
    Map<String, Integer> vistos(long aldea) { Map<String, Integer> m = new HashMap<>(); for (Hogar h : casas.values()) if (h.aldea == aldea) for (String v : h.vistos) m.merge(v, 1, Integer::sum); return m; }
    static Guarda lee(CompoundTag t) { Guarda g = new Guarda(); for (Tag n : t.getList("nombres", Tag.TAG_STRING)) g.numero(n.getAsString()); for (Tag c : t.getList("casas", Tag.TAG_COMPOUND)) { Hogar h = Hogar.lee((CompoundTag) c); g.casas.put(h.clave, h); } return g; }
    @Override public CompoundTag save(CompoundTag t) { ListTag n = new ListTag(); for (String s : nombres) n.add(StringTag.valueOf(s)); t.put("nombres", n); ListTag c = new ListTag(); for (Hogar h : casas.values()) c.add(h.guarda()); t.put("casas", c); return t; }
}
