package com.codecinis.humo;

import static com.codecinis.humo.AyudaObjetos.*;

import com.codecinis.aldeas.hogar.Hogares;
import com.codecinis.core.hogar.Amoblador;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.*;

/** En las casas caben dos: puertas dobles, escaleras de verdad hasta cada cama, y las que ya estaban en un mundo tambien se arreglan. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class CasasHumo {
    private static BoundingBox pone(ServerLevel l, String id, BlockPos b, Rotation g) {
        var r = new ResourceLocation(id); var t = l.getStructureManager().getOrCreate(r); var s = new StructurePlaceSettings().setRotation(g).setIgnoreEntities(true); BoundingBox bb = t.getBoundingBox(s, b); for (BlockPos p : BlockPos.betweenClosed(bb.minX() - 4, bb.minY(), bb.minZ() - 4, bb.maxX() + 4, bb.minY(), bb.maxZ() + 4)) l.setBlock(p, Blocks.STONE.defaultBlockState(), 18);
        t.placeInWorld(l, b, b, s, l.random, 18); Hogares.olvidala(new BlockPos(bb.minX(), bb.minY(), bb.minZ())); Hogares.suelta(l, r, b, g); return bb;
    }
    private static void saca(ServerLevel l, BoundingBox b) { l.getEntitiesOfClass(net.minecraft.world.entity.decoration.HangingEntity.class, AABB.of(b).inflate(5)).forEach(net.minecraft.world.entity.Entity::discard); for (BlockPos p : BlockPos.betweenClosed(b.minX() - 4, b.minY(), b.minZ() - 4, b.maxX() + 4, b.maxY(), b.maxZ() + 4)) l.setBlock(p, Blocks.AIR.defaultBlockState(), 18); l.getEntitiesOfClass(ItemEntity.class, AABB.of(b).inflate(5)).forEach(ItemEntity::discard); }

    /** Cada casa: como nace ahora, como era, y arreglada desde lo que era. Tiene que dar lo mismo, girada para cualquier lado. */
    @GameTest(template = SALA, batch = "casas_a", timeoutTicks = 1200) public static void lasCasasViejasQuedanComoLasNuevas(GameTestHelper h) {
        ServerLevel l = h.getLevel(); BlockPos o = h.absolutePos(new BlockPos(6, 0, 6)).atY(150); List<String> son = new ArrayList<>(new TreeSet<>(Hogares.conEnsanche())); int[] va = {0}; h.assertTrue(son.size() > 270, "solo " + son.size());
        h.onEachTick(() -> { for (int k = 0; k < 6 && va[0] < son.size(); k++) { String id = son.get(va[0]); BoundingBox b = pone(l, id, o, Rotation.values()[va[0]++ % 4]); l.getEntitiesOfClass(ItemEntity.class, AABB.of(b).inflate(6)).forEach(ItemEntity::discard); BlockPos m = new BlockPos(b.minX(), b.minY(), b.minZ()); Map<BlockPos, BlockState> era = new HashMap<>(); for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) era.put(p.immutable(), l.getBlockState(p));
            h.assertTrue(!Hogares.faltaAncho(l, m), id + ": nueva y dice que le falta"); Hogares.angosta(l, m); h.assertTrue(Hogares.faltaAncho(l, m), id + ": angosta y no lo nota"); int n = Hogares.ensancha(l, m); int mal = 0; String cual = ""; for (var e : era.entrySet()) { BlockState x = l.getBlockState(e.getKey()); if (x.getBlock() != e.getValue().getBlock() && !(x.isAir() && e.getValue().isAir())) { mal++; cual = e.getValue() + " quedo " + x; } } h.assertTrue(mal == 0, id + ": " + mal + " distintos, " + cual + ", arreglos " + n); h.assertTrue(l.getEntitiesOfClass(ItemEntity.class, AABB.of(b).inflate(3)).isEmpty(), id + ": solto " + l.getEntitiesOfClass(ItemEntity.class, AABB.of(b).inflate(3)).stream().map(x -> x.getItem() + "@" + x.blockPosition().subtract(m) + " " + x.tickCount).toList()); saca(l, b); Hogares.olvidala(m); } });
        h.succeedWhen(() -> h.assertTrue(va[0] >= son.size(), "van " + va[0]));
    }
    /** Si alguien puso algo suyo justo ahi, ese arreglo no se hace. */
    @GameTest(template = SALA, batch = "casas_b", timeoutTicks = 100) public static void loQueAlguienCambioNoSeToca(GameTestHelper h) {
        ServerLevel l = h.getLevel(); BlockPos o = h.absolutePos(new BlockPos(6, 0, 6)).atY(150); BoundingBox b = pone(l, "codecinis:aldea/llanura/casa_a", o, Rotation.NONE); BlockPos m = new BlockPos(b.minX(), b.minY(), b.minZ()); BlockPos p = null; for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) if (l.getBlockState(q).getBlock() instanceof DoorBlock && l.getBlockState(q).getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) { Hogares.angosta(l, m); boolean sigue = l.getBlockState(q).getBlock() instanceof DoorBlock; Hogares.ensancha(l, m); if (!sigue) { p = q.immutable(); break; } }
        h.assertTrue(p != null, "no hallo la hoja nueva"); Hogares.angosta(l, m); l.setBlock(p, Blocks.DIAMOND_BLOCK.defaultBlockState(), 18); Hogares.ensancha(l, m); h.assertTrue(l.getBlockState(p).is(Blocks.DIAMOND_BLOCK), "se llevo lo de alguien"); saca(l, b); Hogares.olvidala(m); h.succeed();
    }
    /** Amoblada, desde cada cama se sale caminando a la calle, tambien desde el piso de arriba. Y adentro sigue habiendo cosas. */
    @GameTest(template = SALA, batch = "casas_c", timeoutTicks = 9000) public static void deCadaCamaSeSale(GameTestHelper h) {
        ServerLevel l = h.getLevel(); BlockPos o = h.absolutePos(new BlockPos(6, 0, 6)).atY(150); String[] son = {"caleta/alcaldia_a", "llanura/casa_a", "llanura/casa_b", "herreros/casa_c", "herreros/taberna", "copas/alta", "copas/copias", "copas/casa_b", "hongal/alta", "hongal/casa_a", "nieve/casa_d", "islas/taberna_2", "desierto/casa_e", "taiga/casa_g"}; int[] va = {0, 0, 0, 0, 0}; BoundingBox[] b = {null}; Hogares.prueba = x -> new com.codecinis.core.hogar.Quien("siembra", List.of("ordenada", "tierna"), 2, 1, 0, List.of(), 20, 12345L, List.of("cocina"));
        h.onEachTick(() -> { if (va[0] >= son.length) return; if (b[0] == null) { Amoblador.deADos = va[4] == 0; b[0] = pone(l, "codecinis:aldea/" + son[va[0]], o, Rotation.values()[va[0] % 4]); Hogares.hazlas(l); va[1] = 0; return; } BlockPos m = new BlockPos(b[0].minX(), b[0].minY(), b[0].minZ()); if (!Hogares.que(m).contains("estado 2") && !Hogares.que(m).contains("estado 3")) { h.assertTrue(++va[1] < 400, son[va[0]] + " no termina: " + Hogares.que(m)); return; }
            String q = Hogares.que(m); int n = Integer.parseInt(q.replaceAll(".* bloques (\\d+) .*", "$1")); va[2 + va[4]] += n; if (va[4] == 0) { int camas = 0; BlockPos fuera = new BlockPos(b[0].minX() - 3, b[0].minY() + 1, b[0].minZ() - 3);  for (BlockPos p : BlockPos.betweenClosed(b[0].minX(), b[0].minY(), b[0].minZ(), b[0].maxX(), b[0].maxY(), b[0].maxZ())) { BlockState s = l.getBlockState(p); if (!(s.getBlock() instanceof BedBlock) || s.getValue(BedBlock.PART) != BedPart.HEAD) continue; camas++; Villager v = EntityType.VILLAGER.create(l); BlockPos pie = null; for (BlockPos z : BlockPos.betweenClosed(p.offset(-2, 0, -2), p.offset(2, 0, 2))) if (pie == null && l.getBlockState(z).getCollisionShape(l, z).max(Direction.Axis.Y) < .2 && l.getBlockState(z.above()).getCollisionShape(l, z.above()).isEmpty() && l.getBlockState(z.below()).isFaceSturdy(l, z.below(), Direction.UP) && z.distManhattan(p) <= 2) pie = z.immutable(); h.assertTrue(pie != null, son[va[0]] + " cama sin lado " + p); v.moveTo(pie.getX() + .5, pie.getY(), pie.getZ() + .5); v.setOnGround(true); v.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).setBaseValue(100); l.addFreshEntity(v); ((net.minecraft.world.entity.ai.navigation.GroundPathNavigation) v.getNavigation()).setCanOpenDoors(true); v.getNavigation().setMaxVisitedNodesMultiplier(20); var c = v.getNavigation().createPath(fuera, 1); boolean si = c != null && c.canReach(); v.discard(); if (!si) { BlockPos z0 = new BlockPos(b[0].minX() - 3, b[0].minY(), b[0].minZ() - 3); for (int y : new int[] {1, 2}) { System.out.println("DICE c piso " + y); for (int z = 0; z < b[0].getZSpan() + 6; z++) { StringBuilder t = new StringBuilder("DICE c |"); for (int x = 0; x < b[0].getXSpan() + 6; x++) { BlockPos g = z0.offset(x, y, z); BlockState w = l.getBlockState(g); t.append(c != null && c.getEndNode() != null && c.getEndNode().asBlockPos().equals(g) ? 'X' : g.equals(fuera) ? 'F' : w.isAir() ? '.' : w.getBlock() instanceof DoorBlock ? 'D' : w.getBlock() instanceof StairBlock ? '/' : w.getCollisionShape(l, g).isEmpty() ? ',' : w.isCollisionShapeFullBlock(l, g) ? '#' : 'o'); } System.out.println(t); } } } h.assertTrue(si, son[va[0]] + ": de la cama " + p.subtract(m).toShortString() + " no se sale a " + fuera.subtract(m).toShortString() + " camino " + (c == null ? "nada" : c.getEndNode())); }
                System.out.println("DICE casa " + son[va[0]] + " camas " + camas + " cosas " + n); }
            saca(l, b[0]); Hogares.olvidala(m); b[0] = null; if (va[4] == 0) va[4] = 1; else { va[4] = 0; va[0]++; } });
        h.succeedWhen(() -> { h.assertTrue(va[0] >= son.length, "van " + va[0]); Amoblador.deADos = true; Hogares.prueba = null; System.out.println("DICE cosas de a dos " + va[2] + " sin eso " + va[3]); h.assertTrue(va[2] * 100 >= va[3] * 75, "quedaron peladas: " + va[2] + " de " + va[3]); });
    }
    /** Tres trigos en fila son pan y tres canas son papel; el cordel se hace en columna. */
    @GameTest(template = SALA, batch = "casas_d", timeoutTicks = 40) public static void elPanEsPan(GameTestHelper h) {
        h.assertTrue(fila(h, Items.WHEAT, true).is(Items.BREAD), "el trigo dio " + fila(h, Items.WHEAT, true)); h.assertTrue(fila(h, Items.SUGAR_CANE, true).is(Items.PAPER), "la cana dio " + fila(h, Items.SUGAR_CANE, true)); for (Item i : List.of(Items.WHEAT, Items.SUGAR_CANE, Items.VINE, Items.KELP)) h.assertTrue(fila(h, i, false).getCount() == 3 && fila(h, i, false).getDescriptionId().endsWith("cordel_de_fibra"), i + " en columna dio " + fila(h, i, false)); h.succeed();
    }
    private static ItemStack fila(GameTestHelper h, Item i, boolean acostada) { var c = new net.minecraft.world.inventory.TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) { @Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int k) { return ItemStack.EMPTY; } @Override public boolean stillValid(net.minecraft.world.entity.player.Player p) { return true; } }, 3, 3); for (int k = 0; k < 3; k++) c.setItem(acostada ? 3 + k : 1 + k * 3, new ItemStack(i)); return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, c, h.getLevel()).map(r -> r.assemble(c, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY); }
}
