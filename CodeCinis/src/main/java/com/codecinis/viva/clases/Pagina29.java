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

/** Repite lo que ya paso en un lugar, y lee lo que quedo ahi. */
public final class Pagina29 extends Cerrada {
    public Pagina29() { super(29, "cronista_del_primer_trazo", 0xD8C79A, 0x2A2622); }
    @Override public boolean golpe(Portador j) { return tajo(j, 3.6, 5, SoundEvents.BOOK_PAGE_TURN, .7F); }
    @Override void alPegar(Portador j, LivingEntity q) { anota(j, q.position()); }
    private static void anota(Portador j, Vec3 v) { List<Vec3> l = s(j).lugares; if (!l.isEmpty() && l.get(l.size() - 1).distanceToSqr(v) < 2) return; l.add(v); if (l.size() > 3 + j.vivo.rango() / 2) l.remove(0); }
    /** Los golpes que ya dio vuelven a caer donde los dio. */
    @Override public boolean especial(Portador j) { S s = s(j); if (s.lugares.isEmpty()) { dice(j, "vacio"); return true; } if (!j.lista(LARGA, 100)) return descansa(j, LARGA); int i = 0; for (Vec3 v : List.copyOf(s.lugares)) j.despues(1 + 5 * i++, () -> { for (LivingEntity q : j.enemigosCerca(v, 2.6)) { pega(j, q, 7); salta(j, q, 8); } j.gesto(G_ALTO, v); anillo(j, v, 1.6); ruido(j, SoundEvents.INK_SAC_USE, 1, .7F); }); s.lugares.clear(); return true; }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (!j.lista(CORTA, 60)) return descansa(j, CORTA); linea(j, ojos(j), medio(q)); anota(j, q.position()); j.deja(q, Estado.SENALADO, 160); ef(q, MobEffects.GLOWING, 100, 0); ef(q, MobEffects.MOVEMENT_SLOWDOWN, 60, 1); pega(j, q, 2); ruido(j, SoundEvents.INK_SAC_USE, 1, 1.2F); return true; }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!j.lista(OTRA, 160)) return descansa(j, OTRA); j.cura(q, 6); ef(q, MobEffects.DAMAGE_RESISTANCE, 100, 0); j.gesto(G_ANILLO, q.position()); ruido(j, SoundEvents.BOOK_PUT, 1, 1.2F); return true; }
    /** El sello antiguo del lugar: un circulo que lo cubre. */
    @Override public boolean alAire(Portador j) { if (!j.lista(SOLA, 240)) return descansa(j, SOLA); ef(j.p, MobEffects.DAMAGE_RESISTANCE, 120, 1); for (LivingEntity q : cerca(j, 4)) echa(q, j.p.position(), .9, .15); anillo(j, j.p.position(), 3.2); ruido(j, SoundEvents.ENCHANTMENT_TABLE_USE, 1, .7F); return true; }
    @Override public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) { lee(j, b, 6); return true; }
    private int lee(Portador j, BlockPos b, int r) { String m = j.mundo().dimension().location().toString(); Caida u = null; int n = 0; for (Caida c : CAIDAS) if (c.mundo().equals(m) && c.donde().distSqr(b) < r * r) { u = c; n++; pix(j, Vec3.atCenterOf(c.donde()), 10, .3, .05, color, fuerte); } if (u == null) dice(j, "nada"); else dice(j, "aqui", u.que(), Math.max(0, (j.mundo().getGameTime() - u.cuando()) / 1200), n); ruido(j, SoundEvents.BOOK_PAGE_TURN, 1, .8F); return n; }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("mancha", 140, (j, f) -> { LivingEntity q = j.enemigoEnMira(14); if (q == null) return false; linea(j, ojos(j), medio(q)); for (LivingEntity x : j.enemigosCerca(q.position(), 3.5)) { pega(j, x, 5 * f(f)); ef(x, MobEffects.BLINDNESS, 80, 0); ef(x, MobEffects.MOVEMENT_SLOWDOWN, 80, 1); if (x instanceof Mob k && !jefe(x)) k.setTarget(null); } anota(j, q.position()); return true; }, j -> j.enemigoEnMira(14) != null), c("lo_que_paso", 200, (j, f) -> { lee(j, j.p.blockPosition(), 24 + 12 * f); return true; }, null)}; }
}
