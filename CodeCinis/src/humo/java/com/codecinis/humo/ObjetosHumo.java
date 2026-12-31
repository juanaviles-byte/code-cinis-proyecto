package com.codecinis.humo;

import static com.codecinis.humo.AyudaObjetos.*;

import com.codecinis.objetos.CosaItem;
import com.codecinis.objetos.Cosas;
import com.codecinis.objetos.InstrumentoItem;
import com.codecinis.soberano.ClaseDePrueba;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Vivas;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class ObjetosHumo {
    private static void lleva(ServerPlayer p, ItemStack s) { p.getInventory().clearContent(); p.setItemInHand(InteractionHand.MAIN_HAND, s); p.getCooldowns().removeCooldown(s.getItem()); }
    private static void l2(ServerPlayer p) { p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND); }
    private static void pega(ServerPlayer p, LivingEntity q) { q.invulnerableTime = 0; p.attack(q); }
    private static boolean hay(String n) { return ForgeRegistries.ITEMS.containsKey(Cosas.id(n)); }

    /** Todos registrados una vez, cada instrumento con su receta, y ninguna receta tapa a otra. */
    @GameTest(template = SALA, batch = "obj_a", timeoutTicks = 100)
    public static void objetosEstanYSeFabrican(GameTestHelper h) {
        int ins = 0, cosas = 0;
        var todas = h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        for (Item i : Cosas.todos()) {
            if (i instanceof InstrumentoItem) {
                ins++;
                CraftingRecipe mia = todas.stream().filter(r -> r.getId().equals(ForgeRegistries.ITEMS.getKey(i))).findFirst().orElse(null);
                h.assertTrue(mia != null && mia.getResultItem(h.getLevel().registryAccess()).is(i), "sin receta: " + i);
                var mesa = new net.minecraft.world.inventory.TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
                    @Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int n) { return ItemStack.EMPTY; }
                    @Override public boolean stillValid(net.minecraft.world.entity.player.Player p) { return true; }
                }, 3, 3);
                int ancho = mia instanceof net.minecraft.world.item.crafting.ShapedRecipe f ? f.getWidth() : 3;   // un dibujo de dos columnas no llena la fila
                for (int k = 0; k < mia.getIngredients().size(); k++) if (!mia.getIngredients().get(k).isEmpty()) mesa.setItem(k / ancho * 3 + k % ancho, mia.getIngredients().get(k).getItems()[0].copy());
                long calzan = todas.stream().filter(r -> r.matches(mesa, h.getLevel())).count();
                h.assertTrue(mia.matches(mesa, h.getLevel()) && calzan == 1, i + ": calzan " + calzan + " recetas");
            } else if (i instanceof CosaItem) cosas++;
        }
        System.out.println("DICE objetos: " + ins + " instrumentos con receta, " + cosas + " cosas de oficio");
        h.assertTrue(ins >= 6, "faltan instrumentos");
        h.succeed();
    }

    /** Toma el aspecto del rango, lo conserva prestado y en otra mano no pega ni responde como suyo. */
    @GameTest(template = SALA, batch = "obj_b", timeoutTicks = 200)
    public static void objetosCrecenConSuDueno(GameTestHelper h) {
        int n = Vivas.elegibles().get(0).numero, otra = Vivas.elegibles().get(1).numero;
        ServerPlayer p = con(h, n), q = con(h, otra);
        pone(h, q, 9, 6);
        Item i = ForgeRegistries.ITEMS.getValue(Cosas.id(Vivas.clase(n).nombre));
        h.assertTrue(i instanceof InstrumentoItem, "no hay instrumento de " + Vivas.clase(n).nombre);
        lleva(p, new ItemStack(i));
        h.assertTrue(Vivas.clase(n).suArma(p.getMainHandItem()) && !Vivas.clase(otra).suArma(p.getMainHandItem()), "su arma no es su arma");
        rango(p, 2);
        // En el juego esto lo mueve la conexión del jugador; el de prueba no tiene, y su mochila no avanzaba.
        for (int t = 1; t < 135; t++) h.runAfterDelay(t, () -> { p.doTick(); q.doTick(); });
        h.runAfterDelay(45, () -> {
            h.assertTrue(Cosas.aspecto(p.getMainHandItem()) == 1, "en Fragua no cambió: " + Cosas.aspecto(p.getMainHandItem()));
            rango(p, 4);
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(Cosas.aspecto(p.getMainHandItem()) == 2, "en Ceniza no cambió");
            lleva(q, p.getMainHandItem().copy());
        });
        h.runAfterDelay(135, () -> {
            h.assertTrue(Cosas.aspecto(q.getMainHandItem()) == 2, "prestado perdió su aspecto");
            l2(q);
            h.assertTrue(q.getCooldowns().isOnCooldown(i) && q.getMainHandItem().getCount() == 1, "prestado no contestó");
            fin(h, p, q);
        });
    }

    /** Un golpe deja el estado de quien lo hizo, sin daño de más, y lo completa el otro, no quien lo usó. */
    @GameTest(template = SALA, batch = "obj_c", timeoutTicks = 300)
    public static void objetosDeUnGolpe(GameTestHelper h) {
        int n = Vivas.elegibles().get(0).numero, otra = Vivas.elegibles().get(1).numero;
        ServerPlayer p = con(h, n), q = con(h, otra);
        Mob m = enemigo(h, 6, 7, 200, p);
        firme(m, 1);
        mira(p, m);
        pone(h, q, 5, 6);
        h.runAfterDelay(20, () -> {
            lleva(p, Cosas.de("prenda_saldada", 0));
            p.getMainHandItem().setCount(3);
            float v = m.getHealth();
            pega(p, m);
            h.assertTrue(Estados.de(m) == Estado.QUEBRADO, "no quedó Quebrado: " + Estados.de(m));
            h.assertTrue(p.getMainHandItem().getCount() == 2, "no se gastó una");
            h.assertTrue(v - m.getHealth() <= 1.01F, "suma daño: " + (v - m.getHealth()));
            pega(p, m);
            h.assertTrue(p.getMainHandItem().getCount() == 2 && Estados.de(m) == Estado.QUEBRADO, "se gastó dos veces o se completó solo");
        });
        h.runAfterDelay(60, () -> {
            h.assertTrue(Estados.de(m) == Estado.QUEBRADO, "duró menos de dos segundos");
            pega(p, m);
            h.assertTrue(p.getMainHandItem().getCount() == 2, "tapó un estado ya puesto");
            m.invulnerableTime = 0;
            Vivas.de(q).hiere(m, 2);
            h.assertTrue(Estados.de(m) == null, "el otro no lo completó");
            // A quien no es enemigo, nada.
            Mob vaca = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(8, PISO, 8));
            p.getCooldowns().removeCooldown(p.getMainHandItem().getItem());
            pega(p, vaca);
            h.assertTrue(p.getMainHandItem().getCount() == 2 && Estados.de(vaca) == null, "se gastó en una vaca");
            l2(p);
            h.assertTrue(p.getMainHandItem().getCount() == 2, "L2 la gastó");
        });
        h.runAfterDelay(80, () -> {
            // Sin una clase de estas, el efecto simple.
            h.assertTrue(ClaseDePrueba.cambia(q, 42), "no cambió de clase");
            Mob w = enemigo(h, 8, 5, 100, q);
            lleva(q, Cosas.de("prenda_saldada", 2));
            pega(q, w);
            h.assertTrue(w.hasEffect(MobEffects.WEAKNESS) && q.getMainHandItem().isEmpty(), "sin clase viva no hizo nada");
            fin(h, p, q);
        });
    }

    /** El trapo toma el olor de quien toca y después dice dónde hay otro. No se gasta ni se duplica. */
    @GameTest(template = SALA, batch = "obj_d", timeoutTicks = 200)
    public static void objetosTrapo(GameTestHelper h) {
        ServerPlayer p = con(h, Vivas.elegibles().get(0).numero);
        Mob vaca = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, PISO, 8));
        ItemStack t = Cosas.de("trapo_con_rastro", 0);
        t.setCount(2);
        lleva(p, t);
        l2(p);
        h.assertTrue(p.getMainHandItem().getCount() == 2, "limpio se gastó");
        h.runAfterDelay(5, () -> {
            p.interactOn(vaca, InteractionHand.MAIN_HAND);
            int total = 0, con = 0;
            for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
                ItemStack s = p.getInventory().getItem(k);
                if (!(s.getItem() instanceof CosaItem)) continue;
                total += s.getCount();
                if (s.hasTag() && "minecraft:cow".equals(s.getTag().getString(CosaItem.PRESA)) && Cosas.aspecto(s) == 1) con += s.getCount();
            }
            h.assertTrue(total == 2 && con == 1, "trapos: " + total + ", con olor: " + con);
        });
        h.runAfterDelay(40, () -> {
            for (int k = 0; k < 9; k++) if (p.getInventory().getItem(k).hasTag()) p.getInventory().selected = k;
            h.assertTrue(p.getMainHandItem().hasTag(), "no quedó en la barra");
            l2(p);
            h.assertTrue(p.getMainHandItem().getCount() == 1 && p.getCooldowns().isOnCooldown(p.getMainHandItem().getItem()), "oler no contestó");
            fin(h, p);
        });
    }

    /** De lanzar: hasta tres enemigos, y sin nadie no se gasta. */
    @GameTest(template = SALA, batch = "obj_e", timeoutTicks = 200)
    public static void objetosDeLanzar(GameTestHelper h) {
        if (!hay("capsula")) { h.succeed(); return; }
        ServerPlayer p = con(h, Vivas.elegibles().get(0).numero);
        pone(h, p, 6, 2);
        lleva(p, Cosas.de("capsula", 1));
        p.getMainHandItem().setCount(4);
        p.setYRot(0); p.setXRot(-89);
        l2(p);
        h.assertTrue(p.getMainHandItem().getCount() == 4, "al cielo se gastó");
        Mob[] m = new Mob[4];
        for (int i = 0; i < 4; i++) m[i] = enemigo(h, 5 + i % 2, 9 + i / 2, 100, p);
        h.runAfterDelay(40, () -> {
            mira(p, m[0]);
            l2(p);
            int n = 0;
            for (Mob x : m) if (Estados.de(x) == Estado.QUEBRADO) n++;
            h.assertTrue(n == 3 && p.getMainHandItem().getCount() == 3, "alcanzó a " + n + ", quedan " + p.getMainHandItem().getCount());
            fin(h, p);
        });
    }

    /** De respirar: cura, quita un mal, respalda al compañero; a quien está sano, nada. */
    @GameTest(template = SALA, batch = "obj_f", timeoutTicks = 200)
    public static void objetosDeRespirar(GameTestHelper h) {
        if (!hay("sahumerio")) { h.succeed(); return; }
        ServerPlayer p = con(h, Vivas.elegibles().get(0).numero), q = con(h, Vivas.elegibles().get(1).numero);
        pone(h, q, 6, 8);
        lleva(p, Cosas.de("sahumerio", 0));
        p.getMainHandItem().setCount(5);
        l2(p);
        h.assertTrue(p.getMainHandItem().getCount() == 5, "sano se gastó");
        p.setHealth(8);
        l2(p);
        h.assertTrue(p.getHealth() == 12 && p.getMainHandItem().getCount() == 4, "no curó: " + p.getHealth());
        h.runAfterDelay(40, () -> {
            q.setHealth(6);
            q.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
            p.interactOn(q, InteractionHand.MAIN_HAND);
            h.assertTrue(q.getHealth() == 10 && !q.hasEffect(MobEffects.POISON) && Estados.de(q) == Estado.RESPALDADO && p.getMainHandItem().getCount() == 3, "al compañero: " + q.getHealth() + " " + Estados.de(q));
            fin(h, p, q);
        });
    }

    /** Un oficio perfecto deja uno para regalar; uno a medias, no. Ninguna clase recibe lo de otra. */
    @GameTest(template = SALA, batch = "obj_h", timeoutTicks = 200)
    public static void objetosSobraUno(GameTestHelper h) {
        StringBuilder dice = new StringBuilder();
        for (var l : Vivas.elegibles()) {
            var en = ObjetosHumo.class.getResourceAsStream("/data/codecinis/oficios/" + Vivas.clase(l.numero).nombre + ".json");
            if (en == null) continue;
            var r = com.codecinis.core.viva.Receta.lee(new java.io.InputStreamReader(en, java.nio.charset.StandardCharsets.UTF_8)).get(0);
            ServerPlayer p = con(h, l.numero);
            Cosas.sobra(Vivas.de(p), r, 1, false);
            int antes = cosas(p);
            Cosas.sobra(Vivas.de(p), r, 2, false);
            int van = cosas(p);
            h.assertTrue(antes == 0 && van <= 1, l.titulo + ": " + antes + " y " + van);
            if (van == 1) dice.append(l.titulo).append(", ");
            p.server.getPlayerList().remove(p);
        }
        System.out.println("DICE objetos: sobra uno en " + dice);
        h.succeed();
    }
    private static int cosas(ServerPlayer p) {
        int n = 0;
        for (int k = 0; k < p.getInventory().getContainerSize(); k++) if (p.getInventory().getItem(k).getItem() instanceof CosaItem) n += p.getInventory().getItem(k).getCount();
        return n;
    }

    /** Falla 1 del Revisor: con tres prendas y algo que le deben, al saldar otra sale una sola, y siguen siendo tres. */
    @GameTest(template = SALA, batch = "obj_j", timeoutTicks = 100)
    public static void objetosPrendaNoSeDuplica(GameTestHelper h) throws ReflectiveOperationException {
        if (Vivas.clase(16) == null) { h.succeed(); return; }
        for (boolean leDeben : new boolean[] {false, true}) {
            ServerPlayer p = con(h, 16);
            Object suyo = Vivas.de(p).suyo;
            Class<?> dueno = Vivas.clase(16).getClass(), debe = null, cosa = null;
            for (Class<?> c : dueno.getDeclaredClasses()) {
                if (c.getSimpleName().equals("Debe")) debe = c;
                if (c.getSimpleName().equals("Cosa")) cosa = c;
            }
            var f = suyo.getClass().getDeclaredField("prendas");
            f.setAccessible(true);
            @SuppressWarnings("unchecked") java.util.List<Object> prendas = (java.util.List<Object>) f.get(suyo);
            Object[] que = cosa.getEnumConstants();
            prendas.clear();
            for (int k = 0; k < 3; k++) prendas.add(que[k]);
            if (leDeben) {
                f = suyo.getClass().getDeclaredField("leDeben");
                f.setAccessible(true);
                f.set(suyo, new ItemStack(net.minecraft.world.item.Items.WHEAT, 2));
            }
            var hace = debe.getDeclaredConstructor();
            hace.setAccessible(true);
            Object d = hace.newInstance();
            f = debe.getDeclaredField("que");
            f.setAccessible(true);
            f.set(d, que[3]);
            var salda = dueno.getDeclaredMethod("salda", com.codecinis.viva.Portador.class, debe, net.minecraft.world.phys.Vec3.class);
            salda.setAccessible(true);
            salda.invoke(null, Vivas.de(p), d, p.position());
            h.assertTrue(prendas.size() == 3 && prendas.get(0) == que[1] && prendas.get(2) == que[3], (leDeben ? "le deben" : "sin deuda a favor") + ": quedaron " + prendas);
            h.assertTrue(cosas(p) == 1, (leDeben ? "le deben" : "sin deuda a favor") + ": salieron " + cosas(p));
            p.server.getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** El sahumerio con nombre cura el doble a quien lo lleva escrito, y lo normal a los demás. */
    @GameTest(template = SALA, batch = "obj_i", timeoutTicks = 200)
    public static void objetosConNombre(GameTestHelper h) {
        ServerPlayer p = con(h, Vivas.elegibles().get(0).numero), q = con(h, Vivas.elegibles().get(1).numero);
        pone(h, q, 6, 8);
        ItemStack s = Cosas.para(q);
        s.setCount(3);
        lleva(p, s);
        p.setHealth(5);
        q.setHealth(5);
        l2(p);
        h.assertTrue(p.getHealth() == 9, "a otro: " + p.getHealth());
        h.runAfterDelay(40, () -> {
            q.setHealth(5);
            p.interactOn(q, InteractionHand.MAIN_HAND);
            h.assertTrue(q.getHealth() == 13 && p.getMainHandItem().getCount() == 1, "a él: " + q.getHealth());
            fin(h, p, q);
        });
    }

    /** Lo que cuesta llevar uno en la mano. */
    @GameTest(template = SALA, batch = "obj_g", timeoutTicks = 100)
    public static void objetosCuestan(GameTestHelper h) {
        ServerPlayer p = con(h, Vivas.elegibles().get(0).numero);
        ItemStack s = new ItemStack(ForgeRegistries.ITEMS.getValue(Cosas.id(Vivas.de(p).clase.nombre)));
        lleva(p, s);
        for (int i = 0; i < 20000; i++) s.getItem().inventoryTick(s, p.level(), p, 0, true);
        long a = System.nanoTime();
        for (int i = 0; i < 100000; i++) s.getItem().inventoryTick(s, p.level(), p, 0, true);
        System.out.println("DICE objetos: " + (System.nanoTime() - a) / 100000 + " nanosegundos por tick en la mano");
        fin(h, p);
    }
}
