package com.codecinis.memoria;

import com.codecinis.core.memoria.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.lugares.Lugares;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;

/** Lo que viaja al juego de cada uno: solo sus paginas, ya filtradas aqui. Los hechos no salen del servidor. */
final class Vista {
    private static final int VAN = 64;
    private Vista() { }
    static CompoundTag nota(Cronica c, Pagina.Nota x) { CompoundTag t = new CompoundTag(); t.putInt("d", x.dia()); t.putString("c", x.clave()); if (!x.con().isEmpty()) { ListTag l = new ListTag(); for (String s : x.con()) l.add(StringTag.valueOf(s)); t.put("a", l); } if (x.de() != null) { t.putString("de", c.nombre(x.de())); Escena e = c.escena(x.de()); if (e != null) t.putString("rol", e.rol(x.de())); } return t; }
    /** Primero lo abierto, despues lo fijado y despues lo ultimo. */
    static void manda(ServerPlayer p) {
        Cronica c = Memoria.de(p.server); UUID u = p.getUUID(); Cronica.Lector l = c.lector(u); CompoundTag t = new CompoundTag(), lugares = Hilo.lee(p, "lugares").getCompound("nombres"); ListTag son = new ListTag(); List<Pagina> q = new ArrayList<>(l.paginas); q.sort(Comparator.comparing((Pagina x) -> !x.abierta).thenComparing(x -> !x.fijada).thenComparing(x -> -x.dia()).thenComparing(x -> -x.n));
        for (Pagina x : q) { if (son.size() >= VAN) break; if (x.notas.isEmpty()) continue; CompoundTag y = new CompoundTag(); y.putInt("n", x.n); y.putString("zona", x.zona); y.putString("lugar", lugares.getString(x.zona)); y.putBoolean("fijada", x.fijada); y.putBoolean("nueva", x.nueva); y.putBoolean("abierta", x.abierta); int veces = 0; for (long n : x.hechos) if (c.hecho(n) != null) veces += c.hecho(n).veces; y.putInt("veces", veces); ListTag z = new ListTag(); for (Pagina.Nota n : x.notas) z.add(nota(c, n)); y.put("notas", z); son.add(y); }
        t.putString("que", "son"); t.put("son", son); t.putInt("hoy", Memoria.dia(p.server)); t.putBoolean("calla", l.calla); t.putString("aqui", Lugares.clave(p.level(), p.blockPosition())); int[] r = c.resumen(t.getString("aqui")); if (r != null) t.putIntArray("resumen", r); Vecinos.cuenta(p, c, t); Hilo.a(p, "memoria", t);
    }
}
