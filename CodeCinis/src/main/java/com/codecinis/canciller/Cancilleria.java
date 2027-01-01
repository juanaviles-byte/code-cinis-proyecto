package com.codecinis.canciller;

import com.codecinis.core.canciller.*;
import com.codecinis.core.canciller.Acuerdo.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.memoria.Memoria;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.village.poi.*;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

/**
 * Los tratos con la gente: proponer, firmar, cumplir, avisar, revisar y reparar. Todo pasa en el servidor. Los tratos son de quien
 * los firmo, no de su clase: si la cambia, siguen corriendo; lo que ya no puede es dictar otros.
 */
public final class Cancilleria {
    static final String QUE = "canciller"; static final int CLASE = 3, CERCA = 64; private static final int BRASA = 15;
    private static final Map<UUID, Cuentas> DE = new HashMap<>(); private static final Map<UUID, String> DONDE = new HashMap<>(); private static final Map<UUID, Long> VOZ = new HashMap<>();
    private Cancilleria() { }
    static void olvida() { DE.clear(); DONDE.clear(); VOZ.clear(); }

    // ------------------------------------------------------------------ guardar

    /** Sus cuentas, o nulo si las escribio una version mas nueva: entonces no se tocan. */
    static Cuentas de(ServerPlayer p) { if (DE.containsKey(p.getUUID())) return DE.get(p.getUUID()); Cuentas c = Cuentas.lee(Hilo.lee(p, QUE).getByteArray("b")); DE.put(p.getUUID(), c); if (c != null) PuenteYPosta.adopta(p, c); return c; }
    /** Va en el jugador, igual que su inventario: lo pagado y su marca se guardan en el mismo instante. */
    static void guarda(ServerPlayer p, Cuentas c) { if (c == null || !c.toma()) return; CompoundTag t = Hilo.lee(p, QUE); t.putByteArray("b", c.escribe()); Hilo.guarda(p, QUE, t); }
    /** Solo para las lecciones: el trato de practica no queda debiendose. */ public static void olvida(ServerPlayer p) { Cuentas c = de(p); if (c == null || !com.codecinis.aprende.Aprende.es(p.server) || c.acuerdos.isEmpty()) return; c.acuerdos.clear(); c.cambio(); guarda(p, c); cuenta(p); }
    static boolean suya(ServerPlayer p) { Portador j = Vivas.de(p); return j != null && j.clase.numero == CLASE; }
    /** Como lleva la clase, o ninguna si ahora lleva otra. */
    public static Manera.Cual manera(ServerPlayer p) { Cuentas c = suya(p) ? de(p) : null; return c == null ? Manera.Cual.NINGUNA : c.manera.es; }
    /** Hizo algo propio de una de las tres maneras. */
    public static void hace(ServerPlayer p, Manera.Cual m, int cuanto) { Cuentas c = suya(p) ? de(p) : null; if (c != null && c.manera.hace(m, cuanto)) { c.cambio(); cuenta(p); } }
    /** Al amanecer se ve de que manera la lleva. Va en el modo de la clase, junto a la ley: asi lo ven tambien los demas. */
    private static void amanece(ServerPlayer p, Cuentas c, int hoy) {
        Portador j = Vivas.de(p); if (j == null || j.clase.numero != CLASE) return; if (c.manera.amanece(hoy, j.vivo.rango())) { c.cambio(); if (c.manera.es != Manera.Cual.NINGUNA) { di(p, "manera." + c.manera.es.name().toLowerCase(Locale.ROOT)); j.suena(SoundEvents.AMETHYST_BLOCK_CHIME, .8F, .8F); forma(p, new int[] {0, 1, 2, 3}[c.manera.es.ordinal()], 100); } cuenta(p); } int m = j.vivo.modo() & 3 | c.manera.es.ordinal() << 2; if (m != j.vivo.modo()) j.vivo.modo(m);
    }
    static int rango(ServerPlayer p) { Portador j = Vivas.de(p); return j == null ? 0 : j.vivo.rango(); }

    // ------------------------------------------------------------------ donde y con quien

    /** La campana de la aldea donde esta, o nulo. Se busca en los puntos que Minecraft ya tiene anotados. */
    static BlockPos campana(ServerLevel l, BlockPos b) { return l.getPoiManager().findClosest(h -> h.is(PoiTypes.MEETING), b, CERCA, PoiManager.Occupancy.ANY).orElse(null); }
    static String clave(ServerLevel l, BlockPos b) { return l.dimension().location() + "|" + b.getX() + "|" + b.getY() + "|" + b.getZ(); }
    private static String aldea(ServerPlayer p, BlockPos b) { BlockPos c = campana(p.serverLevel(), b); return c == null ? "" : clave(p.serverLevel(), c); }
    static String nombre(Entity e) { return e.getName().getString().length() > 40 ? e.getName().getString().substring(0, 40) : e.getName().getString(); }
    static Villager cerca(ServerPlayer p, int ser) { return p.serverLevel().getEntity(ser) instanceof Villager v && v.isAlive() && !v.isBaby() && v.distanceToSqr(p) < 49 ? v : null; }
    static int confia(Entity v, ServerPlayer p) { return Memoria.lazo(v, p, Memoria.Faceta.CONFIANZA); }
    /** La sospecha es de esa persona, y vive donde ya vive lo que siente: es la confianza bajo cero. */
    private static int recelo(Entity v, ServerPlayer p) { return Math.max(0, -confia(v, p)); }
    /** El trato con esa persona; si es quien decide, el de la aldea va primero. */
    private static Acuerdo trato(ServerPlayer p, Cuentas c, Villager v) { if (v == null) return null; Acuerdo a = c.pueblo(aldea(p, v.blockPosition())); if (a != null && (a.con.equals(v.getUUID()) || Aldea.alcalde(p, v))) return a; return c.con(v.getUUID()); }
    private static boolean responde(ServerPlayer p, Villager v) { for (Villager q : p.serverLevel().getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(32, 12, 32), x -> x != v && !x.isBaby())) if (confia(q, p) >= 10) return true; return false; }

    static void di(ServerPlayer p, String clave, Object... con) { CompoundTag t = new CompoundTag(); t.putString("que", "dice"); t.putString("c", "codecinis.canciller." + clave); ListTag l = new ListTag(); for (Object o : con) l.add(StringTag.valueOf(String.valueOf(o))); t.put("a", l); Hilo.a(p, QUE, t); }
    /** Pisadas en el suelo, solo para quien las mira. {@code nuevas}: frescas, y no con pasto encima. */
    static void rastro(ServerPlayer p, Vec3 v, Vec3 hacia, boolean nuevas) { CompoundTag t = new CompoundTag(); t.putString("que", "rastro"); t.putDouble("x", v.x); t.putDouble("y", v.y); t.putDouble("z", v.z); t.putDouble("dx", hacia.x); t.putDouble("dz", hacia.z); t.putBoolean("n", nuevas); Hilo.a(p, QUE, t); }
    /** Falto en la aldea de esa persona y no lo ha reparado. */
    static boolean debe(ServerPlayer p, Cuentas c, Villager v) { return c.debe() && c.debe(aldea(p, v.blockPosition())) != null; }
    static void suena(Entity v, SoundEvent s, float tono) { v.level().playSound(null, v.blockPosition(), s, SoundSource.NEUTRAL, .9F, tono); }

    // ------------------------------------------------------------------ conversar

    /** Lo mira y dice que se puede hacer con el. Conversar no pide Brasa. */
    public static boolean habla(ServerPlayer p, Villager v) {
        Cuentas c = de(p); if (c == null) return false; if (v.isBaby() || v.isSleeping()) { di(p, v.isBaby() ? "chico" : "duerme"); return true; } com.codecinis.aprende.Aprende.hizo(p, "conversa"); v.getLookControl().setLookAt(p);
        ListTag l = new ListTag(); Acuerdo a = trato(p, c, v); boolean alcalde = Aldea.alcalde(p, v); String al = aldea(p, v.blockPosition()); if (alcalde && suya(p)) forma(p, 4, 120); Acuerdo debe = c.debe(al); PuenteYPosta.opciones(p, c, v, l);
        if (debe != null) l.add(StringTag.valueOf("repara")); if (a != null && a.estado == Estado.ACTIVO && a.trae >= 0 && !a.hecho()) l.add(StringTag.valueOf("entrega")); if (a != null && a.estado == Estado.ACTIVO && !a.episodio()) l.add(StringTag.valueOf("deja")); if (a != null && a.estado == Estado.EN_REVISION) { l.add(StringTag.valueOf("reanuda")); l.add(StringTag.valueOf("suelta")); }
        if (a != null && a.estado == Estado.ACEPTADO) l.add(StringTag.valueOf("firma")); if ((a == null || !a.corre()) && suya(p)) l.add(StringTag.valueOf(alcalde ? "pacto" : "propone")); if (!suya(p) || !PuenteYPosta.rol(p, v.getUUID()).isEmpty() || alcalde) l.add(StringTag.valueOf("otras")); if (suya(p) || c.parteSi(al) != null && c.parteSi(al).sabe != 0 || !c.acuerdos.isEmpty()) l.add(StringTag.valueOf("cuaderno"));
        CompoundTag t = new CompoundTag(); t.putString("que", "rueda"); t.putInt("ser", v.getId()); t.putString("nombre", nombre(v)); String rol = PuenteYPosta.rol(p, v.getUUID()); t.putString("rol", rol.isEmpty() && alcalde ? "alcalde" : rol); int r = recelo(v, p); t.putString("cara", r >= Cuentas.CORROBORA ? "mal" : r > 0 ? "lejos" : confia(v, p) >= 20 ? "bien" : "nada"); t.put("hay", l); t.putBoolean("suya", suya(p)); Hilo.a(p, QUE, t); suena(v, SoundEvents.VILLAGER_AMBIENT, v.getVoicePitch()); return true;
    }

    static void pide(ServerPlayer p, CompoundTag t) {
        Cuentas c = de(p); if (c == null) return; Villager v = cerca(p, t.getInt("ser")); String que = t.getString("hace");
        switch (que) {
            case "ve" -> { }
            case "otras" -> { if (v != null) Memoria.conversa(p, v); return; }
            case "propone" -> { if (v != null && suya(p)) { if (Terminos.cabe("pueblo", t.getString("pide"), t.getString("da"))) Aldea.propone(p, c, v, aldea(p, v.blockPosition()), t.getString("pide"), t.getString("da"), t.getBoolean("insiste")); else propone(p, c, v, "vecino", t.getString("pide"), t.getString("da"), t.getBoolean("insiste")); } }
            case "pacto" -> { if (v != null && suya(p) && Aldea.alcalde(p, v)) { CompoundTag x = new CompoundTag(); x.putString("que", "pacto"); x.putInt("ser", v.getId()); Aldea.cuenta(p, aldea(p, v.blockPosition()), x); forma(p, 4, 160); Hilo.a(p, QUE, x); } }
            case "entrega" -> { if (v != null) Aldea.entrega(p, c, v, trato(p, c, v)); }
            case "firma" -> { Acuerdo a = trato(p, c, v); if (a != null && t.contains("rev")) firma(p, c, v, a, t.getInt("rev"), false); else if (a != null && a.estado == Estado.ACEPTADO) muestra(p, v, a); }
            case "anula" -> { Acuerdo a = trato(p, c, v); if (a != null && !a.corre()) { c.acuerdos.remove(a); c.cambio(); di(p, "retiraste"); } }
            case "deja" -> { Acuerdo a = trato(p, c, v); if (a != null && a.estado == Estado.ACTIVO && !a.episodio() && a.rescinde()) { Gente.suelta(a.con); Aldea.suelta(p, a); hace(p, Manera.Cual.ACUERDO, 1); di(p, a.daHace().equals("paga") ? "avisaste.paga" : "avisaste", a.nombre); suena(v, SoundEvents.VILLAGER_AMBIENT, 1); c.ordena(); c.cambio(); } }
            case "reanuda" -> { Acuerdo a = v == null ? null : c.con(v.getUUID()); if (a != null && a.reanuda(Memoria.dia(p.server) + 1)) { a.visto = 0; c.cambio(); di(p, "reanuda", a.nombre); suena(v, SoundEvents.VILLAGER_YES, 1); } }
            case "suelta" -> { Acuerdo a = v == null ? null : c.con(v.getUUID()); if (a != null && a.estado == Estado.EN_REVISION) suelta(p, c, a); }
            case "repara" -> { if (v != null) repara(p, c, v); }
            default -> { if (v != null) PuenteYPosta.pide(p, c, v, que); }
        }
        guarda(p, c); cuenta(p);
    }

    private static void propone(ServerPlayer p, Cuentas c, Villager v, String parte, String pide, String da, boolean insiste) {
        if (!Terminos.cabe(parte, pide, da)) return; Terminos.Da x = Terminos.da(da); String al = aldea(p, v.blockPosition()); if (al.isEmpty()) { di(p, "sin_aldea"); return; } Acuerdo ya = c.con(v.getUUID()); if (ya != null && ya.corre()) { di(p, "ya"); return; } int hoy = Memoria.dia(p.server), r = recelo(v, p); Cuentas.Dice d = c.valora(pide, da, al, r, confia(v, p), r >= Cuentas.CORROBORA && responde(p, v), insiste && c.respaldo(al) >= Cuentas.INSISTE, rango(p));
        if (d == Cuentas.Dice.LLENO) { di(p, "lleno", c.caben(rango(p))); return; } /* donde se aprende, el vecino dice que si: lo que se practica es el gesto */ if (com.codecinis.aprende.Aprende.es(p.server)) d = Cuentas.Dice.SI; int prenda = c.es(Manera.Cual.SENUELO) ? Terminos.numero("garantia") : 0; if (d == Cuentas.Dice.SI && x.hace().equals("paga") && lleva(p, x) < x.cuantos()) d = Cuentas.Dice.SIN_PAGO;
        Acuerdo a = c.propone(parte, v.getUUID(), nombre(v), al, p.blockPosition().asLong(), pide, da, hoy, hoy + Terminos.pide(pide).plazo()); if (a == null) return; a.garantia = prenda; a.responde(d == Cuentas.Dice.SI, d.name().toLowerCase(Locale.ROOT));
        if (d != Cuentas.Dice.SI) { di(p, "no." + d.name().toLowerCase(Locale.ROOT), a.nombre, x.cuantos()); suena(v, SoundEvents.VILLAGER_NO, v.getVoicePitch()); if (d == Cuentas.Dice.POCO && c.respaldo(al) >= Cuentas.INSISTE && !insiste) insiste(p, v, pide, da); return; }
        // El respaldo se gasta solo si hizo falta: sin insistir habria dicho que no.
        if (insiste && c.valora(pide, da, al, r, confia(v, p), true, false, rango(p)) == Cuentas.Dice.POCO) c.gasta(al, Cuentas.INSISTE); suena(v, SoundEvents.VILLAGER_YES, v.getVoicePitch()); muestra(p, v, a);
    }
    static void insiste(ServerPlayer p, Villager v, String pide, String da) { CompoundTag t = new CompoundTag(); t.putString("que", "insiste"); t.putInt("ser", v.getId()); t.putString("pide", pide); t.putString("da", da); Hilo.a(p, QUE, t); }
    private static int esmeraldas(ServerPlayer p) { return p.getAbilities().instabuild ? 64 : p.getInventory().countItem(Items.EMERALD); }
    /** El trato completo, antes de firmar: que hace cada uno, hasta cuando y como se sale. */
    static void muestra(ServerPlayer p, Villager v, Acuerdo a) { CompoundTag t = pinta(p, a); t.putBoolean("suya", suya(p)); t.putString("que", "trato"); t.putInt("ser", v.getId()); t.putInt("rev", a.rev); Hilo.a(p, QUE, t); }

    static Item objeto(String id) { return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation(id)); }
    private static int lleva(ServerPlayer p, Terminos.Da x) { return p.getAbilities().instabuild ? 64 : p.getInventory().countItem(objeto(x.objeto())); }
    /** @param rev la revision que el portador tenia delante */
    static boolean firma(ServerPlayer p, Cuentas c, Villager v, Acuerdo a, int rev, boolean sello) {
        if (a.estado != Estado.ACEPTADO) return false; if (a.rev != rev) { di(p, "cambio"); muestra(p, v, a); return false; } boolean episodio = a.episodio(), paga = a.daHace().equals("paga"); Terminos.Da x = Terminos.da(a.da); int pago = paga ? x.cuantos() : 0;
        if (!episodio && c.corren() >= c.caben(rango(p))) { di(p, "lleno", c.caben(rango(p))); return false; } if (a.garantia > 0 && esmeraldas(p) < a.garantia + pago) { di(p, "sin_prenda", a.nombre, a.garantia); return false; } if (paga && lleva(p, x) < pago) { di(p, "no.sin_pago", a.nombre, pago); return false; } if (episodio && !PuenteYPosta.puede(p, c, a)) return false;
        if (!a.firma(rev, sello, pago)) return false;
        if (paga && a.toma(Acuerdo.COBRO) && !p.getAbilities().instabuild) p.getInventory().clearOrCountMatchingItems(s -> s.is(objeto(x.objeto())), pago, p.inventoryMenu.getCraftSlots());
        if (a.garantia > 0 && a.toma(Acuerdo.GARANTIA) && !p.getAbilities().instabuild) p.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), a.garantia, p.inventoryMenu.getCraftSlots());
        if (a.pueblo()) Aldea.firma(p, a); else if (!episodio) a.lugar = p.blockPosition().asLong(); if (a.pideHace().equals("precio") && a.toma(Acuerdo.PRECIO)) v.getGossips().add(p.getUUID(), GossipType.MINOR_POSITIVE, 25);
        c.cambio(); guarda(p, c); di(p, sello ? "sellado" : "mano", a.nombre); com.codecinis.aprende.Aprende.hizo(p, "trato"); v.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); suena(v, SoundEvents.VILLAGER_YES, 1); if (episodio) PuenteYPosta.parte(p, c, a); return true;
    }

    // ------------------------------------------------------------------ El Sello

    /** El vecino al que mira, si hay algo aceptado que sellar. */
    public static Villager porSellar(Portador j) { Cuentas c = de(j.p); if (c == null || !(j.mira(6) instanceof EntityHitResult h) || !(h.getEntity() instanceof Villager v)) return null; Acuerdo a = trato(j.p, c, v); return a != null && a.estado == Estado.ACEPTADO ? v : null; }
    /** El conjuro. Sin Brasa no obliga a nadie a medias: no pasa nada y no gasta. */
    public static boolean sella(Portador j, int fuerza) {
        // La mirada llega recien; la cabeza, con que se apunta, se pone al dia al ciclo siguiente. Aqui se necesita ahora.
        j.p.setYHeadRot(j.p.getYRot());
        Villager v = porSellar(j); if (v == null) { if (j.mira(6) instanceof EntityHitResult h && h.getEntity() instanceof Villager q) habla(j.p, q); else di(j.p, "sella.nadie"); return false; } if (fuerza == 0) { di(j.p, "debil", BRASA); return false; }
        Cuentas c = de(j.p); Acuerdo a = trato(j.p, c, v); if (!firma(j.p, c, v, a, a.rev, true)) return false;
        j.gesto(6, v.position()); j.suena(SoundEvents.STONE_BUTTON_CLICK_ON, 1.1F, .6F); j.despues(6, () -> j.suena(SoundEvents.SMITHING_TABLE_USE, .5F, .8F)); j.avisa(com.codecinis.core.viva.Hecho.PROPIO_B, 1, null); forma(j.p, 0, 60); cuenta(j.p); return true;
    }
    /** Que forma muestra el objeto de la mano por un rato: 0 sello, 1 torre, 2 pluma, 3 llave, 4 baston. */
    public static void forma(ServerPlayer p, int cual, int ticks) { CompoundTag t = new CompoundTag(); t.putString("que", "forma"); t.putInt("n", cual); t.putInt("t", ticks); Hilo.a(p, QUE, t); }

    // ------------------------------------------------------------------ cerrar

    private static void suelta(ServerPlayer p, Cuentas c, Acuerdo a) { if (!a.rescinde()) return; Aldea.suelta(p, a); int n = a.devuelve(); if (n > 0 && !p.getAbilities().instabuild && Terminos.da(a.da) != null) da(p, new ItemStack(objeto(Terminos.da(a.da).objeto()), n)); di(p, n > 0 ? "suelta.paga" : "suelta", a.nombre, n); Gente.suelta(a.con); c.ordena(); c.cambio(); }
    static void da(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }
    static void cumple(ServerPlayer p, Cuentas c, Acuerdo a, Entity v) {
        if (!a.cumple()) return; com.codecinis.magic.Pago.acto(p, com.codecinis.magic.Pago.PALABRA); Gente.suelta(a.con); if (a.toma(Acuerdo.RESPALDO) && !a.episodio()) c.suma(a.aldea, "a" + a.id, Terminos.numero(a.pueblo() ? a.sellado ? "pueblo_sellado" : "pueblo" : a.sellado ? "sellado" : "cumple")); Aldea.suelta(p, a); hace(p, Manera.Cual.ACUERDO, 1); if (v != null) { long n = Memoria.confirma(p, a.pueblo() ? "pacto_cumplido" : "acuerdo_cumplido", v, "@codecinis.canciller.pide." + a.pide); Eco.cuenta(p, v, n, true, a.pueblo() ? 1 : .4F); if (n != 0) { Memoria.cambia(v, p, Memoria.Faceta.CONFIANZA, 6, n); Memoria.cambia(v, p, Memoria.Faceta.RESPETO, 4, n); } }
        a.cierra(); Portador j = Vivas.de(p); if (j != null && j.clase.numero == CLASE) j.avisa(com.codecinis.core.viva.Hecho.PROPIO_A, 1, null); if (!a.pideHace().equals("avisa")) di(p, "cumplido." + a.pide, a.nombre); else if (a.nota.isEmpty()) di(p, "informe.nada", a.nombre); else { String[] s = a.nota.split("\\|"); di(p, "informe", a.nombre, "@" + s[0], "@" + s[1], "@codecinis.canciller.cuando." + s[2]); } c.ordena(); c.cambio();
    }
    static void rompe(ServerPlayer p, Cuentas c, Acuerdo a, String por, Entity v) {
        if (!a.rompe(por)) return; Gente.suelta(a.con); Aldea.suelta(p, a); if (a.pueblo()) c.suma(a.aldea, "r" + a.id, -Terminos.numero("pueblo_roto")); c.cambio(); if (v != null && a.toma(Acuerdo.RECELO)) { long n = Memoria.confirma(p, a.pueblo() ? "pacto_roto" : "acuerdo_roto", v, ""); Eco.cuenta(p, v, n, false, a.pueblo() ? 1 : .5F); if (n != 0) Memoria.cambia(v, p, Memoria.Faceta.CONFIANZA, -Terminos.numero("roto"), n); } di(p, a.pueblo() ? "roto.pueblo" : "roto", a.nombre);
    }
    /** Lo que diga la parte, a cualquiera de esa aldea. Lo que paso sigue anotado. */
    private static void repara(ServerPlayer p, Cuentas c, Villager v) {
        Acuerdo a = c.debe(aldea(p, v.blockPosition())); if (a == null) return; Terminos.Repara r = Terminos.repara(a.parte); Item con = objeto(r.objeto()); if (!p.getAbilities().instabuild && p.getInventory().countItem(con) < r.cuantos()) { di(p, "repara.falta", p.getInventory().countItem(con)); return; } if (!a.repara()) return; if (!p.getAbilities().instabuild) p.getInventory().clearOrCountMatchingItems(s -> s.is(con), r.cuantos(), p.inventoryMenu.getCraftSlots());
        com.codecinis.magic.Pago.acto(p, com.codecinis.magic.Pago.REPARA); long n = Memoria.confirma(p, "acuerdo_reparado", v, ""); Entity q = p.serverLevel().getEntity(a.con); if (n != 0) Memoria.cambia(q == null ? v : q, p, Memoria.Faceta.CONFIANZA, Terminos.numero("reparado"), n); hace(p, Manera.Cual.ACUERDO, 1); di(p, "reparado"); suena(v, SoundEvents.VILLAGER_YES, 1); c.ordena(); c.cambio();
    }

    // ------------------------------------------------------------------ una vez por segundo, solo si hay algo escrito

    static void segundo(ServerPlayer p) {
        Cuentas c = de(p); if (c == null) return; int hoy = Memoria.dia(p.server); amanece(p, c, hoy); c.mira(hoy); boolean prendas = false; for (Acuerdo a : c.acuerdos) { int n = a.vuelve(); if (n > 0) { if (!p.getAbilities().instabuild) da(p, new ItemStack(Items.EMERALD, n)); di(p, "prenda_vuelve", n); c.cambio(); prendas = true; } } if (prendas) c.ordena(); for (Acuerdo a : c.acuerdos) if (a.estado == Estado.RESCINDIDO && a.reserva > 0 && Terminos.da(a.da) != null) { int n = a.devuelve(); if (n > 0) { if (!p.getAbilities().instabuild) da(p, new ItemStack(objeto(Terminos.da(a.da).objeto()), n)); c.cambio(); } } PuenteYPosta.segundo(p, c, hoy); if (!c.acuerdos.isEmpty()) { long h = p.serverLevel().getDayTime() % 24000; boolean noche = h >= 12500 && h < 23500; for (Acuerdo a : List.copyOf(c.acuerdos)) if (a.estado == Estado.ACTIVO && a.pueblo()) Aldea.corre(p, c, a, hoy, h, noche); else if (a.estado == Estado.ACTIVO && !a.episodio()) corre(p, c, a, hoy, h, noche); }
        if (p.tickCount % 200 < 20 && (suya(p) || !c.acuerdos.isEmpty() || !c.partes().isEmpty())) { String d = aldea(p, p.blockPosition()); if (!d.equals(DONDE.put(p.getUUID(), d))) cuenta(p); } guarda(p, c);
    }
    private static void corre(ServerPlayer p, Cuentas c, Acuerdo a, int hoy, long h, boolean noche) {
        ServerLevel l = p.serverLevel(); boolean aqui = a.aldea.startsWith(l.dimension().location() + "|"); Villager v = aqui ? Gente.vive(l, a.con) : null; String[] s = a.aldea.split("\\|"); Vec3 centro = new Vec3(Integer.parseInt(s[1]), Integer.parseInt(s[2]), Integer.parseInt(s[3])); double lejos = aqui ? p.position().multiply(1, 0, 1).distanceTo(centro.multiply(1, 0, 1)) : 999;
        // Lo que le toca al portador. Primero un aviso; a los sesenta segundos, lo dejo.
        if (a.daHace().equals("queda") && noche) { int hasta = Terminos.da(a.da).segundos(); if (lejos > CERCA) { a.lejos++; c.cambio(); if (a.lejos == 5) di(p, "te_alejas", hasta - 5); if (a.lejos >= hasta) { rompe(p, c, a, "lejos", v); return; } } else if (a.lejos > 0) a.lejos--; }
        if (v != null && (a.pideHace().equals("vigila") && noche || a.pideHace().equals("avisa") && (h >= 11800 && h < 14000 || h >= 22800 || h < 200))) {
            Vec3 b = Vec3.atBottomCenterOf(BlockPos.of(a.lugar)); Gente.manda(v, b, b.add(b.subtract(centro).multiply(1, 0, 1).normalize().scale(8)).add(0, 1.5, 0), .55); if (a.sellado) Gente.aguanta(v);
            if (v.distanceToSqr(b) < 9) { if (a.visto < 9999) a.visto++; if (a.visto % 20 == 1) c.cambio(); mira(p, a, v, h); }
        }
        if (hoy < a.vence || noche) return; if (a.pideHace().equals("precio")) { cumple(p, c, a, v); return; }
        // Sin haberlo visto cumplir no se le cree ni se le culpa: se revisa.
        if (v == null) return; if (a.visto >= 15) cumple(p, c, a, v); else if (a.imposible("nosevio")) { di(p, "revision.nosevio", a.nombre); c.cambio(); }
    }
    /** Lo que ve desde donde esta, y nada mas. Vigilando, da la voz; mirando, lo cuenta al amanecer. */
    private static void mira(ServerPlayer p, Acuerdo a, Villager v, long h) {
        LivingEntity e = null; for (LivingEntity q : v.level().getEntitiesOfClass(LivingEntity.class, v.getBoundingBox().inflate(18, 8, 18), q -> com.codecinis.maestro.Maestro.enemigo(q, p) && !q.isInvisible() && v.hasLineOfSight(q))) if (e == null || q.distanceToSqr(v) < e.distanceToSqr(v)) e = q; if (e == null) return; String donde = rumbo(e.getX() - v.getX(), e.getZ() - v.getZ());
        if (a.pideHace().equals("avisa")) { a.nota = e.getType().getDescriptionId() + "|" + donde + "|" + (h < 12600 && h > 6000 ? "tarde" : h < 20000 && h > 6000 ? "noche" : "alba"); de(p).cambio(); return; }
        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false)); long t = v.level().getGameTime(); if (t - VOZ.getOrDefault(v.getUUID(), -999L) < 500 || p.distanceToSqr(v) > 96 * 96) return; VOZ.put(v.getUUID(), t); suena(v, SoundEvents.VILLAGER_NO, .9F); v.level().playSound(null, v.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.6F, 1.3F); di(p, "alerta", a.nombre, "@" + donde);
    }
    static String rumbo(double x, double z) { return "codecinis.canciller.rumbo." + Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(x, -z)) / 45), 8); }

    /** Murio alguien: lo que habia con el no se puede cumplir, y nadie falto. */
    static void muere(Villager v, ServerPlayer p) { Cuentas c = DE.get(p.getUUID()); if (c == null) return; for (Acuerdo a : List.copyOf(c.acuerdos)) if (a.con.equals(v.getUUID()) && (!a.pueblo() || a.abierto())) { if (a.estado == Estado.EN_REVISION || a.imposible("murio")) suelta(p, c, a); else if (a.abierto()) { c.acuerdos.remove(a); c.cambio(); } } guarda(p, c); cuenta(p); }
    /** Cayo el portador: no es una falta. Los minutos que estuvo lejos no cuentan. */
    static void cae(ServerPlayer p) { Cuentas c = de(p); if (c == null) return; for (Acuerdo a : c.acuerdos) a.lejos = 0; PuenteYPosta.cae(p, c); c.cambio(); guarda(p, c); }
    static void hiere(ServerPlayer p, Villager v) { Cuentas c = de(p); if (c == null) return; for (Acuerdo a : List.copyOf(c.acuerdos)) if (a.estado == Estado.ACTIVO && (a.daHace().equals("no_hiere") || a.pueblo()) && a.aldea.equals(aldea(p, v.blockPosition()))) rompe(p, c, a, "hirio", v); guarda(p, c); cuenta(p); }
    static void entra(ServerPlayer p) { DE.remove(p.getUUID()); Cuentas c = de(p); if (c != null) { c.vuelve(Memoria.dia(p.server)); guarda(p, c); } cuenta(p); }
    static void sale(ServerPlayer p) { Cuentas c = DE.remove(p.getUUID()); if (c != null) { for (Acuerdo a : c.acuerdos) Gente.suelta(a.con); guarda(p, c); } DONDE.remove(p.getUUID()); }
    /** Un edicto dictado en una aldea queda de precedente: uno por ley y por dia. */
    public static void edicto(ServerPlayer p, int ley, Vec3 donde) { Cuentas c = de(p); if (c == null) return; Aldea.ley(p, c, ley, donde); String al = aldea(p, p.blockPosition()); int hoy = Memoria.dia(p.server); for (Cuentas.Precedente q : c.precedentes) if (q.dia() == hoy && q.que().equals("edicto" + ley)) return; if (al.isEmpty()) return; c.anota(new Cuentas.Precedente(hoy, al, "", "edicto" + ley, "rigio")); guarda(p, c); cuenta(p); }

    // ------------------------------------------------------------------ lo que ve su libro

    private static CompoundTag pinta(ServerPlayer p, Acuerdo a) { CompoundTag t = new CompoundTag(); t.putInt("id", a.id); t.putString("nombre", a.nombre); t.putString("parte", a.parte); t.putString("pide", a.pide); t.putString("da", a.da); t.putString("estado", a.estado.name().toLowerCase(Locale.ROOT)); t.putInt("faltan", Math.max(0, a.vence - Memoria.dia(p.server))); t.putBoolean("sellado", a.sellado); t.putString("causa", a.causa); t.putBoolean("visto", a.visto >= 15); t.putInt("trae", a.trae); t.putInt("cosa", a.cosa); t.putInt("lleva", a.lleva); t.putInt("meta", a.meta); t.putInt("prenda", a.garantia); return t; }
    /** Solo lo que el portador sabe. Lo que siente cada persona no viaja. */
    static void cuenta(ServerPlayer p) {
        Cuentas c = de(p); if (c == null) return; CompoundTag t = new CompoundTag(); t.putString("que", "son"); String al = aldea(p, p.blockPosition()); t.putBoolean("aqui", !al.isEmpty()); t.putInt("grado", al.isEmpty() ? 0 : Cuentas.grado(c.respaldo(al))); t.putInt("caben", c.caben(rango(p))); if (suya(p)) { Aldea.cuenta(p, al, t); t.putString("manera", c.manera.es.name().toLowerCase(Locale.ROOT)); t.putString("asoma", c.manera.asoma().name().toLowerCase(Locale.ROOT)); t.putBoolean("rango", rango(p) >= Manera.DESDE); }
        ListTag l = new ListTag(); for (Acuerdo a : c.acuerdos) l.add(pinta(p, a)); t.put("acuerdos", l); ListTag q = new ListTag(); for (Cuentas.Precedente r : c.precedentes) { CompoundTag x = new CompoundTag(); x.putInt("dia", r.dia()); x.putString("nombre", r.nombre()); x.putString("fue", r.que()); x.putString("como", r.como()); x.putBoolean("aqui", r.aldea().equals(al)); q.add(x); } t.put("precedentes", q); PuenteYPosta.cuenta(p, c, al, t); Hilo.a(p, QUE, t);
    }
    /** Para probar. */ public static Puente puente(ServerPlayer p) { return PuenteYPosta.prueba(p); } public static String obra(ServerPlayer p) { return Obra.estado(p.serverLevel()); }
    public static String estado(ServerPlayer p) { return PuenteYPosta.estado(p); }
    public static Cuentas cuentas(ServerPlayer p) { return de(p); }
    public static void manda(ServerPlayer p, CompoundTag t) { pide(p, t); }
}
