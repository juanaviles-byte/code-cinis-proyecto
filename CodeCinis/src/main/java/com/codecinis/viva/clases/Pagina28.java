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

/** Presta fuerza y la cobra doble. Quien le debe le pega menos. */
public final class Pagina28 extends Cerrada {
    public Pagina28() { super(28, "usurero_de_almas", 0xD9A73A, 0xFFF2B0); }
    private static final int PLAZO = 120;
    @Override public boolean golpe(Portador j) { return tajo(j, 3.6, 5, SoundEvents.CHAIN_FALL, 1.5F); }
    @Override void alPegar(Portador j, LivingEntity q) { if (s(j).cuentas.containsKey(q.getUUID())) { pega(j, q, 3); j.p.heal(1); } }
    private void presta(Portador j, LivingEntity q) { Map<UUID, Long> c = s(j).cuentas; if (c.size() >= 6 && !c.containsKey(q.getUUID())) c.remove(c.keySet().iterator().next()); c.put(q.getUUID(), j.ahora() + PLAZO); ef(q, MobEffects.WEAKNESS, PLAZO, 0); ef(q, MobEffects.GLOWING, PLAZO, 0); ef(q, MobEffects.MOVEMENT_SPEED, 40, 0); salta(j, q, 12); }
    private void cobra(Portador j, LivingEntity q, float d) { s(j).cuentas.remove(q.getUUID()); pega(j, q, d); j.p.heal(2); linea(j, medio(q), medio(j.p)); j.gesto(G_ALTO, q.position()); ruido(j, SoundEvents.EXPERIENCE_ORB_PICKUP, 1, .6F); }
    /** Cobra todo junto, antes de la fecha. */
    @Override public boolean especial(Portador j) { if (s(j).cuentas.isEmpty()) { dice(j, "nadie"); return true; } if (!j.lista(LARGA, 60)) return descansa(j, LARGA); for (UUID u : List.copyOf(s(j).cuentas.keySet())) if (j.mundo().getEntity(u) instanceof LivingEntity q && q.isAlive()) cobra(j, q, 8); s(j).cuentas.clear(); return true; }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (!j.lista(CORTA, 40)) return descansa(j, CORTA); linea(j, ojos(j), medio(q)); presta(j, q); dice(j, "deben", s(j).cuentas.size()); ruido(j, SoundEvents.EXPERIENCE_ORB_PICKUP, 1, 1.4F); return true; }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!j.lista(OTRA, 200)) return descansa(j, OTRA); if (q instanceof net.minecraft.world.entity.npc.AbstractVillager) { if (!paga(j, 2)) return true; ef(j.p, MobEffects.HERO_OF_THE_VILLAGE, 2400, 0); dice(j, "trato"); } else { ef(q, MobEffects.DAMAGE_BOOST, 300, 0); ef(q, MobEffects.ABSORPTION, 300, 0); } salta(j, q, 14); ruido(j, SoundEvents.VILLAGER_YES, 1, .9F); return true; }
    private boolean paga(Portador j, int n) { if (j.p.getAbilities().instabuild) return true; int hay = j.p.getInventory().countItem(Items.EMERALD); if (hay < n) { dice(j, "esmeraldas", n); return false; } j.p.getInventory().clearOrCountMatchingItems(i -> i.is(Items.EMERALD), n, j.p.inventoryMenu.getCraftSlots()); return true; }
    @Override public boolean alAire(Portador j) { dice(j, "deben", s(j).cuentas.size()); ruido(j, SoundEvents.CHAIN_FALL, .8F, 1.6F); return true; }
    @Override void pasa(Portador j, S s) { for (var x : List.copyOf(s.cuentas.entrySet())) { if (!(j.mundo().getEntity(x.getKey()) instanceof LivingEntity q) || !q.isAlive()) s.cuentas.remove(x.getKey()); else if (j.ahora() >= x.getValue()) cobra(j, q, 11); } }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("con_interes", 200, (j, f) -> { int n = 0; for (LivingEntity q : cerca(j, 8)) { if (n++ >= 3 + f) break; presta(j, q); } return n > 0; }, a(8)), c("buen_precio", 1200, (j, f) -> { ef(j.p, MobEffects.HERO_OF_THE_VILLAGE, 1200 * (1 + f), f > 1 ? 1 : 0); ef(j.p, MobEffects.LUCK, 1200, 0); return true; }, null)}; }
}
