// PARA: cazador_de_sombras
package com.codecinis.humo;

import static com.codecinis.humo.Banco.*;

import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Boton;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class A2CazadorHumo {
    private static Wolf loba(GameTestHelper h, ServerPlayer p, int x, int z) {
        Wolf w = h.spawn(EntityType.WOLF, new BlockPos(x, PISO, z));
        w.tame(p);
        w.setHealth(w.getMaxHealth());
        return w;
    }

    private static ServerPlayer con(GameTestHelper h) { return Banco.con(h, 14); }

    /** Sin bestia no revienta nada: cada botón contesta. */
    @GameTest(template = SALA, batch = "cazador", timeoutTicks = 200)
    public static void sinBestiaContesta(GameTestHelper h) {
        ServerPlayer p = con(h);
        Mob q = enemigo(h, 6, 9, 60);
        mira(p, q.getEyePosition());
        Portador j = Vivas.de(p);
        h.assertTrue(!j.clase.puede(j, Boton.L2, Boton.Mira.ENEMIGO) && !j.clase.puede(j, Boton.OFICIO, Boton.Mira.AIRE), "dice que puede sin bestia");
        for (Accion a : new Accion[] {Accion.USA, Accion.CAMBIA, Accion.ORDENA, Accion.USA}) Vivas.pide(p, a);
        h.assertTrue(Estados.de(q) == null && q.getHealth() == 60, "hizo algo sin bestia");
        h.runAfterDelay(30, () -> fin(h, p));
    }

    /** La boleadora: poco giro frena a uno; la vuelta entera, a dos y más rato. */
    @GameTest(template = SALA, batch = "cazador", timeoutTicks = 300)
    public static void boleadora(GameTestHelper h) {
        ServerPlayer p = con(h);
        Mob q = enemigo(h, 6, 10, 100), otro = enemigo(h, 8, 10, 100);
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.GOLPE);
        h.runAfterDelay(9, () -> Vivas.pide(p, Accion.ESPECIAL));
        h.runAfterDelay(13, () -> Vivas.pide(p, Accion.SUELTA));
        int[] corto = {0};
        h.runAfterDelay(17, () -> {
            h.assertTrue(q.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !otro.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && Estados.de(q) == Estado.SUJETO, "el tiro corto no enredó a uno solo");
            corto[0] = q.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration();
            q.removeAllEffects();
        });
        h.runAfterDelay(150, () -> { mira(p, q.getEyePosition()); Vivas.pide(p, Accion.GOLPE); });
        h.runAfterDelay(159, () -> Vivas.pide(p, Accion.ESPECIAL));
        for (int t = 164; t < 190; t += 5) h.runAfterDelay(t, () -> Vivas.pide(p, Accion.SOSTIENE));
        h.runAfterDelay(190, () -> Vivas.pide(p, Accion.SUELTA));
        h.runAfterDelay(194, () -> {
            h.assertTrue(q.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && otro.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "la vuelta entera no enredó a dos");
            h.assertTrue(q.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration() > corto[0], "la vuelta entera no dura más");
            fin(h, p);
        });
    }

    /** Ella va, salta, deja su estado, y al dejar la clase vuelve a ser la de siempre. */
    @GameTest(template = SALA, batch = "cazador", timeoutTicks = 300)
    public static void ellaHaceLaMana(GameTestHelper h) {
        ServerPlayer p = con(h);
        Wolf w = loba(h, p, 5, 5);
        double antes = w.getAttributeValue(Attributes.ATTACK_DAMAGE);
        mira(p, w.getEyePosition());
        p.setShiftKeyDown(true);
        Vivas.pide(p, Accion.USA);
        p.setShiftKeyDown(false);
        Portador j = Vivas.de(p);
        h.assertTrue(campo(j.suyo, "bestia") == w, "no la eligió");
        h.assertTrue(Math.abs(w.getAttributeValue(Attributes.ATTACK_DAMAGE) - j.n("bestia", 1) * 20 / j.n("bestia_cada", 26)) < .01, "su mordida es " + w.getAttributeValue(Attributes.ATTACK_DAMAGE));
        Mob q = enemigo(h, 6, 10, 100);
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.USA);
        boolean[] dejo = {false};
        for (int t = 5; t < 120; t += 5) h.runAfterDelay(t, () -> dejo[0] |= Estados.de(q) == Estado.SUJETO && q.getHealth() < 100);
        h.runAfterDelay(122, () -> {
            h.assertTrue(dejo[0], "no hizo la maña: vida " + q.getHealth() + ", ella a " + w.distanceTo(q));
            Vivas.pide(p, Accion.CAMBIA);
            h.assertTrue(j.vivo.modo() == 1, "no cambió de maña");
            com.codecinis.soberano.ClaseDePrueba.cambia(p, 14);
            h.assertTrue(w.getAttributeValue(Attributes.ATTACK_DAMAGE) == antes && !w.isInSittingPose(), "quedó cambiada: " + w.getAttributeValue(Attributes.ATTACK_DAMAGE));
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "cazador", timeoutTicks = 300)
    public static void copiaComeYSeRetira(GameTestHelper h) {
        ServerPlayer p = con(h);
        Wolf w = loba(h, p, 7, 6);
        Portador j = Vivas.de(p);
        j.vivo.necesita(80);
        h.assertTrue(j.vivo.animo() == 3, "no quedó dolida");
        campo(j.suyo, "bestia", null);
        h.runAfterDelay(110, () -> {
            h.assertTrue(campo(j.suyo, "bestia") == w, "no la encontró sola");
            w.setHealth(10);
            // Comparten solo si ella está a ocho bloques o menos. En cinco segundos puede haberse ido a pasear: se la trae al lado.
            w.moveTo(p.getX() + 1, p.getY(), p.getZ(), w.getYRot(), w.getXRot());
            ItemStack pan = new ItemStack(Items.BREAD);
            net.minecraftforge.event.ForgeEventFactory.onItemUseFinish(p, pan, 0, pan);
            h.assertTrue(j.vivo.necesidad() < 40 && j.vivo.animo() != 3 && w.getHealth() == 14, "comer juntos no la calmó: " + j.vivo.necesidad() + ", vida " + w.getHealth() + ", a " + Math.sqrt(w.distanceToSqr(p)) + " bloques, viva " + w.isAlive() + ", en " + w.blockPosition() + ", él en " + p.blockPosition());
            p.setShiftKeyDown(true);
            p.setDeltaMovement(0, 0, 0);
        });
        h.runAfterDelay(125, () -> {
            h.assertTrue(w.isInSittingPose() && !w.isOrderedToSit(), "él se agacha y ella no");
            p.setShiftKeyDown(false);
        });
        h.runAfterDelay(140, () -> { h.assertTrue(!w.isInSittingPose(), "no se levantó con él"); w.setHealth(4); });
        h.runAfterDelay(165, () -> {
            h.assertTrue((boolean) campo(j.suyo, "retirada"), "herida, no se retira");
            Mob q = enemigo(h, 6, 9, 60);
            mira(p, q.getEyePosition());
            Vivas.pide(p, Accion.USA);
            h.assertTrue(campo(j.suyo, "presa") == null, "la mandó herida");
            fin(h, p);
        });
    }

    /** El oficio entero: carne, lana y tres boleadoras cuando ella salta. Sale una maña, y no un objeto. */
    @GameTest(template = SALA, batch = "cazador", timeoutTicks = 700)
    public static void ensayaUnaMana(GameTestHelper h) {
        ServerPlayer p = con(h);
        Wolf w = loba(h, p, 7, 6);
        BlockPos fardo = new BlockPos(6, PISO, 8);
        h.setBlock(fardo, Blocks.HAY_BLOCK);
        mira(h, p, fardo);
        Portador j = Vivas.de(p);
        campo(j.suyo, "bestia", null);
        lleva(p, Items.GUNPOWDER, 1);
        guarda(p, Items.WHITE_WOOL, 1);
        p.setShiftKeyDown(true);
        Vivas.pide(p, Accion.USA);
        p.setShiftKeyDown(false);
        h.assertTrue(j.trabaja(), "no empezó");
        p.getInventory().setItem(21, p.getMainHandItem());
        lleva(p, Items.WHITE_WOOL, 1);
        p.getInventory().setItem(20, ItemStack.EMPTY);
        Vivas.pide(p, Accion.USA);
        h.assertTrue(j.paso() == 2, "va en el paso " + j.paso());
        // A destiempo no cuenta.
        Vivas.pide(p, Accion.GOLPE);
        h.runAfterDelay(12, () -> { Vivas.pide(p, Accion.SUELTA); h.assertTrue(j.paso() == 2, "contó a destiempo"); });
        long[] visto = {0};
        for (int t = 100; t < 640; t++) h.runAfterDelay(t, () -> {
            if (!j.trabaja()) return;
            long s = (long) campo(j.suyo, "salto");
            if (s == 0 || s == visto[0] || j.ahora() - s < 4) return;
            visto[0] = s;
            Vivas.pide(p, Accion.GOLPE);
            campo(j, "aprieta", j.ahora() - 15);
            Vivas.pide(p, Accion.SUELTA);
        });
        h.runAfterDelay(645, () -> {
            h.assertTrue(!j.trabaja() && j.vivo.recuerda(Hecho.HACE) == 1, "no terminó: paso " + j.paso() + ", bestia " + campo(j.suyo, "bestia"));
            int m = j.vivo.propio(0) & 15;
            h.assertTrue(m == 2 || m == 6, "aprendió la " + m);
            h.assertTrue(hay(p, Items.GUNPOWDER) == 0 && hay(p, Items.WHITE_WOOL) == 0 && hay(p, Items.STRING) == 0 && hay(p, Items.NAME_TAG) == 0, "sobró o salió algo");
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "cazador", timeoutTicks = 200)
    public static void lazoSilboYHuellas(GameTestHelper h) {
        ServerPlayer p = con(h);
        Mob q = enemigo(h, 6, 9, 60);
        mira(p, q.getEyePosition());
        h.assertTrue(conjuro(p, 0, 1) && Estados.de(q) == Estado.SUJETO && q.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 6, "Lazo falló");
        h.assertTrue(conjuro(p, 1, 1) && q.hasEffect(MobEffects.GLOWING), "Silbo no mostró el peligro");
        Vivas.de(p).avisa(Hecho.RUIDO, 1, q);
        Portador j = Vivas.de(p);
        h.assertTrue(((int) campo(j.suyo, "van")) >= 1, "no anotó la huella");
        q.discard();
        mira(p, h.absolutePos(new BlockPos(6, PISO - 1, 8)).getCenter().add(0, .5, 0));
        h.assertTrue(j.clase.puede(j, Boton.L2, Boton.Mira.BLOQUE), "no ve la huella");
        var suelo = h.absolutePos(new BlockPos(6, PISO - 1, 8));
        h.assertTrue(j.clase.alBloque(j, suelo, h.getLevel().getBlockState(suelo), net.minecraft.core.Direction.UP), "no leyó la huella");
        java.util.Arrays.fill((Object[]) campo(j.suyo, "huellas"), null);
        h.assertTrue(!j.clase.puede(j, Boton.L2, Boton.Mira.BLOQUE), "ve huellas donde no hay");
        fin(h, p);
    }

    /** Vence a uno que ella también atacó: cuenta como presa de los dos, y recuerda la primera. */
    @GameTest(template = SALA, batch = "cazador", timeoutTicks = 200)
    public static void presaDeLosDos(GameTestHelper h) {
        ServerPlayer p = con(h);
        Wolf w = loba(h, p, 5, 6);
        mira(p, w.getEyePosition());
        p.setShiftKeyDown(true);
        Vivas.pide(p, Accion.USA);
        p.setShiftKeyDown(false);
        Mob q = enemigo(h, 6, 8, 20);
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.GOLPE);
        q.invulnerableTime = 0;
        Portador j = Vivas.de(p);
        j.hiere(q, 100);
        h.assertTrue(!q.isAlive() && j.vivo.recuerda(Hecho.PROPIO_B) == 1 && j.vivo.propio(1) != 0, "no cuenta como presa de los dos");
        hechos(p, Hecho.PROPIO_B, 4);
        hechos(p, Hecho.HACE, 1);
        h.assertTrue(j.vivo.rango() == 1, "no llegó a Llama");
        fin(h, p);
    }

    /** Trae lo que soltó la presa, y no lo que ya estaba en el suelo ni lo que botó otro. */
    @GameTest(template = SALA, batch = "cazador", timeoutTicks = 200)
    public static void noTraeLoAjeno(GameTestHelper h) {
        ServerPlayer p = con(h), otro = Banco.con(h, 16);
        pone(h, otro, 10, 10);
        Portador j = Vivas.de(p);
        Mob q = enemigo(h, 6, 10, 20);
        var viejo = h.spawnItem(Items.DIAMOND, 6.5F, PISO, 10.2F);
        h.runAfterDelay(40, () -> {
            var botado = h.spawnItem(Items.EMERALD, 6.5F, PISO, 10.4F);
            botado.setThrower(otro.getUUID());
            var suelto = h.spawnItem(Items.ROTTEN_FLESH, 6.5F, PISO, 10.6F);
            campo(j.suyo, "trae", q.getId());
            campo(j.suyo, "hasta", j.ahora() + 100);
            j.hiere(q, 1000);
            h.runAfterDelay(5, () -> {
                h.assertTrue(suelto.isRemoved() || suelto.distanceTo(p) < 1.6, "no trajo lo de la presa");
                h.assertTrue(!viejo.isRemoved() && viejo.distanceTo(p) > 3 && !botado.isRemoved() && botado.distanceTo(p) > 3, "se llevó algo ajeno");
                fin(h, p, otro);
            });
        });
    }

    /** Mientras descansa, apretar y soltar no lanza otra. */
    @GameTest(template = SALA, batch = "cazador", timeoutTicks = 200)
    public static void elDescansoVale(GameTestHelper h) {
        ServerPlayer p = con(h);
        Mob q = enemigo(h, 6, 10, 100);
        mira(p, q.getEyePosition());
        for (int d : new int[] {1, 40}) {
            h.runAfterDelay(d, () -> Vivas.pide(p, Accion.GOLPE));
            h.runAfterDelay(d + 9, () -> Vivas.pide(p, Accion.ESPECIAL));
            h.runAfterDelay(d + 12, () -> Vivas.pide(p, Accion.SUELTA));
        }
        float[] v = {0};
        h.runAfterDelay(35, () -> { v[0] = q.getHealth(); h.assertTrue(v[0] < 100, "la primera no salió"); });
        h.runAfterDelay(70, () -> { h.assertTrue(q.getHealth() == v[0], "lanzó otra mientras descansa"); fin(h, p); });
    }
}
