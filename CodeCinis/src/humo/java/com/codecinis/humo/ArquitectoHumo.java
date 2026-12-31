package com.codecinis.humo;

import static com.codecinis.humo.Sala.*;

import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Boton;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Vivas;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class ArquitectoHumo {
    private static final int N = 3;
    private static void suelo(GameTestHelper h, ServerPlayer p, double x, double z) { mira(p, punto(h, x + .5, PISO, z + .5)); }

    /** Si el libro ofrece ese conjuro ahora: lo que pide antes de lanzarlo. */
    private static boolean alcanza(ServerPlayer p, int cual) {
        try {
            var m = com.codecinis.viva.ClaseViva.class.getDeclaredMethod("conjuros");
            m.setAccessible(true);
            var c = ((com.codecinis.viva.Conjuro[]) m.invoke(j(p).clase))[cual];
            return c.alcanza() == null || c.alcanza().alcanza(j(p));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest(template = "sima", batch = "arquitecto", timeoutTicks = 200)
    public static void arquitectoCierraYRigeLaLey(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 100);
        suelo(h, p, 4, 7); usa(p);
        suelo(h, p, 8, 7); usa(p);
        suelo(h, p, 8, 9); usa(p);
        mira(p, q);
        q.setSecondsOnFire(100);
        usa(p);
        igual(h, q.getHealth(), 100 - j(p).n("cierra", 5), "cerrar la figura");
        h.assertTrue(Estados.de(q) == Estado.SENALADO && !q.isOnFire(), "no quedó señalado, o siguió ardiendo donde nada arde");
        h.assertTrue(j(p).vivo.recuerda(Hecho.PROPIO_A) == 1, "no lo cuenta");
        // Con alguien a la vista, la primera vez El Ojo lo lee; otra vez, borra lo trazado.
        ordena(p);
        h.assertTrue(Boton.ORDENA.puede(Vivas.puede(j(p))) != Boton.Puede.FALTA, "leer con El Ojo borró el sello");
        ordena(p);
        h.assertTrue(Boton.ORDENA.puede(Vivas.puede(j(p))) == Boton.Puede.FALTA, "borrar no borró");
        fin(h, p);
    }

    @GameTest(template = "sima", batch = "arquitecto", timeoutTicks = 200)
    public static void arquitectoElCordelHaceTropezar(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 100);
        mira(p, q);
        golpe(p);
        float g = j(p).n("golpe", 6);
        igual(h, q.getHealth(), 100 - g, "el toque");
        h.assertTrue(Boton.ESPECIAL.puede(Vivas.puede(j(p))) == Boton.Puede.SI, "con un punto ya se puede tensar");
        h.runAfterDelay(9, () -> Vivas.pide(p, Vivas.Accion.ESPECIAL));
        h.runAfterDelay(12, () -> {
            igual(h, q.getHealth(), 100 - g - j(p).n("especial", 7), "el cordel");
            h.assertTrue(Estados.de(q) == Estado.SENALADO && q.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "no tropezó");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "arquitecto", timeoutTicks = 300)
    public static void arquitectoTrazaCaminando(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 3, 4);
        suelo(h, p, 3, 5);
        usaAgachado(p);
        h.assertTrue(j(p).trabaja(), "no empezó el oficio");
        int[][] e = {{9, 5}, {9, 10}, {3, 10}};
        for (int i = 0; i < 3; i++) {
            int k = i;
            h.runAfterDelay(5 + 10 * i, () -> { pone(h, p, e[k][0], e[k][1] - 1); suelo(h, p, e[k][0], e[k][1]); usa(p); });
        }
        h.runAfterDelay(40, () -> golpe(p));
        h.runAfterDelay(70, () -> Vivas.pide(p, Vivas.Accion.SUELTA));
        h.runAfterDelay(75, () -> golpe(p));
        Mob[] q = new Mob[1];
        h.runAfterDelay(80, () -> {
            Item hoja = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("codecinis", "hoja_de_plano"));
            h.assertTrue(hay(p, hoja) == 1 && j(p).lugares.de(1).size() == 4, "no salió la hoja, o no quedó el sello: " + j(p).lugares.de(1).size());
            ItemStack s = p.getInventory().items.stream().filter(x -> x.is(hoja)).findFirst().get();
            h.assertTrue(!s.getTag().getBoolean("girado") && s.getTag().getIntArray("esquinas").length == 8, "la hoja quedó mal: " + s.getTag());
            q[0] = enemigo(h, 6, 7, 100);
            q[0].setSecondsOnFire(100);
        });
        h.runAfterDelay(106, () -> {
            h.assertTrue(!q[0].isOnFire(), "en el sello trazado siguió ardiendo");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "arquitecto", timeoutTicks = 200)
    public static void arquitectoSusDosConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        h.assertTrue(pagina(p, 806) && pagina(p, 807), "no tiene sus páginas");
        // Sus dos páginas son ahora El Hilo y el Sello del Demonio. El Hilo pide un enemigo en la mira.
        mira(p, punto(h, 6.5, PISO + 1.6, 12));
        h.assertTrue(!alcanza(p, 0), "El Hilo se ofrece sin nadie a quien engañar");
        Mob q = enemigo(h, 6, 9, 100);
        mira(p, q);
        h.assertTrue(alcanza(p, 0) && conjuro(p, 0, 1), "El Hilo no salió");
        // El Sello no sella nada si nadie de una aldea aceptó antes un trato.
        h.assertTrue(!conjuro(p, 1, 1), "el Sello salió sin trato que sellar");
        fin(h, p);
    }
}
