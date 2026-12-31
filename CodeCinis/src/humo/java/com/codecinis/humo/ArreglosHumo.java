package com.codecinis.humo;

import static com.codecinis.humo.Banco.*;

import com.codecinis.CodeCinis;
import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Reglas;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Lo que se arregló el 27-12 por la tarde, cada cosa con su prueba. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class ArreglosHumo {
    private static final AtomicInteger SIGUE = new AtomicInteger(), SUELTA = new AtomicInteger();
    private static volatile boolean sale;

    static final class Suelta extends ClaseViva {
        Suelta() { super(102, "suelta"); }
        @Override protected Reglas comoEs() { return new Reglas(); }
        @Override public boolean especial(Portador j) { return sale; }
        @Override public void sostiene(Portador j, int t) { SIGUE.incrementAndGet(); }
        @Override public void suelta(Portador j, int t) { SUELTA.incrementAndGet(); }
    }

    private static void rango(ServerPlayer p, int r) { campo(Vivas.de(p).vivo, "rango", r); }
    private static void agachado(ServerPlayer p) { p.setShiftKeyDown(true); Vivas.pide(p, Accion.USA); p.setShiftKeyDown(false); }
    private static void pon(ServerPlayer p, int casilla, ItemStack s) { p.getInventory().setItem(casilla, s); }
    private static void con(ServerPlayer p, int casilla) { p.getInventory().selected = casilla; }

    /** El especial que no salió no sigue ni suelta; el que salió, sí, una vez. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 200)
    public static void sueltaSoloSiSalio(GameTestHelper h) {
        if (Vivas.clase(102) == null) Vivas.suma(new Suelta(), null);
        ServerPlayer p = Banco.con(h, 102);
        SIGUE.set(0); SUELTA.set(0); sale = false;
        Runnable todo = () -> { for (Accion a : new Accion[] {Accion.ESPECIAL, Accion.SOSTIENE, Accion.SUELTA}) Vivas.pide(p, a); };
        Vivas.pide(p, Accion.GOLPE);
        h.runAfterDelay(9, () -> { todo.run(); h.assertTrue(SIGUE.get() == 0 && SUELTA.get() == 0, "no salió y soltó igual"); sale = true; });
        h.runAfterDelay(30, () -> Vivas.pide(p, Accion.GOLPE));
        h.runAfterDelay(39, () -> { todo.run(); h.assertTrue(SIGUE.get() == 1 && SUELTA.get() == 1, "salió y no soltó: " + SIGUE + ", " + SUELTA); });
        // Ahora descansa: tampoco suelta.
        h.runAfterDelay(55, () -> Vivas.pide(p, Accion.GOLPE));
        h.runAfterDelay(64, () -> { todo.run(); h.assertTrue(SIGUE.get() == 1 && SUELTA.get() == 1, "descansaba y soltó igual"); fin(h, p); });
    }

    /** Con otras cosas que también calzan antes en la mochila, se gasta lo que puso. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 300)
    public static void gastaLoQuePuso(GameTestHelper h) {
        ServerPlayer p = Banco.con(h, 10);
        Portador j = Vivas.de(p);
        BlockPos a = new BlockPos(6, PISO, 8);
        h.setBlock(a, CodeCinis.PEDESTAL.get());
        ItemStack mio = new ItemStack(Items.IRON_INGOT);
        mio.setHoverName(Component.literal("el de siempre"));
        pon(p, 0, new ItemStack(Items.CHARCOAL));
        pon(p, 1, new ItemStack(Items.FLINT));
        pon(p, 2, mio);
        pon(p, 4, new ItemStack(Items.IRON_INGOT));
        pon(p, 5, new ItemStack(Items.APPLE));
        pon(p, 6, new ItemStack(Items.STRING));
        mira(h, p, a);
        con(p, 4);
        agachado(p);
        con(p, 5);
        Vivas.pide(p, Accion.USA);
        con(p, 6);
        Vivas.pide(p, Accion.USA);
        h.assertTrue(j.paso() == 3 && j.puesto(1).is(Items.APPLE) && j.dondeQuedo(2) == 6, "va en el paso " + j.paso() + " con " + j.puesto(1));
        h.runAfterDelay(25, () -> pone(h, p, 6, 5));
        h.runAfterDelay(50, () -> pone(h, p, 6, 7));
        h.runAfterDelay(80, () -> {
            mira(h, p, a);
            Vivas.pide(p, Accion.GOLPE);
            h.assertTrue(j.vivo.recuerda(Hecho.HACE) == 1, "no terminó: paso " + j.paso());
            h.assertTrue(hay(p, Items.APPLE) == 0 && hay(p, Items.STRING) == 0, "no gastó lo que puso");
            h.assertTrue(hay(p, Items.CHARCOAL) == 1 && hay(p, Items.FLINT) == 1 && p.getInventory().getItem(2).getHoverName().getString().equals("el de siempre"), "gastó lo que no puso");
            h.assertTrue(j.puesto(1).isEmpty() && j.lugar() == null, "quedó anotado lo de antes");
            fin(h, p);
        });
    }

    /** La cuenta no pasa de lo que hay: con una flor igual y dos distintas toma las sueltas, nunca la que tiene nombre. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 100)
    public static void nuncaTomaLoQueTieneNombre(GameTestHelper h) throws ReflectiveOperationException {
        ServerPlayer p = Banco.con(h, 10);
        com.codecinis.core.viva.Receta r = receta("botanico_de_ceniza", "flor");
        var m = Class.forName("com.codecinis.viva.Oficio").getDeclaredMethod("gasta", net.minecraft.world.entity.player.Inventory.class, com.codecinis.core.viva.Receta.class, ItemStack[].class, int[].class);
        m.setAccessible(true);
        ItemStack querida = new ItemStack(Items.POPPY, 3);
        querida.setHoverName(Component.literal("de mi casa"));
        pon(p, 0, querida);
        pon(p, 3, new ItemStack(Items.DANDELION, 1));
        pon(p, 5, new ItemStack(Items.WHEAT_SEEDS, 1));
        ItemStack[] puesto = {new ItemStack(Items.DANDELION), ItemStack.EMPTY, new ItemStack(Items.WHEAT_SEEDS)};
        int[] casilla = {3, 0, 5};
        h.assertTrue(!(boolean) m.invoke(null, p.getInventory(), r, puesto, casilla) && hay(p, Items.DANDELION) == 1 && hay(p, Items.WHEAT_SEEDS) == 1, "no alcanzaba y gastó algo");
        pon(p, 7, new ItemStack(Items.CORNFLOWER, 5));
        h.assertTrue((boolean) m.invoke(null, p.getInventory(), r, puesto, casilla), "alcanzaba y dijo que no");
        h.assertTrue(hay(p, Items.POPPY) == 3 && hay(p, Items.DANDELION) == 0 && hay(p, Items.CORNFLOWER) == 3 && hay(p, Items.WHEAT_SEEDS) == 0, "gastó mal");
        fin(h, p);
    }

    static com.codecinis.core.viva.Receta receta(String clase, String nombre) {
        try (var en = new java.io.InputStreamReader(CodeCinis.class.getResourceAsStream("/data/codecinis/oficios/" + clase + ".json"), java.nio.charset.StandardCharsets.UTF_8)) {
            for (var r : com.codecinis.core.viva.Receta.lee(en)) if (r.nombre.equals(nombre)) return r;
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        return null;
    }

    /** Falla 10: la segunda flor no pisa a la primera, ni verde ni seca. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 100)
    public static void laSegundaFlorNoPisa(GameTestHelper h) {
        ServerPlayer p = Banco.con(h, 22);
        Portador j = Vivas.de(p);
        BlockPos a = new BlockPos(6, PISO, 8);
        h.setBlock(a, Blocks.OAK_LOG);
        mira(h, p, a);
        pon(p, 0, new ItemStack(Items.POPPY));
        pon(p, 1, new ItemStack(Items.STRING, 2));
        pon(p, 2, new ItemStack(Items.OXEYE_DAISY));
        con(p, 0); agachado(p); con(p, 1); Vivas.pide(p, Accion.USA);
        int v = j.vivo.propio(2);
        h.assertTrue((v & 7) == 1 && !j.trabaja(), "no colgó la primera: " + v);
        for (int i = 0; i < 2; i++) {
            con(p, 2); agachado(p);
            h.assertTrue(!j.trabaja(), "empezó a colgar otra encima");
            con(p, 1); Vivas.pide(p, Accion.USA);
            h.assertTrue((j.vivo.propio(2) & 7) == 1 && hay(p, Items.OXEYE_DAISY) == 1 && hay(p, Items.STRING) == 1, "la pisó o gastó: " + j.vivo.propio(2));
            j.avisa(Hecho.AMANECE, 1, null);
        }
        h.setBlock(a, CodeCinis.PEDESTAL.get());
        pon(p, 3, new ItemStack(Items.BOWL));
        j.vivo.propio(1, 9);
        con(p, 3); agachado(p);
        h.assertTrue(!j.trabaja() && j.vivo.propio(1) == 9, "muele con un sahumerio ya listo");
        j.vivo.propio(1, 0);
        agachado(p);
        h.assertTrue(j.trabaja(), "con la hierba seca no muele");
        fin(h, p);
    }

    /** Ceniza Eterna del Boticario: el hilo levanta una vez, y solo a quien curó. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 200)
    public static void elHiloLevantaUnaVez(GameTestHelper h) {
        ServerPlayer p = Banco.con(h, 22);
        Portador j = Vivas.de(p);
        Cow v = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, PISO, 8)), otra = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(9, PISO, 8));
        v.setHealth(3);
        mira(p, v.getEyePosition());
        Vivas.pide(p, Accion.USA);
        v.hurt(v.damageSources().generic(), 1);
        h.assertTrue(((java.util.Map<?, ?>) campo(j.suyo, "hilos")).isEmpty(), "ató antes de Ceniza Eterna");
        rango(p, 4);
        h.runAfterDelay(60, () -> {
            v.setHealth(3);
            mira(p, v.getEyePosition());
            Vivas.pide(p, Accion.USA);
            v.invulnerableTime = otra.invulnerableTime = 0;
            v.hurt(v.damageSources().generic(), 100);
            otra.hurt(otra.damageSources().generic(), 100);
            h.assertTrue(v.isAlive() && v.getHealth() >= 1 && !otra.isAlive(), "el hilo: " + v.getHealth() + ", la otra " + otra.isAlive());
            v.removeAllEffects();
            v.setHealth(3);
            j.avisa(Hecho.PROPIO_A, 1, v);
            v.invulnerableTime = 0;
            v.hurt(v.damageSources().generic(), 100);
            h.assertTrue(!v.isAlive(), "lo levantó dos veces");
            fin(h, p);
        });
    }

    /** Desarma la que puso, aunque haya otra más gastada; y lo que tiene nombre no empieza. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 100)
    public static void desarmaLaQuePuso(GameTestHelper h) {
        ServerPlayer p = Banco.con(h, 20);
        Portador j = Vivas.de(p);
        BlockPos a = new BlockPos(6, PISO, 8);
        h.setBlock(a, Blocks.STONE);
        mira(h, p, a);
        ItemStack gastada = new ItemStack(Items.IRON_HOE), puesta = new ItemStack(Items.WOODEN_HOE), querida = new ItemStack(Items.WOODEN_HOE);
        gastada.setDamageValue(gastada.getMaxDamage() - 2);
        querida.setHoverName(Component.literal("la primera"));
        pon(p, 0, gastada);
        pon(p, 1, puesta);
        pon(p, 2, querida);
        con(p, 2); agachado(p);
        h.assertTrue(!j.trabaja(), "empezó con una querida");
        con(p, 1); agachado(p);
        h.assertTrue(j.trabaja() && j.puesto(0).is(Items.WOODEN_HOE), "no empezó");
        j.clase.sale(j, receta("nigromante_de_escoria", "arar"), 2, new ItemStack(Items.STRING));
        h.assertTrue(p.getInventory().getItem(1).isEmpty() && !p.getInventory().getItem(0).isEmpty() && !p.getInventory().getItem(2).isEmpty(), "se llevó otra");
        fin(h, p);
    }

    /** Fragua del Nigromante: la espada se rompe pegando y da un último golpe. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 200)
    public static void ultimoGolpeDeLoRoto(GameTestHelper h) {
        ServerPlayer p = Banco.con(h, 20);
        Portador j = Vivas.de(p);
        Mob q = enemigo(h, 6, 8, 100);
        float[] v = {0};
        rango(p, 1);
        rompe(p, q);
        h.assertTrue(p.getMainHandItem().isEmpty(), "no se rompió");
        v[0] = q.getHealth();
        h.runAfterDelay(20, () -> {
            h.assertTrue(q.getHealth() == v[0], "antes de Fragua ya pega");
            rango(p, 2);
            rompe(p, q);
            v[0] = q.getHealth();
        });
        h.runAfterDelay(40, () -> { h.assertTrue(q.getHealth() < v[0] - 3 && j.vivo.propio(1) == 2, "no dio el último golpe: " + v[0] + " a " + q.getHealth() + ", urna " + j.vivo.propio(1)); fin(h, p); });
    }
    private static void rompe(ServerPlayer p, Mob q) {
        ItemStack s = new ItemStack(Items.IRON_SWORD);
        s.setDamageValue(s.getMaxDamage() - 1);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, s);
        mira(p, q.getEyePosition());
        q.invulnerableTime = 0;
        p.attack(q);
    }

    /** Ceniza Eterna del Nigromante: donde cayeron tres, los restos se levantan cuatro turnos y paran. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 400)
    public static void losRestosSeLevantan(GameTestHelper h) {
        ServerPlayer p = Banco.con(h, 20);
        Portador j = Vivas.de(p);
        rango(p, 4);
        Mob q = enemigo(h, 6, 8, 300);
        j.hiere(q, 1);
        h.assertTrue(!j.corre("restos"), "se levantan donde no pasó nada");
        for (int i = 0; i < 3; i++) j.hiere(enemigo(h, 5 + i, 9, 1), 50);
        h.assertTrue(j.lugares.de(1).size() == 1, "no recuerda la pelea: " + j.lugares.de(1).size());
        float[] v = {0};
        h.runAfterDelay(45, () -> { q.invulnerableTime = 0; j.hiere(q, 1); h.assertTrue(j.corre("restos"), "no se levantaron"); v[0] = q.getHealth(); });
        h.runAfterDelay(190, () -> { h.assertTrue(!j.corre("restos") && q.getHealth() < v[0] - 6, "de " + v[0] + " a " + q.getHealth()); fin(h, p); });
    }

    /** El Artillero gasta la capa que echó, no otra del mismo tipo. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 100)
    public static void laCapaQueEcho(GameTestHelper h) {
        ServerPlayer p = Banco.con(h, 21);
        Portador j = Vivas.de(p);
        BlockPos a = new BlockPos(6, PISO, 8);
        h.setBlock(a, CodeCinis.PEDESTAL.get());
        mira(h, p, a);
        pon(p, 0, new ItemStack(Items.RED_SAND));
        pon(p, 1, new ItemStack(Items.PAPER));
        pon(p, 2, new ItemStack(Items.SAND));
        con(p, 1); agachado(p); con(p, 2); Vivas.pide(p, Accion.USA);
        Vivas.pide(p, Accion.GOLPE);
        h.runAfterDelay(15, () -> { Vivas.pide(p, Accion.SUELTA); h.assertTrue(!j.trabaja() && hay(p, Items.SAND) == 0 && hay(p, Items.RED_SAND) == 1, "gastó la otra arena"); fin(h, p); });
    }

    /** Ceniza Eterna del Artillero: se guarda hasta cuatro y salen juntos, una vez por pelea. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 300)
    public static void losTirosGuardados(GameTestHelper h) {
        ServerPlayer p = Banco.con(h, 21);
        Portador j = Vivas.de(p);
        rango(p, 4);
        Mob q = enemigo(h, 6, 9, 300);
        for (int i = 0; i < 6; i++) j.clase.decide(j);
        h.assertTrue((int) campo(j.suyo, "guardados") == 4, "guardó " + campo(j.suyo, "guardados"));
        float[] v = {0};
        h.runAfterDelay(45, () -> { h.assertTrue(q.getHealth() == 300, "alguno salió solo"); mira(p, q.getEyePosition()); Vivas.pide(p, Accion.GOLPE); });
        h.runAfterDelay(54, () -> Vivas.pide(p, Accion.ESPECIAL));
        h.runAfterDelay(90, () -> { pone(h, p, 6, 6); mira(p, q.getEyePosition()); Vivas.pide(p, Accion.SUELTA); v[0] = q.getHealth(); });
        h.runAfterDelay(110, () -> {
            float cada = j.n("guardado", 5);
            h.assertTrue(Math.abs(v[0] - q.getHealth() - 4 * cada) < .1, "salieron " + (v[0] - q.getHealth()) / cada);
            h.assertTrue((boolean) campo(j.suyo, "solto") && (int) campo(j.suyo, "guardados") == 0, "no quedó anotado");
            fin(h, p);
        });
    }

    /** Ceniza Eterna del Cazador: ve su rastro de lejos y ella viene. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 400)
    public static void ellaVienePorElRastro(GameTestHelper h) {
        ServerPlayer p = Banco.con(h, 14);
        Portador j = Vivas.de(p);
        Wolf w = h.spawn(EntityType.WOLF, new BlockPos(8, PISO, 6));
        w.tame(p);
        j.clase.alAliado(j, w);
        h.assertTrue(campo(j.suyo, "bestia") == w, "no la tomó");
        w.setOrderedToSit(true);
        w.setNoAi(true);
        w.setNoGravity(true);
        w.teleportTo(p.getX() + 60, p.getY() + 40, p.getZ());
        j.lista(9, 1);
        h.runAfterDelay(5, () -> {
            Vivas.pide(p, Accion.ORDENA);
            h.assertTrue(!j.corre("rastro"), "la llama antes de Ceniza Eterna");
            w.setOrderedToSit(true);
            rango(p, 4);
            Vivas.pide(p, Accion.ORDENA);
            h.assertTrue(j.corre("rastro"), "no la llamó");
        });
        h.runAfterDelay(160, () -> { h.assertTrue(w.isAlive() && w.distanceTo(p) < 6 && !w.isOrderedToSit() && !j.corre("rastro"), "quedó a " + w.distanceTo(p)); fin(h, p); });
    }

    /** Una red encima de otra no empieza, y no gasta. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 100)
    public static void unaRedPorLugar(GameTestHelper h) {
        ServerPlayer p = Banco.con(h, 24);
        Portador j = Vivas.de(p);
        BlockPos a = new BlockPos(6, PISO, 8);
        h.setBlock(a, Blocks.OAK_FENCE);
        mira(h, p, a);
        pon(p, 0, new ItemStack(Items.TORCH, 2));
        pon(p, 1, new ItemStack(Items.STRING, 4));
        for (int i = 0; i < 2; i++) { con(p, 0); agachado(p); con(p, 1); Vivas.pide(p, Accion.USA); }
        h.assertTrue(j.lugares.de(1).size() == 1 && hay(p, Items.TORCH) == 1 && hay(p, Items.STRING) == 2, "redes " + j.lugares.de(1).size() + ", antorchas " + hay(p, Items.TORCH) + ", hilo " + hay(p, Items.STRING));
        fin(h, p);
    }

    /** Un animal que se cruza entre él y su taller no le corta el oficio. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 100)
    public static void elAnimalNoCortaElOficio(GameTestHelper h) {
        ServerPlayer p = Banco.con(h, 22);
        Portador j = Vivas.de(p);
        BlockPos a = new BlockPos(6, PISO, 9);
        h.setBlock(a, Blocks.OAK_LOG);
        mira(h, p, a);
        pon(p, 0, new ItemStack(Items.POPPY));
        pon(p, 1, new ItemStack(Items.STRING));
        con(p, 0); agachado(p);
        h.assertTrue(j.paso() == 1, "no empezó");
        h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, PISO, 7));
        h.assertTrue(j.mira(16) instanceof net.minecraft.world.phys.EntityHitResult, "la vaca no quedó en medio");
        con(p, 1); Vivas.pide(p, Accion.USA);
        h.assertTrue(!j.trabaja() && j.vivo.recuerda(Hecho.HACE) == 1, "la vaca le cortó el oficio: paso " + j.paso());
        fin(h, p);
    }

    /** El atril del mundo de prueba, sin ninguna clase nombrada, ofrece solo las que están en juego. «Ninguna» se guarda como cero, que también es el número de una clase. */
    @GameTest(template = SALA, batch = "arreglos", timeoutTicks = 100)
    public static void elAtrilOfreceSoloLasQueEstanEnJuego(GameTestHelper h) {
        java.util.List<?> son;
        try {
            var hace = com.codecinis.mas.DesdeCero.class.getDeclaredConstructor(); hace.setAccessible(true);
            var lista = com.codecinis.mas.DesdeCero.class.getDeclaredMethod("son"); lista.setAccessible(true);
            son = (java.util.List<?>) lista.invoke(hace.newInstance());
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        h.assertTrue(!son.isEmpty(), "el atril quedó sin clases");
        for (Object n : son) h.assertTrue(com.codecinis.core.Activas.es((Integer) n), "el atril ofrece la clase " + n + ", que no está en juego");
        h.succeed();
    }
}
