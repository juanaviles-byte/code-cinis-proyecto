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

/** Atraviesa y pega por detras. Cuando le pegan, a veces no hay nadie. */
public final class Pagina30 extends Cerrada {
    public Pagina30() { super(30, "asesino_del_vapor", 0xC9D6DC, 0x5E7480); }
    @Override public boolean golpe(Portador j) { LivingEntity q = j.enemigoEnMira(3.6); return tajo(j, 3.6, q != null && detras(j, q) ? 9 : 5, SoundEvents.TRIDENT_HIT, 1.6F); }
    private static boolean detras(Portador j, LivingEntity q) { return q.getViewVector(1).multiply(1, 0, 1).normalize().dot(j.p.position().subtract(q.position()).multiply(1, 0, 1).normalize()) < -.1; }
    @Override public boolean especial(Portador j) { LivingEntity q = j.enemigoEnMira(9); if (q == null) return false; if (!j.lista(LARGA, 90)) return descansa(j, LARGA); return cruza(j, q, 9); }
    private boolean cruza(Portador j, LivingEntity q, float d) { Vec3 v = q.position().subtract(Vec3.directionFromRotation(0, q.getYRot()).scale(1.4 + q.getBbWidth() / 2)); if (!j.mundo().noCollision(j.p, j.p.getBoundingBox().move(v.subtract(j.p.position())))) v = q.position().add(q.position().subtract(j.p.position()).multiply(1, 0, 1).normalize().scale(1.4)); if (!j.mundo().noCollision(j.p, j.p.getBoundingBox().move(v.subtract(j.p.position())))) v = j.p.position(); pix(j, medio(j.p), 40, .4, .06, color, 0xFFFFFF, fuerte); float g = (float) Math.toDegrees(Math.atan2(-(q.getX() - v.x), q.getZ() - v.z)); j.p.teleportTo(j.mundo(), v.x, v.y, v.z, g, 10); pega(j, q, d); salta(j, q, 16); j.gesto(G_GOLPE, q.position()); ruido(j, SoundEvents.FIRE_EXTINGUISH, .7F, 1.7F); return true; }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (!j.lista(CORTA, 100)) return descansa(j, CORTA); linea(j, ojos(j), medio(q)); calma(q, 60); ef(q, MobEffects.BLINDNESS, 80, 0); ef(q, MobEffects.MOVEMENT_SLOWDOWN, 80, 1); j.deja(q, Estado.DISTRAIDO, 100); pix(j, medio(q), 40, .8, .04, color, 0xFFFFFF); ruido(j, SoundEvents.FIRE_EXTINGUISH, .7F, 1.3F); return true; }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!j.lista(OTRA, 200)) return descansa(j, OTRA); ef(q, MobEffects.INVISIBILITY, 160, 0); ef(q, MobEffects.MOVEMENT_SPEED, 160, 0); for (LivingEntity x : j.enemigosCerca(q.position(), 8)) if (x instanceof Mob m && m.getTarget() == q) calma(x, 80); pix(j, medio(q), 40, .8, .04, color, 0xFFFFFF); return true; }
    private void vapor(Portador j, int t) { ef(j.p, MobEffects.INVISIBILITY, t, 0); ef(j.p, MobEffects.DAMAGE_RESISTANCE, t, 3); ef(j.p, MobEffects.MOVEMENT_SPEED, t, 1); for (LivingEntity x : cerca(j, 8)) if (x instanceof Mob m && m.getTarget() == j.p) calma(x, t); pix(j, medio(j.p), 50, .6, .05, color, 0xFFFFFF, fuerte); ruido(j, SoundEvents.FIRE_EXTINGUISH, .8F, 1.5F); }
    @Override public boolean alAire(Portador j) { if (!j.lista(SOLA, 240)) return descansa(j, SOLA); vapor(j, 50); return true; }
    @Override public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) { if (h == Hecho.RECIBE && cuanto > 2 && j.p.getRandom().nextInt(3) == 0 && j.lista(MIA, 200)) vapor(j, 25); }
    /** Por verjas, puertas y grietas: del otro lado, si cabe. */
    @Override public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) { if (!(st.getBlock() instanceof IronBarsBlock || st.getBlock() instanceof FenceBlock || st.getBlock() instanceof FenceGateBlock || st.getBlock() instanceof DoorBlock || st.getBlock() instanceof WallBlock || st.getBlock() instanceof TrapDoorBlock) || cara.getAxis() == Direction.Axis.Y) return alAire(j); if (!j.lista(OTRA, 20)) return descansa(j, OTRA); Vec3 v = Vec3.atBottomCenterOf(b.relative(cara.getOpposite())); for (int y = 0; y > -2; y--) { Vec3 w = v.add(0, y, 0); if (!j.mundo().noCollision(j.p, j.p.getBoundingBox().move(w.subtract(j.p.position())))) continue; pix(j, medio(j.p), 30, .4, .05, color, 0xFFFFFF); j.p.teleportTo(w.x, w.y, w.z); ruido(j, SoundEvents.FIRE_EXTINGUISH, .6F, 1.8F); return true; } dice(j, "no_cabe"); return true; }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("aguja_de_vapor", 100, (j, f) -> { List<LivingEntity> l = fila(j, 14); if (l.isEmpty()) return false; linea(j, ojos(j), ojos(j).add(j.p.getLookAngle().scale(14))); for (LivingEntity q : l) { pega(j, q, 7 * f(f)); q.clearFire(); ef(q, MobEffects.MOVEMENT_SLOWDOWN, 60, 1); } return true; }, j -> !fila(j, 14).isEmpty()), c("neblina", 500, (j, f) -> { for (LivingEntity q : gente(j, 8)) { ef(q, MobEffects.INVISIBILITY, 120 + 60 * f, 0); pix(j, medio(q), 40, .9, .03, color, 0xFFFFFF); } for (LivingEntity q : cerca(j, 8)) calma(q, 80); return true; }, null)}; }
}
