package com.codecinis.canciller;

import com.codecinis.core.canciller.Manera;
import com.codecinis.grimorios.Combate;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Portador;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.*;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.*;

/** El Hilo: un señuelo en el suelo. Van hacia el los que se lo creen, por su cuenta. No toca a jugadores, gente, jefes ni criaturas de otros mods. */
public final class Senuelo {
    private static final int DURA = 80, FIGURA = 120, CERCA = 16; /** Quien vive de su ley espera el doble. */ public static final int DOBLE = 3; private static final Map<Mob, Integer> VECES = new WeakHashMap<>(); private Senuelo() { } static void olvida() { VECES.clear(); }

    /** Solo criaturas de Minecraft o nuestras, que no manden una pelea entera. */
    public static boolean sirve(Portador j, LivingEntity q) { String n = BuiltInRegistries.ENTITY_TYPE.getKey(q.getType()).getNamespace(); return q instanceof Mob m && j.enemigo(q) && (n.equals("minecraft") || n.equals("codecinis")) && !(q instanceof WitherBoss) && !(q instanceof EnderDragon) && !(q instanceof Warden) && !(q instanceof ElderGuardian) && !(q instanceof com.codecinis.grimorios.Portador) && m.getMaxHealth() <= 100 && !m.isNoAi() && Combate.rival(q, j.p) == null; }
    private static float cree(Mob m) { float k = switch (VECES.getOrDefault(m, 0)) { case 0 -> 1; case 1 -> .5F; default -> .2F; }; return m instanceof AbstractIllager || m instanceof PiglinBrute || m instanceof WitherSkeleton ? k * .5F : k; }

    public static boolean lanza(Portador j, int fuerza, java.util.function.Predicate<Vec3> enEdicto) {
        HitResult h = j.p.pick(14, 1, false); Vec3 v = h.getType() == HitResult.Type.MISS ? j.p.position().add(j.p.getViewVector(1).multiply(1, 0, 1).normalize().scale(8)) : h.getLocation(); net.minecraft.core.BlockPos b = net.minecraft.core.BlockPos.containing(v.x, v.y + .2, v.z); for (int i = 0; i < 5 && j.mundo().getBlockState(b.below()).getCollisionShape(j.mundo(), b.below()).isEmpty(); i++) b = b.below(); Vec3 a = Vec3.atBottomCenterOf(b);
        boolean figura = Cancilleria.manera(j.p) == Manera.Cual.SENUELO; if (Cancilleria.manera(j.p) == Manera.Cual.LEY && !j.lista(DOBLE, 480)) { Cancilleria.di(j.p, "hilo.descansa", (j.falta(DOBLE) + 19) / 20); return false; }
        // Dentro de un edicto vigente el lugar ya tiene ley: el señuelo se sostiene dos segundos mas.
        int base = figura ? FIGURA : DURA, dura = (fuerza == 0 ? base / 2 : base) + (enEdicto.test(a) ? 40 : 0); List<Mob> van = new ArrayList<>(); int vieron = 0;
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, new AABB(a, a).inflate(CERCA, 6, CERCA), q -> sirve(j, q))) { Mob m = (Mob) q; if (van.size() >= 8) break; vieron++; if (j.p.getRandom().nextFloat() < cree(m)) van.add(m); VECES.merge(m, 1, Integer::sum); }
        j.gesto(figura ? 11 : 8, a); j.suena(SoundEvents.CROSSBOW_LOADING_MIDDLE, .9F, 1.5F); j.despues(4, () -> j.suena(SoundEvents.WOOL_PLACE, .9F, 1.4F));
        if (van.isEmpty()) { Cancilleria.di(j.p, vieron == 0 ? "hilo.nadie" : "hilo.no_creen"); return true; } Cancilleria.di(j.p, "hilo.van", van.size(), vieron); Cancilleria.hace(j.p, Manera.Cual.SENUELO, 2); /* si son muchos los que se le echan encima, la figura se gasta antes */ if (figura) dura = Math.max(Math.min(dura, DURA), dura - 10 * Math.max(0, van.size() - 3)); long fin = j.ahora() + dura; for (int t = figura ? 110 : DURA - 10; t < dura; t += figura ? 110 : DURA - 10) j.despues(t, () -> j.gesto(figura ? 11 : 8, a)); List<Mob> todos = List.copyOf(van); j.despues(dura + 160, () -> { if (j.p.isAlive() && todos.stream().allMatch(LivingEntity::isAlive) && todos.stream().noneMatch(m -> m.getTarget() == j.p && m.distanceToSqr(j.p) < CERCA * CERCA)) Cancilleria.hace(j.p, Manera.Cual.SENUELO, 2); });
        return j.cada("hilo", 5, () -> {
            boolean sigue = j.ahora() < fin; /* un golpe despierta a cualquiera */ van.removeIf(m -> m.getLastHurtByMob() == j.p && m.tickCount - m.getLastHurtByMobTimestamp() < 8 && m.hurtTime > 0); for (Mob m : van) { if (!m.isAlive()) continue; if (!sigue) { j.deja(m, Estado.DISTRAIDO, 60); continue; } if (m.getTarget() != null) m.setTarget(null); if (m.getBrain().checkMemory(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED)) m.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(a, 1.1F, 1)); if (m.distanceToSqr(a) > 3) m.getNavigation().moveTo(a.x, a.y, a.z, 1.15); else m.getNavigation().stop(); m.getLookControl().setLookAt(a); } if (!sigue) j.suena(SoundEvents.WOOL_BREAK, .8F, 1.1F); return sigue;
        });
    }
}
