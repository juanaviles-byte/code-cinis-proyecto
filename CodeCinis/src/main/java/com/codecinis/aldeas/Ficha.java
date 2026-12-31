package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;

/** Lo que la pagina de los pueblos puede contar de la aldea donde uno esta: lo que cualquiera veria caminandola, y a quien conoce. */
public final class Ficha {
    private Ficha() { }
    /** Vacio si no hay aldea o todavia no se la ha mirado. */
    public static CompoundTag de(ServerPlayer j) {
        CompoundTag t = new CompoundTag(); Pueblo p = Aldeas.alcanza(j.serverLevel(), j.blockPosition(), true); if (p == null || p.c.gente.isEmpty()) return t; UUID yo = j.getUUID(); t.putString("tipo", p.tipo); t.putIntArray("nivel", p.c.nivel); t.putString("manda", p.nombreDelAlcalde()); t.putInt("son", p.c.gente.size()); t.putInt("aprecio", p.aprecio(j)); t.putString("sobra", String.join(",", p.sobran().subList(0, Math.min(3, p.sobran().size())))); t.putString("falta", String.join(",", p.faltan().subList(0, Math.min(3, p.faltan().size()))));
        if (!p.c.noticias.isEmpty()) t.put("ultimo", Tratos.noticia(p.c.noticias.get(p.c.noticias.size() - 1))); ListTag l = new ListTag(); List<Alguien> g = new ArrayList<>(p.c.gente.values()); g.sort(Comparator.comparingInt((Alguien a) -> a.trato(yo) == null ? 0 : -a.trato(yo).conoce * 100 - Math.abs(a.siente(yo)))); for (Alguien a : g) { Trato q = a.trato(yo); if (q == null || q.conoce == 0 || a.rol == null) continue; CompoundTag x = new CompoundTag(); x.putString("nombre", a.nombre); x.putString("rol", a.rol.clave); int s = Persona.de(j.server, a.id).hacia(j); x.putString("como", q.agravio > 0 ? "dolida" : q.porque.equals("perdono") ? "sepaso" : s >= 20 ? "teaprecia" : q.conoce == 1 ? "deoidas" : "teconoce"); l.add(x); } t.put("conoces", l); return t;
    }
}
