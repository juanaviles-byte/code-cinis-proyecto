package com.codecinis.humo;

import static com.codecinis.humo.AyudaObjetos.*;

import com.codecinis.animales.*;
import com.codecinis.core.animales.Tierra;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.gametest.*;

/** El pelo de cada tierra: de donde es, que hereda, cuando muda, lo corrupto que entra y sale, y que sus costumbres no tocan nada. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class AnimalesHumo {
    private static <T extends Mob> T pone(GameTestHelper h, EntityType<T> t, int x, int z) { T a = h.spawn(t, new BlockPos(x, 2, z)); a.setPersistenceRequired(); return a; }
    private static void suelo(GameTestHelper h, Block b) { for (int x = 2; x <= 10; x++) for (int z = 2; z <= 10; z++) { h.setBlock(new BlockPos(x, 0, z), Blocks.STONE); h.setBlock(new BlockPos(x, 1, z), b); for (int y = 2; y < 5; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR); } }

    @GameTest(template = SALA, batch = "animales_a", timeoutTicks = 60) public static void naceConElPeloDeSuTierra(GameTestHelper h) {
        suelo(h, Blocks.GRASS_BLOCK); Cow v = pone(h, EntityType.COW, 5, 5); Animales.revisa(h.getLevel(), v); net.minecraft.world.entity.monster.Zombie z = pone(h, EntityType.ZOMBIE, 7, 7); z.setNoAi(true); MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent(z));
        h.assertTrue(Animales.tiene(v) && Animales.origen(v) == Animales.tierra(h.getLevel(), v.blockPosition()), "no tomo la de su lugar"); h.assertTrue(Animales.es(z) && Animales.es(EntityType.VILLAGER) && !Animales.es(EntityType.PLAYER) && !Animales.es(EntityType.WITHER) && !Animales.es(EntityType.ENDER_DRAGON), "quien entra"); h.assertTrue(Animales.fuerza(EntityType.VILLAGER) == 0 && Animales.fuerza(EntityType.CREEPER) < 1 && Animales.fuerza(EntityType.COW) == 1, "cuanto manda");
        CompoundTag t = new CompoundTag(); v.saveWithoutId(t); Cow w = EntityType.COW.create(h.getLevel()); w.load(t); h.assertTrue(Animales.origen(w) == Animales.origen(v), "no se guarda con el"); v.discard(); z.discard(); h.succeed();
    }
    @GameTest(template = SALA, batch = "animales_b", timeoutTicks = 60) public static void laCriaHeredaDeUnoDeLosDos(GameTestHelper h) {
        suelo(h, Blocks.GRASS_BLOCK); Cow a = pone(h, EntityType.COW, 4, 4), b = pone(h, EntityType.COW, 7, 7); Tierra aqui = Animales.tierra(h.getLevel(), a.blockPosition()), A = aqui == Tierra.NIEVE ? Tierra.FIN : Tierra.NIEVE, B = aqui == Tierra.JUNGLA ? Tierra.ALMAS : Tierra.JUNGLA; Animales.pon(a, A, 0); Animales.pon(b, B, 0); int n = 0, j = 0, o = 0; for (int i = 0; i < 600; i++) { Cow c = EntityType.COW.create(h.getLevel()); MinecraftForge.EVENT_BUS.post(new BabyEntitySpawnEvent(a, b, c)); Tierra t = Animales.origen(c); if (t == A) n++; else if (t == B) j++; else o++; h.assertTrue(Animales.corrupto(c) == 0, "nacio corrupto"); }
        h.assertTrue(n > 200 && n < 340 && j > 200 && j < 340 && o > 25 && o < 110, "madre " + n + " padre " + j + " lugar " + o); a.discard(); b.discard(); h.succeed();
    }
    @GameTest(template = SALA, batch = "animales_c", timeoutTicks = 60) public static void mudaSiViveMuchoEnOtraParte(GameTestHelper h) {
        suelo(h, Blocks.GRASS_BLOCK); Cow v = pone(h, EntityType.COW, 5, 5); Tierra aqui = Animales.tierra(h.getLevel(), v.blockPosition()), de = aqui == Tierra.NIEVE ? Tierra.JUNGLA : Tierra.NIEVE; Animales.pon(v, de, 0); for (int i = 0; i < 400; i++) Animales.revisa(h.getLevel(), v); h.assertTrue(Animales.origen(v) == de, "mudo muy pronto"); int i = 400; while (i < 1400 && Animales.origen(v) == de) { Animales.revisa(h.getLevel(), v); i++; } h.assertTrue(Animales.origen(v) == aqui && i >= 500 && i <= 980, "mudo a las " + i); v.discard(); h.succeed();
    }
    @GameTest(template = SALA, batch = "animales_d", timeoutTicks = 60) public static void loCorruptoEntraYSale(GameTestHelper h) {
        suelo(h, Blocks.GRASS_BLOCK); ServerLevel l = h.getLevel(); Cow v = pone(h, EntityType.COW, 5, 5); Animales.pon(v, Tierra.PRADERA, 0); float vida = v.getHealth(); h.setBlock(new BlockPos(7, 2, 5), Blocks.CRYING_OBSIDIAN); Animales.alParar(null); for (int i = 0; i < 40; i++) Animales.revisa(l, v); h.assertTrue(Animales.grado(Animales.corrupto(v)) == 3, "subio a " + Animales.corrupto(v)); h.assertTrue(v.getHealth() == vida && v.getTarget() == null && v.getActiveEffects().isEmpty(), "le hizo algo mas que verse distinto");
        h.setBlock(new BlockPos(7, 2, 5), Blocks.AIR); Animales.alParar(null); for (int i = 0; i < 400; i++) Animales.revisa(l, v); h.assertTrue(Animales.corrupto(v) == 0, "no se le quito: " + Animales.corrupto(v)); v.discard(); h.succeed();
    }
    private static void costumbre(GameTestHelper h, EntityType<? extends Animal> t, Block suelo, Block aparte, Set<Costumbre.Gesto> puede) {
        suelo(h, suelo); if (aparte != null) for (int y = 2; y < 5; y++) h.setBlock(new BlockPos(6, y, 6), aparte); Map<BlockPos, BlockState> era = new HashMap<>(); for (int x = 3; x <= 9; x++) for (int z = 3; z <= 9; z++) for (int y = 1; y < 4; y++) { BlockPos b = h.absolutePos(new BlockPos(x, y, z)); era.put(b, h.getLevel().getBlockState(b)); } Animal a = pone(h, t, 4, 4); Costumbre c = (Costumbre) a.goalSelector.getAvailableGoals().stream().map(net.minecraft.world.entity.ai.goal.WrappedGoal::getGoal).filter(Costumbre.class::isInstance).findFirst().orElse(null); h.assertTrue(c != null, "no tiene costumbres"); boolean[] hizo = {false};
        h.onEachTick(() -> { if (!hizo[0] && c.haciendo() == null) c.apura(); if (c.haciendo() != null) { h.assertTrue(puede.contains(c.haciendo()), "hizo " + c.haciendo()); hizo[0] = true; } }); h.succeedWhen(() -> { h.assertTrue(hizo[0], "no se animo"); h.assertTrue(c.haciendo() == null, "todavia"); era.forEach((b, s) -> h.assertTrue(h.getLevel().getBlockState(b) == s || /* lo que cae o corre de la sala vecina no es del animal */ s.isAir() && (h.getLevel().getBlockState(b).getBlock() instanceof FallingBlock || !h.getLevel().getFluidState(b).isEmpty()), "cambio un bloque en " + b + ": " + s + " a " + h.getLevel().getBlockState(b))); a.discard(); });
    }
    @GameTest(template = SALA, batch = "animales_e", timeoutTicks = 900) public static void elCerdoSeRevuelcaEnElBarro(GameTestHelper h) { costumbre(h, EntityType.PIG, Blocks.MUD, null, Set.of(Costumbre.Gesto.REVUELCA, Costumbre.Gesto.ESCARBA)); }
    @GameTest(template = SALA, batch = "animales_f", timeoutTicks = 900) public static void laGallinaSeBanaEnPolvo(GameTestHelper h) { costumbre(h, EntityType.CHICKEN, Blocks.SAND, null, Set.of(Costumbre.Gesto.BANO, Costumbre.Gesto.PICOTEA)); }
    @GameTest(template = SALA, batch = "animales_g", timeoutTicks = 900) public static void laVacaSeRascaEnUnTronco(GameTestHelper h) { costumbre(h, EntityType.COW, Blocks.SMOOTH_STONE, Blocks.OAK_LOG, Set.of(Costumbre.Gesto.RASCA)); }
    /** Con miedo, con hambre de pelea o amarrado, no se pone a jugar. */
    @GameTest(template = SALA, batch = "animales_h", timeoutTicks = 60) public static void siLoApuranNoJuega(GameTestHelper h) { suelo(h, Blocks.MUD); Pig p = pone(h, EntityType.PIG, 5, 5); p.setOnGround(true); Costumbre c = new Costumbre(p); p.hurtTime = 5; c.apura(); h.assertTrue(!c.canUse(), "recien golpeado"); p.hurtTime = 0; p.setInLoveTime(100); c.apura(); h.assertTrue(!c.canUse(), "buscando pareja"); p.discard(); h.succeed(); }
}
