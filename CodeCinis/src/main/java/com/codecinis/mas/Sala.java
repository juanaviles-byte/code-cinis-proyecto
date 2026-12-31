package com.codecinis.mas;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.Heightmap;

/** La sala de llegada: todos los muebles listos, un cofre por sistema y un patio cercado para probar. Se levanta una sola vez. */
final class Sala {
    private static final int AX = 11, AZ = 9, PATIO = 23;
    private final ServerLevel l; private final BlockPos o; private final Random az = new Random(43);
    private final boolean corta;
    private Sala(ServerLevel l, BlockPos o, boolean corta) { this.l = l; this.o = o; this.corta = corta; }

    static BlockPos levanta(ServerLevel l, boolean corta) {
        BlockPos s = l.getSharedSpawnPos(); int alto = 0, n = 0;
        for (int x = -AX; x <= AX; x += 5) for (int z = -AZ - PATIO; z <= AZ; z += 5) { alto += l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s.getX() + x, s.getZ() + z); n++; }
        int y = Math.max(l.getSeaLevel() + 2, alto / n); BlockPos o = new BlockPos(s.getX(), y, s.getZ()); new Sala(l, o, corta).arma(); l.setDefaultSpawnPos(o.offset(0, 0, 5), 180); return o;
    }

    /** Una sala que ya estaba: los carteles se enceran, para que tocarlos no los abra, y se suman los muebles nuevos si su lugar sigue vacio. */
    static void alDia(ServerLevel l, BlockPos o, boolean corta) {
        for (BlockPos b : BlockPos.betweenClosed(o.offset(-AX, 0, -AZ), o.offset(AX, 2, AZ))) if (l.getBlockEntity(b) instanceof SignBlockEntity g && !g.isWaxed()) { g.setWaxed(true); g.setChanged(); }
        if (corta) return; Sala s = new Sala(l, o, false); if (l.getBlockState(o.offset(-3, 0, -6)).isAir()) s.p(-3, 0, -6, s.mira(com.codecinis.metal.vivo.Terminal.PERCHA.get(), Direction.SOUTH)); if (l.getBlockState(o.offset(3, 0, -6)).isAir()) s.p(3, 0, -6, s.mira(com.codecinis.metal.vivo.Terminal.PILA.get(), Direction.SOUTH));
    }

    private void p(int x, int y, int z, BlockState b) { l.setBlock(o.offset(x, y, z), b, 2); }
    private void p(int x, int y, int z, Block b) { p(x, y, z, b.defaultBlockState()); }
    private BlockState mira(Block b, Direction d) { return b.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, d); }

    private void arma() {
        // Primero se limpia el aire y se afirma el piso, tambien bajo el patio.
        for (int x = -AX - 1; x <= AX + 1; x++) for (int z = -AZ - PATIO - 1; z <= AZ + 5; z++) {
            for (int y = 0; y <= 14; y++) if (!l.getBlockState(o.offset(x, y, z)).isAir()) p(x, y, z, Blocks.AIR);
            boolean sala = z >= -AZ && z <= AZ && Math.abs(x) <= AX; p(x, -1, z, sala ? ((x + z & 1) == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES) : Blocks.GRASS_BLOCK);
            for (int y = -2; y >= -9; y--) { BlockState b = l.getBlockState(o.offset(x, y, z)); if (b.isAir() || !b.getFluidState().isEmpty() || b.canBeReplaced()) p(x, y, z, y == -2 ? Blocks.DIRT : Blocks.STONE); }
        }
        for (int x = -AX; x <= AX; x++) for (int z = -AZ; z <= AZ; z++) {
            boolean muro = Math.abs(x) == AX || Math.abs(z) == AZ, pilar = Math.abs(x) == AX && Math.abs(z) % 4 == 1 || Math.abs(z) == AZ && Math.abs(x) % 5 == 1;
            if (muro) for (int y = 0; y < 6; y++) p(x, y, z, pilar ? Blocks.STRIPPED_DARK_OAK_LOG : y == 0 ? Blocks.POLISHED_DEEPSLATE : (y == 2 || y == 3) && az.nextInt(3) > 0 && !(Math.abs(z) == AZ) ? Blocks.TINTED_GLASS : az.nextInt(5) == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS);
            p(x, 6, z, muro ? Blocks.DARK_OAK_PLANKS : (x + 22) % 5 == 1 || z == 0 ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.GLASS);
            if (!muro && (x + 25) % 5 == 0 && Math.abs(z) % 5 == 0) { p(x, 5, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true)); if (z != 0) p(x, 6, z, Blocks.DARK_OAK_PLANKS); }
        }
        for (int z = -7; z <= AZ - 1; z++) for (int x = -1; x <= 1; x++) p(x, 0, z, x == 0 ? Blocks.ORANGE_CARPET : Blocks.GRAY_CARPET);
        // Dos puertas: al mundo, al sur; al patio, al norte.
        for (int z : new int[] {-AZ, AZ}) for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) p(x, y, z, Blocks.AIR);
        p(0, 0, -7, Blocks.AIR);
        // El fondo: Pedestal, altar y Fogon, que necesita alto horno, yunque y agua a cinco bloques.
        p(-5, 0, -6, DesdeCero.bloque("pedestal_de_resonancia")); p(5, 0, -6, mira(Registro.ALTAR.get(), Direction.SOUTH));
        p(-8, 0, -7, mira(Blocks.BLAST_FURNACE, Direction.SOUTH)); p(-7, 0, -7, mira(Blocks.ANVIL, Direction.SOUTH)); p(-9, 0, -6, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3)); p(-9, 0, -4, mira(Blocks.FURNACE, Direction.EAST)); p(-9, 0, -3, Blocks.SMITHING_TABLE); p(-9, 0, -2, Blocks.CRAFTING_TABLE);
        p(8, 0, -7, Blocks.ENCHANTING_TABLE); p(9, 0, -5, mira(Blocks.LECTERN, Direction.WEST)); p(9, 0, -4, Blocks.BOOKSHELF); p(9, 1, -4, Blocks.BOOKSHELF);
        if (!corta) p(-3, 0, -6, mira(com.codecinis.metal.vivo.Terminal.PERCHA.get(), Direction.SOUTH)); if (!corta) p(3, 0, -6, mira(com.codecinis.metal.vivo.Terminal.PILA.get(), Direction.SOUTH));
        // El atril al medio, la mesa de costura al este, la siembra y la fogata.
        p(0, 0, 0, mira(Registro.ATRIL.get(), Direction.SOUTH)); p(9, 0, -1, mira(Registro.MESA.get(), Direction.WEST)); p(9, 0, 1, mira(Blocks.LOOM, Direction.WEST));
        p(-9, 0, 1, DesdeCero.bloque("cama_de_siembra")); p(-9, 0, 3, Blocks.CAMPFIRE); p(6, 0, 0, Blocks.BREWING_STAND); p(6, 0, 3, Blocks.CAMPFIRE); p(6, 1, 3, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3)); p(7, 0, 3, Blocks.SPRUCE_SLAB); p(7, 0, 4, Registro.MORTERO.get()); letrero(5, 0, 3, "Caldero", "y mortero");
        p(8, 0, 6, Blocks.WHITE_BED.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST).setValue(BedBlock.PART, BedPart.FOOT)); p(9, 0, 6, Blocks.WHITE_BED.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST).setValue(BedBlock.PART, BedPart.HEAD));
        // Un cofre por sistema, contra la pared sur, con su letrero.
        String[][] c = {
            {"-9", "Brasa y libro", "charcoal*64", "ink_sac*32", "paper*32", "amethyst_shard*32", "copper_ingot*32", "candle*16", "book*8", "codecinis:sintonizador_de_resonancia", "codecinis:pedestal_de_resonancia*2", "codecinis:frasco_gris*2", "codecinis:matraz_de_presion*8", "glowstone_dust*32", "experience_bottle*64"},
            {"-7", "Fogón e Ingeniero", "iron_ingot*64", "copper_ingot*64", "gold_ingot*64", "iron_block*16", "copper_block*16", "coal*64", "lava_bucket", "water_bucket", "cauldron*2", "anvil*2", "blast_furnace*2", "smithing_table", "redstone*64"},
            {"-5", "Hongos", "codecinis:espora_de_esbirro*16", "codecinis:cama_de_siembra*4", "bone_meal*64", "brown_mushroom*32", "red_mushroom*32", "mycelium*32", "podzol*32", "apple*32", "cooked_beef*32", "honey_bottle*8", "cod*16", "water_bucket"},
            {"-3", "Cartas y arcanos", "codecinis:carta_en_blanco*16", "codecinis:mazo", "codecinis:altar_de_arcanos", "wheat*32", "carrot*32", "wheat_seeds*32", "bone*32", "paper*64", "ink_sac*32"},
            {"3", "Partes y cuerpos", "shears", "shears", "string*64", "codecinis:mesa_de_costura", "iron_ingot*32", "copper_ingot*32", "amethyst_shard*16", "mossy_cobblestone*32", "saddle"},
            {"5", "Materia viva", "codecinis:ceniza_viva*64", "codecinis:brasa_viva*32", "codecinis:vaho*32", "codecinis:espora_viva*32", "codecinis:savia_viva*32", "tnt*16", "flint_and_steel", "water_bucket", "sand*32"},
            {"7", "Armas y comida", "glass_bottle*32", "honey_bottle*4", "milk_bucket", "blaze_powder*8", "sugar*32", "glowstone_dust*16", "spider_eye*8", "feather*16", "snowball*16", "red_mushroom*8", "netherite_sword", "bow", "arrow*64", "arrow*64", "shield", "iron_helmet", "iron_chestplate", "iron_leggings", "iron_boots", "netherite_pickaxe", "iron_axe", "cooked_beef*64", "golden_apple*16", "torch*64", "oak_planks*64", "ladder*32"},
            {"9", "Para probar", "zombie_spawn_egg*16", "skeleton_spawn_egg*16", "creeper_spawn_egg*8", "spider_spawn_egg*16", "enderman_spawn_egg*8", "wither_skeleton_spawn_egg*8", "blaze_spawn_egg*8", "phantom_spawn_egg*8", "hoglin_spawn_egg*4", "ravager_spawn_egg*2", "wolf_spawn_egg*8", "sheep_spawn_egg*8", "horse_spawn_egg*4", "villager_spawn_egg*4", "slime_spawn_egg*8", "drowned_spawn_egg*8"}};
        for (String[] s : c) {
            int x = Integer.parseInt(s[0]); p(x, 0, AZ - 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
            if (l.getBlockEntity(o.offset(x, 0, AZ - 1)) instanceof BarrelBlockEntity b) { int k = 0; for (int i = 2; i < s.length && k < 27; i++) { String[] q = s[i].split("\\*"); ItemStack it = DesdeCero.objeto(q[0].contains(":") ? q[0] : "minecraft:" + q[0]); if (it.isEmpty()) continue; int hay = q.length > 1 ? Integer.parseInt(q[1]) : 1; it.setCount(Math.min(hay, it.getMaxStackSize())); b.setItem(k++, it); } b.setCustomName(Component.literal(s[1])); }
            p(x, 1, AZ - 1, mira(Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH));
            if (l.getBlockEntity(o.offset(x, 1, AZ - 1)) instanceof SignBlockEntity g) { String[] w = s[1].split(" (?=\\S+$)"); SignText t = new SignText().setHasGlowingText(true).setColor(DyeColor.ORANGE); for (int i = 0; i < w.length; i++) t = t.setMessage(i + 1, Component.literal(w[i])); g.setText(t, true); g.setWaxed(true); g.setChanged(); }
        }
        letrero(-5, 0, -5, "Pedestal", "y Fogón"); letrero(5, 0, -5, "Altar de", "arcanos"); letrero(0, 0, 1, "Elige tu clase", "aquí");
        letrero(8, 0, -1, "Mesa de", "costura"); letrero(-8, 0, 1, "Siembra", "de hongos");
        // El patio: cercado, con antorchas y una fila de materia viva.
        for (int x = -AX; x <= AX; x++) for (int z = -AZ - PATIO; z < -AZ; z++) { boolean b = Math.abs(x) == AX || z == -AZ - PATIO; if (b) { p(x, 0, z, Blocks.COBBLED_DEEPSLATE_WALL); p(x, 1, z, Blocks.DARK_OAK_FENCE); if ((x + z) % 6 == 0) p(x, 2, z, Blocks.LANTERN); } }
        for (int i = 0; i < 5; i++) { int x = -8 + i * 4; for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) p(x + a, 0, -AZ - PATIO + 4 + b, a == 0 && b == 0 ? Blocks.AIR.defaultBlockState() : Blocks.STONE_BRICK_SLAB.defaultBlockState()); BlockState m = DesdeCero.bloque(new String[] {"ceniza_viva", "brasa_viva", "barro_de_ceniza", "espora_viva", "savia_viva"}[i]); if (!m.isAir()) l.setBlock(o.offset(x, 0, -AZ - PATIO + 4), m, 3); }
        for (int z = AZ + 1; z <= AZ + 5; z++) for (int x = -1; x <= 1; x++) p(x, -1, z, Blocks.DEEPSLATE_BRICKS);
        // Una subida suave hacia el mundo, si el terreno queda mas alto.
        for (int z = AZ + 6; z <= AZ + 22; z++) for (int x = -3; x <= 3; x++) { int y = (z - AZ - 5) / 2; for (int k = y; k < y + 12; k++) if (!l.getBlockState(o.offset(x, k, z)).isAir()) p(x, k, z, Blocks.AIR); if (l.getBlockState(o.offset(x, y - 1, z)).canBeReplaced()) { if (l.getBlockState(o.offset(x, -1, z)).isAir()) continue; } p(x, y - 1, z, Math.abs(x) <= 1 ? Blocks.DEEPSLATE_BRICKS : Blocks.GRASS_BLOCK); if ((z - AZ - 5) % 2 == 1 && Math.abs(x) <= 1) p(x, y, z, Blocks.DEEPSLATE_BRICK_SLAB); }
        l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(o).inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
    }
    private void letrero(int x, int y, int z, String... w) { p(x, y, z, Blocks.DARK_OAK_SIGN.defaultBlockState()); if (l.getBlockEntity(o.offset(x, y, z)) instanceof SignBlockEntity g) { SignText t = new SignText().setHasGlowingText(true).setColor(DyeColor.ORANGE); for (int i = 0; i < w.length; i++) t = t.setMessage(i + 1, Component.literal(w[i])); g.setText(t, true); g.setWaxed(true); g.setChanged(); } }
}
