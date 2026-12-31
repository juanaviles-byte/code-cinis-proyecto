package com.codecinis.client.mas;

import com.codecinis.mas.Viajes;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/** El mapa del libro: lo que ya se piso, en cuadros de ocho bloques. Vive en el juego de cada uno y se guarda por mundo. */
public final class Mapa {
    public static final int LADO = 64, CUADRO = 8;
    private static final Map<String, Map<Long, Byte>> VISTO = new HashMap<>();
    private static String mundo = ""; private static boolean sucio; private static int paso;
    private Mapa() { }
    private static final int[] TONO = {0, 0x7E9A4C, 0xD8C688, 0x8A8680, 0x4E7E9E, 0xEDEFF0, 0x4C6E38, 0xD8601E, 0x94714C, 0x9C7444, 0xA8C8DC, 0x6A3E3A, 0xD8D8A8, 0xC08A9A, 0x6E6A78, 0xA8584E};
    private static String dim() { return Minecraft.getInstance().level.dimension().location().toString(); }
    private static Path archivo() { return Minecraft.getInstance().gameDirectory.toPath().resolve("config/codecinis-mapas").resolve(mundo + ".dat"); }

    static void entra() { Minecraft m = Minecraft.getInstance(); VISTO.clear(); mundo = (m.getSingleplayerServer() != null ? "solo-" + m.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).normalize().getFileName() : m.getCurrentServer() != null ? "red-" + m.getCurrentServer().ip : "otro").replaceAll("[^A-Za-z0-9_-]", "_");
        try { if (Files.exists(archivo())) { CompoundTag t = NbtIo.readCompressed(archivo().toFile()); for (String k : t.getAllKeys()) { CompoundTag q = t.getCompound(k); long[] c = q.getLongArray("c"); byte[] v = q.getByteArray("v"); Map<Long, Byte> h = VISTO.computeIfAbsent(k, x -> new HashMap<>()); for (int i = 0; i < Math.min(c.length, v.length); i++) h.put(c[i], v[i]); } } } catch (IOException | RuntimeException e) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: el mapa del libro parte en blanco", e); } }
    static void guarda() { if (!sucio || mundo.isEmpty()) return; sucio = false; try { Files.createDirectories(archivo().getParent()); CompoundTag t = new CompoundTag(); for (var e : VISTO.entrySet()) { CompoundTag q = new CompoundTag(); long[] c = new long[e.getValue().size()]; byte[] v = new byte[c.length]; int i = 0; for (var x : e.getValue().entrySet()) { c[i] = x.getKey(); v[i++] = x.getValue(); } q.putLongArray("c", c); q.putByteArray("v", v); t.put(e.getKey(), q); } NbtIo.writeCompressed(t, archivo().toFile()); } catch (IOException e) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: no se pudo guardar el mapa del libro", e); } }

    /** Un trozo por vez: no se nota. */
    static void pasa() {
        Minecraft m = Minecraft.getInstance(); if (m.level == null || m.player == null) return; paso++; if (paso % 1200 == 0) guarda(); if (paso % 3 != 0) return; int k = paso / 3 % 121, cx = m.player.chunkPosition().x + k % 11 - 5, cz = m.player.chunkPosition().z + k / 11 - 5; LevelChunk c = m.level.getChunkSource().getChunk(cx, cz, false); if (c == null) return; Map<Long, Byte> h = VISTO.computeIfAbsent(dim(), x -> new HashMap<>()); boolean techo = m.level.dimensionType().hasCeiling();
        for (int i = 0; i < 4; i++) { int x = (cx << 4) + 4 + (i & 1) * 8, z = (cz << 4) + 4 + (i >> 1) * 8, y = techo ? m.player.getBlockY() + 3 : c.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15); BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos(x, y, z); BlockState s = m.level.getBlockState(b); for (int n = 0; n < 24 && s.isAir(); n++) s = m.level.getBlockState(b.move(0, -1, 0)); byte v = signo(s); Byte ya = h.put(clave(x >> 3, z >> 3), v); sucio |= ya == null || ya != v; }
    }
    private static long clave(int x, int z) { return (long) x << 32 | z & 0xFFFFFFFFL; }
    private static byte signo(BlockState s) {
        if (s.getFluidState().is(FluidTags.WATER)) return 4; if (s.getFluidState().is(FluidTags.LAVA)) return 7; if (s.is(BlockTags.ICE)) return 10; if (s.is(BlockTags.SNOW)) return 5; if (s.is(BlockTags.LEAVES)) return 6; if (s.is(BlockTags.SAND)) return 2; if (s.is(BlockTags.LOGS)) return 9; if (s.is(BlockTags.FLOWERS)) return 13; if (s.is(Blocks.MYCELIUM) || s.getBlock() instanceof MushroomBlock || s.getBlock() instanceof HugeMushroomBlock) return 15; if (s.is(Blocks.END_STONE)) return 12; if (s.is(BlockTags.PLANKS) || s.is(BlockTags.STAIRS) || s.is(BlockTags.SLABS) || s.is(BlockTags.WOOL) || s.is(BlockTags.STONE_BRICKS) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.FARMLAND)) return 14; if (s.is(BlockTags.BASE_STONE_NETHER) || s.is(Blocks.SOUL_SAND) || s.is(Blocks.CRIMSON_NYLIUM) || s.is(Blocks.WARPED_NYLIUM)) return 11; if (s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.GRAVEL)) return 3; if (s.is(Blocks.GRASS_BLOCK) || s.getBlock() instanceof BushBlock) return 1; if (s.is(BlockTags.DIRT)) return 8; MapColor c = s.getBlock().defaultMapColor(); return (byte) (c == MapColor.STONE || c == MapColor.DEEPSLATE ? 3 : c == MapColor.DIRT ? 8 : 1);
    }
    /** El color del papel y la tinta, segun la manera de viajar de la clase. */
    static int[] papel(int base) { return switch (base) { case 0 -> new int[] {0xD8E0E8, 0x3E5A74}; case 1 -> new int[] {0xE4DCB8, 0x4C6034}; case 2 -> new int[] {0xCFC6BC, 0x3A3036}; case 3 -> new int[] {0xDCD2C0, 0x7A4420}; case 4 -> new int[] {0xEEE0BC, 0x8A6420}; default -> new int[] {0xE6D8B4, 0x5A4630}; }; }

    static void dibuja(GuiGraphics g, int x, int y, int lado, int base, ListTag marcas, int elegida, float t) { g.drawManaged(() -> dibujaDeUna(g, x, y, lado, base, marcas, elegida, t)); }
    static void dibujaDeUna(GuiGraphics g, int x, int y, int lado, int base, ListTag marcas, int elegida, float t) {
        Minecraft m = Minecraft.getInstance(); Map<Long, Byte> h = VISTO.getOrDefault(dim(), Map.of()); int[] p = papel(base); int px = Math.floorDiv(m.player.getBlockX(), CUADRO), pz = Math.floorDiv(m.player.getBlockZ(), CUADRO); float k = lado / (float) LADO;
        g.fill(x - 2, y - 2, x + lado + 2, y + lado + 2, 0xFF000000 | p[1]); g.fill(x, y, x + lado, y + lado, 0xFF000000 | p[0]);
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(k, k, 1);
        for (int j = 0; j < LADO; j++) for (int i = 0; i < LADO; i++) { Byte v = h.get(clave(px - LADO / 2 + i, pz - LADO / 2 + j)); if (v == null) continue; int c = TONO[v & 15]; g.fill(i, j, i + 1, j + 1, 0xFF000000 | mezcla(c, p[0], (i + j & 1) == 0 ? .22F : .34F)); }
        for (int i = 0; i < marcas.size(); i++) { CompoundTag q = marcas.getCompound(i); if (!q.getString("mundo").equals(dim())) continue; int mx = Math.floorDiv(q.getInt("x"), CUADRO) - px + LADO / 2, mz = Math.floorDiv(q.getInt("z"), CUADRO) - pz + LADO / 2; boolean fuera = mx < 1 || mz < 1 || mx > LADO - 2 || mz > LADO - 2; mx = Math.max(1, Math.min(LADO - 2, mx)); mz = Math.max(1, Math.min(LADO - 2, mz)); boolean esta = q.getInt("n") == elegida; int c = esta && (int) (t / 5) % 2 == 0 ? 0xFFFFF0C0 : fuera ? 0xFF8A3A20 : 0xFFE0501C; g.fill(mx - 1, mz, mx + 2, mz + 1, c); g.fill(mx, mz - 1, mx + 1, mz + 2, c); }
        if ((int) (t / 8) % 3 != 0) { g.fill(LADO / 2 - 1, LADO / 2 - 1, LADO / 2 + 2, LADO / 2 + 2, 0xFF1A1210); g.fill(LADO / 2, LADO / 2, LADO / 2 + 1, LADO / 2 + 1, 0xFFFFFFFF); }
        g.pose().popPose();
    }
    private static int mezcla(int a, int b, float k) { int r = 0; for (int i = 0; i < 24; i += 8) r |= (int) ((a >> i & 255) * (1 - k) + (b >> i & 255) * k) << i; return r; }
    static int cuantos() { return Minecraft.getInstance().level == null ? 0 : VISTO.getOrDefault(dim(), Map.of()).size(); }
    /** Ocho tiras de ocho filas, un signo por cuadro, para la app. */
    static void paraNexo(Map<String, Object> d) {
        Minecraft m = Minecraft.getInstance(); if (m.player == null || m.level == null) return; Map<Long, Byte> h = VISTO.getOrDefault(dim(), Map.of()); int px = Math.floorDiv(m.player.getBlockX(), CUADRO * 8) * 8, pz = Math.floorDiv(m.player.getBlockZ(), CUADRO * 8) * 8;
        d.put("mapa", (px - LADO / 2) * CUADRO + "|" + (pz - LADO / 2) * CUADRO + "|" + CUADRO + "|" + mundo() + "|" + m.player.getBlockX() + "|" + m.player.getBlockZ()); for (int f = 0; f < 8; f++) { StringBuilder s = new StringBuilder(LADO * 8); for (int j = 0; j < 8; j++) for (int i = 0; i < LADO; i++) { Byte v = h.get(clave(px - LADO / 2 + i, pz - LADO / 2 + f * 8 + j)); s.append(v == null ? '.' : (char) ('a' + v - 1)); } d.put("mapa-" + f, s.toString()); }
    }
    static int mundo() { return switch (dim()) { case "minecraft:overworld" -> 0; case "minecraft:the_nether" -> 1; case "minecraft:the_end" -> 2; default -> 3; }; }
}
