package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import java.util.*;
import net.minecraft.server.level.*;

/** Las aldeas se saben unas de otras: quien viaja vuelve con lo ultimo de la que queda mas cerca. No llevan ni traen nada: solo cuentan. */
final class Viajes {
    private Viajes() { }
    /** La conocida mas cercana, en el mismo mundo. */ static Pueblo otra(ServerLevel l, Pueblo p) { Pueblo m = null; double d = 1e18; for (Pueblo q : Aldeas.de(l.getServer()).son.values()) if (q != p && !q.c.gente.isEmpty() && q.clave.startsWith(l.dimension().location() + "|")) { double k = Aldeas.lejos(q.campana, p.campana); if (k < d) { d = k; m = q; } } return m; }
    static void pasa(ServerLevel l, Pueblo p, int hoy) { if (p.c.conRol(Rol.VIAJA).isEmpty() && l.random.nextInt(4) != 0) return; Pueblo q = otra(l, p); if (q == null) return; Suceso s = null; for (Suceso x : q.c.noticias) if (s == null || x.dia() * 2 + x.peso() > s.dia() * 2 + s.peso()) s = x; String antes = p.c.deOtra; p.c.deOtra = q.tipo + "~" + (s == null ? "nada~" : s.clave() + "~" + s.dato()); if (!antes.equals(p.c.deOtra)) { p.c.anota("deotra", q.tipo, hoy, 3); p.c.cambio(); } }
    static String rumbo(Pueblo de, Pueblo a) { return "codecinis.canciller.rumbo." + Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(a.campana.getX() - de.campana.getX(), -(a.campana.getZ() - de.campana.getZ()))) / 45), 8); }
}
