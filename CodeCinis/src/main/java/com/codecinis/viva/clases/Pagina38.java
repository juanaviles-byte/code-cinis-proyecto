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

/** Un golem lento y enorme que cae, tapa y se queda cuidando. */
public final class Pagina38 extends Cerrada {
    public Pagina38() { super(38, "arquitecto_del_golem_hueco", 0xA0785A, 0x4A4844); }
    @Override public boolean golpe(Portador j) { return tajo(j, 3.4, 7, SoundEvents.MUD_BRICKS_HIT, .6F); }
    @Override void alPegar(Portador j, LivingEntity q) { echa(q, j.p.position(), .6, .1); ef(q, MobEffects.MOVEMENT_SLOWDOWN, 30, 0); if (con(j)) s(j).cuerpo.setTarget(q); }
    /** Sin golem, lo levanta. Con golem, le cae encima al que mira. */
    @Override public boolean especial(Portador j) { if (!con(j)) { if (!j.lista(LARGA, 200)) return descansa(j, LARGA); Levantado v = levanta(j, Partes.entera("iron_golem"), 70 + 10 * j.vivo.rango(), 10 + j.vivo.rango(), 1.35F, Partes.Hecho.BLOQUE, 2400); if (v == null) return false; ef(v, MobEffects.MOVEMENT_SLOWDOWN, 2400, 0); ruido(j, SoundEvents.IRON_GOLEM_REPAIR, 1, .5F); return true; } if (!j.lista(LARGA, 120)) return descansa(j, LARGA); LivingEntity q = j.enemigoEnMira(16); cae(j, q != null ? q.position() : j.p.position().add(Vec3.directionFromRotation(0, j.p.getYRot()).scale(3)), 12); return true; }
    private void cae(Portador j, Vec3 v, float d) { if (con(j)) { s(j).cuerpo.pixeles(30); s(j).cuerpo.teleportTo(v.x, v.y + .2, v.z); } j.despues(4, () -> { for (LivingEntity q : j.enemigosCerca(v, 3.6)) { pega(j, q, d); echa(q, v, .8, .45); } anillo(j, v, 3); j.gesto(G_ANILLO, v); pix(j, v, 50, 1.6, .2, color, fuerte); ruido(j, SoundEvents.ANVIL_LAND, 1, .4F); }); }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (!con(j)) { dice(j, "sin"); return true; } s(j).cuerpo.quieto(false); s(j).cuerpo.setTarget(q); if (q instanceof Mob m && !jefe(q)) m.setTarget(s(j).cuerpo); ruido(j, SoundEvents.IRON_GOLEM_ATTACK, 1, .6F); return true; }
    /** Se pone detras de el. */
    @Override public boolean alAire(Portador j) { if (!con(j)) { dice(j, "sin"); return true; } if (!j.lista(SOLA, 80)) return descansa(j, SOLA); Vec3 m = Vec3.directionFromRotation(0, j.p.getYRot()).scale(1.8); s(j).cuerpo.quieto(true); s(j).cuerpo.teleportTo(j.p.getX() + m.x, j.p.getY(), j.p.getZ() + m.z); ef(j.p, MobEffects.DAMAGE_RESISTANCE, 100, 1); for (LivingEntity q : cerca(j, 8)) if (q instanceof Mob k && !jefe(q) && k.getTarget() == j.p) k.setTarget(s(j).cuerpo); ruido(j, SoundEvents.MUD_BRICKS_PLACE, 1, .6F); return true; }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!con(j)) { dice(j, "sin"); return true; } if (!j.lista(OTRA, 80)) return descansa(j, OTRA); s(j).cuerpo.teleportTo(q.getX() + 1.2, q.getY(), q.getZ()); s(j).cuerpo.quieto(true); ef(q, MobEffects.DAMAGE_RESISTANCE, 160, 0); return true; }
    /** Lo deja cuidando ahi, o lo suelta. */
    @Override public boolean ordena(Portador j) { if (!con(j)) { dice(j, "sin"); return true; } boolean q = !s(j).cuerpo.quieto(); s(j).cuerpo.quieto(q); if (q) s(j).hasta = j.ahora() + 6000; dice(j, q ? "cuida" : "sigue"); ruido(j, SoundEvents.IRON_GOLEM_STEP, 1, .7F); return true; }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("peso_muerto", 160, (j, f) -> { LivingEntity q = j.enemigoEnMira(16); if (q == null) return false; Vec3 v = q.position(); for (int i = 6; i > 0; i--) pix(j, v.add(0, i, 0), 8, .4, .02, color, fuerte); j.despues(5, () -> { for (LivingEntity x : j.enemigosCerca(v, 2.5)) { pega(j, x, 9 * f(f)); ef(x, MobEffects.MOVEMENT_SLOWDOWN, 80, 2); } anillo(j, v, 2); ruido(j, SoundEvents.ANVIL_LAND, 1, .6F); }); return true; }, j -> j.enemigoEnMira(16) != null), c("refugio_hueco", 400, (j, f) -> { for (LivingEntity q : gente(j, 5)) ef(q, MobEffects.DAMAGE_RESISTANCE, 160 + 60 * f, 1); ef(j.p, MobEffects.MOVEMENT_SLOWDOWN, 160, 1); for (LivingEntity q : cerca(j, 5)) echa(q, j.p.position(), 1, .3); anillo(j, j.p.position(), 4); return true; }, null)}; }
}
