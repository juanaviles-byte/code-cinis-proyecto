package com.codecinis.humo;

import static com.codecinis.humo.BookKeepingChecks.check;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.magic.CandleLights;
import com.codecinis.magic.SparkEntity;
import com.codecinis.net.BookNetwork;
import com.codecinis.net.BookNetwork.Act;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Chispa, Candil, la Brasa y arrancar una página. El jugador mira hacia arriba, donde no hay nada de otras pruebas. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class MagicChecks {
    private static final int CHISPA = 0;
    private static final int CANDIL = 1;
    private static final int ALIENTO = 2;

    @GameTest(template = "vacio")
    public static void empiezaConTresPaginasYTresPares(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            CodeCinisPlayerData data = test.data();
            check(test.book().hasPage(CHISPA) && test.book().hasPage(CANDIL) && test.book().hasPage(ALIENTO) && test.book().pageCount() == 3,
                    "Páginas iniciales");
            check(data.bookmark(0, false) == CHISPA && data.bookmark(0, true) == CANDIL
                    && data.bookmark(1, false) == CANDIL && data.bookmark(1, true) == CHISPA
                    && data.bookmark(2, false) == ALIENTO && data.bookmark(2, true) == CHISPA, "Pares iniciales");
            BookNetwork.handle(test.player, Act.OPEN_PAIR, 1);
            check(data.openPair() == 1, "No cambió de par");
            BookNetwork.handle(test.player, Act.OPEN_PAIR, 4);
            BookNetwork.handle(test.player, Act.OPEN_PAIR, -7);
            check(data.openPair() == 1, "Aceptó un par vacío o que no existe");
            data.setBookmark(0, false, CANDIL);
            test.rejoin();
            check(test.data().bookmark(0, false) == CANDIL && test.data().openPair() == 1, "Volvió a poner los pares iniciales");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void chispaVuelaDoceBloques(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, CHISPA);
            cast(test);
            SparkEntity spark = sparks(test).get(0);
            double from = spark.getY();
            double top = from;
            int ticks = 0;
            while (!spark.isRemoved() && ticks < 200) {
                spark.tick();
                top = Math.max(top, spark.getY());
                ticks++;
            }
            // Desde la 17 va a un bloque y medio por tick, para que se alcance a ver volar, y no se frena: doce bloques justos, en ocho ticks.
            check(top - from >= 11.9 && top - from <= 12.1, "Voló " + (top - from) + " bloques");
            check(ticks == 8, "Debía cruzar su alcance en 8 ticks y tardó " + ticks);
            check(test.data().ember() == 95, "Debía gastar 5 y quedan " + test.data().ember());
        }
        helper.succeed();
    }

    /** Por rápida que vaya, no alcanza nada que esté más allá de su alcance: ni la normal (12) ni la débil (6). */
    @GameTest(template = "vacio")
    public static void chispaNoPasaDeSuAlcance(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, CHISPA);
            Mob pig = target(test, EntityType.PIG);
            // La línea sale 1,52 bloques sobre los pies y al animal lo toca 0,3 antes de su cuerpo: a 14,2 queda a 12,4.
            pig.setPos(test.spot.add(0, 14.2, 0));
            cast(test);
            fly(test);
            check(pig.getHealth() == 10, "Chispa alcanzó algo a más de doce bloques: quedó con " + pig.getHealth());
            // A 13 queda a 11,2: dentro del alcance, llega.
            pig.setPos(test.spot.add(0, 13, 0));
            cast(test);
            fly(test);
            check(pig.getHealth() == 6, "Dentro de los doce bloques debía acertar: quedó con " + pig.getHealth());
            // Sin Brasa y sin pelea sale débil y llega a seis: a 8,2 queda a 6,4 y no lo alcanza.
            pig.setHealth(10);
            pig.setPos(test.spot.add(0, 8.2, 0));
            test.data().setEmber(0, test.level.getGameTime());
            cast(test);
            fly(test);
            check(pig.getHealth() == 10, "La Chispa débil alcanzó algo a más de seis bloques: quedó con " + pig.getHealth());
            pig.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void chispaEnciendeFogatasYVelasYNadaMas(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, CHISPA);
            BlockPos target = above(test, 6);
            for (Block block : List.of(Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE, Blocks.RED_CANDLE, Blocks.CANDLE_CAKE)) {
                BlockState off = block.defaultBlockState().setValue(BlockStateProperties.LIT, false);
                test.level.setBlockAndUpdate(target, off);
                cast(test);
                fly(test);
                check(test.level.getBlockState(target).getValue(BlockStateProperties.LIT), "No encendió " + block);
            }
            for (Block block : List.of(Blocks.TNT, Blocks.OAK_PLANKS, Blocks.WHITE_WOOL, Blocks.HAY_BLOCK, Blocks.NETHERRACK, Blocks.COBWEB)) {
                test.level.setBlockAndUpdate(target, block.defaultBlockState());
                cast(test);
                fly(test);
                check(test.level.getBlockState(target).is(block), "Cambió " + block);
                for (BlockPos near : BlockPos.betweenClosed(target.offset(-1, -1, -1), target.offset(1, 1, 1))) {
                    check(near.equals(target) || test.level.getBlockState(near).isAir(), "Dejó algo junto a " + block);
                }
            }
            test.level.removeBlock(target, false);
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void chispaConCandilEnfrenteSeRepiteMasDebil(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            look(test, -90);
            Pig pig = new Pig(EntityType.PIG, test.level);
            pig.setNoAi(true);
            pig.setNoGravity(true);
            pig.setPos(test.spot.add(0, 6, 0));
            test.level.addFreshEntity(pig);
            for (int page : new int[] {CodeCinisPlayerData.NO_PAGE, CANDIL}) {
                test.data().setBookmark(0, false, CHISPA);
                test.data().setBookmark(0, true, page);
                pig.setHealth(10);
                pig.invulnerableTime = 0;
                pig.setPos(test.spot.add(0, 6, 0));
                pig.setDeltaMovement(Vec3.ZERO);
                cast(test);
                List<SparkEntity> sparks = sparks(test);
                check(sparks.size() == (page == CANDIL ? 2 : 1), "Salieron " + sparks.size());
                for (int tick = 0; tick < 40; tick++) {
                    sparks.stream().filter(spark -> !spark.isRemoved()).forEach(SparkEntity::tick);
                    pig.tick();
                    pig.setPos(test.spot.add(0, 6, 0));
                }
                float expected = page == CANDIL ? 5 : 6;
                check(pig.getHealth() == expected, "Quedó con " + pig.getHealth() + " de vida y debía quedar con " + expected);
                check(!pig.isOnFire(), "Quemó al animal");
            }
            pig.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void candilLlegaMasLejosConChispaEnfrente(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            BlockPos roof = above(test, 13);
            test.level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
            alone(test, CANDIL);
            cast(test);
            check(lights(test) == 1 && !isLight(test, roof.below()), "Solo debía llegar a unos 8 bloques");
            test.data().setBookmark(0, true, CHISPA);
            cast(test);
            check(isLight(test, roof.below()) && test.level.getBlockState(roof).is(Blocks.STONE), "No llegó al techo");
            check(test.level.getBlockState(roof.below()).getLightEmission(test.level, roof.below()) == 14, "No ilumina");
            check(test.data().ember() == 80, "Debía gastar 20 y quedan " + test.data().ember());
            cast(test);
            check(test.data().ember() == 80 && lights(test) == 2, "Sin lugar para la luz no debe gastar");
            // Donde ya hay una luz responde con un destello: no enciende otra, no cuenta como uso y no gasta.
            check(CandleLights.count(test.player) == 2 && test.book().uses(CANDIL) == 2,
                    "El destello no debe contar como luz ni como uso: luces " + CandleLights.count(test.player) + ", usos " + test.book().uses(CANDIL));
            test.level.removeBlock(roof, false);
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void lasLucesSonTresYSeApaganSolas(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, CANDIL);
            for (int i = 0; i < 4; i++) {
                look(test, -90 + i * 25);
                cast(test);
                check(lights(test) == Math.min(3, i + 1) && CandleLights.count(test.player) == lights(test), "Luces: " + lights(test));
            }
            check(!isLight(test, BlockPos.containing(test.player.getEyePosition().add(0, 8, 0))), "Debía apagarse la más antigua");
            long now = test.level.getGameTime();
            CandleLights.expire(test.player, now + CandleLights.LIFETIME - 1);
            check(lights(test) == 3, "Se apagaron antes de los tres minutos");
            CandleLights.expire(test.player, now + CandleLights.LIFETIME);
            check(lights(test) == 0 && CandleLights.count(test.player) == 0, "No se apagaron a los tres minutos");

            look(test, -90);
            cast(test);
            BlockPos pos = BlockPos.containing(test.player.getEyePosition().add(0, 8, 0));
            check(test.level.getBlockTicks().hasScheduledTick(pos, CodeCinis.CANDLE_LIGHT.get()), "Falta el seguro por si el juego se cierra de golpe");
            tickLight(test, pos); // como si fuera el aviso de una luz anterior en este mismo lugar
            check(isLight(test, pos), "El aviso de una luz anterior apagó la nueva antes de tiempo");
            CandleLights.expire(test.player, now + CandleLights.LIFETIME * 2);
            test.level.setBlockAndUpdate(pos, CodeCinis.CANDLE_LIGHT.get().defaultBlockState()); // quedó de un cierre brusco
            tickLight(test, pos);
            check(lights(test) == 0, "El seguro no la apaga");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void ningunaLuzQuedaAlSalir(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, CANDIL);
            cast(test);
            ServerLevel nether = test.level.getServer().getLevel(Level.NETHER);
            test.travel(nether);
            for (int y = 0; y < 12; y++) {
                nether.setBlockAndUpdate(test.player.blockPosition().above(y), Blocks.AIR.defaultBlockState());
            }
            look(test, -90);
            cast(test);
            BlockPos there = BlockPos.containing(test.player.getEyePosition().add(0, 8, 0));
            check(CandleLights.count(test.player) == 2, "No la dejó en la otra dimensión");
            check(nether.getBlockState(there).is(CodeCinis.CANDLE_LIGHT.get()), "La otra luz no está donde miraba");
            check(lights(test) == 1, "Cambiar de dimensión no debe apagar la otra luz");
            test.travel(test.level);
            test.rejoin();
            check(lights(test) == 0, "Quedó una luz al salir");
            check(!nether.getBlockState(there).is(CodeCinis.CANDLE_LIGHT.get()), "Quedó una luz en la otra dimensión");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void sinBrasaYSinPeleaSaleDebilYNoSumaDeuda(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, CANDIL);
            long now = test.level.getGameTime();
            test.data().setEmber(4, now);
            cast(test);
            BlockPos pos = BlockPos.containing(test.player.getEyePosition().add(0, 8, 0));
            check(lights(test) == 1 && isLight(test, pos), "Sin Brasa también deja una luz");
            check(test.level.getBlockState(pos).getValue(CandleLights.WEAK)
                    && test.level.getBlockState(pos).getLightEmission(test.level, pos) == 8, "La luz debía ser pequeña");
            check(test.data().ember() == 0 && test.data().debt() == 0, "Brasa " + test.data().ember() + ", Deuda " + test.data().debt());
            CandleLights.expire(test.player, now + com.codecinis.magic.Spells.WEAK_CANDLE_TICKS - 1);
            check(lights(test) == 1, "Se apagó antes de los 30 segundos");
            CandleLights.expire(test.player, now + com.codecinis.magic.Spells.WEAK_CANDLE_TICKS);
            check(lights(test) == 0, "No se apagó a los 30 segundos");

            alone(test, CHISPA);
            Mob pig = target(test, EntityType.PIG);
            test.data().setEmber(0, now);
            cast(test);
            fly(test);
            check(pig.getHealth() == 9, "Chispa débil debía quitar 1 de 10 y quedó con " + pig.getHealth());
            check(test.data().debt() == 0, "Fuera de una pelea no debe sumar Deuda");
            check(test.book().uses(CHISPA) == 0, "Un lanzamiento débil no cuenta como uso");
            pig.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void sinBrasaEnPeleaLaDeudaNaceSoloSiAlcanzaAUnEnemigo(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, CHISPA);
            long now = test.level.getGameTime();
            Mob zombie = target(test, EntityType.ZOMBIE);
            // Sin su armadura natural, para que las cuentas den justas.
            zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
            zombie.setHealth(20);
            com.codecinis.magic.Fights.touch(test.player);
            check(com.codecinis.magic.Fights.inFight(test.player), "Debía estar en una pelea");

            test.data().setEmber(0, now);
            cast(test);
            fly(test);
            check(zombie.getHealth() == 16, "Si alcanza a un enemigo sale entera: quedó con " + zombie.getHealth() + "; zombi a " + zombie.position().subtract(test.spot) + ", vivo " + zombie.isAlive() + ", chispas " + sparks(test).size() + ", en pelea " + com.codecinis.magic.Fights.inFight(test.player) + ", Brasa " + test.data().emberAt(test.level.getGameTime()) + ", Deuda " + test.data().debt() + ", cerca " + test.level.getEntities(test.player, new net.minecraft.world.phys.AABB(test.spot, test.spot).inflate(3, 8, 3)).stream().map(e -> EntityType.getKey(e.getType()).getPath() + "@" + e.position().subtract(test.spot)).toList());
            check(test.data().debt() == 5, "La diferencia debía pasar a Deuda: " + test.data().debt());

            // Si falla, no suma nada.
            zombie.setPos(test.spot.add(6, 6, 0));
            cast(test);
            fly(test);
            check(test.data().debt() == 5 && zombie.getHealth() == 16, "Fallar no debe sumar Deuda");

            // Un animal que no pelea no es un enemigo: pega débil y no suma.
            Mob pig = target(test, EntityType.PIG);
            cast(test);
            fly(test);
            check(pig.getHealth() == 9 && test.data().debt() == 5, "Contra quien no pelea, débil y sin Deuda: " + pig.getHealth());
            pig.discard();

            // Hasta 20 por pelea. Después, el libro se niega.
            for (int hit = 0; hit < 3; hit++) {
                zombie.setPos(test.spot.add(0, 6, 0));
                zombie.setDeltaMovement(Vec3.ZERO);
                cast(test);
                fly(test);
            }
            check(test.data().debt() == 20 && zombie.getHealth() == 4, "Deuda " + test.data().debt() + ", zombi " + zombie.getHealth());
            zombie.setPos(test.spot.add(0, 6, 0));
            cast(test);
            check(sparks(test).isEmpty() && test.data().debt() == 20, "Con 20 de Deuda en la pelea, el libro debía negarse");
            // El día es el de la memoria del mundo, el mismo con que la pelea anota.
            int day = com.codecinis.memoria.Memoria.dia(test.level.getServer());
            check(test.book().spellDebt(day) == 20, "La Deuda de hechizos de hoy debía ser 20: " + test.book().spellDebt(day));
            check(test.book().debtFrom(com.codecinis.core.DebtOrigin.HECHIZOS) == 20, "La Deuda debía recordar que nació de hechizos: " + test.book().debtFrom(com.codecinis.core.DebtOrigin.HECHIZOS));
            zombie.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void elDibujoDeUnConjuroCambiaConElUso(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, CHISPA);
            for (int i = 0; i < 3; i++) {
                test.data().setEmber(100, test.level.getGameTime());
                cast(test);
            }
            check(test.book().uses(CHISPA) == 3 && test.book().uses(CANDIL) == 0, "Usos de Chispa: " + test.book().uses(CHISPA));
            test.rejoin();
            check(test.book().uses(CHISPA) == 3, "Los usos debían guardarse");
            for (int i = 0; i < 300; i++) {
                test.book().addUse(CANDIL);
            }
            check(test.book().uses(CANDIL) == 255, "Los usos topan en 255");
            sparks(test).forEach(Entity::discard);
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void juntoAUnaFogataLaBrasaVuelveCincoVecesMasRapido(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            BlockPos fire = BlockPos.containing(test.spot).offset(2, 0, 0);
            BlockState before = test.level.getBlockState(fire);
            long now = test.level.getGameTime();
            for (BlockState state : List.of(Blocks.AIR.defaultBlockState(),
                    Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false), Blocks.CAMPFIRE.defaultBlockState())) {
                test.level.setBlockAndUpdate(fire, state);
                test.data().setEmber(0, now);
                for (int second = 0; second < 6; second++) {
                    test.player.tickCount = 20;
                    MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, test.player));
                }
                boolean lit = state.is(Blocks.CAMPFIRE) && state.getValue(BlockStateProperties.LIT);
                // Aquí el reloj del mundo no corre: solo cuenta lo que da el fuego, cuatro segundos de más por cada uno. Son 480 tics, a 60 por punto.
                check(test.data().emberAt(now) == (lit ? 8 : 0), "Seis segundos junto a " + state + " sumaron " + test.data().emberAt(now));
            }
            test.level.setBlockAndUpdate(fire, before);
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void arrancarYRestaurar(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            BookNetwork.handle(test.player, Act.TEAR, CHISPA);
            check(test.book().isTorn(CHISPA) && sparks(test).size() == 1, "Debía romperse y lanzar el conjuro una vez");
            check(test.data().ember() == 100, "Arrancar no gasta Brasa");
            fly(test);
            BookNetwork.handle(test.player, Act.TEAR, CHISPA);
            cast(test);
            check(sparks(test).isEmpty(), "Una página rota no se lanza ni se arranca otra vez");

            test.data().setOpenPair(1);
            look(test, -90);
            cast(test);
            check(isLight(test, BlockPos.containing(test.player.getEyePosition().add(0, 8, 0))), "Una página rota no presta su margen");

            BookNetwork.handle(test.player, Act.RESTORE, CHISPA);
            test.player.getInventory().setItem(5, new ItemStack(Items.CHARCOAL, 2));
            BookNetwork.handle(test.player, Act.RESTORE, CHISPA);
            check(test.book().isTorn(CHISPA) && test.player.getInventory().countItem(Items.CHARCOAL) == 2, "Restauró sin tinta o gastó el carbón");
            test.player.getInventory().setItem(6, new ItemStack(Items.INK_SAC, 2));
            BookNetwork.handle(test.player, Act.RESTORE, CHISPA);
            check(!test.book().isTorn(CHISPA) && test.player.getInventory().countItem(Items.CHARCOAL) == 1
                    && test.player.getInventory().countItem(Items.INK_SAC) == 1, "No restauró o no gastó uno de cada uno");
            BookNetwork.handle(test.player, Act.RESTORE, CHISPA);
            check(test.player.getInventory().countItem(Items.CHARCOAL) == 1, "Restaurar una página sana gastó materiales");

            BookNetwork.handle(test.player, Act.TEAR, 700);
            BookNetwork.handle(test.player, Act.TEAR, -1);
            BookNetwork.handle(test.player, Act.TEAR, 5000);
            check(test.book().pageCount() == 3, "Una petición sin sentido cambió el libro");
            test.takeBook();
            BookNetwork.handle(test.player, Act.TEAR, CANDIL);
            check(!test.book().isTorn(CANDIL), "Sin el libro no se arranca nada");
            test.rejoin();
            BookNetwork.handle(test.player, Act.TEAR, CANDIL);
            test.rejoin();
            check(test.book().isTorn(CANDIL), "La página rota no se guardó");
        }
        helper.succeed();
    }

    /**
     * Los números del equilibrio, contra criaturas de verdad: así la simulación y el juego dicen lo mismo. Un zombi
     * (20 de vida y 2 de armadura) cae con seis aciertos; un esqueleto (20 y nada), con cinco; arrancada, pega el doble.
     */
    @GameTest(template = "vacio")
    public static void chispaMataAUnZombiConSeisAciertos(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, CHISPA);
            check(hitsToKill(test, EntityType.ZOMBIE) == 6, "Un zombi debía caer con seis aciertos");
            check(hitsToKill(test, EntityType.SKELETON) == 5, "Un esqueleto debía caer con cinco aciertos");
            check(hitsToKill(test, EntityType.SPIDER) == 4, "Una araña debía caer con cuatro aciertos");

            // Dos aciertos casi juntos cuentan los dos: la brasa no espera el medio segundo de gracia.
            Mob pig = target(test, EntityType.PIG);
            cast(test);
            cast(test);
            fly(test);
            check(pig.getHealth() == 2, "Dos Chispas seguidas debían quitar 8 de 10 y quedó con " + pig.getHealth());
            pig.discard();

            pig = target(test, EntityType.PIG);
            BookNetwork.handle(test.player, Act.TEAR, CHISPA);
            fly(test);
            check(pig.getHealth() == 2, "Arrancada debía quitar 8 de 10 y quedó con " + pig.getHealth());
            pig.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void entreDosConjurosPasaMedioSegundo(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, CHISPA);
            long now = test.level.getGameTime();
            check(test.data().readyToCast(now, 10), "El primero debía salir");
            check(!test.data().readyToCast(now + 9, 10), "A los nueve ticks no debía salir otro");
            check(test.data().readyToCast(now + 10, 10), "A los diez sí");
        }
        helper.succeed();
    }

    private static <T extends Mob> T target(TestPlayer test, EntityType<T> type) {
        T mob = type.create(test.level);
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.setPos(test.spot.add(0, 6, 0));
        test.level.addFreshEntity(mob);
        return mob;
    }

    private static int hitsToKill(TestPlayer test, EntityType<? extends Mob> type) {
        Mob mob = target(test, type);
        int hits = 0;
        while (mob.isAlive() && hits < 30) {
            cast(test);
            fly(test);
            mob.setPos(test.spot.add(0, 6, 0));
            mob.setDeltaMovement(Vec3.ZERO);
            hits++;
        }
        mob.discard();
        return hits;
    }

    @GameTest(template = "vacio")
    public static void arrancarCandilSinLugarNoRompeLaPagina(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            BlockPos roof = above(test, 13);
            test.level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
            look(test, -90);
            BookNetwork.handle(test.player, Act.TEAR, CANDIL);
            check(test.book().isTorn(CANDIL) && isLight(test, roof.below()), "Debía llegar al techo y romperse");
            test.book().setTorn(CANDIL, false);
            BookNetwork.handle(test.player, Act.TEAR, CANDIL);
            check(!test.book().isTorn(CANDIL) && lights(test) == 1, "El lugar está ocupado: se perdió la página sin lanzar nada");
            test.level.removeBlock(roof, false);
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void laListaCortaDeL2(GameTestHelper helper) {
        TagKey<Block> blocks = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("codecinis", "usar_con_libro_activo"));
        for (Block block : List.of(Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.ENDER_CHEST, Blocks.OAK_DOOR, Blocks.OAK_FENCE_GATE,
                Blocks.RED_BED, Blocks.STONE_BUTTON, Blocks.OAK_BUTTON, Blocks.LEVER, Blocks.CRAFTING_TABLE)) {
            check(block.defaultBlockState().is(blocks), block + " debía estar en la lista");
        }
        check(!Blocks.STONE.defaultBlockState().is(blocks) && !Blocks.FURNACE.defaultBlockState().is(blocks), "La lista tiene algo de más");
        TagKey<EntityType<?>> entities = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("codecinis", "usar_con_libro_activo"));
        check(EntityType.VILLAGER.is(entities) && EntityType.WANDERING_TRADER.is(entities) && !EntityType.COW.is(entities), "Aldeanos");
        helper.succeed();
    }

    /** Solo esa página en el par abierto, sin nada enfrente, y mirando hacia arriba. */
    private static void alone(TestPlayer test, int page) {
        test.data().setBookmark(0, false, page);
        test.data().setBookmark(0, true, CodeCinisPlayerData.NO_PAGE);
        look(test, -90);
    }

    private static void look(TestPlayer test, float pitch) {
        test.player.setXRot(pitch);
        test.player.setYRot(0);
    }

    /** Como si hubiera pasado el tiempo mínimo desde el conjuro anterior. */
    private static void cast(TestPlayer test) {
        test.data().readyToCast(test.level.getGameTime() - 100, 0);
        BookNetwork.handle(test.player, Act.CAST, 0);
    }

    private static List<SparkEntity> sparks(TestPlayer test) {
        List<SparkEntity> found = new ArrayList<>();
        for (Entity entity : test.level.getAllEntities()) {
            if (entity instanceof SparkEntity spark && spark.getOwner() == test.player && !spark.isRemoved()) {
                found.add(spark);
            }
        }
        return found;
    }

    private static void fly(TestPlayer test) {
        for (int tick = 0; tick < 40; tick++) {
            sparks(test).forEach(SparkEntity::tick);
        }
    }

    private static BlockPos above(TestPlayer test, int blocks) {
        return BlockPos.containing(test.spot).above(blocks);
    }

    private static boolean isLight(TestPlayer test, BlockPos pos) {
        return test.level.getBlockState(pos).is(CodeCinis.CANDLE_LIGHT.get());
    }

    private static void tickLight(TestPlayer test, BlockPos pos) {
        test.level.getBlockState(pos).tick(test.level, pos, RandomSource.create());
    }

    private static int lights(TestPlayer test) {
        int count = 0;
        BlockPos center = BlockPos.containing(test.spot);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -2, -18), center.offset(2, 18, 18))) {
            count += isLight(test, pos) ? 1 : 0;
        }
        return count;
    }
}
