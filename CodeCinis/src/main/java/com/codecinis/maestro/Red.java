package com.codecinis.maestro;

import com.codecinis.core.lugares.*;
import com.codecinis.core.micelio.Ramas;
import com.codecinis.hilo.Hilo;
import com.codecinis.lugares.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * La red: como los hongos llevan lo que un lugar aprendio hasta otro. Es la historia larga de esta clase. Todo se decide aqui y se
 * guarda con el jugador; los lugares son los de {@link Lugares}, los mismos de todos.
 */
public final class Red {
    private static final String QUE = "red"; private static final Map<UUID, Long> MIRO = new HashMap<>();
    private Red() { }
    public static void conecta() { Hilo.atiende(QUE, (p, t) -> { if (!Maestro.es(p)) return; switch (t.getString("hace")) { case "raiz" -> raiz(p); case "envia" -> envia(p, t.getString("de"), t.getString("a"), t.getInt("modo")); case "prueba" -> prueba(p, t.getInt("modo")); case "une" -> une(p); default -> { } } cuenta(p); }); }
    private static CompoundTag lee(ServerPlayer p) { return Hilo.lee(p, QUE); }
    private static void guarda(ServerPlayer p, CompoundTag t) { Hilo.guarda(p, QUE, t); }
    private static int[] rumbo(CompoundTag t) { int[] v = t.getIntArray("rumbo"); return v.length == 3 ? v : new int[3]; }
    private static void dice(ServerPlayer p, String c) { Lugares.avisa(p, "codecinis.red." + c); }
    private static int hoy(ServerPlayer p) { return Lugares.dia(p.server); }
    private static Esbirro cerca(ServerPlayer p) { for (Ficha f : Maestro.fichas(p)) { Esbirro c = Maestro.cuerpo(p, f.id); if (c != null && c.estado() == Esbirro.DE_PIE && c.distanceToSqr(p) < 144) return c; } return null; }
    private static void paso(ServerPlayer p, CompoundTag t, int n) { t.putInt("paso", n); t.putInt("desde", hoy(p)); guarda(p, t); p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, .7F); p.level().playSound(null, p.blockPosition(), SoundEvents.FUNGUS_PLACE, SoundSource.PLAYERS, 1, .8F); dice(p, "paso." + n); }

    // ------------------------------------------------------------------ los companeros miran, y se escucha

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 11 || !Maestro.es(p) || !p.isAlive()) return; Lugares u = Lugares.de(p.server); String k = Lugares.clave(p.level(), p.blockPosition()); Zona z = u.mira(k); CompoundTag t = lee(p); long ahora = p.level().getGameTime();
        llega(p, u, t);
        if (z != null && z.etapa != Zona.NADA && z.medio && !com.codecinis.magic.Fights.recent(p) && ahora - MIRO.getOrDefault(p.getUUID(), -9999L) > 900 && p.distanceToSqr(z.x, p.getY(), z.z) < 48 * 48) {
            Esbirro c = cerca(p); if (c != null) { MIRO.put(p.getUUID(), ahora); c.getLookControl().setLookAt(z.x, z.y, z.z, 60, 40); Vec3 v = new Vec3(z.x - c.getX(), 0, z.z - c.getZ()); if (v.length() > 3) { v = v.normalize().scale(5); c.getNavigation().moveTo(c.getX() + v.x, c.getY(), c.getZ() + v.z, 1); } c.playSound(SoundEvents.FUNGUS_HIT, .8F, 1.8F); senal(p, c.position(), new Vec3(z.x, z.y, z.z), c.hongo());
                if (z.etapa == Zona.HERIDA && t.getInt("paso") == Rumbo.NADA) { t.putString("primero", k); paso(p, t, Rumbo.MIRA); cuenta(p); } else if (t.getInt("paso") < Rumbo.RAIZ) dice(p, "mira"); }
        }
        if (t.getInt("paso") == Rumbo.UNIDO) vive(p, z, Rumbo.manda(rumbo(t)));
    }
    /** Pixeles que corren por el suelo de un lado a otro. */
    private static void senal(ServerPlayer p, Vec3 a, Vec3 b, int hongo) { CompoundTag t = new CompoundTag(); t.putString("que", "senal"); t.putDouble("x", a.x); t.putDouble("y", a.y); t.putDouble("z", a.z); t.putDouble("a", b.x); t.putDouble("b", b.y); t.putDouble("c", b.z); t.putInt("color", Hongo.COLOR[Math.floorMod(hongo, Hongo.COLOR.length)]); Hilo.a(p, "lugares", t); }

    /** Lo llama el lugar al escucharlo. Devuelve hacia que otro lugar corre esa senal, o vacio. */
    public static String oye(ServerPlayer p, Lugares u, String k, Zona z) {
        if (!Maestro.es(p)) return ""; CompoundTag t = lee(p); int paso = t.getInt("paso"); Esbirro c = cerca(p);
        if (c != null && paso == Rumbo.MIRA && z.etapa != Zona.NADA) paso(p, t, Rumbo.OYE); else if (c != null && paso == Rumbo.OYE && z.etapa >= Zona.SANA) { t.putInt("sabe", 1 << z.etapa); paso(p, t, Rumbo.APRENDE); } else if (c != null && z.etapa >= Zona.SANA && (t.getInt("sabe") & 1 << z.etapa) == 0 && paso >= Rumbo.APRENDE) { t.putInt("sabe", t.getInt("sabe") | 1 << z.etapa); guarda(p, t); }
        CompoundTag v = t.getCompound("va"); if (!v.isEmpty() && v.getInt("modo") == Rumbo.CAMBIAR && (k.equals(v.getString("de")) || k.equals(v.getString("a")))) { v.putInt("oido", v.getInt("oido") | (k.equals(v.getString("de")) ? 1 : 2)); t.put("va", v); guarda(p, t); }
        if (t.getInt("paso") == Rumbo.PRUEBA && bosque(p.level()) && c != null) { t.putBoolean("alla", true); guarda(p, t); dice(p, "alla"); }
        String mejor = ""; double cerca = Double.MAX_VALUE; for (String q : Lugares.conoce(p)) { if (q.equals(k) || !q.startsWith(k.substring(0, k.indexOf('|') + 1))) continue; Zona o = u.mira(q); if (o == null || o.etapa == Zona.NADA) continue; double d = Math.hypot(o.x - p.getX(), o.z - p.getZ()); if (d < cerca) { cerca = d; mejor = o.x + "|" + o.z + "|" + q; } } cuenta(p); return mejor;
    }
    private static boolean bosque(Level l) { return l.dimension().location().getNamespace().equals("twilightforest"); }

    // ------------------------------------------------------------------ el Abuelo

    /** Uno de los suyos, ya Joven, echa raices donde esta parado su jugador. Deja de andar, y se puede volver atras. */
    private static void raiz(ServerPlayer p) {
        CompoundTag t = lee(p); if (t.getInt("paso") < Rumbo.APRENDE || t.contains("abuelo")) return; Ficha f = null; for (Ficha q : Maestro.fichas(p)) if (q.etapa >= Ramas.JOVEN && !q.caido()) f = q; if (f == null) { dice(p, "sinjoven"); return; }
        // Donde mira, y si ahi no cabe, a los lados.
        ServerLevel l = p.serverLevel(); BlockPos b = null; String no = "sintierra"; if (Lugares.vive(l)) for (int g : new int[] {0, 40, -40, 80, -80, 130, -130, 180}) { BlockPos q = BlockPos.containing(p.position().add(Vec3.directionFromRotation(0, p.getYRot() + g).scale(2.6))); for (int i = 0; i < 3 && l.getBlockState(q.below()).canBeReplaced(); i++) q = q.below(); if (!l.getBlockState(q.below()).is(BlockTags.DIRT)) continue; no = "sinlugar"; boolean cabe = true; for (BlockPos x : BlockPos.betweenClosed(q.offset(-1, 0, -1), q.offset(1, 3, 1))) cabe &= l.getBlockState(x).canBeReplaced() && l.getFluidState(x).isEmpty(); if (cabe) { b = q; break; } } if (b == null) { dice(p, no); return; }
        l.setBlock(b, RegistroMaestro.ABUELO.get().defaultBlockState(), 3); if (!(l.getBlockEntity(b) instanceof AbueloEntidad a)) return; a.pone(p.getUUID(), f.guarda(), hoy(p), (float) Math.toDegrees(Math.atan2(p.getX() - b.getX() - .5, p.getZ() - b.getZ() - .5))); Maestro.sale(p, f); t.putLong("abuelo", b.asLong()); t.putString("abuelo_en", l.dimension().location().toString()); t.putInt("nacio", hoy(p)); if (t.getInt("paso") == Rumbo.APRENDE) paso(p, t, Rumbo.RAIZ); else guarda(p, t); l.playSound(null, b, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 1, .6F); Lugares.muestra(l, b, 1);
    }
    /** Lo sacaron, o se fue: el companero vuelve a andar con su jugador. Lo vivido no se pierde. */
    static void suelta(ServerLevel l, UUID de, CompoundTag ficha) {
        ServerPlayer p = l.getServer().getPlayerList().getPlayer(de); if (p == null) { l.getServer().overworld().getDataStorage().computeIfAbsent(Espera::lee, Espera::new, "codecinis_red").pone(de, ficha); return; } vuelve(p, ficha);
    }
    private static void vuelve(ServerPlayer p, CompoundTag ficha) { CompoundTag t = lee(p); t.remove("abuelo"); t.remove("abuelo_en"); guarda(p, t); if (!Maestro.entraFicha(p, ficha)) { t.put("guardado", ficha); guarda(p, t); dice(p, "guardado"); } else dice(p, "suelto"); cuenta(p); }
    /** Los que quedaron sin su jugador conectado. */
    static final class Espera extends net.minecraft.world.level.saveddata.SavedData { final Map<UUID, CompoundTag> son = new HashMap<>(); static Espera lee(CompoundTag t) { Espera e = new Espera(); for (String k : t.getAllKeys()) e.son.put(UUID.fromString(k), t.getCompound(k)); return e; } void pone(UUID u, CompoundTag f) { son.put(u, f); setDirty(); } @Override public CompoundTag save(CompoundTag t) { son.forEach((u, f) -> t.put(u.toString(), f)); return t; } }
    static boolean suyo(ServerPlayer p, BlockPos b) { CompoundTag t = lee(p); return t.contains("abuelo") && t.getLong("abuelo") == b.asLong(); }

    // ------------------------------------------------------------------ llevar de un lugar a otro

    private static void envia(ServerPlayer p, String de, String a, int modo) {
        CompoundTag t = lee(p); if (!t.contains("abuelo") || de.equals(a) || modo < 0 || modo > 2) return; Lugares u = Lugares.de(p.server); List<String> son = Lugares.conoce(p); if (!son.contains(de) || !son.contains(a)) return; Zona x = u.mira(de), y = u.zona(a); int d = hoy(p);
        if (!t.getCompound("va").isEmpty()) { dice(p, "ocupada"); return; } if (t.getInt("envio") == d && t.contains("envio")) { dice(p, "manana"); return; } if (x == null || x.etapa < Zona.SANA) { dice(p, "noaprendio"); return; } if (x.cansada(d)) { dice(p, "cansada"); return; } if (modo == Rumbo.CAMBIAR && (y.etapa < Zona.SANA || y.etapa == x.etapa && y.grado == x.grado)) { dice(p, "iguales"); return; }
        CompoundTag v = new CompoundTag(); v.putString("de", de); v.putString("a", a); v.putInt("modo", modo); v.putInt("dia", d); t.put("va", v); t.putInt("envio", d); if (modo == Rumbo.CUIDAR) x.presta(d, 2); else if (modo == Rumbo.EXIGIR) x.empuja(Zona.SECA, 1, d); u.setDirty(); int[] r = rumbo(t); Rumbo.suma(r, modo, 1); t.putIntArray("rumbo", r); guarda(p, t); p.level().playSound(null, p.blockPosition(), SoundEvents.FUNGUS_PLACE, SoundSource.PLAYERS, 1, .6F); dice(p, "sale." + Rumbo.MODO[modo]); Lugares.cuenta(p);
    }
    /** Llega solo, pasados los dias. El trueque ademas pide haber escuchado los dos lados. */
    private static void llega(ServerPlayer p, Lugares u, CompoundTag t) {
        CompoundTag v = t.getCompound("va"); if (v.isEmpty()) return; int modo = v.getInt("modo"), d = hoy(p); if (d - v.getInt("dia") < Rumbo.tarda(modo) || modo == Rumbo.CAMBIAR && v.getInt("oido") != 3) return; Zona x = u.zona(v.getString("de")), y = u.zona(v.getString("a"));
        if (!y.medio) { String[] s = v.getString("a").split("\\|"); y.x = Integer.parseInt(s[1]) * Zona.LADO + 64; y.z = Integer.parseInt(s[2]) * Zona.LADO + 64; y.y = 64; y.medio = true; }
        switch (modo) { case Rumbo.CUIDAR -> y.empuja(Zona.SANA, y.etapa == Zona.SANA ? y.grado + 1 : 1, d); case Rumbo.EXIGIR -> y.empuja(y.etapa >= Zona.SANA ? y.etapa : Zona.SANA, 3, d); default -> { int gx = x.grado, gy = y.grado; x.empuja(x.etapa, gx + 1, d); y.empuja(y.etapa, gy + 1, d); } }
        u.setDirty(); t.remove("va"); int n = t.getInt("envios") + 1; t.putInt("envios", n); t.putString("dio", v.getString("de")); t.putString("tuvo", v.getString("a")); if (t.getInt("paso") == Rumbo.RAIZ && n >= Rumbo.ENVIOS) paso(p, t, Rumbo.PRUEBA); else { guarda(p, t); dice(p, "llega." + Rumbo.MODO[modo]); } Lugares.cuenta(p); cuenta(p);
    }
    /** Volvio a cuidar al que presto. Eso tambien inclina. */
    public static void devuelve(ServerPlayer p, String k) { if (!Maestro.es(p)) return; CompoundTag t = lee(p); if (!k.equals(t.getString("dio")) && !k.equals(t.getCompound("va").getString("de")) || t.getInt("devolvio") == hoy(p) && t.contains("devolvio")) return; int[] r = rumbo(t); Rumbo.suma(r, Rumbo.TRUEQUE, 1); t.putIntArray("rumbo", r); t.putInt("devolvio", hoy(p)); guarda(p, t); dice(p, "devuelve"); cuenta(p); }

    /** El mismo dilema al reves: el que recibio ahora tiene de sobra y el que dio esta cansado. */
    private static void prueba(ServerPlayer p, int modo) {
        CompoundTag t = lee(p); if (t.getInt("paso") != Rumbo.PRUEBA || modo < 0 || modo > 2 || !lista(p, t)) return; Lugares u = Lugares.de(p.server); int d = hoy(p); Zona dio = u.zona(t.getString("dio")), tuvo = u.zona(t.getString("tuvo"));
        switch (modo) { case Rumbo.CUIDAR -> { tuvo.presta(d, 2); dio.empuja(Zona.SANA, 2, d); } case Rumbo.CAMBIAR -> { dio.empuja(dio.etapa < Zona.SANA ? Zona.SOLA : dio.etapa, 2, d); tuvo.empuja(tuvo.etapa < Zona.SANA ? Zona.SOLA : tuvo.etapa, 2, d); } default -> { dio.empuja(Zona.SECA, 3, d); tuvo.empuja(tuvo.etapa < Zona.SANA ? Zona.SANA : tuvo.etapa, 3, d); } }
        u.setDirty(); int[] r = rumbo(t); Rumbo.suma(r, modo, 2); t.putIntArray("rumbo", r); t.putInt("respuesta", modo); paso(p, t, Rumbo.DECIDE); Lugares.cuenta(p);
    }
    /** Se resuelve en el bosque del otro lado. Si nadie va en tres dias, el Abuelo la cuenta en casa. */
    private static boolean lista(ServerPlayer p, CompoundTag t) { return t.getBoolean("alla") || hoy(p) - t.getInt("desde") >= 3 || !tiene(p.server.getAllLevels()); }
    private static boolean tiene(Iterable<ServerLevel> i) { for (ServerLevel l : i) if (bosque(l)) return true; return false; }

    private static void une(ServerPlayer p) {
        CompoundTag t = lee(p); int m = Rumbo.manda(rumbo(t)); if (t.getInt("paso") != Rumbo.DECIDE) return; if (!t.contains("abuelo") || !p.blockPosition().closerThan(BlockPos.of(t.getLong("abuelo")), 8) || !p.level().dimension().location().toString().equals(t.getString("abuelo_en"))) { dice(p, "juntoalabuelo"); return; } if (m == Rumbo.SIN) { dice(p, "mezclado"); return; }
        paso(p, t, Rumbo.UNIDO); CompoundTag q = new CompoundTag(); q.putString("que", "une"); q.putLong("b", t.getLong("abuelo")); q.putInt("rumbo", m); q.putInt("ser", p.getId()); Hilo.aTodos(p, "lugares", q); dice(p, "unido." + Rumbo.NOMBRE[m]);
    }

    // ------------------------------------------------------------------ despues de unirse

    /** Lo que gana en los lugares que conoce. Cambia solo si cambia el rumbo. */
    private static void vive(ServerPlayer p, Zona z, int m) {
        if (z == null || z.etapa < Zona.SANA || m == Rumbo.SIN || com.codecinis.magic.Fights.recent(p) || p.tickCount % 80 != 11) return;
        if (m == Rumbo.VERGEL && z.etapa == Zona.SANA) { p.heal(1); for (Ficha f : Maestro.fichas(p)) { Esbirro c = Maestro.cuerpo(p, f.id); if (c != null && c.estado() == Esbirro.DE_PIE) c.heal(1); } }
    }
    @SubscribeEvent public static void alApuntar(LivingChangeTargetEvent e) {
        if (e.isCanceled() || !(e.getNewTarget() instanceof ServerPlayer p) || !(e.getEntity() instanceof Enemy) || !(e.getEntity() instanceof Mob q) || !Maestro.es(p) || q.getTarget() == p) return; CompoundTag t = lee(p); if (t.getInt("paso") != Rumbo.UNIDO) return; int m = Rumbo.manda(rumbo(t)); Zona z = Lugares.de(p.server).mira(Lugares.clave(p.level(), q.blockPosition())); if (z == null || z.etapa < Zona.SANA) return;
        // Trueque: la primera vez duda. Plaga: donde se exigio, llega ya con esporas encima.
        if (m == Rumbo.TRUEQUE && q.getLastHurtByMob() == null && !q.getPersistentData().getBoolean("codecinis_dudo") && q.canChangeDimensions()) { q.getPersistentData().putBoolean("codecinis_dudo", true); if (q.getRandom().nextInt(2) == 0) e.setCanceled(true); }
        else if (m == Rumbo.PLAGA && z.etapa == Zona.SECA && !q.getPersistentData().getBoolean("codecinis_tomado")) { q.getPersistentData().putBoolean("codecinis_tomado", true); Maestro.llena(p, q, 2); }
    }
    @SubscribeEvent public static void alEntrar(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) { if (!(e.getEntity() instanceof ServerPlayer p)) return; Espera x = p.server.overworld().getDataStorage().computeIfAbsent(Espera::lee, Espera::new, "codecinis_red"); CompoundTag f = x.son.remove(p.getUUID()); if (f != null) { x.setDirty(); vuelve(p, f); } }
    /** Si quedo uno sin lugar, entra apenas haya. */
    static void siCabe(ServerPlayer p) { CompoundTag t = lee(p); if (t.contains("guardado") && Maestro.entraFicha(p, t.getCompound("guardado"))) { t.remove("guardado"); guarda(p, t); dice(p, "suelto"); } }

    static void cuenta(ServerPlayer p) {
        if (!Maestro.es(p)) return; siCabe(p); CompoundTag t = lee(p); int m = Rumbo.manda(rumbo(t)); t.putInt("manda", m); t.putInt("hoy", hoy(p)); t.putBoolean("lista", t.getInt("paso") == Rumbo.PRUEBA && lista(p, t)); boolean j = false; for (Ficha f : Maestro.fichas(p)) j |= f.etapa >= Ramas.JOVEN; t.putBoolean("joven", j); t.remove("guardado"); Hilo.a(p, QUE, t);
    }
}
