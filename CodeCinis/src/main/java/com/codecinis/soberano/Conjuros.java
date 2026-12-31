package com.codecinis.soberano;

import com.codecinis.CodeCinis;
import com.codecinis.core.soberano.Brote;
import com.codecinis.core.soberano.Propios;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

/**
 * Los cuatro conjuros propios de la clase. Solo le salen a quien la lleva. Todo se decide en el instante de lanzar; queda para
 * después quitar la costra a un enemigo, dentro de la comprobación del jugador de cada segundo, y los tres tirones de la Plomada.
 * {@code fuerza}: 0 débil (sin Brasa y sin pelea), 1 normal, 2 entera (al arrancar la página).
 */
public final class Conjuros {
    private static final UUID FRENO = UUID.fromString("7c0d1c15-0c05-4a2e-9b1e-c05a7a000001");
    /** Hasta cuándo lleva costra cada enemigo. No se guarda: el freno tampoco. */
    private static final Map<LivingEntity, Long> CON_COSTRA = new WeakHashMap<>();

    private Conjuros() { }

    // ---------------------------------------------------------------- Mano de abajo

    /** Una mano sale del suelo bajo el enemigo que se mira: lo hiere y lo sujeta. Impaciente: aprieta de golpe. */
    public static boolean mano(ServerPlayer p, int fuerza) {
        if (!Soberano.es(p)) return false;
        ServerLevel l = (ServerLevel) p.level();
        LivingEntity q = Soberano.apuntado(p, Propios.MANO_ALCANCE);
        if (q == null) {
            // Sin nadie: sale igual, tantea y se va. No gasta.
            HitResult h = p.pick(Propios.MANO_ALCANCE, 1, false);
            if (Sorpresas.manoSinNadie() && h instanceof BlockHitResult b && h.getType() == HitResult.Type.BLOCK && b.getDirection() == Direction.UP) {
                RedSoberano.brota(l, h.getLocation(), Brote.TANTEA, -1, 0);
                l.playSound(null, b.getBlockPos(), SoundEvents.SAND_STEP, net.minecraft.sounds.SoundSource.PLAYERS, .7F, .6F);
            }
            return false;
        }
        int sujeta = Propios.MANO_SUJETA * (fuerza == 0 ? 1 : 2) / (fuerza == 2 ? 1 : 2);
        q.hurt(p.damageSources().indirectMagic(p, p), fuerza == 0 ? 1 : fuerza == 2 ? Propios.MANO_DANO * 2 : Propios.MANO_DANO);
        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, sujeta, 6, false, false, false));
        q.setDeltaMovement(0, Math.min(0, q.getDeltaMovement().y), 0);
        if (q instanceof Mob m) m.getNavigation().stop();
        Soberano.apunta(p, q);
        RedSoberano.brota(l, q.position(), Brote.MANO, q.getId(), sujeta);
        Soberano.suena(q, SoundEvents.SAND_BREAK, .9F, .5F);
        return true;
    }

    public static boolean manoAlcanza(ServerPlayer p) { return Soberano.es(p) && Soberano.apuntado(p, Propios.MANO_ALCANCE) != null; }

    // ---------------------------------------------------------------- Costra

    /** Endurece lo que se mira: frena a un enemigo, blinda a un corrupto o deja una placa sobre un bloque. Terca: tarda en irse. */
    public static boolean costra(ServerPlayer p, int fuerza) {
        if (!Soberano.es(p)) return false;
        ServerLevel l = (ServerLevel) p.level();
        int dura = Propios.COSTRA_DURA * (fuerza == 0 ? 1 : 2) / (fuerza == 2 ? 1 : 2);
        Entity ser = Soberano.miraA(p, Propios.COSTRA_ALCANCE, q -> q instanceof LivingEntity v && v.isAlive() && !q.isSpectator());
        if (ser instanceof Corrupto c) {
            if (!p.getUUID().equals(c.dueno()) || !c.blinda(dura)) return false;
            Soberano.de(p).corte.alarga(c.getId(), dura);
            RedSoberano.brota(l, c.position(), Brote.BLINDA, c.getId(), dura);
            Soberano.suena(c, SoundEvents.SAND_PLACE, .9F, .6F);
            return true;
        }
        if (ser instanceof LivingEntity q && Soberano.enemigo(q, p)) return frena(p, l, q, dura);
        if (ser instanceof Animal a) {
            // No le hace nada: le queda una corona chica por un rato. No gasta.
            if (Sorpresas.costraEnAnimal()) {
                RedSoberano.brota(l, a.position(), Brote.CORONA, a.getId(), Propios.COSTRA_DURA);
                Soberano.suena(a, SoundEvents.SAND_PLACE, .5F, 1.4F);
            }
            return false;
        }
        if (ser == null) {
            // Nadie justo en la mira: si hay un enemigo casi en ella, es para él.
            LivingEntity casi = Soberano.apuntado(p, Propios.COSTRA_ALCANCE);
            if (casi != null) return frena(p, l, casi, dura);
        }
        if (ser != null) return false;
        HitResult h = p.pick(Propios.COSTRA_ALCANCE, 1, false);
        if (!(h instanceof BlockHitResult b) || h.getType() != HitResult.Type.BLOCK || !p.mayBuild()) return false;
        // Un muro de dos por dos, de frente a quien lo pone. No pisa nada: solo ocupa aire, y nunca donde hay alguien.
        BlockPos base = b.getBlockPos().relative(b.getDirection());
        Direction lado = p.getDirection().getClockWise();
        int puestas = 0;
        for (int i = 0; i < Propios.COSTRA_PLACA * Propios.COSTRA_PLACA; i++) {
            BlockPos en = base.relative(lado, i % Propios.COSTRA_PLACA).above(i / Propios.COSTRA_PLACA);
            BlockState s = CodeCinis.COSTRA.get().defaultBlockState().setValue(CostraBlock.TURNO, i);
            if (l.isInWorldBounds(en) && l.getBlockState(en).isAir() && l.isUnobstructed(s, en, CollisionContext.empty()) && l.mayInteract(p, en)) {
                l.setBlock(en, s, 3);
                puestas++;
            }
        }
        if (puestas == 0) return false;
        RedSoberano.brota(l, Vec3.atBottomCenterOf(base), Brote.PLACA, -1, lado.get2DDataValue());
        l.playSound(null, base, SoundEvents.SAND_PLACE, net.minecraft.sounds.SoundSource.PLAYERS, 1, .5F);
        return true;
    }

    /** A un enemigo: más lento y pega menos, mientras dura. */
    private static boolean frena(ServerPlayer p, ServerLevel l, LivingEntity q, int dura) {
        AttributeInstance v = q.getAttribute(Attributes.MOVEMENT_SPEED);
        if (v != null) {
            v.removeModifier(FRENO);
            v.addTransientModifier(new AttributeModifier(FRENO, "codecinis costra", Propios.COSTRA_FRENA, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        CON_COSTRA.put(q, l.getGameTime() + dura);
        Soberano.apunta(p, q);
        RedSoberano.brota(l, q.position(), Brote.COSTRA, q.getId(), dura);
        Soberano.suena(q, SoundEvents.SAND_PLACE, .9F, .5F);
        return true;
    }

    public static boolean costraAlcanza(ServerPlayer p) { return Soberano.es(p) && Soberano.apuntado(p, Propios.COSTRA_ALCANCE) != null; }

    // ---------------------------------------------------------------- Puerta

    /**
     * Cambia de lugar con un corrupto suyo: el que mira o el que quede más cerca de la mira. Lo que rodeaba al jugador recibe un
     * golpe, se detiene y queda con el corrupto. Sin corrupto, o sin lugar para llegar, no sale y no gasta.
     */
    public static boolean puerta(ServerPlayer p, int fuerza) {
        Corrupto c = Soberano.es(p) && !p.isPassenger() ? otroLado(p) : null;
        if (c == null) return false;
        ServerLevel l = p.serverLevel();
        Vec3 deja = p.position(), llega = c.position();
        BlockPos b = Soberano.piso(l, llega, p.getDimensions(Pose.STANDING));
        if (b == null) return false;
        List<LivingEntity> junto = Soberano.cerca(p, Propios.PUERTA_CERCA);
        int giro = Math.floorMod(Math.round(p.getYRot() / 22.5F), 16);
        BlockPos suyo = Soberano.piso(l, deja, c.getDimensions(Pose.STANDING));
        p.teleportTo(b.getX() + .5, b.getY(), b.getZ() + .5);
        p.resetFallDistance();
        if (suyo == null) c.teleportTo(deja.x, deja.y, deja.z); else c.teleportTo(suyo.getX() + .5, suyo.getY(), suyo.getZ() + .5);
        c.getNavigation().stop();
        for (int i = 0; i < Math.min(Propios.PUERTA_VARIOS, junto.size()); i++) {
            LivingEntity q = junto.get(i);
            q.hurt(p.damageSources().indirectMagic(p, p), fuerza == 0 ? 1 : fuerza == 2 ? Propios.PUERTA_DANO * 2 : Propios.PUERTA_DANO);
            q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Propios.PUERTA_PARA * (fuerza == 2 ? 2 : 1) / (fuerza == 0 ? 2 : 1), 6, false, false, false));
            if (q instanceof Mob m) {
                m.getNavigation().stop();
                m.setTarget(c);
            }
        }
        if (!junto.isEmpty()) {
            Soberano.apunta(p, junto.get(0));
            c.ordena(junto.get(0));
        }
        RedSoberano.brota(l, deja, Brote.PUERTA, -1, giro);
        // La de llegada va un paso por delante: así quien la lanza la ve cerrarse frente a él, y no solo los demás.
        RedSoberano.brota(l, p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(1.3)), Brote.PUERTA, -1, giro | 16);
        l.playSound(null, BlockPos.containing(deja), SoundEvents.SAND_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 1, .4F);
        Soberano.suena(p, SoundEvents.SAND_PLACE, .9F, .5F);
        return true;
    }

    /** El corrupto con que cambiaría: ya terminó de salir y está a su alcance. Nulo si no hay. */
    @Nullable
    private static Corrupto otroLado(ServerPlayer p) {
        if (Soberano.miraA(p, Propios.PUERTA_ALCANCE, q -> q instanceof Corrupto o && sirve(p, o)) instanceof Corrupto justo) return justo;
        Vec3 a = p.getEyePosition(), v = p.getViewVector(1);
        Corrupto mejor = null;
        double cuanto = -2;
        for (int id : Soberano.de(p).corte.todos()) {
            if (!(p.level().getEntity(id) instanceof Corrupto o) || !sirve(p, o)) continue;
            double n = o.getBoundingBox().getCenter().subtract(a).normalize().dot(v);
            if (n > cuanto) {
                cuanto = n;
                mejor = o;
            }
        }
        return mejor;
    }

    private static boolean sirve(ServerPlayer p, Corrupto o) {
        return o.isAlive() && o.tickCount > Corrupto.SALE && p.getUUID().equals(o.dueno()) && o.distanceToSqr(p) < Propios.PUERTA_ALCANCE * Propios.PUERTA_ALCANCE;
    }

    public static boolean puertaAlcanza(ServerPlayer p) { return Soberano.es(p) && otroLado(p) != null && !Soberano.cerca(p, Propios.PUERTA_CERCA).isEmpty(); }

    // ---------------------------------------------------------------- Plomada

    /** Un peso cae sobre el enemigo que se mira y se queda ahí un momento: tres veces atrae a los que están cerca. */
    public static boolean plomada(ServerPlayer p, int fuerza) {
        LivingEntity q = Soberano.es(p) ? Soberano.apuntado(p, Propios.PLOMADA_ALCANCE) : null;
        if (q == null) return false;
        Soberano.Estado e = Soberano.de(p);
        e.plomada = q.position();
        e.tirones = fuerza == 0 ? 1 : Propios.PLOMADA_TIRONES;
        e.tira = p.level().getGameTime() + 4;
        q.hurt(p.damageSources().indirectMagic(p, p), fuerza == 0 ? 1 : fuerza == 2 ? Propios.PLOMADA_DANO * 2 : Propios.PLOMADA_DANO);
        Soberano.apunta(p, q);
        RedSoberano.brota(p.serverLevel(), e.plomada, Brote.PLOMADA, -1, 4 + e.tirones * Propios.PLOMADA_CADA);
        Soberano.suena(q, SoundEvents.ANVIL_LAND, .35F, .6F);
        return true;
    }

    public static boolean plomadaAlcanza(ServerPlayer p) { return Soberano.es(p) && Soberano.apuntado(p, Propios.PLOMADA_ALCANCE) != null; }

    /** Un tirón. Busca una vez, y solo cuando toca. Lo que aguanta los empujones casi no se mueve. */
    static void tira(ServerPlayer p, Soberano.Estado e, long t) {
        e.tirones--;
        e.tira = t + Propios.PLOMADA_CADA;
        Vec3 en = e.plomada;
        if (en == null) return;
        double r = Propios.PLOMADA_CERCA;
        List<LivingEntity> l = p.level().getEntitiesOfClass(LivingEntity.class, new AABB(en, en).inflate(r, 3, r), q -> Soberano.enemigo(q, p) && q.distanceToSqr(en) <= r * r);
        l.sort(java.util.Comparator.comparingDouble(q -> q.distanceToSqr(en)));
        for (int i = 0; i < Math.min(Propios.PLOMADA_VARIOS, l.size()); i++) {
            LivingEntity q = l.get(i);
            Vec3 v = en.subtract(q.position()).multiply(1, 0, 1);
            double lejos = v.horizontalDistance(), va = Propios.tiron(lejos, q.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            if (va <= 0) continue;
            q.setDeltaMovement(v.x / lejos * va, Math.max(.08, q.getDeltaMovement().y), v.z / lejos * va);
            q.hurtMarked = true;
        }
        if (e.tirones == 0) e.plomada = null;
    }

    /** Si ese ser lleva costra ahora: entonces pega menos. */
    static boolean conCostra(@Nullable Entity q, long ahora) {
        if (CON_COSTRA.isEmpty() || !(q instanceof LivingEntity)) return false;
        Long hasta = CON_COSTRA.get(q);
        return hasta != null && ahora < hasta;
    }

    /** Dentro de la comprobación del jugador de cada segundo: a quien ya le pasó el tiempo se le cae la costra. */
    public static void revisa(ServerPlayer p) {
        if (CON_COSTRA.isEmpty()) return;
        long t = p.level().getGameTime();
        for (Iterator<Map.Entry<LivingEntity, Long>> it = CON_COSTRA.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<LivingEntity, Long> e = it.next();
            LivingEntity q = e.getKey();
            // Si el reloj del mundo retrocedió, tampoco se queda.
            if (q == null || !q.isAlive() || t >= e.getValue() || e.getValue() - t > Propios.COSTRA_DURA * 2L) {
                if (q != null) {
                    AttributeInstance v = q.getAttribute(Attributes.MOVEMENT_SPEED);
                    if (v != null) v.removeModifier(FRENO);
                }
                it.remove();
            }
        }
    }
}
