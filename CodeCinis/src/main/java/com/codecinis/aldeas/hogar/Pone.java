package com.codecinis.aldeas.hogar;

import com.codecinis.core.hogar.Bloque;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.AABB;

/** Pasa de lo que dicen los datos a bloques de verdad, y al reves: si lo que hay sigue siendo lo que se puso. */
final class Pone {
    private static final Map<String, BlockState> HECHO = new java.util.concurrent.ConcurrentHashMap<>(); static final String MARCA = "cc_hogar"; private static final int CALLADO = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private Pone() { }

    /** «barrel[facing=up]» a un estado. Lo que ese bloque no tenga se ignora: asi una silla de otro mod sirve igual. */
    static BlockState estado(String s) {
        return HECHO.computeIfAbsent(s, k -> { int c = k.indexOf('['); ResourceLocation r = ResourceLocation.tryParse(c < 0 ? k : k.substring(0, c)); if (r == null || !BuiltInRegistries.BLOCK.containsKey(r)) return Blocks.AIR.defaultBlockState(); Block b = BuiltInRegistries.BLOCK.get(r); BlockState e = b.defaultBlockState(); if (c >= 0) for (String x : k.substring(c + 1, k.length() - 1).split(",")) { String[] q = x.split("="); Property<?> p = b.getStateDefinition().getProperty(q[0]); if (p != null && q.length > 1) e = con(e, p, q[1]); } return e; });
    }
    private static <T extends Comparable<T>> BlockState con(BlockState e, Property<T> p, String v) { return p.getValue(v).map(x -> e.setValue(p, x)).orElse(e); }

    static boolean marco(String b) { return b.startsWith(Bloque.MARCO); }
    private static Direction mira(String b) { int i = b.indexOf("facing="); if (i < 0) return Direction.UP; int j = i + 7; while (j < b.length() && Character.isLetter(b.charAt(j))) j++; Direction d = Direction.byName(b.substring(i + 7, j)); return d == null ? Direction.UP : d; }

    /** Lo pone callado, sin avisar a los vecinos. Verdadero si quedo. */
    static boolean pone(ServerLevel l, BlockPos p, String b, String extra, long semilla) {
        if (marco(b)) return cuelga(l, p, mira(b), extra, semilla); BlockState e = estado(b); if (e.isAir() || !l.setBlock(p, e, CALLADO)) return false; llena(l, p, e, extra, semilla); return true;
    }
    private static void llena(ServerLevel l, BlockPos p, BlockState e, String extra, long semilla) {
        if (!e.hasBlockEntity()) return; BlockEntity q = l.getBlockEntity(p);
        if (q instanceof RandomizableContainerBlockEntity c && extra != null && extra.startsWith("cofre:")) c.setLootTable(new ResourceLocation("codecinis", "cofres/hogar/" + extra.substring(6)), semilla ^ p.asLong());
        // Lo que se ve lleno tiene que tener algo: si no, el juego lo borra solo.
        else if (q instanceof ChiseledBookShelfBlockEntity c) { for (int i = 0; i < 6; i++) if (e.getValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(i))) c.setItem(i, new ItemStack(Items.BOOK)); }
        else if (q instanceof BrewingStandBlockEntity c) for (int i = 0; i < 3; i++) if (e.getValue(BrewingStandBlock.HAS_BOTTLE[i])) c.setItem(i, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER));
    }
    private static boolean cuelga(ServerLevel l, BlockPos p, Direction d, String extra, long semilla) {
        if (extra == null || !extra.startsWith("item:")) return false; ResourceLocation r = ResourceLocation.tryParse(extra.substring(5)); if (r == null || !BuiltInRegistries.ITEM.containsKey(r)) return false; ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(r));
        // Las herramientas colgadas estan usadas: cuentan algo y no regalan nada.
        if (s.isDamageableItem()) s.setDamageValue((int) (s.getMaxDamage() * (.72 + Math.floorMod(semilla ^ p.asLong(), 22) / 100.))); ItemFrame f = new ItemFrame(l, p, d); f.setInvisible(true); f.setSilent(true); f.setItem(s, false); f.setSilent(false); if (d == Direction.UP && !(s.isDamageableItem())) f.setRotation((int) Math.floorMod(semilla * 31 ^ p.asLong(), 8)); f.addTag(MARCA); return f.survives() && l.addFreshEntity(f);
    }
    /** Une cercas, muros y escaleras con lo que tienen al lado. Falso si algo no se sostiene: entonces se saca. */
    static boolean une(ServerLevel l, BlockPos p, String b) {
        if (marco(b)) return true; BlockState e = l.getBlockState(p); if (e.isAir()) return true; if (!e.canSurvive(l, p)) { l.setBlock(p, Blocks.AIR.defaultBlockState(), CALLADO); return false; } BlockState n = Block.updateFromNeighbourShapes(e, l, p); if (n != e && !n.isAir()) l.setBlock(p, n, CALLADO); return true;
    }

    // ------------------------------------------------------------------ si sigue siendo suyo

    /** Lo que hay ahi sigue siendo lo que se puso, y nadie metio mano adentro. */
    static boolean suyo(ServerLevel l, BlockPos p, String b, String extra) {
        if (marco(b)) return marcoDe(l, p, mira(b), extra) != null; BlockState e = estado(b), h = l.getBlockState(p); if (h.getBlock() != e.getBlock() || !igual(e, h)) return false;
        if (l.getBlockEntity(p) instanceof RandomizableContainerBlockEntity c) { CompoundTag t = c.saveWithoutMetadata(); return t.contains("LootTable") || extra == null && t.getList("Items", 10).isEmpty(); } return true;
    }
    /** Lo que cambia solo no cuenta: a donde se une, si se abrio, cuanta agua queda. */
    private static final Set<String> SOLO = Set.of("shape", "north", "south", "east", "west", "up", "down", "open", "occupied", "level", "waterlogged", "powered", "distance", "bottom", "persistent", "connected", "lit", "type", "half", "triggered", "lock");
    private static boolean igual(BlockState a, BlockState b) { for (Property<?> p : a.getProperties()) if (!SOLO.contains(p.getName()) && b.hasProperty(p) && !a.getValue(p).equals(b.getValue(p))) return false; return true; }
    static ItemFrame marcoDe(ServerLevel l, BlockPos p, Direction d, String extra) { for (ItemFrame f : l.getEntitiesOfClass(ItemFrame.class, new AABB(p).inflate(.1), x -> x.getTags().contains(MARCA) && x.getPos().equals(p) && x.getDirection() == d)) { ItemStack s = f.getItem(); if (!s.isEmpty() && extra != null && extra.equals("item:" + BuiltInRegistries.ITEM.getKey(s.getItem()).getPath())) return f; } return null; }
    /** Lo saca sin soltar nada al suelo. Solo se llama si {@link #suyo}. */
    static void saca(ServerLevel l, BlockPos p, String b, String extra) { if (marco(b)) { ItemFrame f = marcoDe(l, p, mira(b), extra); if (f != null) f.discard(); return; } BlockEntity q = l.getBlockEntity(p); /* sin esto el cofre reparte su botin al irse */ if (q instanceof RandomizableContainerBlockEntity c) c.setLootTable(null, 0); if (q instanceof net.minecraft.world.Clearable c) c.clearContent(); l.setBlock(p, Blocks.AIR.defaultBlockState(), CALLADO); }
}
