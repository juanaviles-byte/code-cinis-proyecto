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

/** Guarda firmas antiguas: una de ataque, una de defensa y una para otro. */
public final class Pagina35 extends Cerrada {
    public Pagina35() { super(35, "custodio_de_reliquias", 0xB0803A, 0xF0D890); }
    @Override public int modos() { return 3; }
    @Override public boolean cambia(Portador j) { super.cambia(j); dice(j, "modo." + j.vivo.modo()); ruido(j, SoundEvents.CHEST_LOCKED, 1, 1.4F); return true; }
    @Override public boolean golpe(Portador j) { return tajo(j, 3.8, 6, SoundEvents.COPPER_HIT, .7F); }
    @Override void alPegar(Portador j, LivingEntity q) { S s = s(j); if (++s.racha >= 4) { s.racha = 0; if (s.n < 3) { s.n++; dice(j, "firmas", s.n); ruido(j, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4F); } } }
    /** Usa una firma. Se juntan pegando o esperando. */
    @Override public boolean especial(Portador j) { S s = s(j); if (s.n < 1) { dice(j, "vacio"); return true; } if (!j.lista(LARGA, 40)) return descansa(j, LARGA); s.n--; firma(j, j.vivo.modo(), 1); return true; }
    private void firma(Portador j, int cual, float f) { switch (cual) { case 0 -> { for (LivingEntity q : cono(j, 8, .5)) { pega(j, q, 11 * f); echa(q, j.p.position(), .8, .2); salta(j, q, 14); } Vec3 o = ojos(j); linea(j, o, o.add(j.p.getLookAngle().scale(8))); ruido(j, SoundEvents.TRIDENT_THUNDER, .4F, 1.6F); } case 1 -> { ef(j.p, MobEffects.DAMAGE_RESISTANCE, (int) (200 * f), 1); ef(j.p, MobEffects.ABSORPTION, (int) (300 * f), 1); j.gesto(G_ANILLO); ruido(j, SoundEvents.SHIELD_BLOCK, 1, .8F); } default -> { for (LivingEntity q : gente(j, 8)) { q.heal(7 * f); limpia(q, true); salta(j, q, 12); } anillo(j, j.p.position(), 5); ruido(j, SoundEvents.BEACON_ACTIVATE, .7F, 1.5F); } } }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (q.distanceTo(j.p) > 10) return false; if (!j.lista(CORTA, 90)) return descansa(j, CORTA); limpia(q, false); ef(q, MobEffects.MOVEMENT_SLOWDOWN, 80, 4); ef(q, MobEffects.DIG_SLOWDOWN, 100, 2); j.deja(q, Estado.SUJETO, 100); j.gesto(G_ALTO, q.position()); ruido(j, SoundEvents.CHEST_LOCKED, 1, .7F); return true; }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!j.lista(OTRA, 160)) return descansa(j, OTRA); ef(q, MobEffects.ABSORPTION, 400, 1); j.deja(q, Estado.RESPALDADO, 200); j.gesto(G_ALTO, q.position()); ruido(j, SoundEvents.CHEST_CLOSE, 1, 1.3F); return true; }
    /** Reconoce lo que lleva en la otra mano; sin nada, dice cuantas firmas tiene. */
    @Override public boolean alAire(Portador j) { ItemStack i = j.p.getOffhandItem(); if (i.isEmpty()) { dice(j, "firmas", s(j).n); return true; } int h = com.codecinis.mas.Herreria.lee(i); boolean raro = i.isEnchanted() || h >= 0 || i.hasTag() && i.getTag().contains("temple") || i.getRarity() != Rarity.COMMON; dice(j, raro ? "reliquia" : "comun", i.getHoverName()); ruido(j, SoundEvents.BOOK_PAGE_TURN, 1, .8F); return true; }
    @Override void pasa(Portador j, S s) { if (s.n < 3 && j.lista(MIA, 400)) s.n++; }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("firma_antigua", 160, (j, f) -> { if (cono(j, 8, .5).isEmpty()) return false; firma(j, 0, .8F * f(f)); return true; }, a(8)), c("bajo_llave", 500, (j, f) -> { for (LivingEntity q : gente(j, 8)) { ef(q, MobEffects.ABSORPTION, 400, 1 + f); ef(q, MobEffects.DAMAGE_RESISTANCE, 120, 0); salta(j, q, 10); } ruido(j, SoundEvents.IRON_DOOR_CLOSE, 1, .8F); return true; }, null)}; }
}
