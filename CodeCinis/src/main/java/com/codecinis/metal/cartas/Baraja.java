package com.codecinis.metal.cartas;

import com.codecinis.core.*;
import com.codecinis.core.partes.Partes;
import com.codecinis.cuerpos.Cuerpos;
import com.codecinis.hilo.Hilo;
import com.codecinis.maestro.Maestro;
import com.codecinis.mas.*;
import com.codecinis.metal.core.Especie;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** El mazo, para todas las clases: como consigue cada una sus cartas y que hace al elegir una. El almacen es {@link Mazo}. */
public final class Baraja {
    private static final int BRASA = 15; private static final Map<UUID, Levantado> FUERA = new HashMap<>();
    private Baraja() { }
    private static boolean viva(ServerPlayer q) { Levantado l = FUERA.get(q.getUUID()); if (l != null && l.isAlive() && l.level() == q.level() && l.getPersistentData().getInt("clase") == clase(q)) return true; if (l != null && !l.isRemoved()) { l.pixeles(30); l.discard(); } FUERA.remove(q.getUUID()); return false; }
    private static CodeCinisPlayerData d(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).orElse(null); }
    static int clase(ServerPlayer p) { return d(p) == null ? -1 : d(p).archetype(); }
    private static void di(ServerPlayer p, String c, Object... con) { p.displayClientMessage(Component.translatable("codecinis.formas.cartas." + c, con), true); }
    /** Las clases que llaman a sus criaturas, y de que quedan hechas. */
    public static Partes.Hecho llama(int clase) { Partes.Hecho h = Partes.trabaja(clase); return h != null ? h : switch (clase) { case 2, 4 -> Partes.Hecho.LUZ; case 8 -> Partes.Hecho.SOMBRA; case 11 -> Partes.Hecho.HONGO; default -> null; }; }

    public static void conecta() { Hilo.atiende("mazo", (p, t) -> elige(p, t.getString("hace"), t.getString("especie"))); }
    /** Verdadero si se hizo. */
    public static boolean elige(ServerPlayer p, String hace, String especie) {
        int c = clase(p); if (hace.equals("corrompe")) { var r = Corrompe.pide(p); if (r != Corrompe.R.SI) di(p, "no." + r.name().toLowerCase(Locale.ROOT)); return r == Corrompe.R.SI; } if (!Mazo.tiene(p, especie)) return false;
        if (hace.equals("cuerpo")) { if (c != 42) { di(p, "soloinvoca"); return false; } com.codecinis.core.cuerpos.Cuerpo q = forma(especie); if (q == null) { di(p, "sinforma"); return false; } var r = Cuerpos.entra(p, q); if (r != Cuerpos.Respuesta.SI) p.displayClientMessage(Component.translatable("codecinis.cuerpos.no." + r.name().toLowerCase(Locale.ROOT)), true); return r == Cuerpos.Respuesta.SI; }
        Partes.Hecho h = llama(c); if (h == null) { di(p, "nollama"); return false; } Levantado ya = FUERA.get(p.getUUID()); if (ya != null && ya.isAlive()) { ya.pixeles(40); ya.discard(); FUERA.remove(p.getUUID()); di(p, "vuelve"); return true; }
        long a = p.level().getGameTime(); if (!p.getAbilities().instabuild && d(p).emberAt(a) < BRASA) { di(p, "brasa", BRASA); return false; } String[] r = receta(especie); if (r == null) return false;
        Levantado v = Registro.LEVANTADO.get().create(p.level()); if (v == null || !Mazo.toma(p, especie, Mazo.Uso.INVOCADA, q -> viva(q))) { di(p, "descansa.ya"); return false; }
        if (!p.getAbilities().instabuild) { d(p).spendEmber(BRASA, a); com.codecinis.book.BookSync.send(p); } int n = Mazo.de(p).get(especie).nivel; v.prestado(p, r, Partes.vida(r) * (1 + .15F * (n - 1)), Partes.dano(r) + n - 1, 1, h); Vec3 m = p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.8); v.moveTo(p.getX() + m.x, p.getY(), p.getZ() + m.z, p.getYRot() + 180, 0); if (!p.level().noCollision(v)) v.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        FUERA.put(p.getUUID(), v); v.getPersistentData().putString("especie", especie); v.getPersistentData().putInt("clase", c); p.level().addFreshEntity(v); v.pixeles(60); p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, .7F); p.level().playSound(null, v.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1, .8F);
        return true;
    }
    /** La criatura con sus propias partes; si no tiene con que pararse, la forma que abre su carta. */
    static String[] receta(String especie) { String[] r = Partes.entera(especie.substring(especie.indexOf(':') + 1)); if (Partes.falta(r) == null) return r; for (String s : Especie.abre(especie)) { r = Partes.entera(s); if (Partes.falta(r) == null || !r[0].isEmpty()) return r; } return null; }
    public static com.codecinis.core.cuerpos.Cuerpo forma(String especie) { for (String s : Especie.abre(especie)) for (var c : com.codecinis.core.cuerpos.Cuerpo.values()) if (c.id().equals(s)) return c; return null; }
    /** Donde construir es gratis, las formas no piden carta. En los demas mundos, si. */
    public static boolean falta(ServerPlayer p, com.codecinis.core.cuerpos.Cuerpo c) { return clase(p) == 42 && Mazo.EXIGE && !DesdeCero.regala(p.server) && Mazo.libre(p, c.id()) == null; }
    /** Entro en una forma: su carta sale del mazo hasta que vuelva. */
    public static void toma(ServerPlayer p, com.codecinis.core.cuerpos.Cuerpo c) { Mazo.Carta k = Mazo.libre(p, c.id()); if (k != null) Mazo.toma(p, k.especie, Mazo.Uso.CUERPO, q -> Cuerpos.ocupado(q)); }
    /** El que cayo: su carta descansa. */
    public static void cae(ServerPlayer p, Levantado v) { if (FUERA.get(p.getUUID()) == v) { FUERA.remove(p.getUUID()); Mazo.vuelve(p, v.getPersistentData().getString("especie"), 3600); di(p, "cayo"); } }

    // ------------------------------------------------------------------ como llega cada una

    /** Guarda y avisa. */
    public static void llega(ServerPlayer p, LivingEntity q, Mazo.Via via) { String e = Mazo.especie(q); if (Especie.abre(e).isEmpty()) return; int n = Mazo.guarda(p, e, via); Cartas.retrata(p, e); if (n == 0) return; di(p, n == 1 ? "llega" : "sube", q.getType().getDescription(), n); p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 1, 1.2F); }
    /** Tres criaturas distintas de la misma especie, y queda su carta. */
    public static void lee(ServerPlayer p, LivingEntity q, Mazo.Via via) {
        String e = Mazo.especie(q), marca = "codecinis_leida_" + p.getUUID(); if (Especie.abre(e).isEmpty() || q.getPersistentData().getBoolean(marca)) return; var c = Mazo.de(p).get(e); if (c != null && c.nivel >= 3) return; q.getPersistentData().putBoolean(marca, true); CompoundTag t = Hilo.lee(p, "lecturas"); int n = t.getInt(e) + 1; t.putInt(e, n % 3); Hilo.guarda(p, "lecturas", t); if (n >= 3) llega(p, q, via); else di(p, "leida", q.getType().getDescription(), n);
    }
    private static boolean enSuLugar(LivingEntity q) { String k = Mazo.especie(q).substring(10); var l = q.level(); float w = l.getBiome(q.blockPosition()).value().getBaseTemperature(); return switch (k) { case "blaze", "strider", "magma_cube" -> l.dimensionType().ultraWarm(); case "drowned", "guardian", "squid" -> q.isInWater(); case "stray" -> w < .3F; case "husk" -> w > 1.5F; case "phantom" -> q.getY() > 90; case "enderman", "endermite", "shulker" -> !l.dimensionType().natural(); case "spider", "cave_spider", "silverfish" -> q.getY() < 50; case "slime" -> l.getBiome(q.blockPosition()).is(net.minecraft.tags.BiomeTags.ALLOWS_SURFACE_SLIME_SPAWNS) || q.getY() < 40; default -> !l.canSeeSky(q.blockPosition()); }; }
    @SubscribeEvent public static void alMorir(LivingDeathEvent e) {
        LivingEntity q = e.getEntity(); if (!(e.getSource().getEntity() instanceof ServerPlayer p) || !(q instanceof Enemy) || q instanceof Levantado) return; int c = clase(p); var r = p.getRandom();
        switch (c) {
            case 1 -> { if (r.nextInt(4) == 0) llega(p, q, Mazo.Via.ALMA); } case 14 -> lee(p, q, Mazo.Via.AMIGA); case 4 -> { if (enSuLugar(q) && r.nextInt(3) == 0) llega(p, q, Mazo.Via.ALMA); }
            case 2 -> { if (!q.getActiveEffects().isEmpty() && r.nextInt(3) == 0) llega(p, q, Mazo.Via.FORJADA); } case 8 -> { if (q.getLookAngle().dot(q.position().subtract(p.position()).normalize()) > .2 && r.nextInt(3) == 0) llega(p, q, Mazo.Via.ALMA); }
            case 43 -> { if (com.codecinis.ingeniero.Ingeniero.cubierto(p)) lee(p, q, Mazo.Via.LEIDA); } case 20 -> { if (r.nextInt(5) == 0) llega(p, q, Mazo.Via.ALMA); } default -> { }
        }
    }
    /** Quien ya tenia la clase con todo abierto recibe las cartas de esas formas. Una vez. Y lo atrapado antes pasa a este almacen. */
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; CompoundTag t = Hilo.lee(p, "mudanza"); if (t.getBoolean("ya")) return; t.putBoolean("ya", true); Hilo.guarda(p, "mudanza", t); if (clase(p) == 42) Mazo.todas(p); CompoundTag h = Hilo.lee(p, "cartas").getCompound("hay"); for (String k : h.getAllKeys()) if (k.startsWith("m_") && !Especie.abre("minecraft:" + k.substring(2)).isEmpty() && !Mazo.tiene(p, "minecraft:" + k.substring(2))) Mazo.guarda(p, "minecraft:" + k.substring(2), Mazo.Via.LEIDA);
    }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { Levantado v = FUERA.remove(e.getEntity().getUUID()); if (v != null) v.discard(); }
}
