// PARA: caballero_de_la_deuda
package com.codecinis.humo;

import static com.codecinis.humo.Banco.*;

import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Boton;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class A1DeudaHumo {
    private static final BlockPos CAMPO = new BlockPos(6, PISO, 8);
    private static final CropBlock TRIGO = (CropBlock) Blocks.WHEAT;

    private static List<?> debe(ServerPlayer p) { return (List<?>) campo(Vivas.de(p).suyo, "debe"); }
    private static float n(ServerPlayer p, String k) { return Vivas.de(p).n(k, -99); }
    private static int edad(GameTestHelper h) { return TRIGO.getAge(h.getBlockState(CAMPO)); }

    private static ServerPlayer enElCampo(GameTestHelper h, int edad) {
        h.setBlock(CAMPO.below(), Blocks.FARMLAND);
        h.setBlock(CAMPO, TRIGO.getStateForAge(edad));
        ServerPlayer p = con(h, 16);
        mira(p, h.absolutePos(CAMPO).getCenter().add(0, -.4, 0));
        return p;
    }

    /** De principio a fin: engancha, tira, suelta, y vuelve a pagar. Y entre medio el campo no da dos veces. */
    @GameTest(template = SALA, batch = "deuda", timeoutTicks = 300)
    public static void adelantaYPaga(GameTestHelper h) {
        ServerPlayer p = enElCampo(h, 4);
        Vivas.pide(p, Accion.USA);
        h.assertTrue(debe(p).isEmpty() && hay(p, Items.WHEAT) == 0, "dio algo antes de soltar");
        h.runAfterDelay(8, () -> {
            Vivas.pide(p, Accion.USA);
            h.assertTrue(debe(p).size() == 1, "quedaron " + debe(p).size() + " deudas");
            h.assertTrue(hay(p, Items.WHEAT) == 1 && edad(h) == 0, "trigo " + hay(p, Items.WHEAT) + ", edad " + edad(h));
            h.assertTrue((Vivas.de(p).vivo.modo() & 7) == 1, "el eslabón no se ve");
            // Sin con qué pagar, no paga ni pierde nada.
            Vivas.pide(p, Accion.USA);
            h.assertTrue(debe(p).size() == 1, "pagó sin tener");
            h.setBlock(CAMPO, TRIGO.getStateForAge(7));
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(edad(h) == 0, "el campo prendado creció: daría dos veces");
            guarda(p, Items.BONE_MEAL, 3);
            Vivas.pide(p, Accion.USA);
            h.assertTrue(debe(p).isEmpty() && hay(p, Items.BONE_MEAL) == 1, "no pagó bien: quedan " + hay(p, Items.BONE_MEAL));
            h.assertTrue(Vivas.de(p).vivo.recuerda(Hecho.HACE) == 1 && ((List<?>) campo(Vivas.de(p).suyo, "prendas")).size() == 1, "no quedó la prenda");
            fin(h, p);
        });
    }

    /** Cuatro prendas pagadas: quedan tres, ni una más. */
    @GameTest(template = SALA, batch = "deuda", timeoutTicks = 100)
    public static void nuncaMasDeTresPrendas(GameTestHelper h) {
        ServerPlayer p = enElCampo(h, 4);
        campo(Vivas.de(p).suyo, "leDeben", new ItemStack(Items.BONE_MEAL));
        h.runAfterDelay(1, () -> paga(h, p, 5));
        h.runAfterDelay(60, () -> { h.assertTrue(((List<?>) campo(Vivas.de(p).suyo, "prendas")).size() == 3, "lleva " + ((List<?>) campo(Vivas.de(p).suyo, "prendas")).size()); fin(h, p); });
    }

    private static void paga(GameTestHelper h, ServerPlayer p, int quedan) {
        if (quedan == 0) return;
        h.setBlock(CAMPO, TRIGO.getStateForAge(4));
        guarda(p, Items.BONE_MEAL, 2);
        Vivas.pide(p, Accion.USA);
        Vivas.pide(p, Accion.USA);
        Vivas.pide(p, Accion.USA);
        h.assertTrue(debe(p).isEmpty(), "no pagó la que va en " + quedan);
        h.runAfterDelay(2, () -> paga(h, p, quedan - 1));
    }

    @GameTest(template = SALA, batch = "deuda", timeoutTicks = 300)
    public static void tirarMasAdelantaMas(GameTestHelper h) {
        // La luz llega unos ticks después de poner la lámpara: plantar antes hace que el juego arranque los cultivos.
        h.setBlock(CAMPO.above(2), Blocks.GLOWSTONE);
        for (BlockPos b : new BlockPos[] {CAMPO, CAMPO.east(), CAMPO.west()}) h.setBlock(b.below(), Blocks.FARMLAND);
        ServerPlayer p = con(h, 16);
        h.runAfterDelay(20, () -> {
            for (BlockPos b : new BlockPos[] {CAMPO, CAMPO.east(), CAMPO.west()}) esperaLuz(h, b);
            for (BlockPos b : new BlockPos[] {CAMPO, CAMPO.east(), CAMPO.west()}) h.setBlock(b, TRIGO.getStateForAge(4));
            mira(p, h.absolutePos(CAMPO).getCenter().add(0, -.4, 0));
            Vivas.pide(p, Accion.USA);
            h.assertTrue(campo(Vivas.de(p).suyo, "gancho") != null, "no enganchó");
            pone(h, p, 6, 2);
        });
        h.runAfterDelay(30, () -> {
            for (BlockPos b : new BlockPos[] {CAMPO, CAMPO.east(), CAMPO.west()}) h.assertBlockPresent(Blocks.WHEAT, b);
            h.assertTrue((int) campo(Vivas.de(p).suyo, "tira") == 3, "tiró " + campo(Vivas.de(p).suyo, "tira"));
            Vivas.pide(p, Accion.USA);
            h.assertTrue(hay(p, Items.WHEAT) == 3 && (int) campo(debe(p).get(0), "tamano") == 3, "trigo " + hay(p, Items.WHEAT));
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "deuda", timeoutTicks = 300)
    public static void cupoYVacaYFogata(GameTestHelper h) {
        ServerPlayer p = con(h, 16);
        Cow v = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, PISO, 8));
        mira(p, v.getEyePosition());
        Vivas.pide(p, Accion.USA);
        h.runAfterDelay(6, () -> {
            Vivas.pide(p, Accion.USA);
            h.assertTrue(hay(p, Items.BEEF) == 1 && debe(p).size() == 1 && v.getAge() > 5000 && v.isAlive(), "la vaca no prestó");
            v.discard();
            h.setBlock(CAMPO, Blocks.CAMPFIRE);
            mira(p, h.absolutePos(CAMPO).getCenter().add(0, -.3, 0));
            p.setShiftKeyDown(true);
            Vivas.pide(p, Accion.USA);
            h.assertTrue(campo(Vivas.de(p).suyo, "gancho") == null, "en Ascua enganchó una segunda");
            hechos(p, Hecho.HACE, 3);
            h.assertTrue(Vivas.de(p).vivo.rango() == 1, "no creció");
            Vivas.pide(p, Accion.USA);
        });
        h.runAfterDelay(14, () -> {
            Vivas.pide(p, Accion.USA);
            h.assertTrue(debe(p).size() == 2 && (int) campo(Vivas.de(p).suyo, "fuego") == 4 && p.hasEffect(MobEffects.FIRE_RESISTANCE), "la fogata no prestó su calor");
            // La vaca ya no está: otra vaca acepta el pago.
            Cow otra = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, PISO, 4));
            p.setShiftKeyDown(false);
            mira(p, otra.getEyePosition());
            guarda(p, Items.WHEAT, 3);
            Vivas.pide(p, Accion.USA);
            h.assertTrue(debe(p).size() == 1 && hay(p, Items.WHEAT) == 0, "no pagó la vaca");
            Mob q = enemigo(h, 9, 6, 100);
            mira(p, q.getEyePosition());
            Vivas.pide(p, Accion.GOLPE);
            h.assertTrue(q.isOnFire() && q.getHealth() < 100, "el puño no quema: " + q.getHealth());
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "deuda", timeoutTicks = 300)
    public static void peleaConDeudas(GameTestHelper h) {
        ServerPlayer p = con(h, 16);
        Mob q = enemigo(h, 6, 10, 100);
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.GOLPE);
        h.assertTrue(q.getHealth() == 100, "sin deudas llegó a cuatro bloques");
        h.assertTrue(!Vivas.de(p).clase.puede(Vivas.de(p), Boton.GOLPE, Boton.Mira.ENEMIGO), "dice que puede");
        h.runAfterDelay(9, () -> Vivas.pide(p, Accion.ESPECIAL));
        h.runAfterDelay(12, () -> {
            h.assertTrue(Math.abs(q.getHealth() - 100 + n(p, "especial")) < .01 && Estados.de(q) == Estado.QUEBRADO, "el tirón dejó " + q.getHealth());
            h.assertTrue(debe(p).size() == 1, "el aguante no se anotó");
            Vivas.pide(p, Accion.SUELTA);
            q.teleportTo(q.getX(), q.getY(), p.getZ() + 3.7);
            q.setDeltaMovement(0, 0, 0);
            mira(p, q.getEyePosition());
        });
        h.runAfterDelay(30, () -> {
            float antes = q.getHealth();
            Vivas.pide(p, Accion.GOLPE);
            h.assertTrue(q.getHealth() < antes, "con una deuda no llegó más lejos: está a " + q.distanceTo(p));
            Vivas.pide(p, Accion.USA);
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(debe(p).size() == 1 && (int) campo(debe(p).get(0), "tamano") == 2, "no volvió más pesada");
            q.setHealth(3);
        });
        h.runAfterDelay(80, () -> { mira(p, q.getEyePosition()); Vivas.pide(p, Accion.USA); });
        h.runAfterDelay(90, () -> {
            h.assertTrue(!q.isAlive() && debe(p).isEmpty(), "al caer, la deuda no quedó pagada");
            // Sin deudas: contesta, y no pasa nada.
            Vivas.pide(p, Accion.USA);
            Vivas.pide(p, Accion.ORDENA);
            h.assertTrue(debe(p).isEmpty() && (Vivas.de(p).vivo.modo() & 8) == 0, "sin deudas hizo algo");
            Vivas.pide(p, Accion.CAMBIA);
            h.assertTrue((Vivas.de(p).vivo.modo() & 8) != 0, "la cruceta no cambió el orden");
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "deuda", timeoutTicks = 300)
    public static void venceCobraYSeGuarda(GameTestHelper h) {
        ServerPlayer p = enElCampo(h, 4);
        Vivas.pide(p, Accion.USA);
        h.runAfterDelay(6, () -> {
            Vivas.pide(p, Accion.USA);
            var quien = p.getGameProfile();
            p.server.getPlayerList().remove(p);
            ServerPlayer r = entra(h, quien);
            h.assertTrue(debe(r).size() == 1, "al volver a entrar olvidó la deuda");
            com.codecinis.soberano.ClaseDePrueba.cambia(r, 42);
            com.codecinis.soberano.ClaseDePrueba.cambia(r, 16);
            h.assertTrue(debe(r).size() == 1, "al cambiar de clase olvidó la deuda");
            int trigo = hay(r, Items.WHEAT);
            campo(debe(r).get(0), "vence", 0L);
            h.runAfterDelay(30, () -> {
                h.assertTrue(debe(r).isEmpty() && r.getFoodData().getFoodLevel() < 20, "no cobró");
                h.assertTrue(hay(r, Items.WHEAT) == trigo && campo(Vivas.de(r).suyo, "impaga") != null, "tocó sus cosas, o no lo recuerda");
                r.hurt(r.damageSources().genericKill(), Float.MAX_VALUE);
                h.runAfterDelay(5, () -> {
                    ServerPlayer s = r.server.getPlayerList().respawn(r, false);
                    pone(h, s, 6, 6);
                    h.assertTrue(campo(Vivas.de(s).suyo, "impaga") != null, "al renacer olvidó");
                    fin(h, s);
                });
            });
        });
    }

    @GameTest(template = SALA, batch = "deuda", timeoutTicks = 300)
    public static void conjurosYEterna(GameTestHelper h) {
        ServerPlayer p = con(h, 16);
        Mob q = enemigo(h, 6, 8, 100);
        mira(p, q.getEyePosition());
        h.assertTrue(conjuro(p, 0, 1), "Adelanto no salió");
        Vivas.pide(p, Accion.GOLPE);
        h.assertTrue(Math.abs(q.getHealth() - 100 + 2 * n(p, "golpe")) < .01 && p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && debe(p).size() == 1, "Adelanto dejó " + q.getHealth());
        h.assertTrue(!conjuro(p, 1, 1), "empeñó la nada");
        p.getInventory().setItem(3, new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(conjuro(p, 1, 1) && p.hasEffect(MobEffects.DAMAGE_RESISTANCE) && hay(p, Items.DIAMOND_PICKAXE) == 1 && p.getCooldowns().isOnCooldown(Items.DIAMOND_PICKAXE), "Empeño falló");
        h.assertTrue(!conjuro(p, 1, 1), "empeñó dos veces lo mismo");
        p.removeAllEffects();
        // Ceniza Eterna: un golpe mortal lo deja en pie seis segundos; si vence, se queda.
        hechos(p, Hecho.HACE, 60);
        hechos(p, Hecho.PROPIO_B, 10);
        hechos(p, Hecho.VENCE, 150);
        h.assertTrue(Vivas.de(p).vivo.rango() == 4, "rango " + Vivas.de(p).vivo.rango());
        p.setHealth(4);
        h.runAfterDelay(25, () -> {
            p.hurt(p.damageSources().mobAttack(q), 8);
            h.assertTrue(p.isAlive() && p.getHealth() < 4 && (long) campo(Vivas.de(p).suyo, "prestado") != 0, "no quedó de pie con tiempo prestado: vida " + p.getHealth());
            q.hurt(p.damageSources().playerAttack(p), 1000);
        });
        h.runAfterDelay(170, () -> { h.assertTrue(p.isAlive(), "venció y cayó igual"); fin(h, p); });
    }
}
