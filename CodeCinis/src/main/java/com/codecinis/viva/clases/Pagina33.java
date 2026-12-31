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

/** Quieto se carga y casi no le pegan. Un solo golpe despues de esperar. */
public final class Pagina33 extends Cerrada {
    public Pagina33() { super(33, "monje_de_la_ceniza_calma", 0xB9B4AA, 0xF0ECE0); }
    @Override public boolean golpe(Portador j) { int q = Math.min(5, s(j).racha); return tajo(j, 3.4, 4 * (1 + .5F * q), q >= 3 ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG, 1.1F - .08F * q); }
    @Override void alPegar(Portador j, LivingEntity q) { if (s(j).racha >= 3) { echa(q, j.p.position(), 1.2, .3); j.gesto(G_ANILLO, q.position()); j.deja(q, Estado.QUEBRADO, 80); } s(j).racha = 0; }
    @Override public boolean especial(Portador j) { if (!j.lista(LARGA, 80)) return descansa(j, LARGA); int k = Math.min(5, s(j).racha); for (LivingEntity q : cono(j, 5, .3)) { pega(j, q, 4 + 2 * k); echa(q, j.p.position(), 1 + .2 * k, .3); salta(j, q, 12); } s(j).racha = 0; pix(j, ojos(j), 40, .5, .3, color, fuerte); ruido(j, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, .7F); return true; }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (!j.lista(CORTA, 100)) return descansa(j, CORTA); if (!calma(q, 140)) { ef(q, MobEffects.WEAKNESS, 100, 1); } for (LivingEntity x : j.enemigosCerca(q.position(), 4)) calma(x, 100); anillo(j, q.position(), 1.4); ruido(j, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, .7F); return true; }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!j.lista(OTRA, 120)) return descansa(j, OTRA); j.cura(q, 5); limpia(q, true); if (q instanceof Player p) p.getFoodData().eat(2, .4F); j.gesto(G_ANILLO, q.position()); ruido(j, SoundEvents.AMETHYST_BLOCK_CHIME, 1, .7F); return true; }
    /** Respira: mientras no se mueva, sana. */
    @Override public boolean alAire(Portador j) { if (!j.lista(SOLA, 100)) return descansa(j, SOLA); s(j).puesto = true; dice(j, "respira"); anillo(j, j.p.position(), 1.2); ruido(j, SoundEvents.PLAYER_BREATH, .7F, .8F); return true; }
    @Override void pasa(Portador j, S s) { if (s.quieto > 0) { s.racha = Math.min(5, s.racha + 1); if (s.quieto >= 2) ef(j.p, MobEffects.DAMAGE_RESISTANCE, 30, 1); if (s.puesto) { j.p.heal(2); pix(j, medio(j.p), 6, .5, .02, color, fuerte); } if (s.racha == 5 && s.quieto == 5) { j.gesto(G_YO); ruido(j, SoundEvents.AMETHYST_BLOCK_CHIME, .5F, 1); } } else s.puesto = false; if (j.p.getArmorValue() < 12 && j.p.getFoodData().getSaturationLevel() < 2) j.p.getFoodData().setSaturation(2); }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("ceniza_al_viento", 140, (j, f) -> { List<LivingEntity> l = cono(j, 8, .4); if (l.isEmpty()) return false; for (LivingEntity q : l) { pega(j, q, (3 + s(j).racha) * f(f)); echa(q, j.p.position(), 1.1, .3); ef(q, MobEffects.BLINDNESS, 60, 0); } for (int i = 1; i < 7; i++) pix(j, ojos(j).add(j.p.getLookAngle().scale(i)), 10, .3 + .2 * i, .08, color, fuerte); return true; }, a(8)), c("quietud", 400, (j, f) -> { for (LivingEntity q : cerca(j, 8)) calma(q, 120 + 40 * f); for (LivingEntity q : gente(j, 8)) ef(q, MobEffects.REGENERATION, 100, 0); anillo(j, j.p.position(), 6); s(j).racha = 5; return true; }, null)}; }
}
