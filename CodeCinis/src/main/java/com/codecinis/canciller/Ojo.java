package com.codecinis.canciller;

import com.codecinis.core.canciller.Lectura;
import com.codecinis.core.canciller.Lectura.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.viva.Portador;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

/** El Ojo: mira diez segundos a los que estan a la vista y dice que podrian estar haciendo. No sabe a quien buscan ni cuanta vida tienen. */
public final class Ojo {
    private static final int LEJOS = 24, MIRA = 20, CADA = 10; private static final class Lee { Vec3 de; final Map<UUID, List<double[]>> son = new LinkedHashMap<>(); final Map<UUID, Boolean> arco = new HashMap<>(); List<Hipotesis> dijo = List.of(); int vez; }
    private static final Map<UUID, Lee> LEEN = new HashMap<>(); private Ojo() { } static void olvida() { LEEN.clear(); }

    private static List<LivingEntity> aLaVista(Portador j) { Vec3 o = j.p.getEyePosition(), v = j.p.getViewVector(1); return j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(LEJOS, 12, LEJOS), q -> j.enemigo(q) && !q.isInvisible() && q.distanceToSqr(j.p) < LEJOS * LEJOS && (q.getEyePosition().subtract(o).normalize().dot(v) > .2 || q.distanceToSqr(j.p) < 25) && j.p.hasLineOfSight(q)); }
    public static boolean hay(Portador j) { return !aLaVista(j).isEmpty(); }
    public static boolean mira(Portador j) { return j.corre("ojo"); }
    public static boolean empieza(Portador j) {
        if (!hay(j)) return false; Lee l = new Lee(); l.de = j.p.position(); LEEN.put(j.p.getUUID(), l); Cancilleria.hace(j.p, com.codecinis.core.canciller.Manera.Cual.SENUELO, 1); j.suena(SoundEvents.SPYGLASS_USE, .9F, .8F); Cancilleria.forma(j.p, 1, MIRA * CADA); pasa(j, l); return j.cada("ojo", CADA, () -> pasa(j, l));
    }
    private static boolean pasa(Portador j, Lee l) {
        if (LEEN.get(j.p.getUUID()) != l || ++l.vez > MIRA) { if (LEEN.remove(j.p.getUUID(), l)) dice(j, List.of(), false); return false; } Set<UUID> hoy = new HashSet<>();
        for (LivingEntity q : aLaVista(j)) { hoy.add(q.getUUID()); List<double[]> p = l.son.computeIfAbsent(q.getUUID(), u -> new ArrayList<>()); p.add(new double[] {q.getX() - l.de.x, q.getZ() - l.de.z}); if (p.size() > 6) p.remove(0); ItemStack s = q.getMainHandItem(); l.arco.put(q.getUUID(), s.getItem() instanceof ProjectileWeaponItem); }
        l.son.keySet().removeIf(u -> !hoy.contains(u)); List<Visto> v = new ArrayList<>(); l.son.forEach((u, p) -> v.add(new Visto(p.stream().mapToDouble(a -> a[0]).toArray(), p.stream().mapToDouble(a -> a[1]).toArray(), l.arco.get(u))));
        // Lo que dejo de calzar se retira; se vuelve a leer a los dos segundos, cuando ya se vio moverse.
        boolean cayo = false; for (Hipotesis h : l.dijo) if (!Lectura.sigue(h, v)) cayo = true; List<Hipotesis> n = Lectura.lee(v); if (l.vez > 1 && !cayo && l.vez != 4 && l.vez != 10) return true; if (cayo && l.vez != 4) j.suena(SoundEvents.CALCITE_HIT, .6F, .7F); if (!n.equals(l.dijo) || cayo || l.vez == 1) dice(j, n, cayo); l.dijo = n; return true;
    }
    private static void dice(Portador j, List<Hipotesis> h, boolean cayo) {
        CompoundTag t = new CompoundTag(); t.putString("que", "ojo"); t.putBoolean("cayo", cayo); ListTag l = new ListTag(); for (Hipotesis q : h) { CompoundTag x = new CompoundTag(); x.putString("q", q.que().name().toLowerCase(Locale.ROOT)); x.putBoolean("f", q.firme()); x.putInt("g", Math.floorMod(Math.round(q.grados() / 45F), 8)); x.putInt("n", q.cuantos()); l.add(x); double a = Math.toRadians(q.grados()); if (l.size() == 1) j.gesto(7, j.p.position().add(Math.sin(a) * 4, 0, -Math.cos(a) * 4)); } t.put("h", l); Hilo.a(j.p, Cancilleria.QUE, t);
    }
}
