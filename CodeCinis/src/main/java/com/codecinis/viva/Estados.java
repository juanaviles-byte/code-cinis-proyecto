package com.codecinis.viva;

import com.codecinis.core.viva.Hecho;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Uno abre, el otro completa con su próximo golpe. Nadie completa lo que abrió él mismo. No se guardan: duran segundos. */
public final class Estados {
    private record Marca(Estado estado, UUID de, long hasta) { }

    private static final Map<LivingEntity, Marca> EN = new WeakHashMap<>();
    /** Lo que rinde un estado que no es de los suyos. */
    static final float OTROS = .8F;

    private Estados() { }

    static void deja(Portador j, LivingEntity q, Estado e, int ticks) {
        boolean nuevo = de(q) != e;
        EN.put(q, new Marca(e, j.p.getUUID(), j.ahora() + ticks));
        // Repetirlo sobre el mismo no vuelve a sonar.
        if (nuevo) com.codecinis.sonido.Sonidos.suena(q, "estado." + e.name().toLowerCase(java.util.Locale.ROOT));
        muestra(q, e, 4);
    }

    @Nullable
    public static Estado de(LivingEntity q) {
        Marca m = EN.get(q);
        return m == null || q.level().getGameTime() > m.hasta ? null : m.estado;
    }

    static void olvida() { EN.clear(); }

    /** Ese jugador hiere a ese enemigo. Devuelve el daño que entra. */
    static float alHerir(ServerPlayer p, LivingEntity q, float dano) {
        if (EN.isEmpty()) return dano;
        Marca m = toma(q, p), propia = toma(p, p);
        if (m != null) {
            float r = rinde(p, m.estado);
            switch (m.estado) {
                case QUEBRADO -> dano *= 1 + .35F * r;
                case SENALADO -> dano *= 1 + .3F * r;
                case IMPREGNADO -> dano += 3 * r;
                case SUJETO -> {
                    dano *= 1 + .15F * r;
                    q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) (60 * r), 3, false, false));
                }
                case DISTRAIDO -> {
                    Vec3 cara = q.getViewVector(1), desde = p.position().subtract(q.position()).normalize();
                    dano *= 1 + (cara.dot(desde) < 0 ? .5F : .2F) * r;
                }
                default -> { }
            }
            completa(p, q, m.estado);
        }
        if (propia != null && propia.estado == Estado.RESPALDADO) {
            float r = rinde(p, Estado.RESPALDADO);
            dano *= 1 + .15F * r;
            p.heal(4 * r);
            completa(p, p, Estado.RESPALDADO);
        }
        return dano;
    }

    @Nullable
    private static Marca toma(LivingEntity q, ServerPlayer p) {
        Marca m = EN.get(q);
        if (m == null) return null;
        if (q.level().getGameTime() > m.hasta) {
            EN.remove(q);
            return null;
        }
        if (m.de.equals(p.getUUID())) return null;
        EN.remove(q);
        return m;
    }

    private static float rinde(ServerPlayer p, Estado e) {
        Portador j = Vivas.de(p);
        return j != null && j.clase.completaMejor().contains(e) ? 1 : OTROS;
    }

    private static void completa(ServerPlayer p, LivingEntity q, Estado e) {
        muestra(q, e, 14);
        if (!com.codecinis.sonido.Sonidos.suena(q, "estado.completa")) q.level().playSound(null, q.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, .8F + e.ordinal() * .15F);
        Portador j = Vivas.de(p);
        if (j != null) j.avisa(Hecho.COMPLETA, e.ordinal(), q);
    }

    /** Un instante de partículas del juego, con una distinta por estado. */
    private static void muestra(LivingEntity q, Estado e, int cuantas) {
        SimpleParticleType c = switch (e) {
            case QUEBRADO -> ParticleTypes.CRIT;
            case SENALADO -> ParticleTypes.END_ROD;
            case IMPREGNADO -> ParticleTypes.SPLASH;
            case SUJETO -> ParticleTypes.ITEM_SLIME;
            case DISTRAIDO -> ParticleTypes.POOF;
            case RESPALDADO -> ParticleTypes.HAPPY_VILLAGER;
        };
        if (q.level() instanceof ServerLevel l) l.sendParticles(c, q.getX(), q.getY() + q.getBbHeight() * .8, q.getZ(), cuantas, q.getBbWidth() * .4, .2, q.getBbWidth() * .4, .02);
    }
}
