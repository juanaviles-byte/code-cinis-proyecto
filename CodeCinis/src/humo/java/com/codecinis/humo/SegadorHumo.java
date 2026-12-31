// PARA: segador_del_pacto
package com.codecinis.humo;

import static com.codecinis.humo.Banco.*;

import com.codecinis.core.viva.Hecho;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class SegadorHumo {
    private static List<?> plazos(ServerPlayer p) { return (List<?>) campo(Vivas.de(p).suyo, "plazos"); }

    private static void ponePlazo(GameTestHelper h, ServerPlayer p, Mob q, int desde) {
        h.runAfterDelay(desde, () -> { mira(p, q.getEyePosition()); Vivas.pide(p, Accion.GOLPE); });
        h.runAfterDelay(desde + 9, () -> Vivas.pide(p, Accion.ESPECIAL));
        h.runAfterDelay(desde + 11, () -> { mira(p, q.getEyePosition()); Vivas.pide(p, Accion.SUELTA); });
    }

    /** Tres tajos firman; con el plazo corriendo no baja la vida, y a la hora cae todo. */
    @GameTest(template = SALA, batch = "segador", timeoutTicks = 300)
    public static void anotaYVence(GameTestHelper h) {
        ServerPlayer p = con(h, 23);
        Mob q = enemigo(h, 6, 8, 90);           // con 100 o más es un jefe, y el premio es la mitad
        for (int i = 0; i < 2; i++) h.runAfterDelay(1 + 14 * i, () -> { mira(p, q.getEyePosition()); Vivas.pide(p, Accion.GOLPE); });
        ponePlazo(h, p, q, 29);
        float[] v = {0};
        h.runAfterDelay(41, () -> { h.assertTrue(plazos(p).size() == 1 && Estados.de(q) == Estado.SENALADO, "no corre el plazo"); v[0] = q.getHealth(); });
        h.runAfterDelay(55, () -> { mira(p, q.getEyePosition()); Vivas.pide(p, Accion.GOLPE); });
        h.runAfterDelay(70, () -> { mira(p, q.getEyePosition()); Vivas.pide(p, Accion.GOLPE); h.assertTrue(q.getHealth() == v[0], "lo anotado hirió antes de la hora"); });
        h.runAfterDelay(115, () -> {
            float cayo = v[0] - q.getHealth(), n = Vivas.de(p).n("golpe", 6) * 2 + Vivas.de(p).n("especial", 9);
            h.assertTrue(Math.abs(cayo - n * 1.15F) < .1F && plazos(p).isEmpty(), "cayeron " + cayo + " y eran " + n * 1.15F);
            h.assertTrue(Vivas.de(p).vivo.recuerda(Hecho.PROPIO_A) == 1, "no cuenta como cumplido");
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "segador", timeoutTicks = 300)
    public static void cobraAntesYEscapa(GameTestHelper h) {
        ServerPlayer p = con(h, 23);
        Mob q = enemigo(h, 6, 8, 100);
        ponePlazo(h, p, q, 1);
        h.runAfterDelay(20, () -> {
            float a = q.getHealth();
            mira(p, q.getEyePosition());
            Vivas.pide(p, Accion.USA);
            h.assertTrue(q.getHealth() < a && plazos(p).isEmpty(), "no cobró antes");
        });
        ponePlazo(h, p, q, 100);
        h.runAfterDelay(120, () -> { h.assertTrue(plazos(p).size() == 1, "no puso el segundo"); q.discard(); });
        h.runAfterDelay(130, () -> {
            h.assertTrue(plazos(p).isEmpty() && p.getHealth() < 20 && p.isAlive() && Vivas.de(p).vivo.necesidad() >= 40 && Vivas.de(p).vivo.propio(0) != 0, "se escapó y no pagó: vida " + p.getHealth());
            fin(h, p);
        });
    }

    /** La fogata se enciende sola al anochecer, y se guarda al salir. */
    @GameTest(template = SALA, batch = "segador", timeoutTicks = 300)
    public static void tratoConUnaFogata(GameTestHelper h) {
        ServerPlayer p = con(h, 23);
        BlockPos a = new BlockPos(6, PISO, 8);
        h.setBlock(a, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        mira(p, h.absolutePos(a).getCenter().add(0, -.3, 0));
        Portador j = Vivas.de(p);
        lleva(p, Items.INK_SAC, 1);
        p.setShiftKeyDown(true);
        Vivas.pide(p, Accion.USA);
        p.setShiftKeyDown(false);
        h.assertTrue(j.trabaja() && "trato".equals(j.receta()), "no empezó");
        com.codecinis.core.viva.Receta r = new com.codecinis.core.viva.Receta();
        r.nombre = "trato";
        j.clase.sale(j, r, 0, new ItemStack(Items.INK_SAC));
        h.assertTrue(j.lugares.de(1).size() == 1 && j.lugares.de(1).get(0).dato() == 2, "no quedó firmada");
        var quien = p.getGameProfile();
        p.server.getPlayerList().remove(p);
        ServerPlayer s = entra(h, quien);
        Vivas.de(s).avisa(Hecho.ANOCHECE, 1, null);
        h.assertTrue(h.getBlockState(a).getValue(CampfireBlock.LIT) && Vivas.de(s).lugares.de(1).get(0).dato() == 1, "no cumplió al anochecer");
        Vivas.de(s).avisa(Hecho.ANOCHECE, 1, null);
        h.assertTrue(!h.getBlockState(a).getValue(CampfireBlock.LIT) && Vivas.de(s).lugares.de(1).isEmpty(), "no se acabó a la segunda");
        fin(h, s);
    }

    @GameTest(template = SALA, batch = "segador", timeoutTicks = 300)
    public static void conjurosYAplazar(GameTestHelper h) {
        ServerPlayer p = con(h, 23);
        BlockPos a = new BlockPos(6, PISO, 9);
        h.setBlock(a, Blocks.STONE);
        mira(h, p, a);
        h.assertTrue(conjuro(p, 1, 1), "Firma no salió");
        Mob q = enemigo(h, 8, 9, 100);
        h.runAfterDelay(25, () -> h.setBlock(a, Blocks.AIR));
        h.runAfterDelay(50, () -> {
            h.assertTrue(q.hasEffect(MobEffects.GLOWING) && Vivas.de(p).lugares.vacio(), "no delató a quien estaba");
            mira(p, q.getEyePosition());
            h.assertTrue(conjuro(p, 0, 1), "Plazo no salió");
            float v = q.getHealth();
            h.runAfterDelay(105, () -> {
                h.assertTrue(q.getHealth() < v, "la herida no volvió");
                hechos(p, Hecho.PROPIO_A, 25);
                hechos(p, Hecho.HACE, 3);
                h.assertTrue(Vivas.de(p).vivo.rango() == 2, "rango " + Vivas.de(p).vivo.rango());
                p.setHealth(20);
                Vivas.pide(p, Accion.ORDENA);
                p.invulnerableTime = 0;
                p.hurt(p.damageSources().mobAttack(q), 6);
            });
            h.runAfterDelay(110, () -> h.assertTrue(p.getHealth() == 20, "no lo aplazó: " + p.getHealth()));
            h.runAfterDelay(215, () -> { h.assertTrue(p.getHealth() < 20 && p.isAlive(), "el golpe no llegó después"); fin(h, p); });
        });
    }
}
