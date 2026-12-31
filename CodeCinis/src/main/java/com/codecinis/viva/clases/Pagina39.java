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

/** Jura, cumple y funde: cada promesa cumplida es un golpe, una placa o una vida. */
public final class Pagina39 extends Cerrada {
    public Pagina39() { super(39, "fundidor_de_juramentos", 0xE8E2D0, 0xF08030); }
    private static final int PIDE = 3, RATO = 1800;
    @Override public boolean golpe(Portador j) { return tajo(j, 3.6, 6, SoundEvents.ANVIL_USE, 1.5F); }
    /** Jura vencer a tres en minuto y medio. */
    private void jura(Portador j) { S s = s(j); s.puesto = true; s.racha = 0; s.hasta = j.ahora() + RATO; dice(j, "jura", PIDE, RATO / 20); anillo(j, j.p.position(), 2); ruido(j, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, 1, .7F); }
    @Override public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) { S s = s(j); if (h != Hecho.VENCE || !s.puesto) return; if (++s.racha < PIDE) { dice(j, "van", s.racha, PIDE); return; } s.puesto = false; s.n = Math.min(3, s.n + 1); dice(j, "cumplida", s.n); salta(j, j.p, 30); ruido(j, SoundEvents.ANVIL_USE, 1, 1.2F); }
    private boolean gasta(Portador j) { S s = s(j); if (s.n < 1) { dice(j, "sin"); return false; } s.n--; return true; }
    @Override public boolean especial(Portador j) { LivingEntity q = j.enemigoEnMira(4.5); if (q == null) return false; if (!gasta(j)) return true; pega(j, q, 20); echa(q, j.p.position(), 1.4, .4); j.gesto(G_ALTO, q.position()); pix(j, medio(q), 60, .6, .25, color, fuerte); ruido(j, SoundEvents.ANVIL_LAND, 1, .5F); return true; }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (q.distanceTo(j.p) > 10) return false; if (!j.lista(CORTA, 70)) return descansa(j, CORTA); linea(j, ojos(j), medio(q)); pega(j, q, 4); q.setSecondsOnFire(4); j.deja(q, Estado.QUEBRADO, 100); ruido(j, SoundEvents.LAVA_POP, 1, .8F); return true; }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!gasta(j)) return true; j.cura(q, 14); ef(q, MobEffects.ABSORPTION, 400, 2); limpia(q, true); salta(j, q, 24); ruido(j, SoundEvents.TOTEM_USE, .5F, 1.3F); return true; }
    /** Una placa, por una pelea. */
    @Override public boolean alAire(Portador j) { S s = s(j); if (s.n < 1) { if (s.puesto) dice(j, "van", s.racha, PIDE); else jura(j); return true; } s.n--; ef(j.p, MobEffects.ABSORPTION, 900, 2); ef(j.p, MobEffects.DAMAGE_RESISTANCE, 900, 0); j.gesto(G_YO); ruido(j, SoundEvents.ARMOR_EQUIP_NETHERITE, 1, .7F); return true; }
    @Override public boolean ordena(Portador j) { if (s(j).puesto) dice(j, "van", s(j).racha, PIDE); else jura(j); return true; }
    @Override void pasa(Portador j, S s) { if (s.puesto && j.ahora() > s.hasta) { s.puesto = false; ef(j.p, MobEffects.WEAKNESS, 200, 0); dice(j, "rota"); ruido(j, SoundEvents.GLASS_BREAK, .8F, .6F); } }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("promesa_rota", 400, (j, f) -> { LivingEntity q = j.enemigoEnMira(6); if (q == null) return false; pega(j, q, 15 * f(f)); pix(j, medio(q), 60, .7, .25, color, fuerte); ef(j.p, MobEffects.WEAKNESS, 160, 0); return true; }, j -> j.enemigoEnMira(6) != null), c("palabra", 300, (j, f) -> { int n = 0; for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(20 + 8 * f), q -> q instanceof Mob m && m.getTarget() != null && m.getTarget() == j.p)) { ef(q, MobEffects.GLOWING, 200, 0); n++; } dice(j, "contra", n); return true; }, null)}; }
}
