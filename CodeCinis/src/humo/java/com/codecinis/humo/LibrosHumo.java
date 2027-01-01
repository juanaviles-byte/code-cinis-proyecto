package com.codecinis.humo;

import static com.codecinis.humo.AyudaObjetos.*;

import com.codecinis.core.libros.Libros;
import com.codecinis.core.libros.Libros.Ejemplar;
import com.codecinis.libros.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.gametest.*;
import net.minecraftforge.registries.ForgeRegistries;

/** Los libros del mundo: salen de su cofre, se leen, se guardan y se ponen en un mueble. Y los dos animales que muestran un mineral. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class LibrosHumo {
    private static List<Ejemplar> abre(GameTestHelper h, String tabla, int veces) {
        LootTable t = h.getLevel().getServer().getLootData().getLootTable(new ResourceLocation(tabla)); h.assertTrue(t != LootTable.EMPTY, "no esta " + tabla); List<Ejemplar> l = new ArrayList<>();
        for (int i = 0; i < veces; i++) for (ItemStack s : t.getRandomItems(new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(new BlockPos(6, 2, 6)))).create(LootContextParamSets.CHEST))) { Ejemplar e = LibroItem.cual(s); if (e != null) l.add(e); } return l;
    }
    /** Cada cofre da los de su lugar y ningun otro, y una casa da pocos. */
    @GameTest(template = SALA, batch = "libros_a", timeoutTicks = 100)
    public static void cadaCofreDaLosSuyos(GameTestHelper h) {
        for (String[] q : new String[][] {{"chests/igloo_chest", "iglu"}, {"chests/abandoned_mineshaft", "mina"}, {"chests/shipwreck_map", "naufragio_mapas"}, {"chests/stronghold_library", "biblioteca"}, {"chests/desert_pyramid", "piramide"}, {"chests/underwater_ruin_small", "ruina_chica"}, {"chests/pillager_outpost", "saqueadores"}, {"chests/ruined_portal", "portal"}, {"chests/buried_treasure", "tesoro"}}) {
            List<Ejemplar> l = abre(h, "minecraft:" + q[0], 60); h.assertTrue(l.size() > 5, q[0] + " dio " + l.size()); h.assertTrue(Libros.en(q[1]).containsAll(l), q[0] + " dio uno de otro lugar"); h.assertTrue(new HashSet<>(l).size() * 2 >= Math.min(l.size(), Libros.en(q[1]).size()), q[0] + " repite de mas"); /* el mundo de pruebas recuerda los de la vez anterior; la cuenta exacta la ve LibrosTest */
        }
        h.assertTrue(abre(h, "minecraft:chests/village/village_armorer", 30).isEmpty() && abre(h, "minecraft:chests/bastion_other", 30).isEmpty(), "salio donde no iba");
        int casa = abre(h, "codecinis:cofres/hogar/ropa", 300).size(); h.assertTrue(casa > 20 && casa < 90, "una casa da " + casa + " de 300"); h.assertTrue(abre(h, "codecinis:cofres/aldea/copias", 10).size() >= 6, "la casa de copias no da"); h.assertTrue(abre(h, "codecinis:chests/pulso/ysgrald", 40).stream().allMatch(e -> e.libro().num() == 34 || e.libro().num() == 70 && e.parte() == 1), "Ysgrald da otra cosa"); h.succeed();
    }
    /** Leerlo lo anota una vez, sigue en la mano y queda al volver a entrar. */
    @GameTest(template = SALA, batch = "libros_b", timeoutTicks = 100)
    public static void loLeidoQueda(GameTestHelper h) {
        ServerPlayer p = con(h, 3); p.getInventory().clearContent(); ItemStack s = LibroItem.de(new Ejemplar(Libros.de(44), 1)); p.setItemInHand(InteractionHand.MAIN_HAND, s); p.gameMode.useItem(p, p.level(), s, InteractionHand.MAIN_HAND);
        h.assertTrue(ConectaLibros.leidos(p).parte(Libros.de(44), 1) && !ConectaLibros.leidos(p).entero(Libros.de(44)) && p.getMainHandItem().getCount() == 1, "no quedo leido"); h.assertFalse(ConectaLibros.lee(p, new Ejemplar(Libros.de(44), 1)), "lo conto dos veces");
        var t = new net.minecraft.nbt.CompoundTag(); p.saveWithoutId(t); ServerPlayer q = con(h, 3); q.load(t); h.assertTrue(ConectaLibros.leidos(q).parte(Libros.de(44), 1), "se perdio al guardar"); h.succeed();
    }
    /** En el atril se lee sin sacarlo, agachado se saca, y entra en una estanteria tallada. */
    @GameTest(template = SALA, batch = "libros_c", timeoutTicks = 100)
    public static void enAtrilYEnRepisa(GameTestHelper h) {
        ServerPlayer p = con(h, 3); p.getInventory().clearContent(); BlockPos a = new BlockPos(6, 2, 6); h.setBlock(a, Blocks.LECTERN); pone(h, p, 6, 8); ItemStack s = LibroItem.de(new Ejemplar(Libros.de(35), 0)); p.setItemInHand(InteractionHand.MAIN_HAND, s);
        BlockHitResult r = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(a)), Direction.UP, h.absolutePos(a), false); p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, r); LecternBlockEntity b = (LecternBlockEntity) h.getBlockEntity(a); h.assertTrue(LibroItem.cual(b.getBook()) != null && p.getMainHandItem().isEmpty(), "no quedo en el atril");
        h.assertFalse(ConectaLibros.leidos(p).algo(Libros.de(35)), "leido de mas"); p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, r); h.assertTrue(ConectaLibros.leidos(p).algo(Libros.de(35)) && h.getBlockState(a).getValue(LecternBlock.HAS_BOOK), "no se leyo ahi");
        p.setShiftKeyDown(true); p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, r); p.setShiftKeyDown(false); h.assertTrue(!h.getBlockState(a).getValue(LecternBlock.HAS_BOOK) && p.getInventory().hasAnyOf(Set.of(ConectaLibros.LIBRO.get())), "no salio del atril");
        h.assertTrue(new ItemStack(ConectaLibros.LIBRO.get()).is(net.minecraft.tags.ItemTags.BOOKSHELF_BOOKS), "no entra en la repisa"); h.succeed();
    }
    private static void animal(GameTestHelper h, EntityType<? extends Animal> que, String veta, int hondo) {
        ServerLevel l = h.getLevel(); BlockPos v = h.absolutePos(new BlockPos(9, hondo, 9)); var antes = l.getBlockState(v); l.setBlockAndUpdate(v, ForgeRegistries.BLOCKS.getValue(new ResourceLocation("codecinis", veta)).defaultBlockState()); Animal a = h.spawn(que, new BlockPos(3, 2, 3)); a.setPersistenceRequired();
        // Otra prueba puede haber dejado una veta igual en una sala vecina: se aparta mientras elige y vuelve a su lugar.
        var suya = l.getBlockState(v); java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> ajenas = new java.util.HashMap<>(); l.setBlock(v, Blocks.STONE.defaultBlockState(), 2);
        for (BlockPos o; ajenas.size() < 500 && (o = Rastros.veta(l, a.blockPosition(), suya.getBlock(), 10, l.getMinBuildHeight(), l.getMaxBuildHeight())) != null; ) { ajenas.put(o, l.getBlockState(o)); l.setBlock(o, Blocks.STONE.defaultBlockState(), 2); } l.setBlock(v, suya, 2);
        boolean va = Rastros.empieza(l, a); ajenas.forEach((o, b) -> l.setBlock(o, b, 2)); BlockPos d = Rastros.va(a); System.out.println("DICE rastro: " + veta + " va=" + va + " veta=" + v + " hacia=" + d + " animal=" + a.blockPosition()); h.assertTrue(va && v.equals(d), "no lo encontro");
        h.runAfterDelay(140, () -> { double x = a.getX() - v.getX() - .5, z = a.getZ() - v.getZ() - .5; l.setBlockAndUpdate(v, antes); h.assertTrue(x * x + z * z < 9, "no llego: quedo a " + Math.sqrt(x * x + z * z)); a.discard(); h.succeed(); });
    }
    @GameTest(template = SALA, batch = "libros_d", timeoutTicks = 220) public static void elZorroEscarbaSobreElUmbrio(GameTestHelper h) { animal(h, EntityType.FOX, "veta_de_umbrio", 0); }
    @GameTest(template = SALA, batch = "libros_e", timeoutTicks = 220) public static void laAbejaPasaDeLargo(GameTestHelper h) { animal(h, EntityType.BEE, "veta_de_ambar_de_raiz", 0); }
}
