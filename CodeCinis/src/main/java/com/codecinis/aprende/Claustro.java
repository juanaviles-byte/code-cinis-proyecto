package com.codecinis.aprende;

import net.minecraft.core.*;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** Un claustro redondo: al medio, un patio con agua; alrededor, una puerta por mecanica y, detras de cada una, su propio jardin. */
final class Claustro extends Mapa {
    private static final int ARCO = 25, BORDE = 54; private final int n; private final java.util.List<Leccion> son; /** El patio es un tablero. */ private final boolean tablero;
    Claustro(ServerLevel l, BlockPos o, java.util.List<Leccion> son, boolean tablero) { super(l, o); this.son = son; n = son.size(); this.tablero = tablero; }

    /** Cuantos pasos a un lado del eje de su estacion esta ese punto, y cual es. */
    private int cual(double x, double z) { double a = Math.atan2(-x, z); return Math.floorMod((int) Math.round((a - Math.PI) * n / Mth.TWO_PI), n); }
    private double entre(double x, double z) { double a = (Math.atan2(-x, z) - Math.PI) * n / Mth.TWO_PI; return .5 - Math.abs(a - Math.round(a)); }

    @Override void arma() {
        for (int x = -BORDE - 8; x <= BORDE + 8; x++) for (int z = -BORDE - 8; z <= BORDE + 8; z++) {
            double d = Math.sqrt(x * x + z * z), orilla = BORDE + 6 - ruido(x, z, 9) * 6 - d; if (orilla < -.5) continue; int h = d < BORDE - 3 ? -1 : (int) Math.round(Mth.lerp(suave(orilla / 7), -4, -1));
            columna(x, z, h, piso(x, z, d, h), (h < -1 ? Blocks.SAND : Blocks.DIRT).defaultBlockState(), Blocks.STONE);
            // Entre un jardin y otro, un seto; al fondo, uno mas alto.
            if (d > ARCO + 1 && d < BORDE - 4) { double lado = entre(x, z) * d * Mth.TWO_PI / n; if (lado < .8 && d < BORDE - 5) seto(x, z, 3); else if (d > BORDE - 6.2) seto(x, z, 4); else if (lado > 2 && d > ARCO + 3) flor(x, z, d); }
        }
        patio(); for (int i = 0; i < n; i++) { puerta(i); jardin(i); }
        for (int i = 0; i < n; i++) { double a = Lugar.angulo(i, n) + Math.PI / n; int x = (int) Math.round(-Math.sin(a) * (BORDE - 1)), z = (int) Math.round(Math.cos(a) * (BORDE - 1)); p(x, -1, z, Blocks.DIRT); p(x, 0, z, Blocks.AIR); planta(i % 3 == 0 ? TreeFeatures.CHERRY : i % 3 == 1 ? TreeFeatures.OAK : TreeFeatures.BIRCH, x, 0, z); }
    }
    private BlockState piso(int x, int z, double d, int h) {
        if (h < -2) return Blocks.SAND.defaultBlockState(); if (d > BORDE - 4) return Blocks.GRASS_BLOCK.defaultBlockState();
        // El patio: anillos de piedra con rayos hacia cada puerta.
        if (tablero && d > 7 && d < ARCO - 1) return (Math.floorMod(Math.floorDiv(x + 1, 3) + Math.floorDiv(z + 1, 3), 2) == 0 ? Blocks.CALCITE : Blocks.POLISHED_DEEPSLATE).defaultBlockState();
        if (d <= ARCO + 1.5) { boolean rayo = (.5 - entre(x, z)) * d * Mth.TWO_PI / n < 1.3 && d > 7; int q = (int) d; return (rayo ? uno(Blocks.CALCITE, Blocks.POLISHED_DIORITE, Blocks.CALCITE) : q == 7 || q == 16 || q >= ARCO ? Blocks.POLISHED_ANDESITE : d < 7 ? uno(Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS) : d < 16 ? uno(Blocks.STONE_BRICKS, Blocks.ANDESITE, Blocks.STONE_BRICKS) : ruido(x, z, 4) > .55 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK).defaultBlockState(); }
        double lado = (.5 - entre(x, z)) * d * Mth.TWO_PI / n; int i = cual(x, z); if (d < 33 && lado < 1.4) return uno(Blocks.GRAVEL, Blocks.STONE_BRICKS, Blocks.GRAVEL).defaultBlockState(); Vec3 c = Lugar.CLAUSTRO.centro(BlockPos.ZERO, i, n); double e = Math.sqrt((x + .5 - c.x) * (x + .5 - c.x) + (z + .5 - c.z) * (z + .5 - c.z));
        return (e < 2.6 ? Blocks.POLISHED_ANDESITE : Blocks.GRASS_BLOCK).defaultBlockState();
    }
    private void seto(int x, int z, int alto) { int h = alto - r.nextInt(2); for (int y = 0; y < h; y++) p(x, y, z, uno(Blocks.OAK_LEAVES, Blocks.OAK_LEAVES, Blocks.AZALEA_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)); }
    private void flor(int x, int z, double d) { if (r.nextInt(9) != 0 || !hay(x, -1, z).is(Blocks.GRASS_BLOCK)) return; double lado = entre(x, z) * d * Mth.TWO_PI / n; /* el medio queda despejado: ahi se practica */ if (lado < 3.6) p(x, 0, z, uno(Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.FERN)); else if (d > BORDE - 8.5) p(x, 0, z, Blocks.GRASS); }

    private void patio() {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) { double d = Math.sqrt(x * x + z * z); if (d > 4.3) continue; if (d > 3.3) { p(x, 0, z, Blocks.STONE_BRICK_SLAB); p(x, -1, z, Blocks.STONE_BRICKS); } else { p(x, -2, z, Blocks.PRISMARINE_BRICKS); p(x, -1, z, Blocks.WATER); } }
        p(0, -1, 0, Blocks.STONE_BRICKS); for (int y = 0; y < 3; y++) p(0, y, 0, y == 2 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICK_WALL); p(0, 3, 0, Blocks.CAMPFIRE); for (Direction d : Direction.Plane.HORIZONTAL) p(d.getStepX(), 2, d.getStepZ(), Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, d.getOpposite()).setValue(StairBlock.HALF, Half.TOP));
        for (int i = 0; i < 8; i++) { double a = Math.PI / 8 + i * Math.PI / 4; int x = (int) Math.round(Math.sin(a) * 11.5), z = (int) Math.round(Math.cos(a) * 11.5); for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) p(x + u, 0, z + v, u == 0 && v == 0 ? Blocks.ROOTED_DIRT.defaultBlockState() : Blocks.STONE_BRICK_SLAB.defaultBlockState()); p(x, -1, z, Blocks.DIRT); p(x, 0, z, Blocks.GRASS_BLOCK); if (i % 2 == 0) { p(x, 1, z, Blocks.AIR); planta(TreeFeatures.AZALEA_TREE, x, 1, z); } else { p(x, 1, z, Blocks.OAK_FENCE); p(x, 2, z, Blocks.OAK_FENCE); p(x, 3, z, lampara(true, false)); } }
        letrero(0, 0, 5, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 0), DyeColor.ORANGE, "codecinis.aprende.sala.1", "codecinis.aprende.sala.2", "codecinis.aprende.sala.3", "codecinis.aprende.sala.4");
    }
    /** Dos pilares, su dintel, el nombre y la lampara que dice si ya se hizo. */
    private void puerta(int i) {
        double a = Lugar.angulo(i, n), fx = -Math.sin(a), fz = Math.cos(a), dx = -fz, dz = fx; String id = son.get(i).id;
        for (int s = -1; s <= 1; s += 2) for (int y = 0; y < 4; y++) { int x = (int) Math.round(fx * ARCO + dx * s * 3), z = (int) Math.round(fz * ARCO + dz * s * 3); p(x, y, z, y == 0 || y == 3 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS); if (y == 0) p(x, -1, z, Blocks.STONE_BRICKS); }
        for (double k = -3; k <= 3; k += .5) p((int) Math.round(fx * ARCO + dx * k), 4, (int) Math.round(fz * ARCO + dz * k), Blocks.STONE_BRICKS); for (double k = -3.6; k <= 3.6; k += .5) p((int) Math.round(fx * ARCO + dx * k), 5, (int) Math.round(fz * ARCO + dz * k), Blocks.STONE_BRICK_SLAB);
        int cx = (int) Math.round(fx * ARCO), cz = (int) Math.round(fz * ARCO); p(cx, 3, cz, lampara(false, true));
        // El nombre mira al patio, a la altura de los ojos.
        int lx = (int) Math.round(fx * (ARCO - 1) + dx * 3), lz = (int) Math.round(fz * (ARCO - 1) + dz * 3); letrero(lx, 0, lz, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, Math.floorMod((int) Math.round((Math.toDegrees(a) + 180) / 22.5), 16)), DyeColor.ORANGE, "codecinis.aprende.sala.puerta" , "codecinis.aprende.l." + id);
    }
    static void enciende(ServerLevel l, BlockPos o, int i, int de) { double a = Lugar.angulo(i, de); l.setBlock(o.offset((int) Math.round(-Math.sin(a) * ARCO), 3, (int) Math.round(Math.cos(a) * ARCO)), lampara(true, true), 3); }
    /** Algo de cada oficio al fondo de su jardin, para reconocerlo de lejos. */
    private void jardin(int i) {
        double a = Lugar.angulo(i, n), fx = -Math.sin(a), fz = Math.cos(a), dx = -fz, dz = fx; BlockState[] q = switch (son.get(i).id) {
            case "libro" -> t(Blocks.BOOKSHELF, Blocks.LECTERN, Blocks.BOOKSHELF); case "brasa" -> t(Blocks.MAGMA_BLOCK, Blocks.CAMPFIRE, Blocks.MAGMA_BLOCK); case "caminos" -> t(Blocks.CARTOGRAPHY_TABLE, Blocks.LODESTONE, Blocks.CARTOGRAPHY_TABLE); case "gente" -> t(Blocks.HAY_BLOCK, Blocks.BELL, Blocks.HAY_BLOCK);
            case "herrero" -> t(Blocks.SMITHING_TABLE, Blocks.BLAST_FURNACE, Blocks.GRINDSTONE); case "yunque" -> t(Blocks.IRON_BLOCK, Blocks.CHIPPED_ANVIL, Blocks.COPPER_BLOCK); case "caldero" -> t(Blocks.BREWING_STAND, Blocks.CAULDRON, Blocks.BARREL); case "materia" -> t(Blocks.CHISELED_DEEPSLATE, Blocks.CUT_COPPER, Blocks.CHISELED_DEEPSLATE);
            case "edicto" -> t(Blocks.POLISHED_DEEPSLATE, Blocks.LECTERN, Blocks.CALCITE); case "piezas" -> t(Blocks.CALCITE, Blocks.QUARTZ_PILLAR, Blocks.POLISHED_DEEPSLATE); case "trato" -> t(Blocks.HAY_BLOCK, Blocks.CARTOGRAPHY_TABLE, Blocks.BARREL); case "mesa" -> t(Blocks.POLISHED_DEEPSLATE, Blocks.CARTOGRAPHY_TABLE, Blocks.CALCITE); case "defensa" -> t(Blocks.TARGET, Blocks.BELL, Blocks.TARGET); case "partes" -> t(Blocks.BONE_BLOCK, Blocks.LOOM, Blocks.BONE_BLOCK); case "cartas" -> t(Blocks.BOOKSHELF, Blocks.ENCHANTING_TABLE, Blocks.BOOKSHELF); case "duelo" -> t(Blocks.TARGET, Blocks.NOTE_BLOCK, Blocks.TARGET); case "arcanos" -> t(Blocks.AMETHYST_BLOCK, Blocks.CANDLE, Blocks.AMETHYST_BLOCK);
            case "viajes" -> t(Blocks.LODESTONE, Blocks.JUKEBOX, Blocks.LODESTONE); case "carga" -> t(Blocks.BARREL, Blocks.CHEST, Blocks.BARREL); case "escucha" -> t(Blocks.MOSS_BLOCK, Blocks.JUKEBOX, Blocks.MOSS_BLOCK); default -> t(Blocks.MOSSY_COBBLESTONE, Blocks.SOUL_LANTERN, Blocks.MOSSY_COBBLESTONE); };
        for (int k = -1; k <= 1; k++) { int x = (int) Math.round(fx * (BORDE - 7.4) + dx * k * 2), z = (int) Math.round(fz * (BORDE - 7.4) + dz * k * 2); p(x, -1, z, Blocks.STONE_BRICKS); p(x, 0, z, q[k + 1]); }
        for (int s = -1; s <= 1; s += 2) { int x = (int) Math.round(fx * 45 + dx * s * 5), z = (int) Math.round(fz * 45 + dz * s * 5); p(x, 0, z, Blocks.OAK_FENCE); p(x, 1, z, lampara(true, false)); }
    }
    private static BlockState[] t(Block... b) { BlockState[] s = new BlockState[b.length]; for (int i = 0; i < b.length; i++) s[i] = b[i].defaultBlockState(); return s; }
}
