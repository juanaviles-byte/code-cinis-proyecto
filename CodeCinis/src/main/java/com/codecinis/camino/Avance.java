package com.codecinis.camino;

import com.codecinis.core.*;
import com.codecinis.core.viva.*;
import com.codecinis.viva.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;

/** Cómo sube de rango quien ya tiene clase, con sus cuentas de ahora. */
final class Avance {
    private Avance() { }
    static void cuenta(ServerPlayer p, int clase, CompoundTag t) {
        t.putInt("rango", p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::tier).orElse(0)); ListTag l = new ListTag(); Portador j = Vivas.de(p);
        if (j != null && j.clase.numero == clase) { t.putInt("rango", j.vivo.rango());
            for (Falta.Cosa c : Falta.para(j.clase.reglas(), j.vivo)) l.add(cosa(c.hecho().name(), c.van(), c.piden()));
            int d = Niveles.hechos(j.clase.nombre); if (d > 0 && j.vivo.rango() < 4) l.add(cosa("DISTINTOS", Math.min(d, j.vivo.distintos()), d));
        } else if (clase == com.codecinis.maestro.Maestro.NUMERO) l = com.codecinis.maestro.Maestro.avance(p);
        t.put("falta", l);
    }
    private static CompoundTag cosa(String h, int van, int piden) { CompoundTag c = new CompoundTag(); c.putString("h", h); c.putInt("van", van); c.putInt("de", piden); return c; }
}
