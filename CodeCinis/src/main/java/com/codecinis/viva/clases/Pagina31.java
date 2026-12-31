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

/** Lo que lo golpea lo endurece, y lo devuelve mezclado. Lleva un elemento a la vez. */
public final class Pagina31 extends Cerrada {
    public Pagina31() { super(31, "templario_elemental", 0x7FB7D8, 0xF0A040); }
    private static final int FUEGO = 0, HIELO = 1, RAYO = 2, TIERRA = 3; private static final int[] TINTA = {0xF07A28, 0x9FE0F8, 0xF8E860, 0x8A6A48};
    @Override public int modos() { return 4; }
    @Override public boolean cambia(Portador j) { super.cambia(j); dice(j, "modo." + j.vivo.modo()); pix(j, medio(j.p), 24, .5, .08, TINTA[j.vivo.modo()], color); ruido(j, SoundEvents.ANVIL_PLACE, .4F, 1.6F); return true; }
    /** Lo que hace el elemento que lleva. */
    private void toca(Portador j, LivingEntity q, int e) { switch (e) { case FUEGO -> q.setSecondsOnFire(4); case HIELO -> { ef(q, MobEffects.MOVEMENT_SLOWDOWN, 80, 2); q.setTicksFrozen(Math.min(280, q.getTicksFrozen() + 160)); } case RAYO -> { for (LivingEntity x : j.enemigosCerca(q.position(), 4)) if (x != q) { pega(j, x, 3); linea(j, medio(q), medio(x)); break; } } default -> { echa(q, j.p.position(), .8, .3); ef(q, MobEffects.WEAKNESS, 80, 0); } } pix(j, medio(q), 14, .4, .1, TINTA[e], color); }
    @Override public boolean golpe(Portador j) { return tajo(j, 3.8, 6 + s(j).junta * .3F, SoundEvents.ANVIL_LAND, 1.4F); }
    @Override void alPegar(Portador j, LivingEntity q) { toca(j, q, j.vivo.modo()); s(j).junta = Math.max(0, s(j).junta - 2); }
    @Override public boolean especial(Portador j) { if (!j.lista(LARGA, 100)) return descansa(j, LARGA); for (LivingEntity q : cerca(j, 4.5)) { pega(j, q, 6 + s(j).junta * .5F); toca(j, q, j.vivo.modo()); } anillo(j, j.p.position(), 4); j.gesto(G_ANILLO); s(j).junta = 0; ruido(j, SoundEvents.ANVIL_LAND, .9F, .6F); return true; }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (!j.lista(CORTA, 50)) return descansa(j, CORTA); linea(j, ojos(j), medio(q)); pega(j, q, 4); toca(j, q, j.vivo.modo()); j.deja(q, Estado.IMPREGNADO, 100); ruido(j, SoundEvents.FIRECHARGE_USE, .7F, 1.2F); return true; }
    private static void cubre(LivingEntity q, int t) { ef(q, MobEffects.FIRE_RESISTANCE, t, 0); ef(q, MobEffects.WATER_BREATHING, t, 0); q.clearFire(); q.setTicksFrozen(0); }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!j.lista(OTRA, 160)) return descansa(j, OTRA); cubre(q, 600); ef(q, MobEffects.DAMAGE_RESISTANCE, 100, 0); salta(j, q, 16); ruido(j, SoundEvents.SHIELD_BLOCK, 1, 1.2F); return true; }
    /** Toma el elemento en que esta parado. */
    @Override public boolean alAire(Portador j) { if (!j.lista(SOLA, 80)) return descansa(j, SOLA); BlockPos b = j.p.blockPosition(); int e = j.p.isOnFire() || j.p.isInLava() || j.mundo().dimensionType().ultraWarm() ? FUEGO : j.mundo().isThundering() && j.mundo().canSeeSky(b) ? RAYO : j.p.isInWaterOrRain() || j.mundo().getBiome(b).value().getBaseTemperature() < .3F ? HIELO : TIERRA; j.vivo.modo(e); j.p.clearFire(); s(j).junta = Math.min(12, s(j).junta + 6); cubre(j.p, 200); dice(j, "modo." + e); pix(j, medio(j.p), 40, .6, .1, TINTA[e], color); ruido(j, SoundEvents.BEACON_POWER_SELECT, .7F, 1.4F); return true; }
    @Override public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) { if (h != Hecho.RECIBE) return; s(j).junta = Math.min(12, s(j).junta + cuanto); ef(j.p, MobEffects.DAMAGE_RESISTANCE, 60, 0); if (j.p.isOnFire()) j.vivo.modo(FUEGO); else if (j.p.getTicksFrozen() > 100) j.vivo.modo(HIELO); }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("cuatro_golpes", 200, (j, f) -> { LivingEntity q = j.enemigoEnMira(8); if (q == null) return false; for (int i = 0; i < 4; i++) { int e = i; j.despues(1 + i * 5, () -> { if (!q.isAlive()) return; pega(j, q, 3 * f(f)); toca(j, q, e); ruido(j, SoundEvents.ANVIL_LAND, .5F, .9F + .2F * e); }); } return true; }, j -> j.enemigoEnMira(8) != null), c("paso_firme", 400, (j, f) -> { for (LivingEntity q : gente(j, 6)) { cubre(q, 1200 * (1 + f)); salta(j, q, 10); } return true; }, null)}; }
}
