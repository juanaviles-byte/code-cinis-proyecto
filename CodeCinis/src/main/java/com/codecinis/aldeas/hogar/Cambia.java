package com.codecinis.aldeas.hogar;

import com.codecinis.aldeas.*;
import com.codecinis.core.hogar.*;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.phys.*;

/** La casa cambia con su gente: poco, a la vista y cuando nadie mira. Si alguien muere, una vela se apaga; si nace un nino, aparece una cuna. */
final class Cambia {
    /** Cuantas cosas se suman como mucho a una casa en toda su vida: mas que eso seria un deposito. */ private static final int TOPE = 7;
    private Cambia() { }

    static void oye(ServerLevel l, Persona p, String que) {
        BlockPos cama = p.cama(); Guarda g = Guarda.de(l); Hogar h = null; for (Hogar x : g.casas.values()) if (p.id.equals(x.quien) || cama != null && adentro(x, cama)) { h = x; if (cama == null || adentro(x, cama)) break; }
        // Quien recien nace todavia no tiene cama: su cuna va en la casa de los suyos.
        if (h == null) for (UUID u : p.familia()) for (Hogar x : g.casas.values()) if (h == null && u.equals(x.quien)) h = x; if (h == null) return;
        // Recien se sabe quien vive ahi: si la casa se habia armado para nadie, se arma de nuevo para su gente.
        if (que.equals("casa")) { if (h.deMuestra && h.estado == Hogar.HECHA) anota(g, h, "casa"); return; } if (h.deMuestra || h.estado != Hogar.HECHA) return;
        if (que.equals("animo")) { int a = p.animo() <= -40 ? -1 : p.animo() >= 50 ? 1 : 0; if (a == h.animo) return; h.animo = a; g.setDirty(); if (a != 0) anota(g, h, a < 0 ? "animo:mal" : "animo:bien"); return; } if (que.equals("rol") && p.rol().equals(h.rol)) return; anota(g, h, que);
    }
    /** La bodega muestra lo que hay: si la comida falta o vuelve, se arma de nuevo. */
    static void oye(ServerLevel l, Pueblo a) { Guarda g = Guarda.de(l); for (Casita c : Hogares.casitas()) if (c.plano().es().equals("bodega")) { Hogar h = g.casas.get(c.clave()); if (h == null || h.estado != Hogar.HECHA || c.medio().distSqr(a.campana) > 90 * 90) continue; int n = a.nivel(Cosa.COMIDA); if (n <= 0 != h.nivel <= 0) anota(g, h, "casa"); } }
    private static void anota(Guarda g, Hogar h, String que) { if (!h.espera.contains(que) && h.espera.size() < 4) { h.espera.add(que); g.setDirty(); } }
    private static boolean adentro(Hogar h, BlockPos b) { Casita c = Hogares.casita(h.clave); if (c != null) return c.bb().isInside(b); BlockPos d = b.subtract(h.o); return d.getX() >= 0 && d.getY() >= 0 && d.getZ() >= 0 && d.getX() < 24 && d.getY() < 30 && d.getZ() < 24; }

    /** Cada cinco segundos: una casa que espera, si no la mira nadie. Una cosa por dia y por casa. */
    static void revisa(ServerLevel l) {
        if (Hogares.van() > 0) return; Guarda g = Guarda.de(l); int hoy = Memoria.dia(l.getServer());
        // Las que ya estaban amuebladas: si les falta ensancharse, se hace y se acomodan sus muebles en lo que queda libre. Una por vez.
        for (Casita c : Hogares.casitas()) { Hogar h = g.casas.get(c.clave()); if (h == null || h.ancha || h.estado == Hogar.NADA || !Hogares.cargada(l, c)) continue; if (!Ensancha.falta(l, c)) { h.ancha = true; g.setDirty(); continue; } if (!nadieMira(l, c) || Hogares.duermen(l, c)) continue; if (h.estado != Hogar.HECHA) { Ensancha.hace(l, c); h.ancha = true; g.setDirty(); } else Hogares.empieza(new Faena(l, g, c, h, Faena.Que.OTRA_VEZ, "", null)); return; }
        for (Casita c : Hogares.casitas()) { Hogar h = g.casas.get(c.clave()); if (h == null || h.espera.isEmpty() || !Hogares.cargada(l, c) || !nadieMira(l, c)) continue; String k = h.espera.get(0);
            if (k.equals("casa")) { h.espera.remove(0); g.setDirty(); Hogares.empieza(new Faena(l, g, c, h, Faena.Que.OTRA_VEZ, "", null)); return; } if (h.dia == hoy) continue; h.espera.remove(0); h.dia = hoy; g.setDirty(); if (h.veces >= TOPE) continue; String[] q = k.split(":");
            for (Libro.Cambio x : Datos.libro.cambios) if (x.que().equals(q[0]) && (x.si().isEmpty() || q.length > 1 && x.si().equals(q[1]))) { Hogares.empieza(new Faena(l, g, c, h, Faena.Que.SUMA, x.grupo(), x.hace())); return; } }
    }
    /** Ningun jugador cerca, ni mirando hacia alla desde lejos. De noche basta con que no esten al lado. */
    static boolean nadieMira(ServerLevel l, Casita c) {
        Vec3 m = Vec3.atCenterOf(c.medio()); boolean noche = l.isNight(); for (ServerPlayer p : l.players()) { double d = p.position().distanceTo(m); if (d < (noche ? 22 : 30)) return false; if (d < 72 && !p.isSleeping()) { Vec3 v = m.subtract(p.getEyePosition()).normalize(); if (v.dot(p.getLookAngle()) > (noche ? .75 : .35)) return false; } } return true;
    }

    /** Arreglos chicos sobre lo que ya estaba, siempre que siga siendo suyo. */
    static void arregla(ServerLevel l, Guarda g, Hogar h, List<String> hace) {
        Tipo t = Datos.libro.tipo(h.tipo); for (String que : hace) { int van = 0; for (int i = 0; i < h.donde.length && van < 2; i++) { String n = g.nombre(h.que[i]), b = Hogares.bloque(n), e = Hogares.extra(n), v = null;
            switch (que) { case "apaga" -> { if (b.contains("candle") && b.contains("lit=true")) v = b.replace("lit=true", "lit=false"); } case "enciende" -> { if (b.contains("candle") && b.contains("lit=false")) v = b.replace("lit=false", "lit=true"); } case "marchita" -> { if (b.startsWith("potted_") && !b.equals("potted_dead_bush")) v = "potted_dead_bush"; } case "florece" -> { if (b.equals("potted_dead_bush")) v = Hogares.uno(t, "$maceta", h.clave + i); } default -> { } }
            if (v == null || v.isEmpty()) continue; BlockPos p = h.lugar(h.donde[i]); if (!Pone.suyo(l, p, b, e)) continue; l.setBlock(p, Pone.estado(v), 18); h.que[i] = g.numero(v); van++; } } g.setDirty();
    }
}
