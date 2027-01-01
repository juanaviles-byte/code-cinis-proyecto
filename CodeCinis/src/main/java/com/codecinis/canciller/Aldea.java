package com.codecinis.canciller;

import com.codecinis.core.canciller.*;
import com.codecinis.core.canciller.Acuerdo.*;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;

/**
 * Tratar con la aldea entera, por boca de quien decide. La aldea se ocupa de algo durante tres dias; el Canciller pone lo suyo: trae
 * lo que falta, vela por la gente o dicta su ley en la plaza, que tambien lo obliga a el. Lo que cada uno pone mueve de verdad como esta la aldea.
 */
final class Aldea {
    private static final int CERCA = 96, PLAZA = 24; private static final int[] LEY = {2, 4, 3}; /* nada arde: abrigo; los golpes pesan menos: animo; quien ataca queda marcado: seguridad */
    private Aldea() { }
    static BlockPos campana(String aldea) { String[] s = aldea.split("\\|"); return new BlockPos(Integer.parseInt(s[1]), Integer.parseInt(s[2]), Integer.parseInt(s[3])); }
    private static boolean aqui(ServerPlayer p, String aldea, int r) { return aldea.startsWith(p.level().dimension().location() + "|") && campana(aldea).closerThan(p.blockPosition(), r); }
    static Consejo consejo(ServerPlayer p, String aldea) { if (aldea.isEmpty() || !aldea.startsWith(p.level().dimension().location() + "|")) return null; return Consejo.de(p.serverLevel(), campana(aldea)); }
    static boolean alcalde(ServerPlayer p, Villager v) { if (com.codecinis.aprende.Aprende.es(p.server)) return false; Consejo q = Consejo.de(p.serverLevel(), v.blockPosition()); return q != null && q.alcalde(p.serverLevel()) == v; }

    /** @param d lo que puede traer, si trae */
    static void propone(ServerPlayer p, Cuentas c, Villager v, String al, String pide, String da, boolean insiste) {
        if (!Terminos.cabe("pueblo", pide, da)) return; Consejo q = consejo(p, al); if (q == null || !alcalde(p, v)) { Cancilleria.di(p, "sin_alcalde"); return; } Acuerdo ya = c.pueblo(al); if (ya != null && ya.corre()) { Cancilleria.di(p, "ya"); return; }
        int hoy = Memoria.dia(p.server), rango = Cancilleria.rango(p); Terminos.Pide x = Terminos.pide(pide); Terminos.Da y = Terminos.da(da); boolean ocupada = PuenteYPosta.ocupada(p, al, hoy), insta = insiste && c.respaldo(al) >= Cuentas.INSISTE; Cuentas.Dice d = c.valoraPueblo(pide, da, al, Consejo.niveles(q), q.falta(), q.aprecio(p), ocupada, insta, rango);
        if (d == Cuentas.Dice.LLENO) { Cancilleria.di(p, "lleno", c.caben(rango)); return; } Acuerdo a = c.propone("pueblo", v.getUUID(), Cancilleria.nombre(v), al, campana(al).asLong(), pide, da, hoy, hoy + x.plazo()); if (a == null) return; a.cosa = x.cosa(); if (y.hace().equals("trae")) { a.trae = Consejo.peor(q); a.meta = Terminos.TRAE.get(a.trae).get("meta"); } else a.meta = y.hace().equals("vela") ? y.segundos() : y.cuantos(); a.responde(d == Cuentas.Dice.SI, d.name().toLowerCase(Locale.ROOT));
        if (d != Cuentas.Dice.SI) { Cancilleria.di(p, "no." + d.name().toLowerCase(Locale.ROOT), a.nombre, 0); Cancilleria.suena(v, SoundEvents.VILLAGER_NO, v.getVoicePitch()); if (d == Cuentas.Dice.POCO && !insiste && c.respaldo(al) >= Cuentas.INSISTE) Cancilleria.insiste(p, v, pide, da); return; }
        if (insta && c.valoraPueblo(pide, da, al, Consejo.niveles(q), q.falta(), q.aprecio(p), ocupada, false, rango) == Cuentas.Dice.POCO) c.gasta(al, Cuentas.INSISTE); Cancilleria.suena(v, SoundEvents.VILLAGER_YES, v.getVoicePitch()); Cancilleria.muestra(p, v, a);
    }
    static void firma(ServerPlayer p, Acuerdo a) { a.nota = "" + Memoria.dia(p.server); a.visto = 0; a.lejos = 0; if (a.cosa >= 0) PuenteYPosta.ocupa(p, a.aldea, a.vence); Cancilleria.forma(p, 4, 160); }

    // ------------------------------------------------------------------ lo que pone el Canciller

    private static int vale(int cosa, ItemStack s) {
        if (s.isEmpty()) return 0; int n = 0; for (var e : Terminos.TRAE.get(cosa).entrySet()) { String k = e.getKey(); if (k.equals("meta")) continue; if (k.equals("#comida")) { var f = s.getFoodProperties(null); if (f != null && f.getEffects().stream().noneMatch(x -> !x.getFirst().getEffect().isBeneficial())) n = Math.max(n, f.getNutrition()); } else if (k.startsWith("#") ? s.is(TagKey.create(Registries.ITEM, new ResourceLocation(k.substring(1)))) : BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(k)) n = Math.max(n, e.getValue()); } return n;
    }
    /** Entrega lo que lleve encima que sirva, y nada mas de lo que falta. Se puede traer en varias veces. */
    static void entrega(ServerPlayer p, Cuentas c, Villager v, Acuerdo a) {
        if (a == null || !a.pueblo() || a.estado != Estado.ACTIVO || a.trae < 0 || a.hecho()) return; int antes = a.lleva, puso = 0; var inv = p.getInventory(); for (int i = 0; i < inv.items.size() && !a.hecho(); i++) { ItemStack s = inv.items.get(i); int k = vale(a.trae, s); if (k <= 0) continue; int n = Math.min(s.getCount(), (a.meta - a.lleva + k - 1) / k); boolean balde = s.is(Items.WATER_BUCKET); a.pone(n * k); puso += n; if (!p.getAbilities().instabuild) { s.shrink(n); if (balde) for (int j = 0; j < n; j++) Cancilleria.da(p, new ItemStack(Items.BUCKET)); } }
        if (puso == 0) { Cancilleria.di(p, "entrega.nada", "@codecinis.canciller.sirve." + a.trae); Cancilleria.suena(v, SoundEvents.VILLAGER_NO, 1); return; } c.cambio(); int en = Terminos.numero("pone"), sube = en * a.lleva / a.meta - en * antes / a.meta; Consejo q = consejo(p, a.aldea); if (q != null && sube > 0) q.aporta(p, a.trae, sube);
        v.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); Cancilleria.suena(v, SoundEvents.VILLAGER_YES, 1); Cancilleria.di(p, a.hecho() ? "entrega.toda" : "entrega.parte", "@codecinis.canciller.cosa." + a.trae, 100 * a.lleva / a.meta);
    }
    /** Dicto una ley en la plaza. Una por dia, y que ley sea importa. */
    static void ley(ServerPlayer p, Cuentas c, int ley, net.minecraft.world.phys.Vec3 donde) {
        for (Acuerdo a : c.acuerdos) { if (!a.pueblo() || a.estado != Estado.ACTIVO || !a.daHace().equals("ley") || a.hecho() || !aqui(p, a.aldea, CERCA) || net.minecraft.world.phys.Vec3.atCenterOf(campana(a.aldea)).distanceToSqr(donde) > PLAZA * PLAZA) continue; int hoy = Memoria.dia(p.server) + 1; if (a.lejos == hoy) continue; a.lejos = hoy; a.pone(1); c.cambio(); Consejo q = consejo(p, a.aldea); if (q != null) q.aporta(p, LEY[ley], Terminos.numero("ley")); Cancilleria.di(p, a.hecho() ? "ley.lista" : "ley.una", "@codecinis.canciller.cosa." + LEY[ley]); }
    }

    // ------------------------------------------------------------------ una vez por segundo

    static void corre(ServerPlayer p, Cuentas c, Acuerdo a, int hoy, long h, boolean noche) {
        ServerLevel l = p.serverLevel(); BlockPos b = campana(a.aldea); boolean aqui = aqui(p, a.aldea, CERCA); Consejo q = aqui || p.tickCount % 200 < 20 ? consejo(p, a.aldea) : null; Villager v = aqui && q != null ? q.alcalde(l) : null;
        // El trato es con la aldea: si decide otra persona, sigue con ella.
        if (v != null && !v.getUUID().equals(a.con)) { a.con = v.getUUID(); a.nombre = Cancilleria.nombre(v); c.cambio(); Cancilleria.di(p, "otro_alcalde", a.nombre); }
        if (a.daHace().equals("vela") && noche && !a.hecho() && aqui(p, a.aldea, 64) && !p.isSleeping()) { a.pone(1); if (a.lleva % 20 == 0) c.cambio(); if (a.hecho()) { c.cambio(); if (q != null) q.aporta(p, 3, Terminos.numero("vela")); Cancilleria.di(p, "vela.lista"); } }
        if (a.cosa >= 0 && aqui && q != null) { int n = Obra.trabaja(p, a, b, hoy, h); if (n > 0 && a.visto < 9999) { a.visto++; if (a.visto % 20 == 1) c.cambio(); } }
        // Cada amanecer, lo que se hizo ayer. Tambien trabajan si nadie mira; con alguien ahi, cunde mas.
        if (a.cosa >= 0 && !a.nota.equals("" + hoy)) { Consejo k = q != null ? q : consejo(p, a.aldea); if (k != null) k.aporta(p, a.cosa, Terminos.numero(a.visto >= 20 ? "obra" : "obra_lejos")); a.nota = "" + hoy; a.visto = 0; c.cambio(); if (aqui && hoy < a.vence) Cancilleria.di(p, "obra.dia", "@codecinis.canciller.cosa." + a.cosa); }
        if (hoy == a.vence - 1 && !a.hecho() && a.toma(Acuerdo.AVISO)) { Cancilleria.di(p, "manana", "@codecinis.canciller.falta." + (a.trae >= 0 ? "trae" + a.trae : a.daHace())); c.cambio(); }
        if (hoy < a.vence || noche) return; Obra.suelta(l, a.aldea); PuenteYPosta.desocupa(p, a.aldea); Entity de = v != null ? v : l.getEntity(a.con); if (!a.hecho()) { Cancilleria.rompe(p, c, a, "no_puso", de); return; }
        if (a.pideHace().equals("provee") && a.toma(Acuerdo.PREMIO)) { int van = 0; List<String> son = q == null ? List.of() : q.sobran(); for (String s : son) { Item i = Cancilleria.objeto(s); if (i != Items.AIR && van++ < 3) Cancilleria.da(p, new ItemStack(i, Math.min(8, i.getMaxStackSize()))); } if (van == 0) Cancilleria.da(p, new ItemStack(Items.BREAD, 10)); } Cancilleria.cumple(p, c, a, de);
    }
    /** Dejo de regir, por lo que sea. */
    static void suelta(ServerPlayer p, Acuerdo a) { if (!a.pueblo()) return; Obra.suelta(p.serverLevel(), a.aldea); PuenteYPosta.desocupa(p, a.aldea); }

    // ------------------------------------------------------------------ lo que ve su libro

    static void cuenta(ServerPlayer p, String al, CompoundTag t) {
        Consejo q = consejo(p, al); if (q == null) return; CompoundTag x = new CompoundTag(); Villager v = q.alcalde(p.serverLevel()); x.putString("alcalde", v == null ? "" : Cancilleria.nombre(v)); x.putIntArray("nivel", Consejo.niveles(q)); x.putInt("falta", q.falta()); t.put("aldea", x);
    }
}
