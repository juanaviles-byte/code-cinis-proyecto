package com.codecinis.animales;

import com.codecinis.hilo.Hilo;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que hace un animal cuando nadie lo apura: el cerdo se revuelca en el barro, la gallina se bana en polvo, la vaca se rasca en un tronco. Le
 * dan ganas de a poco, y el tiempo cuenta: con calor mas barro, con lluvia nada de polvo. No rompe, no pone ni se come nada.
 */
public final class Costumbre extends Goal {
    /** El orden viaja al que mira. */ public enum Gesto { REVUELCA, BANO, RASCA, ESCARBA, PICOTEA, LAME, AFILA }
    /** Que, donde, y cuanto le tira. */ private record Habito(Gesto g, Predicate<BlockState> donde, int tira, boolean alLado) { }
    private static boolean barro(BlockState s) { return s.is(Blocks.MUD) || s.is(Blocks.MUDDY_MANGROVE_ROOTS) || s.is(Blocks.CLAY) || s.is(Blocks.SOUL_SOIL); } private static boolean polvo(BlockState s) { return s.is(BlockTags.SAND) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.SOUL_SAND) || s.is(Blocks.GRAVEL); } private static boolean tierra(BlockState s) { return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND); } private static boolean tronco(BlockState s) { return s.is(BlockTags.LOGS); } private static boolean piedra(BlockState s) { return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.CALCITE) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.MOSSY_COBBLESTONE) || s.is(Blocks.DRIPSTONE_BLOCK); } private static boolean fria(BlockState s) { return s.is(BlockTags.SNOW) || s.is(Blocks.SNOW_BLOCK); } private static boolean pasto(BlockState s) { return s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.PODZOL); }
    private static final Map<String, List<Habito>> SON = new HashMap<>();
    private static void de(String quien, Habito... h) { for (String q : quien.split(" ")) SON.put(q, List.of(h)); } private static Habito h(Gesto g, int tira, Predicate<BlockState> d) { return new Habito(g, d, tira, g == Gesto.RASCA || g == Gesto.AFILA || g == Gesto.LAME); }
    static {
        Habito barro = h(Gesto.REVUELCA, 5, Costumbre::barro), polvo = h(Gesto.BANO, 4, Costumbre::polvo), rasca = h(Gesto.RASCA, 4, Costumbre::tronco), nieve = h(Gesto.REVUELCA, 4, Costumbre::fria), rueda = h(Gesto.REVUELCA, 2, Costumbre::pasto), escarba = h(Gesto.ESCARBA, 3, Costumbre::tierra), lame = h(Gesto.LAME, 3, Costumbre::piedra), afila = h(Gesto.AFILA, 4, Costumbre::tronco);
        de("pig", barro, h(Gesto.ESCARBA, 4, Costumbre::tierra), rasca); de("cow mooshroom", rasca, lame); de("sheep", rasca, lame, nieve); de("chicken", polvo, h(Gesto.PICOTEA, 5, Costumbre::tierra)); de("horse donkey mule", polvo, rueda, h(Gesto.ESCARBA, 3, Costumbre::fria), rasca); de("llama trader_llama camel", polvo, lame, rasca); de("goat", h(Gesto.LAME, 6, Costumbre::piedra), rasca); de("rabbit", escarba, polvo); de("wolf", rueda, nieve, escarba); de("fox", nieve, escarba, rueda); de("cat ocelot", afila, polvo); de("panda", rueda, rasca); de("polar_bear", nieve, h(Gesto.ESCARBA, 3, Costumbre::fria)); de("turtle", h(Gesto.BANO, 3, Costumbre::polvo)); de("parrot", h(Gesto.PICOTEA, 2, Costumbre::pasto)); de("frog", barro); de("sniffer", rasca, rueda);
    }
    public static boolean tiene(EntityType<?> t) { return SON.containsKey(BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath()); }

    private final Animal a; private final List<Habito> suyos; private int ganas, queda, espera; private Habito va; private BlockPos donde; private Vec3 pie;
    public Costumbre(Animal a) { this.a = a; suyos = SON.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(a.getType()).getPath(), List.of()); ganas = a.getRandom().nextInt(200); setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }
    private boolean libre() { return a.isAlive() && a.hurtTime == 0 && a.getTarget() == null && !a.isInLove() && !a.isLeashed() && !a.isPassenger() && !a.isVehicle() && !a.isInWater() && !a.isOnFire() && !(a instanceof TamableAnimal t && t.isInSittingPose()) && !a.isSleeping() && !(a instanceof TamableAnimal t && t.isTame() && t.getOwner() != null && t.distanceToSqr(t.getOwner()) > 64); }

    /** Se pregunta cada tanto, no en cada paso. Las ganas suben solas hasta que alcanza la suerte. */
    @Override public boolean canUse() { if (suyos.isEmpty() || --espera > 0) return false; espera = 40 + a.getRandom().nextInt(40); ganas += 4 + a.getRandom().nextInt(9); if (!libre() || !a.onGround() || a.getRandom().nextInt(1000) > ganas) return false; return busca(); }
    /** Busca donde, cerca. Cuenta lo que le tira a la especie, el calor y la lluvia. */
    public boolean busca() {
        ServerLevel l = (ServerLevel) a.level(); float calor = l.getBiome(a.blockPosition()).value().getBaseTemperature(); boolean llueve = l.isRainingAt(a.blockPosition().above()); BlockPos b = a.blockPosition(); BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); double mejor = 0; va = null;
        // Mira todo lo de alrededor: el suelo, y a la altura del cuerpo lo que sirve para rascarse o lamer.
        for (int i = 0; i < 15 * 15 * 3; i++) {
            p.set(b.getX() + i % 15 - 7, b.getY() - 1 + i / 225, b.getZ() + i / 15 % 15 - 7); BlockState s = l.getBlockState(p); if (s.isAir()) continue;
            for (Habito h : suyos) { if (!h.donde.test(s)) continue; double lejos = Math.sqrt(p.distSqr(b)); double v = h.tira * (.4 + 1.6 * a.getRandom().nextDouble()) / (1 + lejos * .12); if (h.g == Gesto.REVUELCA && barro(s)) v *= .5 + calor; if (h.g == Gesto.BANO) { if (llueve) continue; v *= .6 + calor * .5; } if (v <= mejor) continue; Vec3 q = pie(l, p, h); if (q == null) continue; mejor = v; va = h; donde = p.immutable(); pie = q; }
        } if (va == null) ganas /= 2; return va != null;
    }
    private Vec3 pie(ServerLevel l, BlockPos p, Habito h) {
        if (!h.alLado) return libre(l, p.above()) ? new Vec3(p.getX() + .5, p.getY() + 1, p.getZ() + .5) : null; for (Direction d : Direction.Plane.HORIZONTAL) { BlockPos q = p.relative(d); if (libre(l, q) && l.getBlockState(q.below()).isFaceSturdy(l, q.below(), Direction.UP)) { double k = .5 + Math.min(.5, a.getBbWidth() * .5) * .75; return new Vec3(p.getX() + .5 + d.getStepX() * (k + .25), q.getY(), p.getZ() + .5 + d.getStepZ() * (k + .25)); } } return null;
    }
    private static boolean libre(ServerLevel l, BlockPos p) { return l.getBlockState(p).getCollisionShape(l, p).isEmpty() && l.getFluidState(p).isEmpty() && l.getBlockState(p.above()).getCollisionShape(l, p.above()).isEmpty(); }
    @Override public void start() { queda = -200; a.getNavigation().moveTo(pie.x, pie.y, pie.z, 1); }
    @Override public boolean canContinueToUse() { return va != null && libre() && (queda < 0 || queda > 0) && va.donde.test(a.level().getBlockState(donde)); }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void tick() {
        // El juego puede llamar una vez mas despues de terminar.
        if (va == null || queda == 0) return; if (queda < 0) { double d = a.position().multiply(1, 0, 1).distanceTo(pie.multiply(1, 0, 1)); if (d < .7 + a.getBbWidth() * .45) { a.getNavigation().stop(); queda = 60 + a.getRandom().nextInt(50); if (va.alLado) mira(); CompoundTag t = new CompoundTag(); t.putInt("i", a.getId()); t.putByte("g", (byte) va.g.ordinal()); t.putLong("b", donde.asLong()); t.putShort("t", (short) queda); Hilo.aTodos(a, "costumbre", t); } else { if (++queda == 0) queda = 0; if (queda % 20 == 0 && a.getNavigation().isDone()) a.getNavigation().moveTo(pie.x, pie.y, pie.z, 1); } return; }
        queda--; a.getNavigation().stop(); quieto(); if (va.alLado) mira(); else if (va.g == Gesto.ESCARBA || va.g == Gesto.PICOTEA) a.getLookControl().setLookAt(donde.getX() + .5, donde.getY() + .8, donde.getZ() + .5); if (queda % (va.g == Gesto.REVUELCA ? 14 : 9) == 0) { BlockState s = a.level().getBlockState(donde); SoundType q = s.getSoundType(); a.level().playSound(null, donde, q.getHitSound(), SoundSource.NEUTRAL, .28F, .8F + .3F * a.getRandom().nextFloat()); }
        if (queda == 0) ganas = 0;
    }
    /** Los que piensan de otra manera, como la cabra, guardan aparte a donde iban. */ private void quieto() { var m = net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET; if (a.getBrain().hasMemoryValue(m)) a.getBrain().eraseMemory(m); }
    /** De costado al tronco para rascarse; de frente para lamer o afilar. */
    private void mira() { double x = donde.getX() + .5 - a.getX(), z = donde.getZ() + .5 - a.getZ(); float g = (float) (Math.atan2(z, x) * 180 / Math.PI) - 90 + (va.g == Gesto.RASCA ? 90 : 0); a.setYRot(g); a.yBodyRot = g; a.yHeadRot = g; if (va.g != Gesto.RASCA) a.getLookControl().setLookAt(donde.getX() + .5, donde.getY() + .5, donde.getZ() + .5); }
    @Override public void stop() { if (va != null && queda > 0) { CompoundTag t = new CompoundTag(); t.putInt("i", a.getId()); t.putByte("g", (byte) -1); Hilo.aTodos(a, "costumbre", t); } va = null; queda = 0; a.getNavigation().stop(); }
    /** Para las pruebas. */ public Gesto haciendo() { return va == null || queda <= 0 ? null : va.g; } public void apura() { ganas = 100000; espera = 0; }
}
