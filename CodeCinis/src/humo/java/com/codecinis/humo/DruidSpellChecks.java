package com.codecinis.humo;

import static com.codecinis.humo.BookKeepingChecks.check;

import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.magic.Dew;
import com.codecinis.magic.EmberBreath;
import com.codecinis.magic.Mist;
import com.codecinis.magic.Root;
import com.codecinis.net.BookNetwork;
import com.codecinis.net.BookNetwork.Act;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Los conjuros de la historia druídica: Aliento de Brasa, Rocío, Raíz, Vaho, Brote y Llamado. Escritas la noche del
 * 26-12-2026 sin poder abrir el juego: compilan, pero todavía no se han corrido.
 */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class DruidSpellChecks {
    private static final int CHISPA = 0;
    private static final int ALIENTO = 2;
    private static final int ROCIO = 3;
    private static final int RAIZ = 4;
    private static final int VAHO = 5;
    private static final int BROTE = 6;
    private static final int LLAMADO = 7;

    /** Quema a varios si están cerca y delante; no a quien está detrás, lejos, ni a un animal con dueño. */
    @GameTest(template = "vacio")
    public static void alientoQuemaAVariosSoloCercaYDelante(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, ALIENTO);
            Mob front = mob(test, EntityType.PIG, 0, 3);
            Mob side = mob(test, EntityType.PIG, 1.5, 2.5);
            Mob behind = mob(test, EntityType.PIG, 0, -3);
            Mob far = mob(test, EntityType.PIG, 0, 7);
            Wolf pet = (Wolf) mob(test, EntityType.WOLF, -1, 2.5);
            pet.tame(test.player);
            float petHealth = pet.getHealth();
            cast(test);
            check(front.getHealth() == 10 - EmberBreath.DAMAGE && side.getHealth() == 10 - EmberBreath.DAMAGE,
                    "Debía quemar a los dos de delante: " + front.getHealth() + " y " + side.getHealth());
            check(front.isOnFire() && side.isOnFire(), "Debían quedar ardiendo");
            check(behind.getHealth() == 10 && !behind.isOnFire(), "Quemó a quien estaba detrás");
            check(far.getHealth() == 10 && !far.isOnFire(), "Quemó a quien estaba a siete bloques");
            check(pet.getHealth() == petHealth && !pet.isOnFire(), "Quemó a un animal con dueño");
            check(test.data().ember() == 88, "Debía gastar 12 y quedan " + test.data().ember());
            // Antes de un segundo y medio no sale otro.
            cast(test);
            check(test.data().ember() == 88 && front.getHealth() == 10 - EmberBreath.DAMAGE, "Salió otro antes de su espera");
            for (Mob mob : new Mob[] {front, side, behind, far, pet}) {
                mob.discard();
            }
        }
        helper.succeed();
    }

    /** El fuego es de criaturas: ni la madera, ni las hojas, ni el pasto de alrededor se encienden o cambian. */
    @GameTest(template = "vacio")
    public static void alientoNoEnciendeNingunBloque(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, ALIENTO);
            BlockPos feet = BlockPos.containing(test.spot);
            BlockPos[] placed = {feet.offset(0, 0, 2), feet.offset(1, 0, 2), feet.offset(-1, 0, 3)};
            test.level.setBlockAndUpdate(placed[0], Blocks.OAK_PLANKS.defaultBlockState());
            test.level.setBlockAndUpdate(placed[1], Blocks.OAK_LEAVES.defaultBlockState());
            test.level.setBlockAndUpdate(placed[2], Blocks.WHITE_WOOL.defaultBlockState());
            cast(test);
            int fires = 0;
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-6, -1, -6), feet.offset(6, 2, 6))) {
                fires += test.level.getBlockState(pos).is(Blocks.FIRE) ? 1 : 0;
            }
            check(fires == 0, "Encendió " + fires + " bloques");
            check(test.level.getBlockState(placed[0]).is(Blocks.OAK_PLANKS) && test.level.getBlockState(placed[1]).is(Blocks.OAK_LEAVES)
                    && test.level.getBlockState(placed[2]).is(Blocks.WHITE_WOOL), "Cambió un bloque");
            for (BlockPos pos : placed) {
                test.level.removeBlock(pos, false);
            }
        }
        helper.succeed();
    }

    /** Sin Brasa: fuera de una pelea sale débil y no debe nada; en una pelea sale entero solo si alcanza a un enemigo. */
    @GameTest(template = "vacio")
    public static void alientoSinBrasa(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, ALIENTO);
            Mob pig = mob(test, EntityType.PIG, 0, 1.5);
            test.data().setEmber(0, test.level.getGameTime());
            cast(test);
            check(pig.getHealth() == 10 - EmberBreath.WEAK_DAMAGE && !pig.isOnFire(), "Débil debía quitar 1 y no dejar ardiendo: " + pig.getHealth());
            check(test.data().debt() == 0 && test.book().uses(ALIENTO) == 0, "Débil no suma Deuda ni cuenta como uso");
            pig.discard();

            Mob zombie = mob(test, EntityType.ZOMBIE, 0, 3);
            zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
            rest(test);
            com.codecinis.magic.Fights.touch(test.player);
            cast(test);
            check(zombie.getHealth() == 20 - EmberBreath.DAMAGE, "En una pelea y con un enemigo delante debía salir entero: " + zombie.getHealth());
            check(test.data().debt() == 12, "La diferencia debía pasar a Deuda una sola vez: " + test.data().debt());
            zombie.discard();
        }
        helper.succeed();
    }

    /** Cura de a poco, no sale con la vida llena ni dos veces a la vez, y el primer golpe lo corta. */
    @GameTest(template = "vacio")
    public static void rocioCuraDeAPocoYUnGolpeLoCorta(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, ROCIO);
            cast(test);
            check(test.data().ember() == 100 && !test.player.hasEffect(MobEffects.REGENERATION), "Con la vida llena no debía salir ni gastar");
            test.player.setHealth(10);
            cast(test);
            MobEffectInstance rain = test.player.getEffect(MobEffects.REGENERATION);
            check(rain != null && rain.getAmplifier() == 0 && rain.getDuration() == Dew.DURATION && !rain.isVisible(),
                    "Debía quedar con quince segundos de regeneración suave y sin remolinos");
            check(test.data().ember() == 80 && Dew.isOn(test.player), "Debía gastar 20 y quedan " + test.data().ember());
            cast(test);
            check(test.data().ember() == 80, "Mientras llueve no debe salir otro ni gastar");
            // Un golpe que sí hiere, aunque venga de una caída o del vacío.
            test.player.hurt(test.level.damageSources().fellOutOfWorld(), 1);
            check(!test.player.hasEffect(MobEffects.REGENERATION) && !Dew.isOn(test.player), "El golpe debía cortarlo");
        }
        helper.succeed();
    }

    /** Con «para otro» enfrente sana al animal que se mira, no a quien lanza; nunca a un monstruo. */
    @GameTest(template = "vacio")
    public static void rocioParaOtroSanaAlAnimalQueSeMira(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, ROCIO);
            // La misma página enfrente presta su margen: «para otro».
            test.data().setBookmark(0, true, ROCIO);
            test.player.setHealth(10);
            cast(test);
            check(!test.player.hasEffect(MobEffects.REGENERATION) && test.data().ember() == 100, "Sin nadie a la vista no debía salir");
            Mob pig = mob(test, EntityType.PIG, 0, 3);
            pig.setHealth(4);
            test.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, pig.getEyePosition());
            cast(test);
            check(pig.hasEffect(MobEffects.REGENERATION) && !test.player.hasEffect(MobEffects.REGENERATION), "Debía sanar al animal y no a quien lanza");
            pig.discard();
            Mob zombie = mob(test, EntityType.ZOMBIE, 0, 3);
            zombie.setHealth(4);
            test.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, zombie.getEyePosition());
            int before = test.data().ember();
            cast(test);
            check(!zombie.hasEffect(MobEffects.REGENERATION) && test.data().ember() == before, "No debe sanar a un monstruo");
            zombie.discard();
        }
        helper.succeed();
    }

    /**
     * Sujeta a quien pisa el surco en cuanto sale; no a quien está al lado ni a un jefe; no cambia el suelo; no se encadena.
     * Quien entra después queda sujeto en la segunda mirada, que va en la comprobación del jugador y no antes de tiempo.
     */
    @GameTest(template = "vacio")
    public static void raizSujetaAQuienPisaElSurco(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, RAIZ);
            BlockPos feet = BlockPos.containing(test.spot);
            // Un piso de piedra por delante, para que el surco tenga por dónde ir.
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-3, -1, 0), feet.offset(3, -1, 9))) {
                test.level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
            // Y aire encima: la prueba queda enterrada, y con roca por delante el surco se corta (así falló en la actualización 7).
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-3, 0, 0), feet.offset(3, 2, 9))) {
                test.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            Mob on = mob(test, EntityType.PIG, 0, 5);
            Mob beside = mob(test, EntityType.PIG, 3, 5);
            Mob boss = mob(test, EntityType.WITHER, 0, 3);
            cast(test);
            MobEffectInstance grip = on.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            check(grip != null && grip.getDuration() <= Root.HOLD + Root.EMERGE && grip.getDuration() > Root.HOLD && grip.getAmplifier() >= 6,
                    "Debía quedar sujeto en cuanto sale el surco, hasta tres segundos después de emerger");
            // Otro entra al surco después: la comprobación del jugador no lo sujeta antes de tiempo, y la segunda mirada sí.
            Mob late = mob(test, EntityType.PIG, 0, 7);
            com.codecinis.magic.Spells.check(test.player);
            check(!late.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "La segunda mirada no debe ocurrir antes de su hora");
            String pendiente = rootState(test.player) + ", descansa: " + Root.isResting(late) + ", altura " + (late.getY() - test.spot.y)
                    + ", jugador vivo: " + test.player.isAlive() + ", rumbo " + test.player.getYRot() + ", hora " + test.level.getGameTime();
            Root.hurry(test.player);
            MobEffectInstance second = late.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (second == null || second.getDuration() > Root.HOLD) {
                StringBuilder cerca = new StringBuilder();
                for (net.minecraft.world.entity.LivingEntity e : test.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                        test.player.getBoundingBox().inflate(14))) {
                    cerca.append(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType())).append('@')
                            .append(Math.round(e.getX() - test.spot.x)).append(',').append(Math.round(e.getZ() - test.spot.z))
                            .append(e.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) ? "*" : "").append(e.isAlive() ? "" : "+").append(' ');
                }
                cerca.append("| bloques por delante: ");
                for (int z = 1; z <= 9; z++) {
                    for (int y = -1; y <= 1; y++) {
                        net.minecraft.world.level.block.state.BlockState b = test.level.getBlockState(feet.offset(0, y, z));
                        if (y >= 0 ? !b.isAir() : !b.is(Blocks.STONE)) {
                            cerca.append(z).append('/').append(y).append('=')
                                    .append(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(b.getBlock())).append(' ');
                        }
                    }
                }
                check(false, "La segunda mirada debía sujetar a quien entró después: " + (second == null ? "sin efecto" : second.getDuration())
                        + " | antes de la segunda mirada: " + pendiente + " | cerca: " + cerca);
            }
            check(!beside.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Sujetó a quien no pisaba el surco");
            check(!boss.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Sujetó a un jefe");
            check(test.data().ember() == 85, "Debía gastar 15 y quedan " + test.data().ember());
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-3, -1, 0), feet.offset(3, -1, 9))) {
                check(test.level.getBlockState(pos).is(Blocks.STONE), "Cambió el suelo");
            }
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-3, 0, 1), feet.offset(3, 1, 9))) {
                check(test.level.getBlockState(pos).isAir(), "Dejó un bloque en el mundo");
            }
            // Recién soltado descansa de la raíz: otra seguida no lo agarra.
            on.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            rest(test);
            cast(test);
            Root.hurry(test.player);
            check(!on.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && Root.isResting(on), "Lo agarró otra vez sin descanso");
            for (Mob mob : new Mob[] {on, beside, boss, late}) {
                mob.discard();
            }
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-3, -1, 0), feet.offset(3, -1, 9))) {
                test.level.removeBlock(pos, false);
            }
        }
        helper.succeed();
    }

    /** Sin suelo por delante no hay surco: no sale ni gasta. */
    @GameTest(template = "vacio")
    public static void raizSinSueloNoSale(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, RAIZ);
            BlockPos feet = BlockPos.containing(test.spot);
            boolean floor = !test.level.getBlockState(feet.offset(0, -1, 1)).isAir() || !test.level.getBlockState(feet.offset(0, -2, 1)).isAir()
                    || !test.level.getBlockState(feet.offset(0, -3, 1)).isAir();
            cast(test);
            check(floor || test.data().ember() == 100, "Sin suelo no debía gastar: quedan " + test.data().ember());
        }
        helper.succeed();
    }

    /**
     * Dentro de la nube los enemigos lo pierden de vista; fuera, o si golpea desde dentro, lo ven como siempre, y quien lo
     * perseguía vuelve a buscarlo.
     */
    @GameTest(template = "vacio")
    public static void vahoTapaSoloMientrasEstaDentro(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, VAHO);
            Mob zombie = mob(test, EntityType.ZOMBIE, 0, 6);
            zombie.setTarget(test.player);
            double seen = test.player.getVisibilityPercent(zombie);
            cast(test);
            check(test.data().ember() == 80 && Mist.isHidden(test.player), "Debía gastar 20 y quedar tapado: " + test.data().ember());
            check(zombie.getTarget() == null, "Quien ya lo perseguía debía perderlo de vista");
            check(test.player.getVisibilityPercent(zombie) <= seen * Mist.SIGHT + 1.0E-6, "Dentro debía verse mucho menos");
            zombie.setTarget(test.player);
            check(zombie.getTarget() == null, "Desde lejos no debe poder volver a fijarse en él");
            // Otro Vaho mientras dura el primero no sale ni gasta, aunque ya no le quede espera.
            restWaits(test);
            cast(test);
            check(test.data().ember() == 80, "Salió una segunda nube");
            // Fuera de la nube lo ven como siempre.
            test.player.moveTo(test.spot.x + 9, test.spot.y, test.spot.z);
            check(!Mist.isHidden(test.player) && test.player.getVisibilityPercent(zombie) == seen, "Fuera de la nube debía verse normal");
            // La comprobación del jugador nota que salió: quien lo perseguía vuelve a buscarlo, sin que nadie se lo diga.
            com.codecinis.magic.Spells.check(test.player);
            check(zombie.getTarget() == test.player, "Al salir de la nube, quien lo perseguía debía volver a buscarlo");
            // Vuelve a entrar: quien lo persigue lo pierde otra vez, en cuanto Minecraft le renueva el objetivo.
            test.player.moveTo(test.spot.x, test.spot.y, test.spot.z);
            check(Mist.isHidden(test.player), "Al volver a entrar debía quedar tapado");
            zombie.setTarget(test.player);
            check(zombie.getTarget() == null, "Al volver a entrar, quien lo perseguía debía perderlo otra vez");
            // Golpea desde dentro: la nube deja de taparlo y el perseguidor vuelve.
            zombie.hurt(test.level.damageSources().playerAttack(test.player), 1);
            check(!Mist.isHidden(test.player) && test.player.getVisibilityPercent(zombie) == seen, "Golpear desde dentro debía delatarlo");
            check(zombie.getTarget() == test.player, "Delatado, quien lo perseguía debía volver a buscarlo");
            zombie.discard();
        }
        helper.succeed();
    }

    /** Un cultivo crece un paso, una vez al día; lo que no es de la lista no crece; el día se guarda con el libro. */
    @GameTest(template = "vacio")
    public static void broteHaceCrecerUnCultivoUnPasoUnaVezAlDia(GameTestHelper helper) {
        // El trigo no se sostiene sin luz ni cielo, y el servidor de pruebas tiene la plataforma enterrada: se ponen dos
        // luces detrás del surco y se espera a que el juego las reparta antes de plantar.
        BlockPos start = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos[] lamps = {start.offset(0, -1, 3), start.offset(1, -1, 3)};
        for (BlockPos lamp : lamps) {
            helper.getLevel().setBlockAndUpdate(lamp, Blocks.GLOWSTONE.defaultBlockState());
        }
        helper.runAfterDelay(20, () -> {
            brote(helper);
            for (BlockPos lamp : lamps) {
                helper.getLevel().removeBlock(lamp, false);
            }
            helper.succeed();
        });
    }

    private static void brote(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, BROTE);
            BlockPos feet = BlockPos.containing(test.spot);
            BlockPos soil = feet.offset(0, -1, 2);
            BlockPos other = feet.offset(1, -1, 2);
            test.level.setBlockAndUpdate(soil, Blocks.FARMLAND.defaultBlockState());
            test.level.setBlockAndUpdate(other, Blocks.FARMLAND.defaultBlockState());
            check(test.level.getRawBrightness(soil.above(), 0) >= 8 || test.level.canSeeSky(soil.above()),
                    "La prueba no logró dar luz al surco: " + test.level.getRawBrightness(soil.above(), 0));
            test.level.setBlockAndUpdate(soil.above(), Blocks.WHEAT.defaultBlockState());
            test.level.setBlockAndUpdate(other.above(), Blocks.WHEAT.defaultBlockState());
            test.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(soil.above()).add(0, -0.4, 0));
            cast(test);
            check(age(test, soil.above()) == 1, "El trigo debía crecer un paso y quedó en " + age(test, soil.above()));
            check(age(test, other.above()) == 0, "Creció un cultivo que no se miraba");
            check(test.data().ember() == 90, "Debía gastar 10 y quedan " + test.data().ember());
            // El mismo día, otro Brote dibuja sus plantas pero no hace crecer nada, ni saliendo y volviendo a entrar.
            rest(test);
            cast(test);
            check(age(test, soil.above()) == 1, "Creció dos veces en un día");
            test.rejoin();
            alone(test, BROTE);
            test.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(other.above()).add(0, -0.4, 0));
            cast(test);
            check(age(test, other.above()) == 0, "Salir y volver a entrar no debe dar otro paso el mismo día");
            // Un brote de árbol no es un cultivo de la lista.
            test.level.setBlockAndUpdate(other.above(), Blocks.OAK_SAPLING.defaultBlockState());
            rest(test);
            cast(test);
            check(test.level.getBlockState(other.above()).is(Blocks.OAK_SAPLING)
                    && test.level.getBlockState(other.above()).getValue(BlockStateProperties.STAGE) == 0, "Hizo crecer algo que no es un cultivo");
            for (BlockPos pos : new BlockPos[] {soil.above(), other.above(), soil, other}) {
                test.level.removeBlock(pos, false);
            }
        }
    }

    /** Se acercan los animales tranquilos de la lista; no un monstruo, ni un lobo, ni un gato sentado. Sin respuesta no gasta. */
    @GameTest(template = "vacio")
    public static void llamadoAcercaALosAnimalesTranquilos(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            alone(test, LLAMADO);
            BlockPos feet = BlockPos.containing(test.spot);
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-4, -1, -1), feet.offset(4, -1, 10))) {
                test.level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
            cast(test);
            check(test.data().ember() == 100, "Sin nadie que responda no debía gastar: quedan " + test.data().ember());
            Mob cow = awake(mob(test, EntityType.COW, 0, 8));
            Mob sheep = awake(mob(test, EntityType.SHEEP, 2, 6));
            Mob zombie = awake(mob(test, EntityType.ZOMBIE, -2, 6));
            Mob wolf = awake(mob(test, EntityType.WOLF, -3, 7));
            net.minecraft.world.entity.animal.Cat cat = (net.minecraft.world.entity.animal.Cat) awake(mob(test, EntityType.CAT, 3, 8));
            cat.tame(test.player);
            cat.setOrderedToSit(true);
            Mob close = awake(mob(test, EntityType.PIG, 0, 2));
            cast(test);
            check(cow.getNavigation().isInProgress() && sheep.getNavigation().isInProgress(), "La vaca y la oveja debían ponerse en camino");
            check(!zombie.getNavigation().isInProgress() && !wolf.getNavigation().isInProgress(), "Respondió quien no está en la lista");
            check(!cat.getNavigation().isInProgress(), "Movió a un gato sentado");
            check(!close.getNavigation().isInProgress(), "Quien ya está al lado no necesita venir");
            check(test.data().ember() == 90, "Debía gastar 10 y quedan " + test.data().ember());
            // Antes de diez segundos no sale otro.
            cow.getNavigation().stop();
            cast(test);
            check(!cow.getNavigation().isInProgress() && test.data().ember() == 90, "Salió otro antes de su espera");
            for (Mob mob : new Mob[] {cow, sheep, zombie, wolf, cat, close}) {
                mob.discard();
            }
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-4, -1, -1), feet.offset(4, -1, 10))) {
                test.level.removeBlock(pos, false);
            }
        }
        helper.succeed();
    }

    /** La lista de Llamado trae solo animales de Minecraft. */
    @GameTest(template = "vacio")
    public static void laListaDeLlamadoEsDeMinecraft(GameTestHelper helper) {
        int count = 0;
        for (net.minecraft.core.Holder<EntityType<?>> type : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(com.codecinis.magic.Call.ANSWERS)) {
            net.minecraft.resources.ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type.value());
            check(id.getNamespace().equals("minecraft"), id + " no es de Minecraft");
            check(type.value().getCategory() != net.minecraft.world.entity.MobCategory.MONSTER, id + " es un monstruo");
            count++;
        }
        check(count >= 10 && EntityType.COW.is(com.codecinis.magic.Call.ANSWERS) && !EntityType.WOLF.is(com.codecinis.magic.Call.ANSWERS),
                "La lista debía traer a los animales tranquilos y no al lobo: " + count);
        helper.succeed();
    }

    /** Una criatura con su conducta de siempre, parada en el suelo: así puede buscar un camino. */
    private static Mob awake(Mob mob) {
        mob.setNoAi(false);
        mob.setOnGround(true);
        return mob;
    }

    private static int age(TestPlayer test, BlockPos pos) {
        return test.level.getBlockState(pos).getValue(net.minecraft.world.level.block.CropBlock.AGE);
    }

    /** Solo esa página en el par abierto, sin nada enfrente, mirando al frente (hacia el sur). */
    static void alone(TestPlayer test, int page) {
        test.book().sew(page);
        test.data().setBookmark(0, false, page);
        test.data().setBookmark(0, true, CodeCinisPlayerData.NO_PAGE);
        test.data().setOpenPair(0);
        test.player.setXRot(0);
        test.player.setYRot(0);
    }

    /** Para cuando la prueba de Raíz falla: cuántos surcos esperaban la segunda mirada y cuántos puntos tiene un surco desde ahí. */
    private static String rootState(net.minecraft.server.level.ServerPlayer player) {
        try {
            java.lang.reflect.Field again = Root.class.getDeclaredField("AGAIN");
            again.setAccessible(true);
            Object waiting = ((java.util.Map<?, ?>) again.get(null)).get(player.getUUID());
            java.lang.reflect.Method furrow = Root.class.getDeclaredMethod("furrow", net.minecraft.server.level.ServerPlayer.class, float.class, double.class);
            furrow.setAccessible(true);
            return (waiting == null ? "ningún surco esperaba" : ((java.util.List<?>) waiting).size() + " surcos esperaban") + ", un surco tendría "
                    + ((java.util.List<?>) furrow.invoke(null, player, player.getYRot(), Root.LENGTH)).size() + " puntos";
        } catch (ReflectiveOperationException e) {
            return "no se pudo mirar: " + e;
        }
    }

    /** Una criatura quieta, a tantos bloques a la izquierda y hacia delante de quien lanza. */
    static Mob mob(TestPlayer test, EntityType<? extends Mob> type, double left, double ahead) {
        Mob mob = type.create(test.level);
        mob.moveTo(test.spot.x + left, test.spot.y, test.spot.z + ahead, 0, 0);
        mob.setNoAi(true);
        mob.setDeltaMovement(Vec3.ZERO);
        test.level.addFreshEntity(mob);
        return mob;
    }

    /** Como si hubiera pasado el tiempo mínimo entre dos conjuros cualesquiera. */
    static void cast(TestPlayer test) {
        test.data().readyToCast(test.level.getGameTime() - 100, 0);
        BookNetwork.handle(test.player, Act.CAST, 0);
    }

    /**
     * Solo la espera de los conjuros, sin tocar lo que cada uno dejó en el mundo. {@link #rest} borra también la nube de
     * Vaho, que es lo que pasa al salir del juego; para probar que no hay dos nubes a la vez hace falta dejarla.
     */
    static void restWaits(TestPlayer test) {
        try {
            java.lang.reflect.Field ready = com.codecinis.magic.Spells.class.getDeclaredField("READY");
            ready.setAccessible(true);
            ((java.util.Map<?, ?>) ready.get(null)).remove(test.player.getUUID());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Como si ya hubiera pasado la espera propia de cada conjuro: quien sale y vuelve las olvida. */
    static void rest(TestPlayer test) {
        com.codecinis.magic.Spells.forget(test.player.getUUID());
    }
}
