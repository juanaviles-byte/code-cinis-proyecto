package com.codecinis.canciller;

import com.codecinis.core.guerra.*;
import com.codecinis.core.guerra.Batalla.*;
import com.codecinis.mas.Cargado;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

/** El lugar de una batalla: un pedazo de terreno de verdad, partido en casillas de siete bloques, y lo que se pelea encima. */
final class Campo {
    static final int LADO = 7, ANCHO = Batalla.N * LADO, MITAD = LADO / 2;
    Batalla b = new Batalla(); String mundo = "", aldea = "", lugar = ""; BlockPos centro = BlockPos.ZERO; Direction hacia = Direction.NORTH; byte[] mapa = new byte[ANCHO * ANCHO]; UUID quien = new UUID(0, 0);
    /** De verdad, o para practicar: entonces no hay gente ni consecuencias. */ boolean real; /** El dia en que llegan. */ int dia; boolean empezo; /** La ultima jornada en que alguien ayudo a pie. */ int mano = -1;
    // Lo que sigue no se guarda.
    final Map<Integer, Tropa> gente = new HashMap<>(); final List<Mando.Falta> cola = new ArrayList<>(); long desde = -999; boolean visto;

    /** El centro de esa casilla, en el mundo. {@code x} crece hacia la derecha de quien mira al enemigo. */
    int bx(int x, int y) { Direction d = hacia.getClockWise(); return centro.getX() + d.getStepX() * (x - 4) * LADO + hacia.getStepX() * y * LADO; }
    int bz(int x, int y) { Direction d = hacia.getClockWise(); return centro.getZ() + d.getStepZ() * (x - 4) * LADO + hacia.getStepZ() * y * LADO; }
    /** Donde pararse en esa casilla, si ese trozo esta cargado. */
    Vec3 pie(ServerLevel l, int x, int y) { int a = bx(x, y), c = bz(x, y); BlockPos m = null; double de = 1e9; for (int i = -5; i <= 5; i++) for (int k = -5; k <= 5; k++) { BlockPos q = Gente.suelo(l, a + i, c + k); if (q == null || !Gente.pisa(l, q)) continue; /* en la calle y no arriba de una casa */ double v = Math.abs(i) + Math.abs(k) + techo(l, q) * 12 + q.getY() * 2.5; if (v < de) { de = v; m = q; } } if (m == null) m = Gente.suelo(l, a, c); return m == null ? null : Vec3.atBottomCenterOf(m); }
    private static int techo(ServerLevel l, BlockPos b) { return casa(l.getBlockState(b.below())) ? 1 : 0; }
    static boolean casa(BlockState s) { return s.is(BlockTags.PLANKS) || s.is(BlockTags.STAIRS) || s.is(BlockTags.SLABS) || s.is(BlockTags.WOOL) || s.is(BlockTags.TERRACOTTA) || s.is(BlockTags.TRAPDOORS); }

    // ------------------------------------------------------------------ leer el terreno

    /** Mira cada bloque una vez. Lo que no esta cargado queda llano y sin color: no carga nada. */
    void lee(ServerLevel l, Random r) {
        int n = Batalla.N; double[][] alto = new double[n][n]; int[][] agua = new int[n][n], hoja = new int[n][n], casa = new int[n][n], seco = new int[n][n], hay = new int[n][n]; int[] antes = new int[ANCHO]; Direction d = hacia.getClockWise();
        for (int v = ANCHO - 1; v >= 0; v--) for (int u = 0; u < ANCHO; u++) {
            // v crece hacia el enemigo; la fila 0 es la mas cercana.
            int du = u - ANCHO / 2, dv = v - MITAD, x = centro.getX() + d.getStepX() * du + hacia.getStepX() * dv, z = centro.getZ() + d.getStepZ() * du + hacia.getStepZ() * dv; BlockPos q = new BlockPos(x, 64, z); if (!Cargado.esta(l, q)) { antes[u] = 0; continue; }
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, cx = u / LADO, cy = v / LADO; BlockPos t = new BlockPos(x, y, z); BlockState s = l.getBlockState(t); boolean moja = !s.getFluidState().isEmpty(), hojas = s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS); hay[cy][cx]++; if (moja) agua[cy][cx]++; else if (hojas) hoja[cy][cx]++; else if (casa(s)) { casa[cy][cx]++; seco[cy][cx]++; } int piso = hojas ? l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1 : y; alto[cy][cx] += piso;
            // El mismo sombreado de los mapas del juego: mas claro si sube, mas oscuro si baja.
            MapColor c = s.getMapColor(l, t); int an = antes[u]; MapColor.Brightness k = moja ? MapColor.Brightness.NORMAL : an == 0 || y == an ? MapColor.Brightness.NORMAL : y > an ? MapColor.Brightness.HIGH : MapColor.Brightness.LOW; antes[u] = y; mapa[(ANCHO - 1 - v) * ANCHO + u] = c.getPackedId(k);
        }
        List<Double> todos = new ArrayList<>(); for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) if (hay[y][x] > 0) { alto[y][x] /= hay[y][x]; todos.add(alto[y][x]); } Collections.sort(todos); double medio = todos.isEmpty() ? 64 : todos.get(todos.size() / 2);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int h = hay[y][x]; b.suelo[y][x] = h == 0 ? Suelo.LLANO : agua[y][x] * 100 >= h * 45 ? seco[y][x] >= 6 ? Suelo.PUENTE : Suelo.RIO : casa[y][x] >= 12 ? Suelo.CASA : hoja[y][x] * 100 >= h * 38 ? Suelo.BOSQUE : alto[y][x] >= medio + 4 ? Suelo.ALTO : Suelo.LLANO; }
        // Con mar por medio se pelea en los bajos: siempre queda donde pararse.
        for (int y = 0; y < n; y++) { int m = 0; for (int x = 0; x < n; x++) if (b.suelo[y][x] == Suelo.RIO) m++; if (m > (y <= 1 || y >= n - 2 ? 4 : 7)) for (int x = 0; x < n; x++) if (b.suelo[y][x] == Suelo.RIO && (y <= 1 || y >= n - 2 || x % 3 == 1)) b.suelo[y][x] = Suelo.PUENTE; } b.abrePaso(r); b.plantaPuestos(r);
    }
    /** Cuanta agua hay para ese lado, para elegir por donde vienen. */
    static int moja(ServerLevel l, BlockPos c, Direction h) { int n = 0; for (int y = 1; y < 9; y++) for (int x = -4; x <= 4; x++) { Direction d = h.getClockWise(); BlockPos q = c.offset(d.getStepX() * x * LADO + h.getStepX() * y * LADO, 0, d.getStepZ() * x * LADO + h.getStepZ() * y * LADO); if (!Cargado.esta(l, q)) { n += 2; continue; } BlockPos t = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, q).below(); if (!l.getFluidState(t).isEmpty()) n++; } return n; }

    // ------------------------------------------------------------------ guardar

    CompoundTag escribe() { CompoundTag t = new CompoundTag(); t.putByteArray("b", b.escribe()); t.putString("mundo", mundo); t.putString("aldea", aldea); t.putString("lugar", lugar); t.putLong("centro", centro.asLong()); t.putInt("hacia", hacia.get2DDataValue()); t.putByteArray("mapa", mapa); t.putUUID("quien", quien); t.putInt("dia", dia); t.putBoolean("empezo", empezo); t.putInt("mano", mano); return t; }
    static Campo lee(CompoundTag t) { Campo c = new Campo(); c.b = Batalla.lee(t.getByteArray("b")); if (c.b == null || !t.hasUUID("quien") || t.getByteArray("mapa").length != ANCHO * ANCHO) return null; c.mundo = t.getString("mundo"); c.aldea = t.getString("aldea"); c.lugar = t.getString("lugar"); c.centro = BlockPos.of(t.getLong("centro")); c.hacia = Direction.from2DDataValue(t.getInt("hacia")); c.mapa = t.getByteArray("mapa"); c.quien = t.getUUID("quien"); c.dia = t.getInt("dia"); c.empezo = t.getBoolean("empezo"); c.mano = t.getInt("mano"); c.real = true; return c; }
}
