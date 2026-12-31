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

/** Tira de lejos y corta lo que se esta llamando. Deja un virote que lo maldito no cruza. */
public final class Pagina34 extends Cerrada {
    public Pagina34() { super(34, "ballestero_exorcista", 0x6E9A8C, 0xC87A4A); }
    @Override double alcance() { return 20; }
    private float dano(LivingEntity q, float d) { return q.getMobType() == MobType.UNDEAD ? d * 1.5F : d; }
    @Override public boolean golpe(Portador j) { j.brazo(); ruido(j, SoundEvents.CROSSBOW_SHOOT, .9F, 1.2F); List<LivingEntity> l = fila(j, 20); Vec3 o = ojos(j); if (l.isEmpty()) { linea(j, o, o.add(j.p.getLookAngle().scale(10))); return true; } LivingEntity q = l.get(0); linea(j, o, medio(q)); pega(j, q, dano(q, 5)); corta(q); salta(j, q, 8); return true; }
    /** Al que esta invocando se le corta. */
    private static void corta(LivingEntity q) { if (q instanceof net.minecraft.world.entity.monster.SpellcasterIllager e) { e.goalSelector.getRunningGoals().toList().forEach(net.minecraft.world.entity.ai.goal.WrappedGoal::stop); ef(q, MobEffects.WEAKNESS, 60, 1); } if (q instanceof net.minecraft.world.entity.monster.Creeper c) c.setSwellDir(-1); if (q.isUsingItem()) q.stopUsingItem(); }
    @Override public boolean especial(Portador j) { if (!j.lista(LARGA, 90)) return descansa(j, LARGA); Vec3 o = ojos(j); linea(j, o, o.add(j.p.getLookAngle().scale(22))); for (LivingEntity q : fila(j, 24)) { pega(j, q, dano(q, 9)); corta(q); echa(q, j.p.position(), .7, .1); salta(j, q, 14); } ruido(j, SoundEvents.CROSSBOW_SHOOT, 1, .6F); ruido(j, SoundEvents.BELL_BLOCK, .5F, 1.6F); return true; }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (!j.lista(CORTA, 80)) return descansa(j, CORTA); linea(j, ojos(j), medio(q)); pega(j, q, dano(q, 3)); corta(q); ef(q, MobEffects.MOVEMENT_SLOWDOWN, 100, 5); limpia(q, false); j.deja(q, Estado.SUJETO, 100); j.gesto(G_ALTO, q.position()); ruido(j, SoundEvents.TRIDENT_HIT_GROUND, 1, 1.2F); return true; }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!j.lista(OTRA, 100)) return descansa(j, OTRA); limpia(q, true); j.cura(q, 3); salta(j, q, 14); ruido(j, SoundEvents.BELL_BLOCK, .7F, 1.8F); return true; }
    /** El virote en el suelo: medio minuto. Dos a la vez. */
    @Override public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) { if (!j.lista(OTRA, 40)) return descansa(j, OTRA); clava(j, Vec3.atBottomCenterOf(b.relative(cara)), 600); return true; }
    private void clava(Portador j, Vec3 v, int t) { S s = s(j); s.lugares.add(v); if (s.lugares.size() > 2) s.lugares.remove(0); s.hasta = j.ahora() + t; anillo(j, v, 3); j.gesto(G_ALTO, v); ruido(j, SoundEvents.TRIDENT_HIT_GROUND, 1, .8F); }
    /** Oye lo que hay cerca. */
    @Override public boolean alAire(Portador j) { if (!j.lista(SOLA, 200)) return descansa(j, SOLA); int n = 0; for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(28), j::enemigo)) { ef(q, MobEffects.GLOWING, 120, 0); if (++n >= 24) break; } dice(j, "oye", n); ruido(j, SoundEvents.BELL_RESONATE, 1, 1); return true; }
    @Override void pasa(Portador j, S s) { if (s.lugares.isEmpty()) return; if (j.ahora() > s.hasta) { s.lugares.clear(); return; } for (Vec3 v : s.lugares) { anillo(j, v, 3); for (LivingEntity q : j.enemigosCerca(v, 3.4)) { echa(q, v, .8, .15); if (q.getMobType() == MobType.UNDEAD) pega(j, q, 3); } } }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("tres_virotes", 160, (j, f) -> { List<LivingEntity> l = cono(j, 8, .3); LivingEntity m = j.enemigoEnMira(20); if (l.isEmpty() && m == null) return false; for (int i = 0; i < 3 + (f > 1 ? 1 : 0); i++) { LivingEntity q = m != null && (i == 0 || l.isEmpty()) ? m : l.get(i % l.size()); j.despues(1 + i * 4, () -> { if (!q.isAlive()) return; linea(j, ojos(j), medio(q)); pega(j, q, dano(q, 4 * f(f))); corta(q); ruido(j, SoundEvents.CROSSBOW_SHOOT, .8F, 1.3F); }); } return true; }, j -> j.enemigoEnMira(20) != null), c("circulo_clavado", 500, (j, f) -> { clava(j, j.p.position(), 600 + 300 * f); return true; }, null)}; }
}
