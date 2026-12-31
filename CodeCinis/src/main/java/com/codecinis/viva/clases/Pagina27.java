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

/** Recibe por otro y lo devuelve. Con menos vida, aguanta mas. */
public final class Pagina27 extends Cerrada {
    public Pagina27() { super(27, "martir_del_voto", 0xC23A36, 0xE8DFC8); }
    @Override public boolean golpe(Portador j) { return tajo(j, 3.6, 5 + s(j).junta * .2F, SoundEvents.WOOL_HIT, .7F); }
    @Override public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) { if (h == Hecho.RECIBE) s(j).junta = Math.min(24, s(j).junta + cuanto); }
    @Override public boolean especial(Portador j) { S s = s(j); if (s.junta < 2) { dice(j, "vacio"); return true; } if (!j.lista(LARGA, 60)) return descansa(j, LARGA); float d = 4 + s.junta; for (LivingEntity q : cerca(j, 4.5)) { pega(j, q, d); echa(q, j.p.position(), .9, .25); linea(j, medio(j.p), medio(q)); } s.junta = 0; j.gesto(G_ANILLO); ruido(j, SoundEvents.WARDEN_HEARTBEAT, 1, 1.4F); return true; }
    /** Todos lo atacan a el. */
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (!j.lista(CORTA, 120)) return descansa(j, CORTA); for (LivingEntity x : cerca(j, 8)) if (x instanceof Mob m) { m.setTarget(j.p); salta(j, x, 6); } if (q instanceof Mob m) m.setTarget(j.p); ef(j.p, MobEffects.DAMAGE_RESISTANCE, 80, 1); ruido(j, SoundEvents.SHIELD_BLOCK, 1, .7F); return true; }
    /** El hilo: durante treinta segundos, la mitad de lo que le hagan al otro lo paga el. */
    @Override public boolean alAliado(Portador j, LivingEntity q) { LAZOS.put(j.p.getUUID(), q.getUUID()); s(j).hasta = j.ahora() + 600; s(j).uno = q; linea(j, medio(j.p), medio(q)); j.deja(q, Estado.RESPALDADO, 200); dice(j, "atado", q.getDisplayName()); ruido(j, SoundEvents.LEASH_KNOT_PLACE, 1, .8F); return true; }
    /** Lo que siente de lejos: los suyos que corren peligro. */
    @Override public boolean alAire(Portador j) { if (!j.lista(SOLA, 60)) return descansa(j, SOLA); int n = 0; for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(48), q -> q != j.p && q.isAlive() && amigo(j, q) && q.getHealth() < q.getMaxHealth() * .6F)) { ef(q, MobEffects.GLOWING, 100, 0); n++; } dice(j, "siente", n, Math.round(s(j).junta)); ruido(j, SoundEvents.WARDEN_HEARTBEAT, .8F, 1); return true; }
    @Override void pasa(Portador j, S s) { float v = j.p.getHealth() / j.p.getMaxHealth(); if (v < .5F) ef(j.p, MobEffects.DAMAGE_RESISTANCE, 40, v < .25F ? 1 : 0); if (LAZOS.containsKey(j.p.getUUID())) { if (j.ahora() > s.hasta || s.uno == null || !s.uno.isAlive() || s.uno.level() != j.p.level()) { LAZOS.remove(j.p.getUUID()); s.uno = null; } else if (s.uno.distanceToSqr(j.p) < 400) linea(j, medio(j.p), medio(s.uno)); } }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("devuelve", 120, (j, f) -> { LivingEntity q = j.enemigoEnMira(16); if (q == null) return false; linea(j, ojos(j), medio(q)); pega(j, q, (5 + s(j).junta * .8F) * f(f)); s(j).junta *= .3F; ef(q, MobEffects.MOVEMENT_SLOWDOWN, 60, 1); return true; }, j -> j.enemigoEnMira(16) != null), c("un_solo_cuerpo", 400, (j, f) -> { for (LivingEntity q : gente(j, 10)) { if (q == j.p) continue; ef(q, MobEffects.DAMAGE_RESISTANCE, 160 + 60 * f, 1); linea(j, medio(j.p), medio(q)); } ef(j.p, MobEffects.ABSORPTION, 200, f); return true; }, null)}; }
}
