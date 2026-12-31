package com.codecinis.humo;

import static com.codecinis.humo.AyudaHibridasA.*;

import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import com.codecinis.viva.clases.BotanicoDeCeniza;
import com.codecinis.viva.clases.BotanicoDeCeniza.Planta;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class BotanicoDeCenizaHumo {
    private static final int N = 11;

    private static void piso(GameTestHelper h, Block b) {
        for (int x = 1; x < 12; x++) for (int z = 1; z < 12; z++) h.setBlock(new BlockPos(x, PISO - 1, z), b);
    }
    private static Block planta() { return ((BlockItem) BotanicoDeCeniza.cosa(0, 1).getItem()).getBlock(); }

    private static String esporas(ServerPlayer p) {
        try {
            var f = Vivas.de(p).suyo.getClass().getDeclaredField("esporas");
            f.setAccessible(true);
            StringBuilder b = new StringBuilder();
            for (Object e : (java.util.List<?>) f.get(Vivas.de(p).suyo)) for (var c : e.getClass().getDeclaredFields()) { c.setAccessible(true); b.append(c.getName()).append('=').append(c.get(e)).append(' '); }
            return b + "ahora " + Vivas.de(p).ahora();
        } catch (ReflectiveOperationException e) { return e.toString(); }
    }

    @GameTest(template = SALA, batch = "botanico_a", timeoutTicks = 200)
    public static void botanicoVaYVuelve(GameTestHelper h) { vaYVuelve(h, N); }

    /** En tierra enraíza; regar sujeta y cura a su bestia; soplar quema y suelta. */
    @GameTest(template = SALA, batch = "botanico_b", timeoutTicks = 400)
    public static void botanicoSiembraRiegaYQuema(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        piso(h, Blocks.DIRT);
        Mob q = enemigo(h, 6, 10, 200, p);
        firme(q, 1);
        Wolf lobo = h.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(4, PISO, 5));
        lobo.tame(p);
        lobo.setHealth(5);
        mira(p, q);
        h.runAfterDelay(5, () -> golpe(p));
        h.runAfterDelay(7, () -> { usa(p); h.assertTrue(lobo.getHealth() == 5, "regó sin raíz"); });
        h.runAfterDelay(25, () -> {
            perdio(h, q, 200, n(p, "golpe", 4), "la espora");
            h.assertTrue(Estados.de(q) == Estado.SUJETO, "no enraizó en tierra");
            usa(p);
            h.assertTrue(lobo.getHealth() == 9, "regar no curó a su bestia: " + lobo.getHealth());
            h.assertTrue(q.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "regar no sujetó");
        });
        mantiene(h, p, 40);
        h.runAfterDelay(75, () -> {
            // Dos toques y la raíz quemada, que vale una vez y media.
            perdio(h, q, 200, 2 * n(p, "golpe", 4) + 1.5F * n(p, "especial", 7), "quemar la raíz");
            h.assertTrue(!q.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "quemar no la soltó");
            h.assertTrue(Vivas.de(p).vivo.recuerda(Hecho.PROPIO_B) == 1 && Vivas.de(p).vivo.animo() == 1, "no quedó encendido");
            h.assertTrue(!q.isOnFire(), "lo prendió de verdad");
            fin(h, p);
        });
    }

    /** En piedra no hay raíz, pero arde igual, y pasa de una a otra. */
    @GameTest(template = SALA, batch = "botanico_c", timeoutTicks = 300)
    public static void botanicoEnPiedraYEnCadena(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 6, 3);
        piso(h, Blocks.STONE);
        Mob a = enemigo(h, 6, 7, 100, p), b = enemigo(h, 9, 8, 100, p);
        firme(a, 1);
        firme(b, 1);
        h.runAfterDelay(5, () -> { mira(p, a); golpe(p); });
        h.runAfterDelay(20, () -> { mira(p, b); golpe(p); });
        h.runAfterDelay(40, () -> { h.assertTrue(Estados.de(a) == null, "enraizó en piedra"); mira(p, a); });
        mantiene(h, p, 42);
        h.runAfterDelay(80, () -> {
            perdio(h, a, 100, 2 * n(p, "golpe", 4) + n(p, "especial", 7), "la primera");
            perdio(h, b, 100, n(p, "golpe", 4) + n(p, "especial", 7), "la de la cadena");
            fin(h, p);
        });
    }

    /** Sembrada en el suelo se pega a quien la pisa; la brasa dormida estalla. */
    @GameTest(template = SALA, batch = "botanico_d", timeoutTicks = 400)
    public static void botanicoSueloYBrasa(GameTestHelper h) { suelo(h, 6.5); }

    // Falló una de tres veces sin que yo cambiara nada: se repite para pillar la causa.
    @GameTest(template = SALA, batch = "botanico_d2", timeoutTicks = 400)
    public static void botanicoSueloOtraVez2(GameTestHelper h) { suelo(h); }

    @GameTest(template = SALA, batch = "botanico_d3", timeoutTicks = 400)
    public static void botanicoSueloOtraVez3(GameTestHelper h) { suelo(h, 6.5); }

    @GameTest(template = SALA, batch = "botanico_d4", timeoutTicks = 400)
    public static void botanicoSueloOtraVez4(GameTestHelper h) { suelo(h); }

    @GameTest(template = SALA, batch = "botanico_d5", timeoutTicks = 400)
    public static void botanicoSueloOtraVez5(GameTestHelper h) { suelo(h, 6.5); }

    @GameTest(template = SALA, batch = "botanico_d6", timeoutTicks = 400)
    public static void botanicoSueloOtraVez6(GameTestHelper h) { suelo(h); }

    @GameTest(template = SALA, batch = "botanico_d7", timeoutTicks = 400)
    public static void botanicoSueloOtraVez7(GameTestHelper h) { suelo(h, 6.5); }

    private static void suelo(GameTestHelper h) { suelo(h, 6); }

    /** Por etapas, para que diga cuál falla: se siembra, la pisa, se le pega, echa raíz. {@code z}: dónde; 6.5 es el filo entre dos bloques. */
    private static void suelo(GameTestHelper h, double z) {
        ServerPlayer p = con(h, N);
        pone(h, p, 6, 4);
        piso(h, Blocks.DIRT);
        mira(p, punto(h, 6, PISO, z));
        Mob[] q = {null};
        h.runAfterDelay(5, () -> { usa(p); h.assertTrue(esporas(p).contains("suelo=("), "1, no sembró: " + esporas(p)); });
        h.runAfterDelay(20, () -> {
            q[0] = enemigo(h, 6, 6, 100, p);
            q[0].setPos(punto(h, 6, PISO, z));
            firme(q[0], 1);
            var ve = Vivas.de(p).enemigosCerca(punto(h, 6, PISO, z), .6);
            h.assertTrue(ve.contains(q[0]), "2, el mundo no encuentra al enemigo recién puesto: " + ve + ", vivo " + q[0].isAlive() + ", en " + h.absolutePos(new BlockPos(6, PISO, 6)));
        });
        h.runAfterDelay(37, () -> h.assertTrue(esporas(p).contains("q=Husk") || esporas(p).contains("q=" + q[0]), "3, la pisó y no se le pegó: " + esporas(p) + " enemigo en " + q[0].position() + " del mundo " + h.absolutePos(BlockPos.ZERO)));
        h.runAfterDelay(50, () -> {
            h.assertTrue(Estados.de(q[0]) == Estado.SUJETO, "4, no echó raíz: " + esporas(p) + " sobre " + h.getLevel().getBlockState(q[0].getOnPos()));
            h.assertTrue(q[0].getHealth() == 100, "5, perdió vida: " + q[0].getHealth() + " por " + q[0].getLastDamageSource());
            q[0].discard();
            mira(p, punto(h, 6, PISO, 8));
        });
        h.runAfterDelay(55, () -> lanza(p, 0));
        h.runAfterDelay(60, () -> { q[0] = enemigo(h, 6, 8, 100, p); });
        h.runAfterDelay(90, () -> {
            h.assertTrue(q[0].getHealth() < 94, "la brasa no estalló: " + q[0].getHealth());
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "botanico_e", timeoutTicks = 300)
    public static void botanicoRenuevoYSitios(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        piso(h, Blocks.COARSE_DIRT);
        mira(p, punto(h, 6, PISO, 8));
        h.runAfterDelay(5, () -> {
            lanza(p, 1);
            int pasto = 0;
            for (int x = 3; x < 10; x++) for (int z = 4; z < 12; z++) if (h.getBlockState(new BlockPos(x, PISO - 1, z)).is(Blocks.GRASS_BLOCK)) pasto++;
            h.assertTrue(pasto >= 5, "renuevo dejó " + pasto);
            // Donde venció sin plantar, al otro día hay una planta.
            BlockPos b = h.absolutePos(new BlockPos(3, PISO, 3));
            Vivas.de(p).lugares.pone(new com.codecinis.core.viva.Lugares.Lugar(b.asLong(), Vivas.de(p).aqui(), 1, 2, (int) (Vivas.de(p).ahora() / 20) - 1300));
        });
        h.runAfterDelay(240, () -> {
            BlockState s = h.getBlockState(new BlockPos(3, PISO, 3));
            h.assertTrue(s.is(planta()) && !s.getValue(Planta.BROTE) && s.getValue(Planta.ASPECTO) != 2, "no brotó sola: " + s);
            h.assertTrue(Vivas.de(p).lugares.de(1).isEmpty(), "el sitio siguió anotado");
            fin(h, p);
        });
    }

    /** Tres huesos, fuego de punta a punta, semilla: sale la estaca. Al ponerla es brote; crecida, pincha. */
    @GameTest(template = SALA, batch = "botanico_f", timeoutTicks = 400)
    public static void botanicoHuerto(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos suelo = new BlockPos(6, PISO, 8);
        h.setBlock(suelo, Blocks.COARSE_DIRT);
        barra(p, new ItemStack(Items.BONE, 4), new ItemStack(Items.WHEAT_SEEDS, 2));
        // La cara de arriba, desde el sur hacia el norte.
        double[][] van = {{2, 2}, {13, 3}, {3, 8}, {13, 13}};
        h.runAfterDelay(5, () -> { mira(p, punto(h, 6, PISO + 1, 8)); p.setShiftKeyDown(true); usa(p); p.setShiftKeyDown(false); golpe(p); });
        for (int i = 0; i < 4; i++) {
            int k = i;
            for (int r = 0; r < 4; r++) h.runAfterDelay(20 + i * 12 + r * 3, () -> mira(p, enCara(h, p, suelo, van[k])));
        }
        h.runAfterDelay(75, () -> Vivas.pide(p, Accion.SUELTA));
        h.runAfterDelay(80, () -> {
            mira(p, punto(h, 6, PISO + 1, 8));
            p.getInventory().selected = 1;
            usa(p);
            ItemStack s = p.getInventory().items.stream().filter(x -> x.getItem() == BotanicoDeCeniza.cosa(0, 1).getItem()).findFirst().orElse(ItemStack.EMPTY);
            h.assertTrue(!s.isEmpty(), "no salió la planta; huesos " + hay(p, Items.BONE));
            h.assertTrue(hay(p, Items.BONE) == 1 && hay(p, Items.WHEAT_SEEDS) == 1, "gastó mal");
            System.out.println("DICE botánico: salió " + s.getTag().getCompound("BlockStateTag"));
            // La pone como cualquier bloque.
            ItemStack estaca = BotanicoDeCeniza.cosa(1, 1);
            var golpea = new net.minecraft.world.phys.BlockHitResult(punto(h, 6, PISO + 1, 8), net.minecraft.core.Direction.UP, h.absolutePos(suelo), false);
            estaca.useOn(new net.minecraft.world.item.context.UseOnContext(h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND, estaca, golpea));
            BlockState b = h.getBlockState(suelo.above());
            h.assertTrue(b.is(planta()) && b.getValue(Planta.BROTE) && b.getValue(Planta.ASPECTO) == 1, "al ponerla quedó " + b);
            h.setBlock(suelo.above(), b.setValue(Planta.BROTE, false));
            Mob q = enemigo(h, 6, 8, 100, p);
            q.setPos(punto(h, 6, PISO + 1, 8));
            h.runAfterDelay(20, () -> {
                h.assertTrue(q.getHealth() < 100, "la estaca no pincha");
                var cae = Block.getDrops(h.getBlockState(suelo.above()), h.getLevel(), h.absolutePos(suelo.above()), null);
                h.assertTrue(cae.size() == 1 && cae.get(0).getTag().getInt("CustomModelData") == 2, "al romperla no deja lo mismo");
                fin(h, p);
            });
        });
    }

    /** Los puntos van [derecha, arriba] mirando la cara de arriba desde donde está el jugador. */
    private static Vec3 enCara(GameTestHelper h, ServerPlayer p, BlockPos b, double[] v) {
        BlockPos a = h.absolutePos(b);
        return new Vec3(a.getX() + v[0] / 16, a.getY() + 1, a.getZ() + 1 - v[1] / 16);
    }

    /** La mullida quita la caída; la mullida sin crecer, no. */
    @GameTest(template = SALA, batch = "botanico_g", timeoutTicks = 200)
    public static void botanicoMullida(GameTestHelper h) {
        BlockPos b = new BlockPos(6, PISO, 6);
        h.setBlock(b.below(), Blocks.DIRT);
        h.setBlock(b, planta().defaultBlockState().setValue(Planta.ASPECTO, 2).setValue(Planta.BROTE, false));
        Mob q = h.spawn(EntityType.PIG, new BlockPos(6, PISO + 6, 6));
        q.setNoAi(false);
        q.goalSelector.removeAllGoals(g -> true);
        q.fallDistance = 12;
        h.runAfterDelay(40, () -> { h.assertTrue(q.getHealth() == q.getMaxHealth(), "la mullida no frenó: " + q.getHealth()); q.discard(); h.succeed(); });
    }

    /** Muchos fuegos en el mismo suelo lo cansan. En Ceniza Eterna, donde cae nace un huerto. */
    @GameTest(template = SALA, batch = "botanico_h", timeoutTicks = 300)
    public static void botanicoSeCansaYDejaHuerto(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        piso(h, Blocks.DIRT);
        Mob q = enemigo(h, 6, 9, 1000, p);
        firme(q, 1);
        mira(p, q);
        h.runAfterDelay(5, () -> {
            for (int i = 0; i < 6; i++) {
                h.runAfterDelay(1 + i * 20, () -> { golpe(p); Vivas.de(p).clase.especial(Vivas.de(p)); });
            }
        });
        h.runAfterDelay(130, () -> {
            h.assertTrue(Vivas.de(p).vivo.animo() == 3, "no se cansó: necesidad " + Vivas.de(p).vivo.necesidad());
            System.out.println("DICE botánico: golpe " + n(p, "golpe", 4) + ", especial " + n(p, "especial", 7));
            System.out.printf("DICE botánico: revisión de un segundo %.2f µs%n", segundo(p));
            rango(p, 4);
            q.discard();
            p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
        });
        h.runAfterDelay(140, () -> {
            h.assertTrue(h.getBlockState(new BlockPos(6, PISO, 6)).is(planta()), "no nació el huerto");
            fin(h, p);
        });
    }
}
