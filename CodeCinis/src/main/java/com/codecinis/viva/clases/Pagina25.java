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

/** Desarma en vez de matar. El que perdono vuelve a ayudarlo. */
public final class Pagina25 extends Cerrada {
    public Pagina25() { super(25, "redentor_de_ceniza", 0xE9E4D8, 0x6A6660); }
    @Override public boolean golpe(Portador j) { return tajo(j, 3.6, 6, SoundEvents.CHAIN_HIT, .8F); }
    @Override void alPegar(Portador j, LivingEntity q) { if (q.isAlive() && q.getHealth() <= q.getMaxHealth() * .3F) perdona(j, q); }
    /** Suelta el arma, se va, y un rato despues pelea de su lado. */
    private boolean perdona(Portador j, LivingEntity q) { if (jefe(q) || !calma(q, 1200) || s(j).suyos.contains(q.getUUID())) return false; suelta(q); ef(q, MobEffects.REGENERATION, 100, 0); ef(q, MobEffects.GLOWING, 60, 0); echa(q, j.p.position(), .5, .1); s(j).suyos.add(q.getUUID()); if (s(j).suyos.size() > 4) s(j).suyos.remove(0); anillo(j, q.position(), 1); ruido(j, SoundEvents.AMETHYST_BLOCK_CHIME, 1, .8F); j.avisa(Hecho.PROPIO_A, 1, q); dice(j, "perdonado", s(j).suyos.size()); return true; }
    private static void suelta(LivingEntity q) { ItemStack i = q.getMainHandItem(); if (i.isEmpty()) return; q.spawnAtLocation(i.copy()); q.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY); }
    @Override public boolean especial(Portador j) { LivingEntity q = j.enemigoEnMira(9); if (q == null) return false; if (!j.lista(LARGA, 80)) return descansa(j, LARGA); linea(j, ojos(j), medio(q)); if (!jefe(q)) suelta(q); trae(q, j.p.position(), .16); ef(q, MobEffects.WEAKNESS, 160, 1); ef(q, MobEffects.MOVEMENT_SLOWDOWN, 80, 2); j.deja(q, Estado.QUEBRADO, 100); j.gesto(G_ALTO, q.position()); ruido(j, SoundEvents.CHAIN_BREAK, 1, .7F); return true; }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (q.distanceTo(j.p) > 9) return false; if (!j.lista(CORTA, 100)) return descansa(j, CORTA); pega(j, q, 2); ef(q, MobEffects.WEAKNESS, 100, 0); j.p.heal(4); linea(j, medio(q), ojos(j)); ruido(j, SoundEvents.SOUL_ESCAPE, 1, 1.2F); return true; }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!j.lista(OTRA, 100)) return descansa(j, OTRA); boolean m = malo(q); limpia(q, true); j.cura(q, m ? 3 : 5); if (m) ef(j.p, MobEffects.MOVEMENT_SLOWDOWN, 40, 0); j.gesto(G_ANILLO, q.position()); salta(j, q, 14); ruido(j, SoundEvents.BEACON_AMBIENT, 1, 1.6F); return true; }
    /** Los perdonados pelean con el. */
    @Override public boolean alAire(Portador j) { if (!j.lista(SOLA, 200)) return descansa(j, SOLA); int n = 0; for (UUID u : List.copyOf(s(j).suyos)) { if (!(j.mundo().getEntity(u) instanceof Mob m) || !m.isAlive()) { s(j).suyos.remove(u); continue; } LivingEntity q = cerca(j, 8).stream().filter(x -> !s(j).suyos.contains(x.getUUID())).findFirst().orElse(null); if (m.distanceTo(j.p) > 5) { m.teleportTo(j.p.getX() + 1, j.p.getY(), j.p.getZ() + 1); } if (q != null) { CALMOS.remove(u); m.setTarget(q); if (q instanceof Mob k) k.setTarget(m); } salta(j, m, 12); n++; } dice(j, "vienen", n); ruido(j, SoundEvents.CHAIN_PLACE, 1, .8F); return true; }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("rendicion", 200, (j, f) -> { int n = 0; for (LivingEntity q : cerca(j, 8)) if (q.getHealth() <= q.getMaxHealth() * (.35F + .1F * f)) { if (perdona(j, q)) n++; } else { ef(q, MobEffects.WEAKNESS, 120, 0); n++; } anillo(j, j.p.position(), 6); return n > 0; }, a(8)), c("cadena_abierta", 300, (j, f) -> { for (LivingEntity q : gente(j, 8)) { limpia(q, true); ef(q, MobEffects.REGENERATION, 60 + 40 * f, 0); salta(j, q, 10); } anillo(j, j.p.position(), 4); return true; }, null)}; }
}
