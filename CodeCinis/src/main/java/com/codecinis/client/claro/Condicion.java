package com.codecinis.client.claro;

import com.codecinis.CodeCinis;
import com.codecinis.client.ingeniero.VistaIngeniero;
import com.codecinis.client.story.ClientStory;
import com.codecinis.maestro.Esbirro;
import com.codecinis.soberano.Corrupto;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lo que una acción necesita, por su nombre, visto desde la pantalla de quien juega. Es solo para enseñar: quien decide sigue
 * siendo el servidor. En las fichas, {@code a+b} pide las dos y {@code a|b}, cualquiera. Una clase con algo propio lo suma con
 * {@link #registra}. Se pregunta cuatro o cinco veces por segundo, nunca en cada cuadro.
 */
public final class Condicion {
    @FunctionalInterface
    public interface Prueba { boolean vale(LocalPlayer p, double alcance); }

    /** El mismo cono angosto con que apunta la clase: nadie tiene que mirar justo al centro. */
    private static final double CONO = .9877;
    private static final Map<String, Prueba> TODAS = new HashMap<>();

    static {
        registra("enemigo", (p, a) -> apuntado(p, a) != null);
        registra("sin_enemigo", (p, a) -> apuntado(p, a) == null);
        registra("enemigo_cerca", (p, a) -> !p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(Math.min(a, 8), 3, Math.min(a, 8)), Condicion::enemigo).isEmpty());
        registra("corrupto", (p, a) -> p.level().getEntitiesOfClass(Corrupto.class, p.getBoundingBox().inflate(a)).stream().anyMatch(c -> c.isAlive() && c.tickCount > Corrupto.SALE && c.distanceToSqr(p) < a * a));
        registra("esbirro", (p, a) -> !p.level().getEntitiesOfClass(Esbirro.class, p.getBoundingBox().inflate(16)).isEmpty());
        registra("esbirro_caido", (p, a) -> p.level().getEntitiesOfClass(Esbirro.class, p.getBoundingBox().inflate(4)).stream().anyMatch(c -> c.estado() == Esbirro.CAIDO));
        registra("animal", (p, a) -> !p.level().getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(a, 6, a)).isEmpty());
        registra("mira_animal", (p, a) -> mira(p, a, q -> q instanceof Animal) != null);
        registra("bloque", (p, a) -> p.pick(a, 1, false).getType() == HitResult.Type.BLOCK);
        registra("suelo", (p, a) -> p.pick(a, 1, false) instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK && b.getDirection() == net.minecraft.core.Direction.UP);
        registra("herido", (p, a) -> p.getHealth() < p.getMaxHealth());
        registra("mano_vacia", (p, a) -> com.codecinis.manos.Manos.libre(p));
        registra("matraz", (p, a) -> p.getMainHandItem().is(CodeCinis.FLASK.get()));
        registra("con_piel", (p, a) -> VistaIngeniero.cubre(p));
        registra("sin_piel", (p, a) -> !VistaIngeniero.cubre(p));
        registra("con_arma", (p, a) -> VistaIngeniero.armado(p));
        registra("sin_arma", (p, a) -> !VistaIngeniero.armado(p));
        registra("sin_clase", (p, a) -> ClientStory.archetype() < 0 || ClientStory.archetype() == com.codecinis.core.CodeCinisPlayerData.NO_ARCHETYPE);
        registra("nunca", (p, a) -> false);
    }

    private Condicion() { }

    /** Para lo propio de una clase: «una vela puesta», «el sello armado». Se llama una vez, al cargar el juego de quien juega. */
    public static void registra(String nombre, Prueba prueba) { TODAS.put(nombre, prueba); }

    /** Lo primero que falta, por su nombre, o nulo si se puede. Un nombre que nadie registró no estorba: vale. */
    @Nullable
    public static String falta(LocalPlayer p, String pide, double alcance) {
        if (pide.isEmpty()) return null;
        for (String cada : pide.split("\\+")) {
            boolean vale = false;
            for (String una : cada.split("\\|")) {
                Prueba q = TODAS.get(una);
                if (vale = q == null || q.vale(p, alcance)) break;
            }
            if (!vale) return cada;
        }
        return null;
    }

    public static boolean enemigo(Entity q) {
        return com.codecinis.client.grimorios.VistaGrimorios.rival(q) || com.codecinis.canciller.Tropa.contra(q) && q.isAlive() || q instanceof Enemy && q instanceof LivingEntity v && v.isAlive() && !(q instanceof Corrupto) && !(q instanceof OwnableEntity o && o.getOwnerUUID() != null);
    }

    /** A quién se apunta: el que está en la mira o, si no hay, el más cercano a ella dentro del cono y a la vista. */
    @Nullable
    public static LivingEntity apuntado(LocalPlayer p, double alcance) {
        if (mira(p, alcance, Condicion::enemigo) instanceof LivingEntity justo) return justo;
        Vec3 a = p.getEyePosition(), v = p.getViewVector(1);
        LivingEntity mejor = null;
        double cuanto = CONO;
        List<LivingEntity> cerca = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(alcance, 4, alcance), Condicion::enemigo);
        for (LivingEntity q : cerca) {
            double c = q.getBoundingBox().getCenter().subtract(a).normalize().dot(v);
            if (c > cuanto && q.distanceToSqr(p) < alcance * alcance && p.hasLineOfSight(q)) {
                cuanto = c;
                mejor = q;
            }
        }
        return mejor;
    }

    @Nullable
    private static Entity mira(LocalPlayer p, double alcance, Predicate<Entity> cual) {
        Vec3 a = p.getEyePosition(), v = p.getViewVector(1);
        HitResult b = p.pick(alcance, 1, false);
        double r = b.getType() == HitResult.Type.MISS ? alcance : b.getLocation().distanceTo(a);
        EntityHitResult h = ProjectileUtil.getEntityHitResult(p.level(), p, a, a.add(v.scale(r)), p.getBoundingBox().expandTowards(v.scale(r)).inflate(1), cual, .4F);
        return h == null ? null : h.getEntity();
    }
}
