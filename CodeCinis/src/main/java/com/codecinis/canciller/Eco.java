package com.codecinis.canciller;

import com.codecinis.aldeas.Persona;
import com.codecinis.memoria.Memoria;
import com.codecinis.senales.*;
import java.util.List;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.Villager;
import org.jetbrains.annotations.Nullable;

/**
 * Un trato cumplido o roto no es un numero: se cuenta. Sale de quien lo firmo, va de boca en boca, y cada persona lo toma segun como es.
 * El mismo hecho mueve a cada una una sola vez, aunque se lo cuenten tres.
 */
final class Eco {
    private static final String BIEN = "trato_bien:", MAL = "trato_mal:"; private Eco() { }
    static void conecta() { Senales.SERES.add(Eco::oye); }
    /** @param n el hecho que ya quedo en la memoria @param fuerza cuanto da que hablar: un vecino, poco; la aldea entera, mucho */
    static void cuenta(ServerPlayer p, @Nullable Entity de, long n, boolean bien, float fuerza) { if (n == 0 || de == null) return; emite(p, de, n, bien, fuerza); long ya = p.server.overworld().getGameTime(); for (int t : new int[] {1200, 2600, 5000}) if (SIGUEN.size() < 32) SIGUEN.add(new Sigue((ServerLevel) de.level(), de.getUUID(), p.getUUID(), n, bien, fuerza, ya + t)); }
    private static void emite(ServerPlayer p, Entity de, long n, boolean bien, float fuerza) { Senales.emite((ServerLevel) de.level(), bien ? Senal.Que.ALEGRIA : Senal.Que.PENA, Senal.Medio.GENTE, de.blockPosition(), fuerza, (bien ? BIEN : MAL) + n, p); }

    /** Lo que se sigue contando ese dia: quien dormia o andaba lejos se entera mas tarde. */
    private record Sigue(ServerLevel l, java.util.UUID de, java.util.UUID p, long n, boolean bien, float fuerza, long cuando) { }
    private static final List<Sigue> SIGUEN = new java.util.ArrayList<>(); static void olvida() { SIGUEN.clear(); }
    static void pasa(net.minecraft.server.MinecraftServer s) {
        if (SIGUEN.isEmpty()) return; long ya = s.overworld().getGameTime(); for (Sigue q : List.copyOf(SIGUEN)) { if (q.cuando > ya) continue; SIGUEN.remove(q); ServerPlayer p = s.getPlayerList().getPlayer(q.p); Entity e = q.l.getEntity(q.de); if (p == null || e == null || q.l.isNight()) continue; emite(p, e, q.n, q.bien, q.fuerza); }
    }
    private static boolean es(List<String> c, String... k) { for (String x : k) if (c.contains(x)) return true; return false; }
    private static void oye(ServerLevel l, LivingEntity q, Senal s, float queda) {
        boolean bien = s.dato().startsWith(BIEN); if (!bien && !s.dato().startsWith(MAL) || s.quien() == null || !(q instanceof Villager v) || v.isBaby() || v.isSleeping()) return; ServerPlayer p = l.getServer().getPlayerList().getPlayer(s.quien()); if (p == null) return; long n; try { n = Long.parseLong(s.dato().substring(s.dato().indexOf(':') + 1)); } catch (NumberFormatException e) { return; }
        List<String> como = Persona.de(v).como(); float k = bien ? 5 : -9; if (es(como, "terca")) k *= .5F; if (es(como, "orgullosa")) k *= bien ? .8F : 1.6F; if (es(como, "tierna")) k *= bien ? 1.4F : .6F; if (es(como, "miedosa") && !bien) k *= 1.3F; int c = Math.round(k * (.4F + .6F * Math.min(1, queda * 2))); if (c == 0) c = bien ? 1 : -1;
        int antes = Memoria.lazo(v, p, Memoria.Faceta.CONFIANZA); Memoria.cambia(v, p, Memoria.Faceta.CONFIANZA, c, n); if (Memoria.lazo(v, p, Memoria.Faceta.CONFIANZA) == antes) return; Memoria.cambia(v, p, Memoria.Faceta.RESPETO, c / 2, n);
        // Se ve en la persona, si hay alguien para verlo: mira a quien lo hizo, asiente o se da vuelta.
        if (v.distanceToSqr(p) < 20 * 20) { v.getLookControl().setLookAt(p); l.sendParticles(bien ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.SMOKE, v.getX(), v.getEyeY() + .4, v.getZ(), 3, .25, .15, .25, 0); if (l.random.nextInt(3) == 0) l.playSound(null, v.blockPosition(), bien ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, .5F, v.getVoicePitch()); }
        if (l.random.nextFloat() < (es(como, "callada") ? .08F : es(como, "curiosa", "bromista") ? .55F : .35F)) Senales.repite(l, s, v.blockPosition(), queda);
    }
}
