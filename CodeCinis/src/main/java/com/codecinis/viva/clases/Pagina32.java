package com.codecinis.viva.clases;

import com.codecinis.core.partes.Partes;
import com.codecinis.core.viva.Hecho;
import com.codecinis.mas.Levantado;
import com.codecinis.viva.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Una manada que pelea junta y se reparte las heridas. */
public final class Pagina32 extends Cerrada {
    public Pagina32() { super(32, "amo_de_la_caceria_salvaje", 0x7C9B4A, 0xE8DFC8); }
    @Override double alcance() { return 4; }
    @Override public boolean golpe(Portador j) { return tajo(j, 4, 6, SoundEvents.TRIDENT_HIT, .8F); }
    private List<net.minecraft.world.entity.animal.Wolf> manada(Portador j) { List<net.minecraft.world.entity.animal.Wolf> l = new ArrayList<>(); for (UUID u : List.copyOf(s(j).suyos)) if (j.mundo().getEntity(u) instanceof net.minecraft.world.entity.animal.Wolf w && w.isAlive()) l.add(w); else s(j).suyos.remove(u); return l; }
    @Override void alPegar(Portador j, LivingEntity q) { manada(j).forEach(w -> w.setTarget(q)); }
    /** El cuerno: vienen dos, y uno mas cada dos rangos. Se van al minuto y medio. */
    @Override public boolean especial(Portador j) { if (!j.lista(LARGA, 200)) return descansa(j, LARGA); int van = manada(j).size(), tope = 2 + j.vivo.rango() / 2; for (; van < tope; van++) { var w = EntityType.WOLF.create(j.mundo()); if (w == null) break; double a = van * 2.4; w.moveTo(j.p.getX() + Math.cos(a) * 1.8, j.p.getY(), j.p.getZ() + Math.sin(a) * 1.8, j.p.getYRot(), 0); if (!j.mundo().noCollision(w)) w.moveTo(j.p.getX(), j.p.getY(), j.p.getZ(), 0, 0); w.tame(j.p); w.setCollarColor(DyeColor.GREEN); w.setHealth(w.getMaxHealth()); w.getPersistentData().putBoolean("codecinis_prestado", true); w.setPersistenceRequired(); j.mundo().addFreshEntity(w); s(j).suyos.add(w.getUUID()); salta(j, w, 20); } s(j).hasta = j.ahora() + 1800; for (var w : manada(j)) { w.setHealth(w.getMaxHealth()); ef(w, MobEffects.DAMAGE_BOOST, 200, 0); } ruido(j, SoundEvents.WOLF_HOWL, 1, .8F); j.gesto(G_ANILLO); return true; }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { var l = manada(j); if (l.isEmpty()) { dice(j, "sola"); return true; } if (!j.lista(CORTA, 60)) return descansa(j, CORTA); for (var w : l) { w.setOrderedToSit(false); w.setTarget(q); ef(w, MobEffects.MOVEMENT_SPEED, 100, 1); } ef(q, MobEffects.GLOWING, 100, 0); j.deja(q, Estado.SENALADO, 120); ruido(j, SoundEvents.WOLF_GROWL, 1, .8F); return true; }
    /** Reparte la herida: todos quedan con la misma parte de vida, y un poco mas. */
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!j.lista(OTRA, 120)) return descansa(j, OTRA); List<LivingEntity> l = new ArrayList<>(manada(j)); if (!l.contains(q)) l.add(q); l.add(j.p); float v = 0; for (LivingEntity x : l) v += x.getHealth() / x.getMaxHealth(); v = Math.min(1, v / l.size() + .12F); for (LivingEntity x : l) { x.setHealth(Math.max(1, x.getMaxHealth() * v)); salta(j, x, 10); } ruido(j, SoundEvents.WOLF_AMBIENT, 1, 1); return true; }
    /** Lo rodean. */
    @Override public boolean alAire(Portador j) { var l = manada(j); if (l.isEmpty()) { dice(j, "sola"); return true; } int i = 0; for (var w : l) { double a = i++ * 6.28 / l.size(); w.setTarget(null); w.setOrderedToSit(false); w.teleportTo(j.p.getX() + Math.cos(a) * 1.6, j.p.getY(), j.p.getZ() + Math.sin(a) * 1.6); salta(j, w, 8); } ruido(j, SoundEvents.WOLF_AMBIENT, 1, .8F); return true; }
    /** Buscan lo que haya tirado cerca. */
    @Override public boolean ordena(Portador j) { if (manada(j).isEmpty()) { dice(j, "sola"); return true; } int n = 0; for (ItemEntity i : j.mundo().getEntitiesOfClass(ItemEntity.class, j.p.getBoundingBox().inflate(20, 8, 20))) { if (n++ > 40) break; i.setPos(j.p.getX(), j.p.getY() + .2, j.p.getZ()); i.setNoPickUpDelay(); } dice(j, "trajeron", n); ruido(j, SoundEvents.WOLF_PANT, 1, 1); return true; }
    @Override void pasa(Portador j, S s) { var l = manada(j); if (l.isEmpty()) return; if (j.ahora() > s.hasta) { for (var w : l) { salta(j, w, 20); w.discard(); } s.suyos.clear(); return; } if (j.p.getHealth() < j.p.getMaxHealth() * .4F) { ef(j.p, MobEffects.DAMAGE_RESISTANCE, 40, 0); if (j.lista(MIA, 300)) alAire(j); LivingEntity q = cerca(j, 6).stream().findFirst().orElse(null); if (q != null) l.forEach(w -> w.setTarget(q)); } }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("acoso", 160, (j, f) -> { LivingEntity q = j.enemigoEnMira(16); if (q == null) return false; pega(j, q, 3 * f(f)); for (var w : manada(j)) { w.setTarget(q); w.teleportTo(q.getX() + (w.getRandom().nextFloat() - .5) * 2, q.getY(), q.getZ() + (w.getRandom().nextFloat() - .5) * 2); ef(w, MobEffects.DAMAGE_BOOST, 120, f); salta(j, w, 12); } ef(q, MobEffects.MOVEMENT_SLOWDOWN, 80, 1); return true; }, j -> j.enemigoEnMira(16) != null), c("trae", 300, (j, f) -> { int n = 0; for (ItemEntity i : j.mundo().getEntitiesOfClass(ItemEntity.class, j.p.getBoundingBox().inflate(16 + 8 * f, 10, 16 + 8 * f))) { i.setPos(j.p.getX(), j.p.getY() + .2, j.p.getZ()); if (++n > 60) break; } for (LivingEntity q : gente(j, 24)) if (q instanceof TamableAnimal t && t.isOwnedBy(j.p) && q.distanceTo(j.p) > 6) q.teleportTo(j.p.getX(), j.p.getY(), j.p.getZ()); return true; }, null)}; }
}
