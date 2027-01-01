package com.codecinis.client.luces;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.FloatBuffer;
import java.util.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.Heightmap;
import org.lwjgl.opengl.*;
import org.lwjgl.system.MemoryUtil;

/**
 * El relieve de alrededor en una lamina de 128 por 128: con ella la tarjeta sabe que esta bajo techo, donde da el sol, que se moja y donde
 * se junta la niebla. Se rehace de a una hilera por tick, con el mapa de alturas que Minecraft ya lleva; nunca se recorre el mundo entero.
 */
final class Relieve {
    static final int LADO = 128, M = LADO - 1; static final float MACIZA = -1000, AGUA = -2000, NADA = -999;
    private static final float[] A = new float[LADO * LADO * 4]; private static final Map<BlockState, Float> ALTO = new IdentityHashMap<>(); private static final FloatBuffer TIRA = MemoryUtil.memAllocFloat(LADO * 4);
    private static int tela, px, pz, turno, faltan; private static ClientLevel mundo; private static float listo;
    private Relieve() { }
    static int tela() { return tela; }
    /** De 0 a 1: entra de a poco cuando ya esta completo. */ static float listo() { return listo; }
    static void suelta() { if (tela != 0) { GlStateManager._deleteTexture(tela); tela = 0; } mundo = null; listo = 0; ALTO.clear(); }

    static void pasa(ClientLevel l, BlockPos b, boolean sirve) {
        if (!sirve) { listo = 0; mundo = null; return; }
        if (tela == 0) { tela = GlStateManager._genTexture(); RenderSystem.activeTexture(GL13C.GL_TEXTURE0); RenderSystem.bindTexture(tela); GlStateManager._texParameter(3553, 10241, 9729); GlStateManager._texParameter(3553, 10240, 9729); GlStateManager._texParameter(3553, 10242, 10497); GlStateManager._texParameter(3553, 10243, 10497); GlStateManager._texParameter(3553, GL12C.GL_TEXTURE_MAX_LEVEL, 0); GlStateManager._texImage2D(3553, 0, GL30C.GL_RGBA32F, LADO, LADO, 0, 6408, 5126, null); mundo = null; }
        int x = b.getX(), z = b.getZ(); if (l != mundo || Math.abs(x - px) > 24 || Math.abs(z - pz) > 24) { mundo = l; px = x; pz = z; faltan = LADO; turno = 0; listo = 0; Arrays.fill(A, NADA); }
        // Al caminar entra una orilla nueva; el resto se repasa en rueda, de adentro hacia afuera.
        for (; px < x; px++) hilera(l, px + 64, false); for (; px > x; px--) hilera(l, px - 65, false); for (; pz < z; pz++) hilera(l, pz + 64, true); for (; pz > z; pz--) hilera(l, pz - 65, true);
        for (int n = faltan > 0 ? 6 : 1; n > 0; n--) { int d = (turno + 1) / 2 * ((turno & 1) == 0 ? 1 : -1); hilera(l, pz + Mth.clamp(d, -64, 63), true); if (faltan > 0) faltan--; turno = (turno + 1) % LADO; }
        if (faltan <= 0) listo = Math.min(1, listo + .05F);
    }
    /** Una hilera entera: con z fijo, o con x fijo. */
    private static void hilera(ClientLevel l, int fijo, boolean conZ) {
        LevelChunk c = null; int cx = 0; var m = new BlockPos.MutableBlockPos();
        for (int i = -64; i < 64; i++) {
            int x = conZ ? px + i : fijo, z = conZ ? fijo : pz + i, k = ((z & M) * LADO + (x & M)) * 4, q = (conZ ? x : z) >> 4; if (c == null || q != cx) { cx = q; c = l.getChunkSource().getChunk(x >> 4, z >> 4, ChunkStatus.FULL, false); }
            if (c == null || c.isEmpty()) { A[k] = A[k + 1] = NADA; A[k + 3] = MACIZA; continue; } int y = c.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15); BlockState s = c.getBlockState(m.set(x, y, z)); float copa = MACIZA, alto = y + alto(s);
            if (!s.getFluidState().isEmpty()) { A[k] = A[k + 1] = y + s.getFluidState().getOwnHeight(); A[k + 3] = AGUA - fondo(c, m, x, y, z); continue; }
            float piso = alto; if (s.is(BlockTags.LEAVES)) { copa = y; for (int j = 1; j < 40; j++) { s = c.getBlockState(m.set(x, y - j, z)); if (s.is(BlockTags.LEAVES)) copa = y - j; else if (!s.isAir() && !s.is(BlockTags.LOGS) && (s.blocksMotion() || !s.getFluidState().isEmpty())) { piso = y - j + alto(s); break; } } }
            A[k] = alto; A[k + 1] = piso; A[k + 3] = copa;
        }
        TIRA.clear();
        for (int i = 0; i < LADO; i++) { int x = conZ ? i : fijo & M, z = conZ ? fijo & M : i, k = (z * LADO + x) * 4, n = 0; float t = 0; for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) { float h = A[((z + u * 5 & M) * LADO + (x + v * 5 & M)) * 4 + 1]; if (h > NADA) { t += h; n++; } } A[k + 2] = n == 0 ? NADA : t / n; TIRA.put(A, k, 4); }
        TIRA.flip(); RenderSystem.activeTexture(GL13C.GL_TEXTURE0); RenderSystem.bindTexture(tela); GL15C.glBindBuffer(GL21C.GL_PIXEL_UNPACK_BUFFER, 0); GlStateManager._pixelStore(3314, 0); GlStateManager._pixelStore(3315, 0); GlStateManager._pixelStore(3316, 0); GlStateManager._pixelStore(3317, 4); GL11C.glTexSubImage2D(3553, 0, conZ ? 0 : fijo & M, conZ ? fijo & M : 0, conZ ? LADO : 1, conZ ? 1 : LADO, 6408, 5126, TIRA);
    }
    /** Cuanta agua hay desde ahi hacia abajo, hasta 40. Se mira de a dos bloques. */
    private static int fondo(LevelChunk c, BlockPos.MutableBlockPos m, int x, int y, int z) { int n = 0; while (n < 40 && y - n > c.getMinBuildHeight() && !c.getFluidState(m.set(x, y - n, z)).isEmpty()) n += 2; return n; }
    /** Esa columna es agua. */ static boolean agua(int x, int z) { return A[((z & M) * LADO + (x & M)) * 4 + 3] < -1500; }
    private static float alto(BlockState s) { return ALTO.computeIfAbsent(s, q -> { try { double y = q.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(net.minecraft.core.Direction.Axis.Y); return y > 0 && y < 1 ? (float) y : 1F; } catch (RuntimeException e) { return 1F; } }); }
    /** El suelo medio cerca del ojo, para saber donde se apoya la niebla. */
    static float suelo(int x, int z) { return A[((z & M) * LADO + (x & M)) * 4 + 2]; }
    /** Lo mas bajo de por aqui, sin contar los hoyos sueltos: ahi se apoya la niebla. Con la media, en un canon el rio quedaba sumergido en ella. */
    private static final float[] CERCA = new float[49];
    static float valle(int x, int z) { int n = 0; for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) { float h = A[((z + j * 7 & M) * LADO + (x + i * 7 & M)) * 4 + 1]; if (h > NADA) CERCA[n++] = h; } if (n == 0) return suelo(x, z); Arrays.sort(CERCA, 0, n); return CERCA[n / 6]; }
    static float piso(int x, int z) { return A[((z & M) * LADO + (x & M)) * 4 + 1]; }
}
