package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.Villager;

/** Nace alguien, o alguien llega caminando a vivir. Pasa poco, y nunca donde no hay cama. Por esto una aldea golpeada no se vacia para siempre. */
final class Llegadas {
    private Llegadas() { }
    static void pasa(ServerLevel l, Pueblo p, int hoy) {
        Comunidad c = p.c; int camas = p.sitios.hay.getOrDefault(Sitios.CAMA, java.util.List.of()).size(), van = Censo.cerca(l, p).size();
        if (c.nacera != null) { if (l.getEntity(c.nacera) instanceof Villager m && m.isAlive()) { Alguien a = c.de(c.nacera); if (van < 18 && camas > c.gente.size() && a != null) { Villager o = a.pareja != null && l.getEntity(a.pareja) instanceof Villager q ? q : m; AgeableMob h = m.getBreedOffspring(l, o); if (h != null) { h.setAge(-24000); h.moveTo(m.getX(), m.getY(), m.getZ(), m.getYRot(), 0); l.addFreshEntityWithPassengers(h); l.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + 2, m.getZ(), 6, .4, .3, .4, .02); c.nacio = hoy; } } c.nacera = null; c.cambio(); } }
        if (c.llegara && van < 12 && camas > c.gente.size()) { BlockPos b = null; for (int i = 0; i < 12 && b == null; i++) { double x = l.random.nextFloat() * 6.283; b = Sitios.afuera(l, p, p.campana.getX() + (int) (Math.cos(x) * 26), p.campana.getZ() + (int) (Math.sin(x) * 26)); } Villager v = b == null ? null : EntityType.VILLAGER.create(l); if (v != null) { v.moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0); v.finalizeSpawn(l, l.getCurrentDifficultyAt(b), MobSpawnType.EVENT, null, null); l.addFreshEntityWithPassengers(v); l.playSound(null, b, SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, .8F, 1); } c.llegara = false; c.cambio(); }
    }
}
