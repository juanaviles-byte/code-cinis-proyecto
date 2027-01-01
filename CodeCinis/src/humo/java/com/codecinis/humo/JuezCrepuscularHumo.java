package com.codecinis.humo;

import static com.codecinis.humo.AyudaHibridasA.*;

import com.codecinis.CodeCinis;
import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class JuezCrepuscularHumo {
    private static final int N = 10;
    private static void sombra(GameTestHelper h) { hora(h, 18000); }
    private static void luz(GameTestHelper h) { hora(h, 6000); }
    /** La lampara, y se espera a que alumbre: la luz se calcula en otro hilo, y con el equipo cargado llegaba tarde. */
    private static void lampara(GameTestHelper h) {
        BlockPos b = new BlockPos(5, PISO, 5); h.setBlock(b, Blocks.GLOWSTONE); var l = h.getLevel(); BlockPos q = h.absolutePos(b.south());
        for (long hasta = System.nanoTime() + 8_000_000_000L; l.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, q) < 8 && System.nanoTime() < hasta; ) { l.getChunkSource().getLightEngine().tryScheduleUpdate(); try { Thread.sleep(4); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; } }
    }
    private static void hora(GameTestHelper h, long t) { h.getLevel().setDayTime(t); h.getLevel().updateSkyBrightness(); }

    @GameTest(template = SALA, batch = "juez_a", timeoutTicks = 200)
    public static void juezVaYVuelve(GameTestHelper h) { vaYVuelve(h, N); }

    /** A la luz marca, en la sombra cobra. */
    @GameTest(template = SALA, batch = "juez_b", timeoutTicks = 300)
    public static void juezMarcaYCobra(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 200, p);
        firme(q, 1);
        lampara(h);
        mira(p, q);
        h.runAfterDelay(20, () -> {
            esperaLuz(p, true);
            h.assertTrue(Vivas.de(p).luz() >= 8, "sin luz: " + Vivas.de(p).luz());
            golpe(p);
            perdio(h, q, 200, n(p, "golpe", 6), "marcar");
            h.assertTrue(Estados.de(q) == Estado.SENALADO, "no marcó");
            h.setBlock(new BlockPos(5, PISO, 5), Blocks.AIR);
            sombra(h);
        });
        h.runAfterDelay(50, () -> {
            esperaLuz(p, false);
            h.assertTrue(Vivas.de(p).luz() < 8, "sigue la luz: " + Vivas.de(p).luz());
            mira(p, q);
            float v = q.getHealth();
            golpe(p);
            perdio(h, q, v, n(p, "golpe", 6) + n(p, "cobra", 6), "cobrar");
            h.assertTrue(Vivas.de(p).vivo.recuerda(Hecho.PROPIO_B) == 1, "no cuenta la sentencia");
        });
        h.runAfterDelay(80, () -> {
            float v = q.getHealth();
            golpe(p);
            perdio(h, q, v, n(p, "golpe", 6), "sin marca");
            luz(h);
            fin(h, p);
        });
    }

    /** De noche, la raya le da luz; lo cita, cruza, y la sentencia vale doble. */
    @GameTest(template = SALA, batch = "juez_c", timeoutTicks = 300)
    public static void juezRayaCitaYDobla(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 6, 4);
        sombra(h);
        Mob q = enemigo(h, 6, 7, 200, p);
        mira(p, q);
        firme(q, 1);
        mantiene(h, p, 20);
        h.runAfterDelay(45, () -> {
            mira(p, q);
            // El especial llega nueve ticks después del toque, y tiene que entrar entero.
            perdio(h, q, 200, n(p, "golpe", 6) + n(p, "especial", 5), "el toque y la raya");
            float v = q.getHealth();
            golpe(p);
            perdio(h, q, v, n(p, "golpe", 6), "marcar con la raya");
            h.assertTrue(Estados.de(q) == Estado.SENALADO, "la raya no le dio luz");
            firme(q, 0);
            Vivas.pide(p, Accion.USA);
            firme(q, 1);
            h.assertTrue(q.getDeltaMovement().z < -.3, "no lo tiró hacia acá: " + q.getDeltaMovement());
        });
        h.runAfterDelay(75, () -> {
            // Al otro lado de la raya, él queda en la sombra.
            pone(h, p, 6, 7);
            mira(p, q);
        });
        h.runAfterDelay(80, () -> {
            float v = q.getHealth();
            golpe(p);
            perdio(h, q, v, n(p, "golpe", 6) + 2 * n(p, "cobra", 6), "cruzar");
            luz(h);
            fin(h, p);
        });
    }

    /** Cuatro marcas sin cobrar ninguna: huelga. Pegar desde el otro lado los empareja. */
    @GameTest(template = SALA, batch = "juez_d", timeoutTicks = 400)
    public static void juezHuelga(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        lampara(h);
        for (int i = 0; i < 4; i++) h.runAfterDelay(20 + i * 17, () -> {
            Mob q = enemigo(h, 6, 8, 100, p);
            mira(p, q);
            golpe(p);
            q.discard();
        });
        h.runAfterDelay(95, () -> {
            h.assertTrue(Vivas.de(p).vivo.animo() == 3, "no hubo huelga: " + Vivas.de(p).vivo.animo() + " racha " + Vivas.de(p).vivo.propio(1));
            Mob q = enemigo(h, 6, 8, 100, p);
            mira(p, q);
            golpe(p);
            perdio(h, q, 100, n(p, "golpe", 6) * .4F, "en huelga");
            h.setBlock(new BlockPos(5, PISO, 5), Blocks.AIR);
            sombra(h);
        });
        h.runAfterDelay(120, () -> {
            esperaLuz(p, false);
            golpe(p);
            h.assertTrue(Vivas.de(p).vivo.propio(1) != 4 && Vivas.de(p).vivo.necesidad() == 0, "no se emparejó");
            luz(h);
            fin(h, p);
        });
    }

    /** A quien no atacó, el primer golpe se detiene. El segundo es suyo. */
    @GameTest(template = SALA, batch = "juez_e", timeoutTicks = 200)
    public static void juezDuda(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 100, null);
        mira(p, q);
        golpe(p);
        h.assertTrue(q.getHealth() == 100, "pegó sin dudar");
        h.runAfterDelay(20, () -> { golpe(p); perdio(h, q, 100, n(p, "golpe", 6), "el segundo"); fin(h, p); });
    }

    @GameTest(template = SALA, batch = "juez_f", timeoutTicks = 300)
    public static void juezConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 6, 3);
        Mob q = enemigo(h, 6, 9, 100, p);
        mira(p, q);
        h.runAfterDelay(10, () -> { lanza(p, 0); q.setPos(punto(h, 6, PISO, 6)); });
        h.runAfterDelay(20, () -> h.assertTrue(q.getHealth() < 100, "el filo no hirió al que cruzó"));
        h.runAfterDelay(40, () -> {
            q.discard();
            h.setBlock(new BlockPos(6, PISO, 7), Blocks.CAMPFIRE);
            mira(h, p, new BlockPos(6, PISO, 7));
        });
        h.runAfterDelay(60, () -> {
            lanza(p, 1);
            h.assertTrue(!h.getBlockState(new BlockPos(6, PISO, 7)).getValue(net.minecraft.world.level.block.CampfireBlock.LIT), "no apagó la fogata");
            fin(h, p);
        });
    }

    /** Pesa un hierro en la luz: sale un fiel absuelto que de día lo hace correr. Y ocho flechas en la sombra. */
    @GameTest(template = SALA, batch = "juez_g", timeoutTicks = 400)
    public static void juezOficio(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        // Mide lo que hace de día: pone el día ella misma, y no depende de la prueba que corrió antes.
        luz(h);
        BlockPos mesa = new BlockPos(6, PISO, 8);
        h.setBlock(mesa, CodeCinis.PEDESTAL.get());
        lampara(h);
        h.runAfterDelay(15, () -> {
            pesa(h, p, mesa, Items.IRON_INGOT, 1);
        });
        h.runAfterDelay(20, () -> pone(h, p, 6, 5));
        h.runAfterDelay(45, () -> pone(h, p, 6, 7));
        h.runAfterDelay(75, () -> {
            mira(h, p, mesa);
            golpe(p);
            h.assertTrue(hay(p, Items.IRON_INGOT) == 1 && hay(p, Items.COAL) == 0 && hay(p, Items.BONE) == 0, "salió mal: hierro " + hay(p, Items.IRON_INGOT) + " carbón " + hay(p, Items.COAL) + " hueso " + hay(p, Items.BONE));
            h.assertTrue(Vivas.de(p).vivo.recuerda(Hecho.HACE) == 1, "no recuerda lo que hizo");
            int i = p.getInventory().findSlotMatchingItem(p.getInventory().items.stream().filter(s -> s.is(Items.IRON_INGOT)).findFirst().orElseThrow());
            var fiel = p.getInventory().removeItem(i, 1);
            h.assertTrue(fiel.hasTag() && fiel.getTag().getInt("codecinis_dos_caras") == 1, "no quedó absuelto: " + fiel.getTag());
            p.setItemInHand(InteractionHand.OFF_HAND, fiel);
        });
        h.runAfterDelay(100, () -> { h.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SPEED), "el fiel no hace nada de día"); fin(h, p); });
    }

    /** Falla 4 y 7 del Revisor: perdonar devuelve lo que llevaba, y mirar a muchos no borra una marca. */
    @GameTest(template = SALA, batch = "juez_j", timeoutTicks = 200)
    public static void juezNoPierdeNada(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        rango(p, 3);
        lampara(h);
        Mob q = enemigo(h, 6, 8, 20, p);
        firme(q, 1);
        q.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(Items.DIAMOND_CHESTPLATE));
        q.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, new net.minecraft.world.item.ItemStack(Items.EMERALD, 5));
        h.runAfterDelay(20, () -> {
            mira(p, q);
            golpe(p);
            for (int i = 0; i < 20; i++) {
                Mob o = enemigo(h, 2 + i % 9, 11, 20, p);
                mira(p, o);
                Vivas.puede(p2(p));
            }
            mira(p, q);
            Vivas.pide(p, Accion.ORDENA);
            h.assertTrue(q.isRemoved(), "mirar a veinte le borró la marca");
            int petos = 0, gemas = 0;
            for (var e : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(q.blockPosition()).inflate(3))) {
                if (e.getItem().is(Items.DIAMOND_CHESTPLATE)) petos += e.getItem().getCount();
                if (e.getItem().is(Items.EMERALD)) gemas += e.getItem().getCount();
            }
            h.assertTrue(petos == 1 && gemas == 5, "soltó " + petos + " petos y " + gemas + " esmeraldas");
            fin(h, p);
        });
    }

    private static com.codecinis.viva.Portador p2(ServerPlayer p) { return Vivas.de(p); }

    /** Ocho flechas en la luz marcan; en la sombra frenan. El pan condenado, de día, da fuerza. */
    @GameTest(template = SALA, batch = "juez_i", timeoutTicks = 500)
    public static void juezFlechasYPan(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos mesa = new BlockPos(6, PISO, 8), foco = new BlockPos(5, PISO, 5);
        h.setBlock(mesa, CodeCinis.PEDESTAL.get());
        lampara(h);
        for (int vez = 0; vez < 3; vez++) {
            int v = vez, t = 20 + vez * 110;
            h.runAfterDelay(t - 15, () -> { h.setBlock(foco, v == 0 ? Blocks.GLOWSTONE : Blocks.AIR); hora(h, v == 0 ? 6000 : 18000); });
            h.runAfterDelay(t, () -> { pone(h, p, 6, 6); pesa(h, p, mesa, v == 2 ? Items.BREAD : Items.ARROW, v == 2 ? 2 : 8); });
            h.runAfterDelay(t + 20, () -> pone(h, p, 6, 5));
            h.runAfterDelay(t + 45, () -> pone(h, p, 6, 7));
            // Lo que salió se aparta de la barra: si no, la vuelta siguiente le escribe encima y parece que no salió.
            h.runAfterDelay(t + 75, () -> { mira(h, p, mesa); golpe(p); aparta(p); });
        }
        h.runAfterDelay(340, () -> {
            h.assertTrue(hay(p, Items.ARROW) == 0 && hay(p, Items.SPECTRAL_ARROW) == 8 && hay(p, Items.TIPPED_ARROW) == 8 && hay(p, Items.BREAD) == 2,
                    "salió: " + hay(p, Items.ARROW) + " flechas, " + hay(p, Items.SPECTRAL_ARROW) + " absueltas, " + hay(p, Items.TIPPED_ARROW) + " condenadas, " + hay(p, Items.BREAD) + " panes");
            var pan = p.getInventory().items.stream().filter(s -> s.is(Items.BREAD)).findFirst().orElseThrow();
            h.assertTrue(pan.getTag().getInt("codecinis_dos_caras") == 2, "el pan no quedó condenado");
            luz(h);
            Vivas.de(p).avisa(Hecho.COME, 1, pan);
            h.assertTrue(p.hasEffect(MobEffects.DAMAGE_BOOST), "el pan condenado no dio fuerza de día");
            fin(h, p);
        });
    }

    /** La luz se calcula aparte, y el servidor de pruebas corre sin freno: a veces llega antes el golpe que la luz. Hasta un segundo. */
    private static void esperaLuz(ServerPlayer p, boolean clara) {
        for (int i = 0; i < 200 && Vivas.de(p).luz() >= 8 != clara; i++) {
            ((net.minecraft.server.level.ThreadedLevelLightEngine) p.level().getLightEngine()).tryScheduleUpdate();
            try { Thread.sleep(5); } catch (InterruptedException e) { return; }
        }
    }

    /** Pasa todo lo de la barra a la mochila. */
    private static void aparta(ServerPlayer p) {
        var i = p.getInventory();
        for (int k = 0; k < 9; k++) {
            if (i.getItem(k).isEmpty()) continue;
            for (int m = 9; m < 36; m++) if (i.getItem(m).isEmpty()) { i.setItem(m, i.removeItemNoUpdate(k)); break; }
        }
    }

    private static void pesa(GameTestHelper h, ServerPlayer p, BlockPos mesa, net.minecraft.world.item.Item que, int n) {
        mira(h, p, mesa);
        barra(p, new net.minecraft.world.item.ItemStack(que, n), new net.minecraft.world.item.ItemStack(Items.COAL), new net.minecraft.world.item.ItemStack(Items.BONE));
        p.setShiftKeyDown(true);
        for (int i = 0; i < 3; i++) {
            p.getInventory().selected = i;
            usa(p);
            p.setShiftKeyDown(false);
        }
    }

    /** Desde Corona perdona, y crece con sus sentencias. */
    @GameTest(template = SALA, batch = "juez_h", timeoutTicks = 200)
    public static void juezCreceYPerdona(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        for (int i = 0; i < 6; i++) Vivas.de(p).avisa(Hecho.PROPIO_B, 1, null);
        h.assertTrue(Vivas.de(p).vivo.rango() == 1, "no llegó a Llama");
        Vivas.pide(p, Accion.CAMBIA);
        h.assertTrue(Vivas.de(p).vivo.modo() == 1, "en Llama no da vuelta la regla");
        Vivas.pide(p, Accion.CAMBIA);
        rango(p, 3);
        lampara(h);
        Mob q = enemigo(h, 6, 8, 20, p);
        h.runAfterDelay(20, () -> {
            mira(p, q);
            golpe(p);
            Vivas.pide(p, Accion.ORDENA);
            h.assertTrue(q.isRemoved() && Vivas.de(p).vivo.propio(2) == 1, "no lo perdonó");
            System.out.printf("DICE juez: revisión de un segundo %.2f µs%n", segundo(p));
            fin(h, p);
        });
    }
}
