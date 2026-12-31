package com.codecinis.aprende;

import net.minecraft.core.*;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

/** El recorrido de una clase: un sendero que serpentea entre claros. Para una, un valle de hongos; para la otra, una sima de basalto. */
final class Camino extends Mapa {
    private final int n, largo; private final boolean sima;
    Camino(ServerLevel l, BlockPos o, int n, boolean sima) { super(l, o); this.n = n; this.sima = sima; largo = 18 + (n - 1) * Lugar.PASO + 22; }

    /** Por donde va el sendero en esa columna. */
    private double medio(int x) { double q = (x - 18) / (double) Lugar.PASO; int i = Mth.floor(q); double a = i < 0 ? Lugar.curva(0) : Lugar.curva(Math.min(i, n - 1)), b = i + 1 >= n ? Lugar.curva(n - 1) : i + 1 < 0 ? Lugar.curva(0) : Lugar.curva(i + 1); return Mth.lerp(suave(q - i), a, b); }
    /** Que tan adentro de un claro esta: uno en el centro, cero afuera. */
    private double claro(int x, int z) { double m = 0; for (int i = 0; i < n; i++) { double dx = (x - 18 - i * Lugar.PASO) / 10.5, dz = (z - Lugar.curva(i) + 4) / 12.5; m = Math.max(m, 1 - Math.sqrt(dx * dx + dz * dz)); } return m; }
    private double orilla(int x, int z) { double w = ruido(x, z, 13) * 7; return Math.min(Math.min(x + 20 - w, largo - w - x), Math.min(z + 46 - w, 30 - w - z)) / 7; }
    private int alto(int x, int z) {
        double c = claro(x, z), d = medio(x) - z, k; double llano = Math.max(suave((c + .12) / .25), suave((4.5 - Math.abs(d)) / 2.5));
        if (d > 0) k = suave((d - 9) / 17) * (sima ? 9 + 13 * Math.pow(ruido(x, z, 7), 2) : 6 + 6 * ruido(x, z, 11)); else k = suave((-d - 5) / 8) * (sima ? 2 + 6 * Math.pow(ruido(x + 99, z, 6), 2) : 1 + 3 * ruido(x, z, 9));
        k += (ruido(x, z, 4) - .4) * (sima ? 1.6 : .9); k *= 1 - llano; return (int) Math.round(Mth.lerp(suave(orilla(x, z)), -5, k - 1));
    }

    @Override void arma() {
        for (int x = -20; x <= largo; x++) for (int z = -46; z <= 30; z++) {
            if (orilla(x, z) <= -.15) continue; int h = alto(x, z); double c = claro(x, z), d = Math.abs(medio(x) - z); boolean senda = d < 2.1 + ruido(x, z, 3) && x > -12 && x < 18 + (n - 1) * Lugar.PASO + 2;
            BlockState s = piso(senda, c > .05, h, x, z); columna(x, z, h, s, bajo(), sima ? Blocks.DEEPSLATE : Blocks.STONE);
            if (h >= -1 && !senda) adorno(x, h + 1, z, c > .02);
        }
        for (int x = -10; x < 18 + (n - 1) * Lugar.PASO; x += 9) farol(x, (int) Math.round(medio(x)) + (x / 9 % 2 == 0 ? 4 : -4));
        for (int i = 0; i < n; i++) estacion(i);
        if (sima) ruinas(); else pueblo();
        entrada();
    }

    private BlockState bajo() { return (sima ? uno(Blocks.BLACKSTONE, Blocks.DEEPSLATE, Blocks.BASALT) : uno(Blocks.DIRT, Blocks.DIRT, Blocks.ROOTED_DIRT)).defaultBlockState(); }
    private BlockState piso(boolean senda, boolean claro, int h, int x, int z) {
        double a = ruido(x, z, 5); if (h < -2) return (sima ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState();
        if (sima) return (senda ? uno(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.GRAVEL, Blocks.POLISHED_BLACKSTONE_BRICKS) : claro ? a > .62 ? Blocks.SOUL_SOIL : a > .4 ? Blocks.BLACKSTONE : uno(Blocks.SMOOTH_BASALT, Blocks.DEEPSLATE) : h > 5 ? uno(Blocks.BASALT, Blocks.SMOOTH_BASALT, Blocks.TUFF) : a > .6 ? Blocks.GRAVEL : uno(Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT, Blocks.DEEPSLATE)).defaultBlockState();
        return (senda ? uno(Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.COARSE_DIRT, Blocks.PACKED_MUD) : claro ? a > .55 ? Blocks.MOSS_BLOCK : Blocks.MYCELIUM : a > .6 ? Blocks.PODZOL : a > .38 ? Blocks.MYCELIUM : Blocks.MOSS_BLOCK).defaultBlockState();
    }
    private void adorno(int x, int y, int z, boolean claro) {
        int q = r.nextInt(claro ? 60 : 24); if (sima) { if (q == 0) p(x, y, z, Blocks.DEAD_BUSH.defaultBlockState()); else if (q == 1 && !claro) p(x, y, z, Blocks.BLACKSTONE_WALL); else if (q == 2 && !claro && hay(x, y - 1, z).is(Blocks.SOUL_SOIL)) p(x, y, z, Blocks.SOUL_FIRE); if (q == 0 && !hay(x, y - 1, z).is(Blocks.SOUL_SOIL)) p(x, y, z, Blocks.AIR); return; }
        if (q < 2) p(x, y, z, r.nextInt(3) == 0 ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM); else if (q < 5 && !claro) p(x, y, z, Blocks.FERN); else if (q < 7) p(x, y, z, Blocks.MOSS_CARPET); else if (q == 7 && !claro) p(x, y - 1, z, Blocks.SHROOMLIGHT);
    }
    /** La luz del camino. En el valle, un hongo chico que alumbra; en la sima, un poste con su cadena. */
    private void farol(int x, int z) {
        if (claro(x, z) > .15) return; int y = alto(x, z) + 1;
        if (sima) { p(x, y, z, Blocks.POLISHED_BLACKSTONE_WALL); p(x, y + 1, z, Blocks.POLISHED_BLACKSTONE_WALL); p(x, y + 2, z, Blocks.POLISHED_BLACKSTONE_BRICKS); p(x, y + 3, z, lampara(false, false)); return; }
        p(x, y, z, Blocks.MUSHROOM_STEM); p(x, y + 1, z, Blocks.MUSHROOM_STEM); p(x, y + 2, z, Blocks.SHROOMLIGHT); for (Direction d : Direction.Plane.HORIZONTAL) p(x + d.getStepX(), y + 2, z + d.getStepZ(), Blocks.BROWN_MUSHROOM_BLOCK); p(x, y + 3, z, Blocks.BROWN_MUSHROOM_BLOCK);
    }
    /** El claro: un circulo donde pararse y, a un lado, el hito con su lampara. */
    private void estacion(int i) {
        int x = 18 + i * Lugar.PASO, z = Lugar.curva(i); Block a = sima ? Blocks.POLISHED_BLACKSTONE : Blocks.MUD_BRICKS, b = sima ? Blocks.GILDED_BLACKSTONE : Blocks.PACKED_MUD;
        for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) { int d = u * u + v * v; if (d <= 5) { p(x + u, -1, z + v, d >= 4 ? a : b); p(x + u, 0, z + v, Blocks.AIR); } }
        for (int u = -9; u <= 9; u++) for (int v = -13; v <= 3; v++) for (int y = 0; y < 8; y++) if (claro(x + u, z + v) > .1 && !hay(x + u, y, z + v).isAir() && y > 0) p(x + u, y, z + v, Blocks.AIR);
        int hx = x - 5, hz = z + 2; p(hx, -1, hz, sima ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.MUD_BRICKS); p(hx, 0, hz, sima ? Blocks.POLISHED_BLACKSTONE_BRICK_WALL : Blocks.MUD_BRICK_WALL); p(hx, 1, hz, sima ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.MUSHROOM_STEM); p(hx, 2, hz, lampara(false, false));
    }
    static void enciende(ServerLevel l, BlockPos o, int i) { l.setBlock(o.offset(18 + i * Lugar.PASO - 5, 2, Lugar.curva(i) + 2), lampara(true, false), 3); }

    /** Casas del Hongal en la ladera y hongos grandes: el valle esta habitado. */
    private void pueblo() {
        String[] c = {"casa_a", "casa_c", "casa_f", "casa_e", "curandera_a"}; for (int i = 0, k = 0; i < n && k < c.length; i += 2, k++) { Vec3i m = mide("hongal/" + c[k]); ponCasa("hongal/" + c[k], 18 + i * Lugar.PASO - m.getX() / 2, Lugar.curva(i) - 17 - m.getZ()); }
        for (int k = 0; k < 46; k++) { int x = r.nextInt(largo + 14) - 12, z = r.nextInt(66) - 42; if (orilla(x, z) < .9 || claro(x, z) > -.25 || Math.abs(medio(x) - z) < 7) continue; int y = alto(x, z) + 1; p(x, y - 1, z, Blocks.MYCELIUM); if (hay(x, y, z).canBeReplaced()) { p(x, y, z, Blocks.AIR); planta(r.nextInt(5) < 2 ? TreeFeatures.HUGE_RED_MUSHROOM : TreeFeatures.HUGE_BROWN_MUSHROOM, x, y, z); } }
        for (int k = 0; k < 4; k++) { var v = net.minecraft.world.entity.EntityType.VILLAGER.create(l); if (v == null) return; int x = 18 + (k * 2 + 1) * Lugar.PASO - 8, z = Lugar.curva(k * 2 + 1) + 7; if (k * 2 + 1 >= n) return; v.moveTo(o.getX() + x + .5, o.getY() + Math.max(0, alto(x, z) + 1), o.getZ() + z + .5, 90, 0); v.setPersistenceRequired(); v.restrictTo(o.offset(x, 0, z), 9); l.addFreshEntity(v); }
    }
    private void ponCasa(String cual, int x, int z) {
        Vec3i m = mide(cual); if (m.getX() == 0) return; int y = 0; for (int u = 0; u < m.getX(); u++) for (int v = 0; v < m.getZ(); v++) y += alto(x + u, z + v) + 1; y = Math.max(1, y / (m.getX() * m.getZ()));
        for (int u = -1; u <= m.getX(); u++) for (int v = -1; v <= m.getZ(); v++) { int h = alto(x + u, z + v); for (int k = h; k < y; k++) p(x + u, k, z + v, k == y - 1 ? Blocks.MYCELIUM : Blocks.DIRT); for (int k = y; k <= Math.max(h + 1, y + m.getY()); k++) if (!hay(x + u, k, z + v).isAir()) p(x + u, k, z + v, Blocks.AIR); }
        casa(cual, x, y - 1, z, Rotation.NONE);
    }
    /** Pilares, arcos rotos y braseros. */
    private void ruinas() {
        for (int k = 0; k < 120; k++) { int x = r.nextInt(largo + 14) - 12, z = r.nextInt(66) - 42; if (orilla(x, z) < .6 || claro(x, z) > -.3 || Math.abs(medio(x) - z) < 7) continue; int y = alto(x, z), t = 3 + r.nextInt(9); for (int u = 0; u < 2 + r.nextInt(3); u++) { int px = x + r.nextInt(3) - 1, pz = z + r.nextInt(3) - 1, h = Math.max(1, t - r.nextInt(5)); for (int q = 0; q < h; q++) p(px, alto(px, pz) + 1 + q, pz, Blocks.BASALT); } }
        for (int i = 0; i < n; i++) { int x = 18 + i * Lugar.PASO + 13, z = (int) Math.round(medio(x)); arco(x, z, i % 3); int bx = 18 + i * Lugar.PASO, bz = Lugar.curva(i) - 13; for (int s : new int[] {-7, 7}) { int y = Math.max(0, alto(bx + s, bz + 3) + 1); p(bx + s, y - 1, bz + 3, Blocks.SOUL_SOIL); p(bx + s, y, bz + 3, Blocks.POLISHED_BLACKSTONE_BRICKS); p(bx + s, y + 1, bz + 3, Blocks.SOUL_SOIL); p(bx + s, y + 2, bz + 3, Blocks.SOUL_FIRE); for (Direction d : Direction.Plane.HORIZONTAL) p(bx + s + d.getStepX(), y + 1, bz + 3 + d.getStepZ(), Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, d.getOpposite()).setValue(StairBlock.HALF, Half.TOP)); } }
    }
    private void arco(int x, int z, int roto) {
        for (int s : new int[] {-4, 4}) for (int y = 0; y < (roto == 1 && s > 0 ? 3 : 6); y++) for (int u = 0; u < 2; u++) { int b = alto(x + u, z + s) + 1; if (y == 0) for (int k = b; k < 0; k++) p(x + u, k, z + s, Blocks.DEEPSLATE); p(x + u, y, z + s, y % 5 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : uno(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS)); }
        for (int v = -4; v <= 4; v++) { if (roto == 1 && v > 0 || roto == 2 && Math.abs(v) < 2) continue; int y = 6 + (Math.abs(v) < 3 ? 1 : 0); p(x, y, z + v, Blocks.POLISHED_BLACKSTONE_BRICKS); p(x + 1, y, z + v, Blocks.POLISHED_BLACKSTONE_BRICKS); if (v == 0) { p(x, y - 1, z, Blocks.CHAIN); p(x, y - 2, z, lampara(false, true)); } }
    }
    /** Donde se llega: un corro con un cartel. */
    private void entrada() {
        int z = Lugar.curva(0) + 2; for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) if (u * u + v * v <= 17) { p(-7 + u, -1, z + v, sima ? uno(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE) : uno(Blocks.MUD_BRICKS, Blocks.PACKED_MUD)); for (int y = 0; y < 5; y++) p(-7 + u, y, z + v, Blocks.AIR); }
        letrero(-3, 0, z - 2, (sima ? Blocks.DARK_OAK_SIGN : Blocks.MANGROVE_SIGN).defaultBlockState().setValue(StandingSignBlock.ROTATION, 4), sima ? DYE : net.minecraft.world.item.DyeColor.LIME, "codecinis.aprende.cartel.1", "codecinis.aprende.cartel.2", "codecinis.aprende.cartel.3", "codecinis.aprende.cartel.4");
    }
    private static final net.minecraft.world.item.DyeColor DYE = net.minecraft.world.item.DyeColor.ORANGE;
}
