package com.codecinis.monstruos;

import com.codecinis.CodeCinis;
import com.codecinis.core.monstruos.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.stats.Stats;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * El que se acuerda de ti. Un monstruo que venció a un jugador, o que se le fue herido, vuelve otra noche en el lugar de uno que ya
 * iba a nacer. Vive en los datos del mundo; en la entidad solo queda una seña. Trabaja con sucesos: nada cada ciclo. Ver FAMA.md.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class Fama extends SavedData {
    /** Un monstruo con fama vuelve, tiene más vida y suelta algo: eso cambia el juego. Por eso no basta con la calidad; hay que haber pedido los monstruos en los Ajustes. */
    public static final boolean ENCENDIDA = com.codecinis.golem.Interruptor.MONSTRUOS.pedido();
    /** Los números de la fama: vida con que se tiene que ir, una de cada cuántas, a cuántos bloques vuelve, días hasta olvidar, días de juego del jugador, vida de más. */
    private static final double HERIDO = .5, MAS_VIDA = .2; private static final int UNA_DE = 3, VUELVE_A = 48, OLVIDA = 8, NUEVO = 3, RECORDADOS = 3;
    /** Cuánto dura una pelea sin golpes, en ticks. */
    private static final int PELEA = 400;
    private static final String ARCHIVO = "codecinis_fama", SENA = "codecinis_fama";
    private static final UUID VIDA = UUID.fromString("7a1d9b0e-52c4-4c0e-9b57-0f6b1c2d3e4f");

    /** Uno con fama. {@code vez} cambia cada vez que aparece: el que quedó viejo en un trozo de mundo ya no es él. */
    static final class Uno {
        String ser; long como; int apodo, veces, vez, sabe; long dia; UUID aqui; // aqui: la entidad que es él ahora, si está cargada
        CompoundTag guarda() { CompoundTag t = new CompoundTag(); t.putString("s", ser); t.putLong("c", como); t.putByte("a", (byte) apodo); t.putByte("v", (byte) veces); t.putInt("n", vez); t.putByte("m", (byte) sabe); t.putLong("d", dia); return t; }
        static Uno lee(CompoundTag t) { Uno u = new Uno(); u.ser = t.getString("s"); u.como = t.getLong("c"); u.apodo = Math.min(t.getByte("a"), Apodo.values().length - 1); u.veces = t.getByte("v"); u.vez = t.getInt("n"); u.sabe = t.getByte("m"); u.dia = t.getLong("d"); return u; }
        Quien quien() { Estado e = Estado.abre(como); return e == null ? null : Quien.de(ser, e.historia); }
    }
    private static final class Suyo { Uno activo; final List<Uno> recordados = new ArrayList<>(); }
    private final Map<UUID, Suyo> de = new HashMap<>();

    private static Fama lee(CompoundTag t) {
        Fama f = new Fama();
        for (Tag x : t.getList("j", Tag.TAG_COMPOUND)) { CompoundTag j = (CompoundTag) x; Suyo s = new Suyo(); if (j.contains("a")) { s.activo = Uno.lee(j.getCompound("a")); if (s.activo.quien() == null) s.activo = null; } for (Tag r : j.getList("r", Tag.TAG_COMPOUND)) { Uno u = Uno.lee((CompoundTag) r); if (u.quien() != null) s.recordados.add(u); } f.de.put(j.getUUID("u"), s); }
        return f;
    }
    @Override public CompoundTag save(CompoundTag t) {
        ListTag l = new ListTag(); de.forEach((u, s) -> { CompoundTag j = new CompoundTag(); j.putUUID("u", u); if (s.activo != null) j.put("a", s.activo.guarda()); ListTag r = new ListTag(); s.recordados.forEach(x -> r.add(x.guarda())); j.put("r", r); l.add(j); }); t.put("j", l); return t;
    }
    static Fama en(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Fama::lee, Fama::new, ARCHIVO); }
    private static long hoy(MinecraftServer s) { return com.codecinis.memoria.Memoria.dia(s); }

    // ---- hacerse fama ----
    private static boolean puede(ServerPlayer p) { return ENCENDIDA && Monstruos.ENCENDIDO && !p.isCreative() && !p.isSpectator() && p.level().getDifficulty() != Difficulty.PEACEFUL && p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) >= NUEVO * 24000; }

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alMorir(LivingDeathEvent e) {
        if (!ENCENDIDA || !(e.getEntity().level() instanceof ServerLevel m)) return;
        if (e.getEntity() instanceof ServerPlayer p) { Entity autor = e.getSource().getEntity() != null ? e.getSource().getEntity() : p.getKillCredit(); if (autor instanceof Mob a && a.isAlive() && !(a instanceof Creeper)) /* el que revienta no vuelve */ { Monstruos.Vivo v = Monstruos.busca(a); if (v != null) gana(m, p, v, apodo(m, p, v, e.getSource())); } return; }
        Monstruos.Vivo v = Monstruos.busca(e.getEntity()); if (v == null || !v.fama) return; UUID dueno = duenoDe(v.m); Fama f = en(m.getServer()); Suyo s = dueno == null ? null : f.de.get(dueno); if (s == null || s.activo == null || !esEl(v.m, s.activo)) return;
        if (!(e.getSource().getEntity() instanceof ServerPlayer q)) { seVa(f, s.activo, v); return; } // lo venció el sol u otra cosa: vuelve
        Uno u = s.activo; Quien k = v.q; s.activo = null; u.aqui = null; u.dia = hoy(m.getServer()); s.recordados.add(u); while (s.recordados.size() > RECORDADOS) s.recordados.remove(0); f.setDirty();
        Item o = ForgeRegistries.ITEMS.getValue(new ResourceLocation(k.suelta)); if (o != null && o != Items.AIR) m.addFreshEntity(new ItemEntity(m, v.m.getX(), v.m.getY() + .5, v.m.getZ(), new ItemStack(o, k.cuantos)));
        avisa(q, FamaEvent.Momento.VENCIDO, u);
    }
    /** Le ganó a este jugador, o se le fue. */
    private static void gana(ServerLevel m, ServerPlayer p, Monstruos.Vivo v, Apodo a) {
        if (!puede(p)) return; Fama f = en(m.getServer()); Suyo s = f.de.computeIfAbsent(p.getUUID(), k -> new Suyo());
        if (s.activo != null) { if (esEl(v.m, s.activo) && a != Apodo.ESCAPO) { s.activo.veces++; s.activo.apodo = Apodo.DOS_VECES.ordinal(); s.activo.como = v.e.guarda(); s.activo.dia = hoy(m.getServer()); f.setDirty(); ponNombre(v, s.activo); avisa(p, FamaEvent.Momento.OTRA_VEZ, s.activo); } return; }
        Uno u = new Uno(); u.ser = v.ser; u.como = v.e.guarda(); u.apodo = a.ordinal(); u.veces = a == Apodo.ESCAPO ? 0 : 1; u.dia = hoy(m.getServer()); List<Quien> l = Quien.de(v.ser); u.sabe = l.size() < 2 ? 0 : (v.e.historia + 1 + Monstruos.AZAR.nextInt(l.size() - 1)) % l.size(); s.activo = u; f.setDirty();
        if (a != Apodo.ESCAPO) { u.vez = 1; es(v, u, p.getUUID(), false); } avisa(p, FamaEvent.Momento.NACE, u);
    }
    private static Apodo apodo(ServerLevel m, ServerPlayer p, Monstruos.Vivo v, DamageSource f) {
        BlockPos b = p.blockPosition(); if (p.isInWater()) return Apodo.AGUA; if (f.is(net.minecraft.tags.DamageTypeTags.IS_FALL) || p.fallDistance > 4) return Apodo.ALTURA; if (f.getDirectEntity() instanceof Projectile) return Apodo.LEJOS;
        double dx = v.m.getX() - p.getX(), dz = v.m.getZ() - p.getZ(), n = Math.max(.1, Math.sqrt(dx * dx + dz * dz)); var mira = p.getViewVector(1); if ((mira.x * dx + mira.z * dz) / n < -.4) return Apodo.ATRAS;
        if (p.getY() < 45 && !m.canSeeSky(b)) return Apodo.CUEVA; if (m.isRainingAt(b.above())) return Apodo.LLUVIA; BlockPos cama = p.getRespawnPosition(); if (cama != null && p.getRespawnDimension() == m.dimension() && cama.distSqr(b) < 400) return Apodo.CASA; return m.getMaxLocalRawBrightness(b) < 4 ? Apodo.OSCURO : Apodo.FRENTE;
    }

    // ---- irse y volver ----
    @SubscribeEvent public static void alIrse(EntityLeaveLevelEvent e) {
        if (!ENCENDIDA || !(e.getLevel() instanceof ServerLevel m) || !(e.getEntity() instanceof Mob b) || b.isDeadOrDying()) return; Monstruos.Vivo v = Monstruos.busca(b); if (v == null) return;
        if (v.fama) { UUID d = duenoDe(b); Fama f = en(m.getServer()); Suyo s = d == null ? null : f.de.get(d); if (s != null && s.activo != null && esEl(b, s.activo)) seVa(f, s.activo, v); return; }
        if (v.rival == null || v.m instanceof Slime || m.getServer().getTickCount() - v.rivalCuando > PELEA + 200 || b.getHealth() > b.getMaxHealth() * HERIDO) return;
        ServerPlayer p = m.getServer().getPlayerList().getPlayer(v.rival); if (p != null && p.isAlive() && m.getServer().isRunning() && Monstruos.AZAR.nextInt(UNA_DE) == 0) gana(m, p, v, Apodo.ESCAPO);
    }
    private static void seVa(Fama f, Uno u, Monstruos.Vivo v) { u.como = v.e.guarda(); u.aqui = null; f.setDirty(); }

    /** Lo llama quien viste a uno que alguien empieza a ver. Si es nuevo, es de noche y a alguien cercano le falta el suyo, ese es él. */
    static void alAparecer(ServerLevel m, Monstruos.Vivo v, boolean nuevo, ServerPlayer p) {
        if (!ENCENDIDA) return; Fama f = en(m.getServer()); CompoundTag t = v.m.getPersistentData();
        if (t.contains(SENA)) { UUID d = duenoDe(v.m); Suyo s = d == null ? null : f.de.get(d); if (s != null && s.activo != null && esEl(v.m, s.activo) && (s.activo.aqui == null || s.activo.aqui.equals(v.m.getUUID()))) { s.activo.aqui = v.m.getUUID(); es(v, s.activo, d, false); } else { t.remove(SENA); v.m.setCustomName(null); quita(v.m); } return; }
        // no es solo de quien lo vio primero: puede ser el de cualquiera que esté cerca, y le toca al más cercano
        ServerPlayer suya = null; double cerca = VUELVE_A * VUELVE_A; long hoy = hoy(m.getServer()); boolean sirve = nuevo && m.isNight() && !v.m.isBaby() && !v.m.isPassenger();
        for (ServerPlayer j : sirve ? m.players() : List.of(p)) {
            Suyo s = f.de.get(j.getUUID()); if (s == null || s.activo == null) continue; Uno u = s.activo;
            if (hoy - u.dia > OLVIDA) { s.activo = null; s.recordados.add(u); while (s.recordados.size() > RECORDADOS) s.recordados.remove(0); f.setDirty(); avisa(j, FamaEvent.Momento.OLVIDA, u); continue; }
            double d = v.m.distanceToSqr(j); if (sirve && u.aqui == null && hoy > u.dia && u.ser.equals(v.ser) && d <= cerca && puede(j)) { suya = j; cerca = d; }
        }
        if (suya == null) return; p = suya; Suyo s = f.de.get(p.getUUID()); Uno u = s.activo;
        Estado e = Estado.abre(u.como); if (e == null || Quien.de(u.ser, e.historia) == null) { s.activo = null; f.setDirty(); return; }
        for (int i = 0; i < Estado.ZONAS; i++) e.zonas[i] = 0; e.quemado = false; e.mojado = false; v.pon(e); u.vez++; u.dia = hoy; f.setDirty(); es(v, u, p.getUUID(), true); avisa(p, FamaEvent.Momento.VUELVE, u);
    }
    /** Esta entidad es él, desde ahora. */
    private static void es(Monstruos.Vivo v, Uno u, UUID dueno, boolean llega) {
        CompoundTag t = new CompoundTag(); t.putUUID("j", dueno); t.putInt("n", u.vez); v.m.getPersistentData().put(SENA, t); u.aqui = v.m.getUUID(); v.fama = true; Quien o = Quien.de(u.ser, u.sabe); v.otra = o == null || o == v.q ? null : o.manas[0]; ponNombre(v, u); v.mandado = 0;
        AttributeInstance a = v.m.getAttribute(Attributes.MAX_HEALTH); if (llega && a != null && a.getModifier(VIDA) == null && !(v.m instanceof Slime)) { a.addPermanentModifier(new AttributeModifier(VIDA, "codecinis fama", MAS_VIDA, AttributeModifier.Operation.MULTIPLY_BASE)); v.m.setHealth(v.m.getMaxHealth()); }
    }
    private static void quita(Mob m) { AttributeInstance a = m.getAttribute(Attributes.MAX_HEALTH); if (a != null && a.getModifier(VIDA) != null) { a.removeModifier(VIDA); if (m.getHealth() > m.getMaxHealth()) m.setHealth(m.getMaxHealth()); } }
    private static void ponNombre(Monstruos.Vivo v, Uno u) { boolean ella = v.ser.equals("bruja") || v.ser.equals("arana") || v.ser.equals("cueva"); v.m.setCustomName(Component.translatable(Apodo.values()[u.apodo].clave(ella))); }
    private static UUID duenoDe(Mob m) { CompoundTag t = m.getPersistentData().getCompound(SENA); return t.hasUUID("j") ? t.getUUID("j") : null; }
    private static boolean esEl(Mob m, Uno u) { CompoundTag t = m.getPersistentData().getCompound(SENA); return t.hasUUID("j") && t.getInt("n") == u.vez; }
    private static void avisa(ServerPlayer p, FamaEvent.Momento q, Uno u) { Estado e = Estado.abre(u.como); MinecraftForge.EVENT_BUS.post(new FamaEvent(p, q, Apodo.values()[u.apodo], u.ser, e == null ? 0 : e.historia, u.veces)); }

    /** Para revisar: el apodo del que tiene activo, o nulo; y cuántos recuerda. */
    public static Apodo activo(ServerPlayer p) { Suyo s = en(p.server).de.get(p.getUUID()); return s == null || s.activo == null ? null : Apodo.values()[s.activo.apodo]; }
    public static int recordados(ServerPlayer p) { Suyo s = en(p.server).de.get(p.getUUID()); return s == null ? 0 : s.recordados.size(); }
    /** Solo para pruebas: que pasen días para él. */
    public static void envejece(ServerPlayer p, int dias) { Suyo s = en(p.server).de.get(p.getUUID()); if (s != null && s.activo != null) s.activo.dia -= dias; }
}
