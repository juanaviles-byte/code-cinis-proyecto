package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import com.codecinis.lugares.Lugares;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Quien construye pide material y levanta algo de verdad, bloque por bloque, segun lo que la aldea necesita: un farol, un banco, una
 * barrica de agua, un huerto chico o una leñera. Busca suelo libre de la aldea y no toca lo que alguien puso.
 */
final class Obras {
    private record Paleta(Block poste, Block tabla, Block escalera, Block tronco, Item pide) { } private record Paso(int x, int y, int z, BlockState s) { }
    private static final int CUANTO = 12;
    private Obras() { }
    private static Paleta paleta(Tipo t) {
        return switch (t) { case DESIERTO -> new Paleta(Blocks.SANDSTONE_WALL, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE_STAIRS, Blocks.SMOOTH_SANDSTONE, Items.SANDSTONE); case SABANA -> new Paleta(Blocks.ACACIA_FENCE, Blocks.ACACIA_PLANKS, Blocks.ACACIA_STAIRS, Blocks.ACACIA_LOG, Items.ACACIA_PLANKS); case NIEVE, TAIGA -> new Paleta(Blocks.SPRUCE_FENCE, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_LOG, Items.SPRUCE_PLANKS); case COPAS -> new Paleta(Blocks.JUNGLE_FENCE, Blocks.JUNGLE_PLANKS, Blocks.JUNGLE_STAIRS, Blocks.JUNGLE_LOG, Items.JUNGLE_PLANKS); case ISLAS -> new Paleta(Blocks.BIRCH_FENCE, Blocks.BIRCH_PLANKS, Blocks.BIRCH_STAIRS, Blocks.BIRCH_LOG, Items.BIRCH_PLANKS); case HONGAL -> new Paleta(Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_LOG, Items.DARK_OAK_PLANKS); case PALAFITOS -> new Paleta(Blocks.MANGROVE_FENCE, Blocks.MANGROVE_PLANKS, Blocks.MANGROVE_STAIRS, Blocks.MANGROVE_LOG, Items.MANGROVE_PLANKS); case HERREROS, SOCAVON -> new Paleta(Blocks.COBBLED_DEEPSLATE_WALL, Blocks.POLISHED_DEEPSLATE, Blocks.COBBLED_DEEPSLATE_STAIRS, Blocks.STRIPPED_SPRUCE_LOG, Items.COBBLED_DEEPSLATE); case CERRO -> new Paleta(Blocks.COBBLESTONE_WALL, Blocks.STONE_BRICKS, Blocks.COBBLESTONE_STAIRS, Blocks.SPRUCE_LOG, Items.COBBLESTONE); case CASCADA -> new Paleta(Blocks.MOSSY_COBBLESTONE_WALL, Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.SPRUCE_LOG, Items.COBBLESTONE); default -> new Paleta(Blocks.OAK_FENCE, Blocks.OAK_PLANKS, Blocks.OAK_STAIRS, Blocks.OAK_LOG, Items.OAK_PLANKS); };
    }
    /** Lo que se ve de frente mirando a la plaza. {@code f}: hacia la plaza. */
    private static List<Paso> plano(String que, Tipo t, Direction f, boolean tierra) {
        Paleta p = paleta(t); List<Paso> l = new ArrayList<>(); BlockState luz = Blocks.LANTERN.defaultBlockState(), poste = p.poste.defaultBlockState(), banca = p.escalera.defaultBlockState().setValue(StairBlock.FACING, f.getOpposite());
        switch (que) {
            case "farol" -> { l.add(new Paso(0, 0, 0, p.tabla.defaultBlockState())); l.add(new Paso(0, 1, 0, poste)); l.add(new Paso(0, 2, 0, poste)); l.add(new Paso(0, 3, 0, luz)); }
            case "banco" -> { for (int x = -1; x <= 1; x++) l.add(new Paso(x, 0, 0, banca)); l.add(new Paso(-2, 0, 0, p.tabla.defaultBlockState())); l.add(new Paso(2, 0, 0, p.tabla.defaultBlockState())); l.add(new Paso(-2, 1, 0, Blocks.FLOWER_POT.defaultBlockState())); l.add(new Paso(2, 1, 0, luz)); }
            case "barrica" -> { l.add(new Paso(0, 0, 0, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3))); l.add(new Paso(1, 0, 0, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP))); l.add(new Paso(-1, 0, 0, poste)); l.add(new Paso(-1, 1, 0, poste)); l.add(new Paso(-1, 2, 0, luz)); }
            case "huerto" -> { if (tierra) { BlockState c = t == Tipo.NIEVE || t == Tipo.CERRO || t == Tipo.CALETA ? Blocks.POTATOES.defaultBlockState() : t == Tipo.TAIGA ? Blocks.CARROTS.defaultBlockState() : Blocks.WHEAT.defaultBlockState(); l.add(new Paso(0, -1, 0, Blocks.WATER.defaultBlockState())); for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (x != 0 || z != 0) { l.add(new Paso(x, -1, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7))); l.add(new Paso(x, 0, z, c)); } } else { l.add(new Paso(0, 0, 0, Blocks.CAMPFIRE.defaultBlockState())); l.add(new Paso(-1, 0, 0, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP))); l.add(new Paso(1, 0, 0, p.tabla.defaultBlockState())); } }
            case "lenera" -> { BlockState h = p.tronco.defaultBlockState(); if (h.hasProperty(BlockStateProperties.AXIS)) h = h.setValue(BlockStateProperties.AXIS, f.getAxis()); for (int x = -1; x <= 1; x++) l.add(new Paso(x, 0, 0, h)); l.add(new Paso(-2, 0, 0, poste)); l.add(new Paso(2, 0, 0, poste)); l.add(new Paso(-1, 1, 0, h)); l.add(new Paso(0, 1, 0, h)); l.add(new Paso(2, 1, 0, luz)); }
            default -> { }
        } return l;
    }
    /** De los pasos del plano al mundo: el lado largo va de costado a la plaza. */
    private static BlockPos en(BlockPos o, Paso q, Direction f) { return o.relative(f.getClockWise(), q.x).relative(f, q.z).above(q.y); }
    private static Direction hacia(Pueblo p, BlockPos b) { int x = p.campana.getX() - b.getX(), z = p.campana.getZ() - b.getZ(); return Math.abs(x) > Math.abs(z) ? x > 0 ? Direction.EAST : Direction.WEST : z > 0 ? Direction.SOUTH : Direction.NORTH; }

    static void habla(ServerLevel l, Pueblo p, Alguien a, Villager v, ServerPlayer j, int hoy) {
        if (!p.c.obra.isEmpty()) { Tratos.dice(j, v, "obra.en", "@codecinis.aldea.obra." + p.c.obra); return; } if (hoy - p.c.ultimaObra < 2) { Tratos.dice(j, v, "obra.descansa"); return; } int f = p.c.falta(); if (f < 0) f = l.random.nextInt(2) == 0 ? 4 : 3; String que = List.of("barrica", "huerto", "lenera", "farol", "banco").get(f); Item i = paleta(p.t()).pide; if (!j.getAbilities().instabuild && j.getInventory().countItem(i) < CUANTO) { Tratos.dice(j, v, "obra.pide", CUANTO, "@" + i.getDescriptionId(), "@codecinis.aldea.obra." + que); return; }
        BlockPos b = lugar(l, p, que); if (b == null) { Tratos.dice(j, v, "obra.sinlugar"); return; } if (!j.getAbilities().instabuild) j.getInventory().clearOrCountMatchingItems(s -> s.is(i), CUANTO, j.inventoryMenu.getCraftSlots()); p.c.obra = que; p.c.lugar = b.asLong(); p.c.paso = 0; p.c.cambio(); p.aporta(j, Cosa.values()[f], 4); com.codecinis.magic.Pago.acto(j, com.codecinis.magic.Pago.AYUDA); p.c.gesto(a.id, j.getUUID(), 3, "ayuda", hoy); Tratos.dice(j, v, "obra.si", "@codecinis.aldea.obra." + que); Tratos.suena(v, SoundEvents.VILLAGER_YES); com.codecinis.logros.Logros.hecho(j, "aldea_obra");
    }
    private static boolean suelo(BlockState s) { return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.TERRACOTTA) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY); }
    /** Suelo llano y libre cerca de la plaza: ni calle, ni puerta, ni lo que alguien puso. Si toda la aldea esta sobre tablas, sirven sus tablas. */
    private static BlockPos lugar(ServerLevel l, Pueblo p, String que) {
        BlockPos otro = null; boolean huerto = que.equals("huerto"); int an = que.equals("farol") ? 0 : que.equals("banco") || que.equals("lenera") ? 2 : 1, fondo = huerto ? 1 : 0;
        for (int i = 0; i < 260; i++) {
            double x = l.random.nextFloat() * 6.283, d = 5 + l.random.nextFloat() * (i < 120 ? 14 : 30); BlockPos b = Sitios.afuera(l, p, p.campana.getX() + (int) (Math.cos(x) * d), p.campana.getZ() + (int) (Math.sin(x) * d)); if (b == null || Lugares.de(l.getServer()).puesto(l, b)) continue; Direction f = hacia(p, b); boolean si = true, natural = true, tierra = true;
            for (int X = -an; X <= an && si; X++) for (int Z = -fondo; Z <= 1 && si; Z++) { BlockPos q = b.relative(f.getClockWise(), X).relative(f, Z); BlockState s = l.getBlockState(q.below()); boolean usa = Z <= fondo; for (int y = 0; y < (usa ? 4 : 2) && si; y++) { BlockState e = l.getBlockState(q.above(y)); si = usa ? (e.isAir() || e.canBeReplaced() && e.getFluidState().isEmpty()) && !p.c.adornos.contains(q.above(y).asLong()) : e.getCollisionShape(l, q.above(y)).isEmpty(); } if (!usa) continue; si &= s.isFaceSturdy(l, q.below(), Direction.UP) && !(s.getBlock() instanceof DirtPathBlock) && !(s.getBlock() instanceof FarmBlock); natural &= suelo(s); tierra &= s.is(BlockTags.DIRT); }
            if (!si) continue; for (BlockPos q : BlockPos.betweenClosed(b.offset(-an - 1, -1, -an - 1), b.offset(an + 1, 2, an + 1))) if (l.getBlockState(q).getBlock() instanceof DoorBlock || l.getBlockState(q).getBlock() instanceof LadderBlock) { si = false; break; } if (!si) continue; if (natural && (!huerto || tierra)) return b; if (natural || p.sitios.deLaAldea(b.below())) otro = b;
        } return otro;
    }

    /** Un bloque cada poco, si quien construye esta ahi. Si se corta en medio, sigue otro dia donde iba. */
    static void pasa(ServerLevel l, Pueblo p) {
        Comunidad c = p.c; if (c.obra.isEmpty() || p.sitios == null || !p.sitios.lista) return; BlockPos o = BlockPos.of(c.lugar); if (!com.codecinis.mas.Cargado.esta(l, o)) return; Direction f = hacia(p, o); boolean tierra = c.obra.equals("huerto") && (c.paso > 0 ? l.getBlockState(o.below()).is(Blocks.WATER) : tierra(l, o)); List<Paso> son = plano(c.obra, p.t(), f, tierra); if (son.isEmpty()) { c.obra = ""; return; }
        Villager v = null; for (Villager x : p.estan) if (x.isAlive() && !x.isSleeping() && !x.isTrading() && !x.isBaby() && p.de(x) != null && Faenas.de(x) == null && (p.de(x).rol == Rol.CONSTRUYE || v == null && p.de(x).rol == Rol.TALLER)) v = x; if (v == null || l.isNight() || l.isRaining() && !p.t().hondo()) return; Vida.Plan q = Vida.plan(v.getUUID()); BlockPos a = Sitios.pisa(l, o.relative(f, 2)); if (a == null) a = o.relative(f, 2); if (q == null || !q.por.equals("obra")) { Vida.manda(v, Vida.ir(a, Vec3.atCenterOf(o), .55, paleta(p.t()).pide, l.getGameTime() + 200, "obra")); return; } q.hasta = l.getGameTime() + 200; if (!q.llego && v.distanceToSqr(Vec3.atCenterOf(o)) > 16) return;
        if (c.paso < son.size()) { Paso k = son.get(c.paso++); c.cambio(); BlockPos b = en(o, k, f); BlockState e = l.getBlockState(b); boolean piso = k.y < 0; if (piso ? e.is(BlockTags.DIRT) || e.getBlock() instanceof FarmBlock : e.isAir() || e.canBeReplaced()) { if (k.s.canSurvive(l, b) || piso) l.setBlock(b, Block.updateFromNeighbourShapes(k.s, l, b), 3); l.playSound(null, b, k.s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, .8F, 1); v.swing(InteractionHand.MAIN_HAND, true); q.mira = Vec3.atCenterOf(b); } return; }
        int hoy = Memoria.dia(l.getServer()); c.anota("obra", c.obra, hoy, 6); int i = List.of("barrica", "huerto", "lenera", "farol", "banco").indexOf(c.obra); c.obra = ""; c.ultimaObra = hoy; c.aporta(null, Math.max(0, i), 8, hoy); p.medida = -1; Vida.suelta(v); v.playSound(SoundEvents.VILLAGER_CELEBRATE, 1, v.getVoicePitch()); p.avisa(l.getServer()); com.codecinis.senales.Senales.emite(l, com.codecinis.senales.Senal.Que.ALEGRIA, com.codecinis.senales.Senal.Medio.GENTE, o, .7F, "obra", v);
    }
    private static boolean tierra(ServerLevel l, BlockPos o) { for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (!l.getBlockState(o.offset(x, -1, z)).is(BlockTags.DIRT)) return false; return true; }
}
