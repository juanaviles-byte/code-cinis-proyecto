package com.codecinis.canciller;

import com.codecinis.aldeas.Pueblo;
import com.codecinis.core.canciller.*;
import com.codecinis.memoria.Memoria;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Lo que la aldea hace por su parte del trato: tres personas se ocupan de lo acordado, de manana y de tarde, donde se las puede ver. */
final class Obra {
    private static final int LEJOS = 28;
    /** Quien, de preferencia; donde; con que en la mano; que se ve y que se oye. */
    private record Tarea(Set<String> rol, Predicate<BlockState> donde, Item[] mano, ParticleOptions sale, SoundEvent suena) { }
    private static final Tarea[] TAREAS = {
        new Tarea(Set.of("aguador"), s -> s.is(Blocks.WATER) || s.is(Blocks.WATER_CAULDRON) || s.is(Blocks.CAULDRON), new Item[] {Items.WATER_BUCKET, Items.BUCKET, Items.IRON_SHOVEL}, ParticleTypes.SPLASH, SoundEvents.BUCKET_FILL),
        new Tarea(Set.of("siembra", "cria", "pesca", "cocina"), s -> s.getBlock() instanceof CropBlock || s.is(Blocks.COMPOSTER) || s.is(Blocks.HAY_BLOCK) || s.is(BlockTags.CAMPFIRES), new Item[] {Items.IRON_HOE, Items.WHEAT, Items.BONE_MEAL}, ParticleTypes.COMPOSTER, SoundEvents.CROP_BREAK),
        new Tarea(Set.of("construye", "taller"), s -> s.is(BlockTags.WOODEN_DOORS) || s.is(BlockTags.LOGS) || s.is(BlockTags.PLANKS), new Item[] {Items.IRON_AXE, Items.WHITE_WOOL, Items.OAK_PLANKS}, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_PLANKS.defaultBlockState()), SoundEvents.WOOD_PLACE),
        new Tarea(Set.of("guardia"), s -> false, new Item[] {Items.SHIELD, Items.TORCH, Items.BELL}, ParticleTypes.SMOKE, SoundEvents.ARMOR_EQUIP_IRON),
        new Tarea(Set.of("musica", "taberna", "cocina"), s -> s.is(BlockTags.FLOWERS) || s.is(Blocks.BELL) || s.is(Blocks.NOTE_BLOCK) || s.is(BlockTags.CANDLES), new Item[] {Items.POPPY, Items.CAKE, Items.GOAT_HORN}, ParticleTypes.NOTE, SoundEvents.NOTE_BLOCK_FLUTE.value())};
    private static final class Dia { int dia; final List<UUID> son = new ArrayList<>(); final List<Vec3> donde = new ArrayList<>(), mira = new ArrayList<>(); }
    private static final Map<String, Dia> VAN = new HashMap<>();
    private Obra() { }
    static void olvida() { VAN.clear(); }
    static boolean hora(long h) { return h >= 1000 && h < 4500 || h >= 6500 && h < 9500; }

    /** Una vez por segundo, con alguien cerca. Devuelve cuantos estan trabajando ahora mismo. */
    static int trabaja(ServerPlayer p, Acuerdo a, BlockPos campana, int hoy, long h) {
        ServerLevel l = p.serverLevel(); if (!hora(h)) { suelta(l, a.aldea); return 0; } Dia d = VAN.get(a.aldea); if (d == null || d.dia != hoy || d.son.isEmpty() && p.tickCount % 200 < 20) { suelta(l, a.aldea); d = reparte(p, a, campana, hoy); VAN.put(a.aldea, d); }
        Tarea t = TAREAS[a.cosa]; int van = 0; for (int i = 0; i < d.son.size(); i++) { Villager v = Gente.vive(l, d.son.get(i)); if (v == null || v.isTrading()) continue; Vec3 b = d.donde.get(i); Gente.manda(v, b, d.mira.get(i), .55); Gente.mano(v, new ItemStack(t.mano[i % t.mano.length])); if (v.distanceToSqr(b) > 5) continue; van++; if ((p.tickCount / 20 + i * 2) % 5 != 0) continue; v.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); Vec3 m = d.mira.get(i); l.sendParticles(t.sale, m.x, m.y + .3, m.z, 5, .25, .15, .25, .02); l.playSound(null, BlockPos.containing(b), t.suena, SoundSource.NEUTRAL, .6F, .9F + l.random.nextFloat() * .3F); }
        return van;
    }
    /** Para probar. */ static String estado(ServerLevel l) { StringBuilder b = new StringBuilder(); VAN.forEach((k, d) -> { for (int i = 0; i < d.son.size(); i++) { Villager v = Gente.vive(l, d.son.get(i)); b.append(v == null ? " (no esta)" : " " + v.getName().getString() + " a " + Math.round(Math.sqrt(v.distanceToSqr(d.donde.get(i)))) + " con " + v.getMainHandItem().getItem()); } }); return b.length() == 0 ? "nadie" : b.toString(); }
    /** Vuelven a lo suyo, con las manos vacias. */
    static void suelta(ServerLevel l, String aldea) { Dia d = VAN.remove(aldea); if (d == null) return; for (UUID u : d.son) { Gente.suelta(u); Villager v = Gente.vive(l, u); if (v != null) Gente.mano(v, ItemStack.EMPTY); } }

    private static Dia reparte(ServerPlayer p, Acuerdo a, BlockPos c, int hoy) {
        ServerLevel l = p.serverLevel(); Dia d = new Dia(); d.dia = hoy; Tarea t = TAREAS[a.cosa]; Set<UUID> no = new HashSet<>(PuenteYPosta.ocupados(p.server)); no.add(a.con); Cuentas s = Cancilleria.de(p); if (s != null) for (Acuerdo x : s.acuerdos) if (!x.pueblo()) no.add(x.con); for (String r : new String[] {"aprendiz", "guardia", "viajera"}) no.add(Memoria.vecino(p, r));
        List<Villager> g = new ArrayList<>(l.getEntitiesOfClass(Villager.class, new AABB(c).inflate(48, 20, 48), v -> v.isAlive() && !v.isBaby() && !no.contains(v.getUUID()) && !Pueblo.rol(v).equals("alcalde"))); g.sort(Comparator.comparingDouble(v -> (t.rol.contains(Pueblo.rol(v)) ? 0 : 1e6) + v.distanceToSqr(Vec3.atCenterOf(c))));
        for (int i = 0; i < g.size() && d.son.size() < 3; i++) { Vec3[] q = lugar(l, c, a.cosa, t, d.donde); if (q == null) break; d.son.add(g.get(i).getUUID()); d.donde.add(q[0]); d.mira.add(q[1]); } return d;
    }
    /** Donde pararse y que mirar. La guardia se reparte por las orillas; si no hay donde hacer algo, junto a la campana. */
    private static Vec3[] lugar(ServerLevel l, BlockPos c, int cosa, Tarea t, List<Vec3> ya) {
        if (cosa == 3) { double an = l.random.nextDouble() * 6.28; for (int i = 0; i < 12; i++, an += .52) { BlockPos b = Gente.bajo(l, c.getX() + Math.sin(an) * 24, c.getZ() - Math.cos(an) * 24); if (b == null || Math.abs(b.getY() - c.getY()) > 6) continue; Vec3 v = Vec3.atBottomCenterOf(b); if (ya.stream().anyMatch(x -> x.distanceTo(v) < 18)) continue; return new Vec3[] {v, v.add(v.subtract(Vec3.atCenterOf(c)).multiply(1, 0, 1).normalize().scale(8)).add(0, 1.5, 0)}; } }
        BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos(); for (int i = 0; i < 1500; i++) { int r = i < 700 ? 14 : LEJOS; b.set(c.getX() + l.random.nextInt(2 * r + 1) - r, c.getY() + l.random.nextInt(11) - 5, c.getZ() + l.random.nextInt(2 * r + 1) - r); if (!com.codecinis.mas.Cargado.esta(l, b) || !t.donde.test(l.getBlockState(b))) continue; Vec3 v = lado(l, b); if (v == null || ya.stream().anyMatch(x -> x.distanceToSqr(v) < 4)) continue; return new Vec3[] {v, Vec3.atCenterOf(b)}; }
        for (int i = 0; i < 8; i++) { double an = i * .785 + ya.size(); BlockPos q = Gente.bajo(l, c.getX() + Math.sin(an) * 4, c.getZ() - Math.cos(an) * 4); if (q != null) { Vec3 v = Vec3.atBottomCenterOf(q); if (ya.stream().noneMatch(x -> x.distanceToSqr(v) < 4)) return new Vec3[] {v, Vec3.atCenterOf(c)}; } } return null;
    }
    private static Vec3 lado(ServerLevel l, BlockPos b) { for (int y = 1; y >= -1; y--) for (Direction d : Direction.Plane.HORIZONTAL) { BlockPos q = b.relative(d).above(y); if (Gente.pisa(l, q) && l.getBlockState(q).getCollisionShape(l, q).isEmpty() && l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty() && l.canSeeSky(q)) return Vec3.atBottomCenterOf(q); } return null; }
}
