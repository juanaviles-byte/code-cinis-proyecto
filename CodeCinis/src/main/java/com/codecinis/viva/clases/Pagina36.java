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

/** Talla un guardian de piedra que hace lo que dice su pose. */
public final class Pagina36 extends Cerrada {
    public Pagina36() { super(36, "escultor_de_serafines", 0xE9E6E0, 0xD8B860); }
    private static final int LANZA = 0, ESCUDO = 1, MANTO = 2, FAROL = 3;
    @Override public int modos() { return 4; }
    @Override public boolean cambia(Portador j) { super.cambia(j); dice(j, "modo." + j.vivo.modo()); if (con(j)) pose(j, s(j).cuerpo); ruido(j, SoundEvents.UI_STONECUTTER_TAKE_RESULT, 1, 1.2F); return true; }
    @Override public boolean golpe(Portador j) { return tajo(j, 3.4, 5, SoundEvents.STONE_HIT, 1.4F); }
    @Override void alPegar(Portador j, LivingEntity q) { if (con(j)) s(j).cuerpo.setTarget(q); }
    @Override public boolean especial(Portador j) { if (!j.lista(LARGA, 200)) return descansa(j, LARGA); int m = j.vivo.modo(); String[] r = Partes.entera("iron_golem"); Levantado v = levanta(j, r, (m == ESCUDO ? 60 : 36) + 4 * j.vivo.rango(), m == LANZA ? 9 : 5, .82F, Partes.Hecho.LUZ, 1800); if (v == null) return false; pose(j, v); ruido(j, SoundEvents.UI_STONECUTTER_TAKE_RESULT, 1, .6F); return true; }
    private void pose(Portador j, Levantado v) { v.removeAllEffects(); v.quieto(j.vivo.modo() == ESCUDO); if (j.vivo.modo() == ESCUDO) ef(v, MobEffects.DAMAGE_RESISTANCE, 2000, 1); if (j.vivo.modo() == LANZA) ef(v, MobEffects.DAMAGE_BOOST, 2000, 0); salta(j, v, 30); }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (!con(j)) { dice(j, "sin"); return true; } s(j).cuerpo.quieto(false); s(j).cuerpo.setTarget(q); ef(q, MobEffects.GLOWING, 80, 0); linea(j, medio(s(j).cuerpo), medio(q)); ruido(j, SoundEvents.STONE_PLACE, 1, .7F); return true; }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!j.lista(OTRA, 140)) return descansa(j, OTRA); if (con(j)) { s(j).cuerpo.teleportTo(q.getX() + 1, q.getY(), q.getZ()); s(j).cuerpo.quieto(true); } j.cura(q, 4); ef(q, MobEffects.DAMAGE_RESISTANCE, 120, 0); salta(j, q, 14); ruido(j, SoundEvents.CALCITE_PLACE, 1, 1); return true; }
    @Override public boolean alAire(Portador j) { if (!con(j)) { dice(j, "sin"); return true; } s(j).cuerpo.teleportTo(j.p.getX(), j.p.getY(), j.p.getZ()); s(j).cuerpo.quieto(false); salta(j, s(j).cuerpo, 20); return true; }
    @Override void pasa(Portador j, S s) { if (!con(j)) return; Levantado v = s.cuerpo; switch (j.vivo.modo()) { case MANTO -> { if (j.lista(MIA, 60)) for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, v.getBoundingBox().inflate(6), q -> q.isAlive() && amigo(j, q))) if (q.getHealth() < q.getMaxHealth()) { q.heal(2); salta(j, q, 5); } } case FAROL -> { ef(j.p, MobEffects.NIGHT_VISION, 260, 0); for (LivingEntity q : j.enemigosCerca(v.position(), 8)) ef(q, MobEffects.GLOWING, 40, 0); } case ESCUDO -> { for (LivingEntity q : j.enemigosCerca(v.position(), 8)) if (q instanceof Mob m && !jefe(q) && m.getTarget() == j.p) m.setTarget(v); } default -> { } } }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("plumas_de_piedra", 140, (j, f) -> { List<LivingEntity> l = cono(j, 8, .35); if (l.isEmpty()) return false; for (int i = 0; i < 6; i++) { LivingEntity q = l.get(i % l.size()); j.despues(1 + i * 2, () -> { if (!q.isAlive()) return; linea(j, ojos(j), medio(q)); pega(j, q, 2.4F * f(f)); ruido(j, SoundEvents.CALCITE_HIT, .8F, 1.3F); }); } return true; }, a(8)), c("farol", 600, (j, f) -> { for (LivingEntity q : gente(j, 10)) ef(q, MobEffects.NIGHT_VISION, 1200 * (1 + f), 0); for (LivingEntity q : cerca(j, 8)) ef(q, MobEffects.GLOWING, 200, 0); anillo(j, j.p.position(), 5); return true; }, null)}; }
}
