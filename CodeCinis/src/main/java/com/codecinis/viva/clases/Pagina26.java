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

/** Sus bendiciones, dadas vuelta. Los no-muertos no lo tocan si el no empieza. */
public final class Pagina26 extends Cerrada {
    public Pagina26() { super(26, "heraldo_caido", 0x8C929E, 0x3E424C); }
    @Override public boolean golpe(Portador j) { return tajo(j, 3.6, 5, SoundEvents.CANDLE_EXTINGUISH, .7F); }
    @Override void alPegar(Portador j, LivingEntity q) { s(j).suyos.add(q.getUUID()); if (s(j).suyos.size() > 24) s(j).suyos.remove(0); if (!bueno(q)) return; limpia(q, false); pega(j, q, 5); j.gesto(G_ALTO, q.position()); }
    @Override public boolean especial(Portador j) { List<LivingEntity> l = cono(j, 8, .4); if (l.isEmpty()) return false; if (!j.lista(LARGA, 120)) return descansa(j, LARGA); for (LivingEntity q : l) { calma(q, 60); echa(q, j.p.position(), 1.1, .2); ef(q, MobEffects.WEAKNESS, 100, 0); salta(j, q, 8); } ruido(j, SoundEvents.BELL_BLOCK, 1, .5F); j.gesto(G_ANILLO); return true; }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (q.distanceTo(j.p) > 12) return false; if (!j.lista(CORTA, 60)) return descansa(j, CORTA); linea(j, ojos(j), medio(q)); pega(j, q, bueno(q) || q.getMobType() == MobType.UNDEAD ? 7 : 4); limpia(q, false); j.deja(q, Estado.SENALADO, 120); ruido(j, SoundEvents.SOUL_ESCAPE, 1, .6F); return true; }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!j.lista(OTRA, 120)) return descansa(j, OTRA); for (LivingEntity x : j.enemigosCerca(q.position(), 6)) { calma(x, 80); echa(x, q.position(), 1, .2); } j.deja(q, Estado.RESPALDADO, 120); anillo(j, q.position(), 3); ruido(j, SoundEvents.CANDLE_EXTINGUISH, 1, .5F); return true; }
    /** Cada voto roto lo endurece, hasta tres. Cada uno le cuesta un corazon. */
    @Override public boolean alAire(Portador j) { S s = s(j); if (!j.lista(SOLA, 40)) return descansa(j, SOLA); if (s.n >= 3) { dice(j, "tope"); return true; } if (j.p.getHealth() < 5) { dice(j, "debil"); return true; } s.n++; s.hasta = j.ahora() + 600; j.p.setHealth(j.p.getHealth() - 2); salta(j, j.p, 16); dice(j, "votos", s.n); ruido(j, SoundEvents.GLASS_BREAK, .7F, .6F); return true; }
    @Override void pasa(Portador j, S s) { if (s.n > 0 && j.ahora() > s.hasta) s.n = 0; if (s.n > 0) ef(j.p, MobEffects.DAMAGE_RESISTANCE, 40, s.n - 1); for (LivingEntity q : cerca(j, 8)) if (q.getMobType() == MobType.UNDEAD && !jefe(q) && q instanceof Mob m && m.getTarget() == j.p && !s.suyos.contains(q.getUUID()) && j.p.getLastHurtMob() != q) m.setTarget(null); }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("del_reves", 160, (j, f) -> { int n = 0; for (LivingEntity q : cerca(j, 7)) { pega(j, q, (bueno(q) ? 9 : 5) * f(f)); limpia(q, false); salta(j, q, 10); n++; } anillo(j, j.p.position(), 5); return n > 0; }, a(7)), c("vela_apagada", 400, (j, f) -> { for (LivingEntity q : gente(j, 8)) ef(q, MobEffects.INVISIBILITY, 120 + 60 * f, 0); for (LivingEntity q : cerca(j, 8)) calma(q, 60); return true; }, null)}; }
}
