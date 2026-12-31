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

/** Cose: a dos entre si, una piel sobre otra, o una criatura con lo que haya. */
public final class Pagina37 extends Cerrada {
    public Pagina37() { super(37, "tejedor_de_quimeras", 0x8E5A3C, 0xD8C8B0); }
    private static final String[] TORSO = {"zombie", "husk", "skeleton"}, OTRAS = {"zombie", "spider", "blaze", "enderman", "drowned", "skeleton", "creeper", "phantom", "hoglin"};
    @Override public boolean golpe(Portador j) { return tajo(j, 3.6, 5, SoundEvents.WOOL_BREAK, 1.3F); }
    @Override void alPegar(Portador j, LivingEntity q) { S s = s(j); if (s.n < 8) s.n++; if (s.uno != null && s.dos != null && (q == s.uno || q == s.dos)) { LivingEntity o = q == s.uno ? s.dos : s.uno; if (o.isAlive()) { pega(j, o, 4); linea(j, medio(q), medio(o)); } } }
    /** Une a los dos primeros: lo que recibe uno lo siente el otro. */
    @Override public boolean especial(Portador j) { List<LivingEntity> l = new ArrayList<>(cerca(j, 8)); if (l.size() < 2) { dice(j, "dos"); return true; } if (!j.lista(LARGA, 120)) return descansa(j, LARGA); cose(j, l.get(0), l.get(1), 6); return true; }
    private void cose(Portador j, LivingEntity a, LivingEntity b, float d) { S s = s(j); s.uno = a; s.dos = b; j.despues(240, () -> { if (s.uno == a) { s.uno = null; s.dos = null; } }); Vec3 m = a.position().add(b.position()).scale(.5); trae(a, m, .2); trae(b, m, .2); pega(j, a, d); pega(j, b, d); for (LivingEntity q : List.of(a, b)) ef(q, MobEffects.MOVEMENT_SLOWDOWN, 100, 1); linea(j, medio(a), medio(b)); ruido(j, SoundEvents.LEASH_KNOT_PLACE, 1, .6F); }
    @Override public boolean alEnemigo(Portador j, LivingEntity q) { if (q.distanceTo(j.p) > 14) return false; if (!j.lista(CORTA, 60)) return descansa(j, CORTA); linea(j, ojos(j), medio(q)); trae(q, j.p.position(), .2); ef(q, MobEffects.MOVEMENT_SLOWDOWN, 60, 1); j.deja(q, Estado.SUJETO, 80); s(j).n = Math.min(8, s(j).n + 1); ruido(j, SoundEvents.LEASH_KNOT_BREAK, 1, .8F); return true; }
    @Override public boolean alAliado(Portador j, LivingEntity q) { if (!j.lista(OTRA, 200)) return descansa(j, OTRA); ef(q, MobEffects.ABSORPTION, 600, 1); ef(q, MobEffects.DAMAGE_RESISTANCE, 200, 0); salta(j, q, 16); ruido(j, SoundEvents.ARMOR_EQUIP_LEATHER, 1, .7F); return true; }
    /** Con cuatro hilos cose una criatura. Nunca sale igual. */
    @Override public boolean alAire(Portador j) { S s = s(j); if (con(j)) { s.cuerpo.teleportTo(j.p.getX(), j.p.getY(), j.p.getZ()); return true; } if (s.n < 4) { dice(j, "hilos", s.n); return true; } s.n -= 4; var z = j.p.getRandom(); String[] r = Partes.entera(TORSO[z.nextInt(TORSO.length)]).clone(); for (int i = 1; i < r.length; i++) { String[] o = Partes.entera(OTRAS[z.nextInt(OTRAS.length)]); if (!o[i].isEmpty() && z.nextInt(3) > 0) r[i] = o[i]; } if (Partes.falta(r) != null) r = Partes.entera("zombie"); levanta(j, r, 26 + 5 * j.vivo.rango(), 5 + j.vivo.rango(), 1, Partes.Hecho.CARNE, 1800); ruido(j, SoundEvents.ZOMBIE_VILLAGER_CONVERTED, .8F, 1.3F); return true; }
    @Override protected Conjuro[] conjuros() { return new Conjuro[] {c("costura_viva", 180, (j, f) -> { List<LivingEntity> l = new ArrayList<>(cerca(j, 8)); if (l.isEmpty()) return false; if (l.size() == 1) { pega(j, l.get(0), 7 * f(f)); ef(l.get(0), MobEffects.MOVEMENT_SLOWDOWN, 100, 3); return true; } cose(j, l.get(0), l.get(1), 5 * f(f)); if (l.size() > 2) { pega(j, l.get(2), 5 * f(f)); linea(j, medio(l.get(1)), medio(l.get(2))); } return true; }, a(8)), c("remiendo", 600, (j, f) -> { ItemStack i = j.p.getMainHandItem().isDamaged() ? j.p.getMainHandItem() : j.p.getOffhandItem(); for (ItemStack a : j.p.getArmorSlots()) if (!i.isDamaged()) i = a; if (!i.isDamaged()) { dice(j, "entero"); return false; } i.setDamageValue(Math.max(0, i.getDamageValue() - 60 * (1 + f))); return true; }, null)}; }
}
