package com.codecinis.humo;

import static com.codecinis.humo.BookKeepingChecks.check;

import com.codecinis.CodeCinis;
import com.codecinis.alchemy.GrandAlchemist;
import com.codecinis.alchemy.Pressure;
import com.codecinis.alchemy.PressureFlaskItem;
import com.codecinis.story.Builds;
import com.codecinis.story.MissionFireBlock;
import com.codecinis.story.Missions;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** «El lobo y la maleza»: la clase, el matraz y el fuego controlado. Escritos sin poder correrlos: ver docs/noche/lobo.md. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class WildChecks {
    @GameTest(template = "vacio")
    public static void volverseGranAlquimistaDaElMatrazYConservaElPasado(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            check(!GrandAlchemist.is(test.player), "Empezó siendo Gran Alquimista");
            check(GrandAlchemist.become(test.player), "No pudo volverse Gran Alquimista");
            check(GrandAlchemist.is(test.player) && test.data().archetype() == 2, "No quedó con la clase 2");
            check(test.data().hasPillar(com.codecinis.core.Pillar.ALQUIMIA), "No quedó con el pilar de Alquimia");
            check(test.player.getInventory().contains(new ItemStack(CodeCinis.FLASK.get())), "No recibió el matraz");
            GrandAlchemist.become(test.player);
            check(test.player.getInventory().countItem(CodeCinis.FLASK.get()) == 1, "Recibió un segundo matraz");
            test.rejoin();
            check(GrandAlchemist.is(test.player), "Perdió la clase al volver a entrar");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void elEstallidoEnLaManoDueleYNoMataLaPrimeraVez(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            GrandAlchemist.become(test.player);
            test.player.setHealth(3);
            PressureFlaskItem.burst(test.level, test.player, true);
            check(test.player.isAlive() && test.player.getHealth() < 3, "El primer estallido debía doler sin matar");
            check(test.book().missionStep(Missions.FIRST) == 0, "El primer estallido no abrió la misión 1");
            check(!PressureFlaskItem.isFirstBurst(test.level, test.player), "La misión 1 podría empezar dos veces");
            float before = test.player.getHealth();
            test.player.invulnerableTime = 0;
            PressureFlaskItem.burst(test.level, test.player, false);
            check(test.player.getHealth() < before || !test.player.isAlive(), "El segundo estallido no dolió");
            check(Pressure.handDamage(20, false) == Pressure.HAND_DAMAGE, "Cambió el daño del estallido");
        }
        helper.succeed();
    }

    /** El fuego ocupa solo plantas, avanza hasta su alcance, no toca lo construido y se apaga solo. */
    @GameTest(template = "vacio", timeoutTicks = 400)
    public static void elFuegoDeMisionQuemaSoloPlantasYSeApagaSolo(GameTestHelper helper) {
        // Una fila de pasto sobre tierra, lejos de la plataforma de la prueba para que nada construido quede cerca.
        BlockPos start = helper.absolutePos(new BlockPos(1, 2, 1)).offset(0, 30, 40);
        // La prueba queda enterrada en terreno de verdad, y en la actualización 7 le tocó un lago de lava: se hace su propio hueco,
        // cerrado con piedra natural, que no cuenta como construcción.
        BlockPos low = start.offset(-2, -2, -2);
        BlockPos high = start.offset(13, 3, 2);
        for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
            boolean edge = pos.getX() == low.getX() || pos.getX() == high.getX() || pos.getY() == low.getY() || pos.getY() == high.getY()
                    || pos.getZ() == low.getZ() || pos.getZ() == high.getZ();
            helper.getLevel().setBlock(pos.immutable(), (edge ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        }
        for (int i = 0; i < 12; i++) {
            helper.getLevel().setBlockAndUpdate(start.offset(i, -1, 0), Blocks.DIRT.defaultBlockState());
            helper.getLevel().setBlockAndUpdate(start.offset(i, 0, 0), Blocks.GRASS.defaultBlockState());
        }
        check(!Builds.near(helper.getLevel(), start), "El lugar de la prueba cuenta como construido");
        check(MissionFireBlock.ignite(helper.getLevel(), start, 3) > 0, "El fuego no nació sobre el pasto");
        helper.runAfterDelay(300, () -> {
            int grass = 0;
            for (int i = 0; i < 12; i++) {
                // Lo que queda humeando es el mismo bloque, ya sin llama: dura hasta el anochecer, y eso está bien.
                net.minecraft.world.level.block.state.BlockState left = helper.getLevel().getBlockState(start.offset(i, 0, 0));
                check(!left.is(CodeCinis.MISSION_FIRE.get()) || MissionFireBlock.isSmolder(left), "El fuego no se apagó solo");
                check(helper.getLevel().getBlockState(start.offset(i, -1, 0)).is(Blocks.DIRT), "El fuego cambió el suelo");
                grass += helper.getLevel().getBlockState(start.offset(i, 0, 0)).is(Blocks.GRASS) ? 1 : 0;
            }
            StringBuilder hay = new StringBuilder();
            for (int i = 0; i < 12; i++) {
                hay.append(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(helper.getLevel().getBlockState(start.offset(i, 0, 0)).getBlock()).getPath()).append(' ');
            }
            check(grass >= 4 && grass <= 8, "El fuego debía quemar hasta su alcance y no más: quedaron " + grass + " de 12 | ahora hay: " + hay
                    + "| encima del primero: " + helper.getLevel().getBlockState(start.above()).getBlock() + " | hora " + helper.getLevel().getGameTime());
            for (int i = 0; i < 12; i++) {
                helper.getLevel().removeBlock(start.offset(i, 0, 0), false);
                helper.getLevel().removeBlock(start.offset(i, -1, 0), false);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "vacio")
    public static void elFuegoDeMisionNoNaceJuntoAUnaConstruccion(GameTestHelper helper) {
        BlockPos start = helper.absolutePos(new BlockPos(1, 2, 1)).offset(0, 30, -40);
        helper.getLevel().setBlockAndUpdate(start.below(), Blocks.DIRT.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(start, Blocks.GRASS.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(start.offset(4, 0, 0), Blocks.OAK_PLANKS.defaultBlockState());
        check(Builds.near(helper.getLevel(), start), "Unas tablas a cuatro bloques no contaron como construcción");
        check(MissionFireBlock.ignite(helper.getLevel(), start, 6) == 0, "El fuego nació junto a una construcción");
        check(helper.getLevel().getBlockState(start).is(Blocks.GRASS), "El pasto cambió");
        helper.getLevel().removeBlock(start.offset(4, 0, 0), false);
        helper.getLevel().removeBlock(start, false);
        helper.getLevel().removeBlock(start.below(), false);
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void elLoboDeLaHistoriaSaleCojeandoYRecuerdaAQuienLoQuemo(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            com.codecinis.beast.CinisWolf wolf = com.codecinis.beast.CinisWolf.spawnHurt(test.level, test.player);
            check(wolf.isAlive() && wolf.isLimping() && wolf.isVharok(), "El lobo debía salir vivo, cojeando y ser el de la historia");
            check(wolf.stance() == com.codecinis.beast.CinisWolf.Stance.FLEEING, "El lobo no huye");
            check(test.player.getUUID().equals(wolf.companion()), "El lobo no recuerda a quien lo quemó");
            check(!wolf.isNamed() && !wolf.isTame(), "El lobo no debe tener nombre a la vista ni dueño todavía");
            check(wolf.isHungry(), "El lobo debía salir con hambre");
            net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
            wolf.setStance(com.codecinis.beast.CinisWolf.Stance.WATCHER);
            wolf.reveal();
            wolf.addAdditionalSaveData(saved);
            com.codecinis.beast.CinisWolf loaded = new com.codecinis.beast.CinisWolf(CodeCinis.WOLF.get(), test.level);
            loaded.readAdditionalSaveData(saved);
            check(loaded.stance() == com.codecinis.beast.CinisWolf.Stance.WATCHER && loaded.isLimping() && loaded.isVharok()
                    && loaded.isNamed() && test.player.getUUID().equals(loaded.companion()), "El lobo no se guardó completo");
            check(saved.getAllKeys().stream().noneMatch(key -> saved.get(key) instanceof net.minecraft.nbt.StringTag
                    && !key.equals("id")), "El lobo guarda textos");
            wolf.discard();
        }
        helper.succeed();
    }

    private static com.codecinis.beast.WanderingBramble bramble(TestPlayer test) {
        com.codecinis.beast.WanderingBramble bramble = new com.codecinis.beast.WanderingBramble(CodeCinis.BRAMBLE.get(), test.level);
        bramble.moveTo(test.spot.x + 1, test.spot.y, test.spot.z, 0, 0);
        test.level.addFreshEntity(bramble);
        return bramble;
    }

    @GameTest(template = "vacio")
    public static void laZarzaAtrapaUnSegundoYMedio(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            com.codecinis.beast.WanderingBramble bramble = bramble(test);
            float before = test.player.getHealth();
            bramble.snare(test.level, test.player);
            net.minecraft.world.effect.MobEffectInstance slow = test.player.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
            check(slow != null && slow.getDuration() == 30 && slow.getAmplifier() >= 6, "No quedó atrapado un segundo y medio");
            check(test.player.getHealth() < before && test.player.isAlive(), "El latigazo debía doler sin matar");
            bramble.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void laZarzaSoloMuerePorFuegoYUnGolpeLeCortaUnaRaiz(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            com.codecinis.beast.WanderingBramble bramble = bramble(test);
            float health = bramble.getHealth();
            bramble.hurt(test.level.damageSources().playerAttack(test.player), 100);
            check(bramble.isAlive() && bramble.getHealth() == health, "Un golpe la dañó o la mató");
            check(bramble.roots() == com.codecinis.beast.WanderingBramble.ROOTS - 1, "El golpe no le cortó una raíz");
            bramble.hurt(test.level.damageSources().fall(), 100);
            check(bramble.getHealth() == health, "Le hizo daño algo que no es fuego");
            bramble.invulnerableTime = 0;
            bramble.hurt(test.level.damageSources().onFire(), 3);
            check(bramble.getHealth() == health - 6, "El fuego debía hacerle el doble de daño");
            bramble.push(5, 0, 5);
            check(bramble.getDeltaMovement().horizontalDistanceSqr() == 0, "Se la pudo empujar");
            bramble.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void ochoBayasEspinosasCercanALaZarza(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            com.codecinis.beast.WanderingBramble bramble = bramble(test);
            for (int i = 0; i < com.codecinis.beast.WanderingBramble.HEDGE - 1; i++) {
                bramble.hedgePlanted(test.player);
            }
            check(!bramble.isFenced(), "Quedó cercada antes de tiempo");
            bramble.hedgePlanted(test.player);
            check(bramble.isFenced() && bramble.isAlive(), "Con ocho bayas debía quedar cercada y viva");
            bramble.discard();
        }
        helper.succeed();
    }

    /** Un animal no miente: su gesto sale de lo que tiene cerca. */
    @GameTest(template = "vacio")
    public static void losAnimalesRespondenConElGestoQueCorresponde(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            net.minecraft.world.entity.animal.Wolf wolf = net.minecraft.world.entity.EntityType.WOLF.create(test.level);
            wolf.moveTo(test.spot.x + 2, test.spot.y, test.spot.z, 0, 0);
            test.level.addFreshEntity(wolf);
            java.util.Optional<com.codecinis.beast.GestureRules.Kind> first = com.codecinis.beast.Gestures.ask(test.player, wolf);
            check(first.isPresent() && first.get() == com.codecinis.beast.GestureRules.Kind.SE_VA, "Sin nada cerca debía irse: " + first);
            check(com.codecinis.beast.Gestures.ask(test.player, wolf).isEmpty(), "Respondió dos veces seguidas, sin descanso");
            net.minecraft.world.entity.monster.Zombie zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(test.level);
            zombie.setNoAi(true);
            zombie.moveTo(test.spot.x + 4, test.spot.y, test.spot.z, 0, 0);
            test.level.addFreshEntity(zombie);
            wolf.setHealth(2);
            forgetGestureRest(test);
            check(com.codecinis.beast.Gestures.ask(test.player, wolf).orElse(null) == com.codecinis.beast.GestureRules.Kind.GRUNE,
                    "Con un monstruo cerca debía gruñir, aunque esté herido");
            zombie.discard();
            forgetGestureRest(test);
            check(com.codecinis.beast.Gestures.ask(test.player, wolf).orElse(null) == com.codecinis.beast.GestureRules.Kind.QUIETO,
                    "Herido debía quedarse quieto");
            com.codecinis.beast.WanderingBramble bramble = bramble(test);
            forgetGestureRest(test);
            check(com.codecinis.beast.Gestures.ask(test.player, wolf).orElse(null) == com.codecinis.beast.GestureRules.Kind.RODEA,
                    "Con una Zarza cerca debía dar un rodeo");
            net.minecraft.world.entity.monster.Zombie other = net.minecraft.world.entity.EntityType.ZOMBIE.create(test.level);
            forgetGestureRest(test);
            check(com.codecinis.beast.Gestures.ask(test.player, other).isEmpty(), "Un monstruo no hace gestos");
            bramble.discard();
            wolf.discard();
        }
        helper.succeed();
    }

    private static void forgetGestureRest(TestPlayer test) {
        com.codecinis.beast.Gestures.forgetRest(test.player);
    }

    /**
     * Alrededor del jugador, de arriba abajo del mundo. El lobo nace en la superficie, y el servidor de pruebas tiene
     * terreno de verdad: la plataforma queda enterrada, a más de cien bloques del suelo donde el lobo aparece.
     */
    private static net.minecraft.world.phys.AABB column(TestPlayer test, double around) {
        net.minecraft.world.phys.AABB box = test.player.getBoundingBox().inflate(around);
        return new net.minecraft.world.phys.AABB(box.minX, test.level.getMinBuildHeight(), box.minZ, box.maxX, test.level.getMaxBuildHeight(), box.maxZ);
    }

    /** El primer estallido, el lobo que sale del humo y su misión hasta ver al lobo echado. */
    private static com.codecinis.beast.CinisWolf startFirst(TestPlayer test) {
        GrandAlchemist.become(test.player);
        // Los lobos que dejaron otras pruebas, que usan el mismo jugador, no cuentan para esta.
        for (com.codecinis.beast.CinisWolf old : test.level.getEntitiesOfClass(com.codecinis.beast.CinisWolf.class, column(test, 64))) {
            old.discard();
        }
        // El lobo nace a seis bloques. El servidor de pruebas solo tiene cargado el trozo de la plataforma: sin esto el lobo
        // queda en un trozo que todavía no cuenta y no se le encuentra. En el juego, alrededor del jugador siempre está cargado.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                test.level.getChunk((test.player.getBlockX() >> 4) + dx, (test.player.getBlockZ() >> 4) + dz);
            }
        }
        // El servidor termina de dar por cargado cada trozo con una tarea aparte: se le deja hacerlas.
        for (int i = 0; i < 2000 && test.level.getChunkSource().pollTask(); i++) {
            // nada: cada vuelta hace una tarea pendiente
        }
        PressureFlaskItem.burst(test.level, test.player, true);
        check(test.book().missionStep(Missions.FIRST) == 0, "El primer estallido no abrió la misión 1");
        java.util.List<com.codecinis.beast.CinisWolf> wolves = test.level.getEntitiesOfClass(com.codecinis.beast.CinisWolf.class,
                column(test, 16), wolf -> test.player.getUUID().equals(wolf.companion()));
        check(wolves.size() == 1 && wolves.get(0).isVharok() && wolves.get(0).isLimping(), "Del humo debía salir un solo lobo, cojeando: hay "
                + wolves.size() + " cerca y " + test.level.getEntitiesOfClass(com.codecinis.beast.CinisWolf.class,
                        test.player.getBoundingBox().inflate(80)).stream().map(wolf -> wolf.blockPosition().toShortString() + " historia=" + wolf.isVharok()
                                + " cojea=" + wolf.isLimping() + " suyo=" + test.player.getUUID().equals(wolf.companion())).toList()
                + "; el jugador está en " + test.player.blockPosition().toShortString());
        com.codecinis.beast.CinisWolf wolf = wolves.get(0);
        Missions.onTrailMark(test.player, 3);
        Missions.onTrailMark(test.player, 1);
        check(test.book().missionStep(Missions.FIRST) == 3, "El rastro retrocedió o no avanzó");
        Missions.onWolfSeen(wolf, test.player);
        check(test.book().missionStep(Missions.FIRST) == 4 && wolf.isNamed(), "Al ver al lobo el libro debía escribir su nombre");
        check(!Missions.followsTrail(test.player), "Las marcas del rastro debían dejar de esperar");
        return wolf;
    }

    @GameTest(template = "vacio")
    public static void misionUnoQuedarse(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            com.codecinis.beast.CinisWolf wolf = startFirst(test);
            // En el servidor de pruebas el estallido no prende nada: el bloque de la propia prueba cuenta como algo construido
            // cerca. Este caso es el del campo, donde algo queda humeando: se le quita la marca de «no quedó nada que apagar».
            test.book().setMission(Missions.FIRST, test.book().missionStep(Missions.FIRST),
                    test.book().missionProgress(Missions.FIRST) & ~com.codecinis.story.MissionRules.NOTHING_SMOKED);
            Missions.onLeftWolf(wolf, test.player);
            check(test.book().missionOutcome(Missions.FIRST) == 0, "Irse sin hacer nada, con algo humeando, no debe cerrar la misión");
            Missions.onWolfAte(wolf, test.player);
            check(test.book().missionOutcome(Missions.FIRST) == 1 && test.book().missionStep(Missions.FIRST) == -1, "No cerró con «quedarse»");
            check(wolf.stance() == com.codecinis.beast.CinisWolf.Stance.COMPANION && !wolf.isLimping(), "El lobo debía quedar acompañando");
            Missions.onWolfAte(wolf, test.player);
            check(test.book().missionOutcome(Missions.FIRST) == 1, "Una misión cerrada cambió de desenlace");
            wolf.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void misionUnoAlejarse(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            com.codecinis.beast.CinisWolf wolf = startFirst(test);
            Missions.onSmolderOut(test.player);
            Missions.onLeftWolf(wolf, test.player);
            check(test.book().missionOutcome(Missions.FIRST) == 2, "No cerró con «alejarse»");
            check(wolf.stance() == com.codecinis.beast.CinisWolf.Stance.GONE && !wolf.isLimping(), "El lobo debía irse a sanar lejos");
            wolf.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void misionUnoRecoger(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            com.codecinis.beast.CinisWolf wolf = startFirst(test);
            Missions.onAshCollected(test.player);
            Missions.onLeftWolf(wolf, test.player);
            check(test.book().missionOutcome(Missions.FIRST) == 3, "No cerró con «recoger»");
            check(wolf.stance() == com.codecinis.beast.CinisWolf.Stance.WATCHER && wolf.isLimping(), "El lobo debía cojear para siempre y observar de lejos");
            wolf.discard();
        }
        helper.succeed();
    }

    /** La misión 2 con esa Zarza, ya empezada y con el jugador en el centro. */
    private static com.codecinis.beast.WanderingBramble startSecond(TestPlayer test) {
        com.codecinis.beast.WanderingBramble bramble = bramble(test);
        check(Missions.startSecond(test.player, bramble, null) && test.book().missionStep(Missions.SECOND) == 0, "No empezó la misión 2");
        check(!Missions.startSecond(test.player, bramble, null) || test.book().missionStep(Missions.SECOND) == 0, "La misión 2 empezó dos veces");
        Missions.onBrambleNear(bramble, test.player, 2);
        Missions.onBrambleNear(bramble, test.player, 1);
        check(test.book().missionStep(Missions.SECOND) == 2, "El rastro de la misión 2 retrocedió o no avanzó");
        return bramble;
    }

    @GameTest(template = "vacio")
    public static void misionDosQuemar(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            com.codecinis.beast.WanderingBramble bramble = startSecond(test);
            bramble.hurt(test.level.damageSources().onFire(), 100);
            check(!bramble.isAlive(), "El fuego debía matarla");
            check(test.book().missionOutcome(Missions.SECOND) == 1 && test.book().missionStep(Missions.SECOND) == -1, "No cerró con «quemar»");
            bramble.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void misionDosSanar(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            com.codecinis.beast.WanderingBramble bramble = startSecond(test);
            long day = test.level.getDayTime();
            test.level.setDayTime(day - day % 24000 + 14000);
            test.level.updateSkyBrightness();
            check(bramble.water(test.player), "De noche debía poder regar");
            check(!bramble.water(test.player), "Regó dos veces la misma noche");
            for (int i = 0; i < com.codecinis.beast.WanderingBramble.ROOTS; i++) {
                bramble.invulnerableTime = 0;
                bramble.hurt(test.level.damageSources().playerAttack(test.player), 1);
            }
            check(bramble.roots() == 0 && bramble.isAlive(), "Sin la segunda noche de riego todavía no se seca");
            test.level.setDayTime(day - day % 24000 + 38000);
            check(bramble.water(test.player), "La noche siguiente debía poder regar otra vez");
            test.level.setDayTime(day);
            check(!bramble.isAlive(), "Con las raíces cortadas y dos noches de riego debía secarse");
            check(test.book().missionOutcome(Missions.SECOND) == 2, "No cerró con «sanar»");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void misionDosSembrar(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            com.codecinis.beast.WanderingBramble bramble = startSecond(test);
            for (int i = 0; i < com.codecinis.beast.WanderingBramble.HEDGE; i++) {
                bramble.hedgePlanted(test.player);
            }
            check(test.book().missionOutcome(Missions.SECOND) == 3 && bramble.isAlive() && bramble.isFenced(), "No cerró con «sembrar»");
            bramble.discard();
        }
        helper.succeed();
    }

    /** Un lobo que da un rodeo por una Zarza abre la misión 2, pero solo si la 1 ya terminó. */
    @GameTest(template = "vacio")
    public static void laMisionDosNaceDeUnLobo(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            net.minecraft.world.entity.animal.Wolf wolf = net.minecraft.world.entity.EntityType.WOLF.create(test.level);
            wolf.moveTo(test.spot.x + 2, test.spot.y, test.spot.z, 0, 0);
            test.level.addFreshEntity(wolf);
            com.codecinis.beast.WanderingBramble bramble = bramble(test);
            com.codecinis.beast.Gestures.ask(test.player, wolf);
            check(test.book().missionStep(Missions.SECOND) == -1, "La misión 2 empezó antes de terminar la 1");
            test.book().closeMission(Missions.FIRST, 1);
            forgetGestureRest(test);
            com.codecinis.beast.Gestures.ask(test.player, wolf);
            check(test.book().missionStep(Missions.SECOND) == 0, "El rodeo del lobo no abrió la misión 2");
            bramble.discard();
            wolf.discard();
        }
        helper.succeed();
    }
}
