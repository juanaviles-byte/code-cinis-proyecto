package com.codecinis.client.vacio;

import com.codecinis.vacio.VelaNegra;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.*;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * La Vela Negra encendida. La llama es un hueco con el borde claro, y alrededor oscurece por escalones: cada bloque un paso, del centro
 * hacia afuera. Las caras se buscan una vez por segundo y se guardan; en cada cuadro solo se dibujan.
 */
final class DibujoVela implements BlockEntityRenderer<VelaNegra.Llama> {
    private static final float[] PASO = {.78F, .72F, .6F, .44F, .27F, .12F}; private static final int CABEN = 700; /** Para medir. */ static long nanos; static int cuadros, caras;
    /** Cada cara: cuatro esquinas en x, y, z, y cuanto oscurece. */ private static final class Sombra { float[] v = new float[CABEN * 13]; int n; }

    @Override public void render(VelaNegra.Llama e, float parcial, PoseStack p, MultiBufferSource b, int luz, int capa) {
        long t0 = System.nanoTime(); pinta(e, parcial, p, b); nanos += System.nanoTime() - t0; cuadros++;
    }
    private static void pinta(VelaNegra.Llama e, float parcial, PoseStack p, MultiBufferSource b) {
        Level l = e.getLevel(); if (l == null || !e.getBlockState().getValue(VelaNegra.LIT)) { e.sombra = null; return; } long t = l.getGameTime(); if (!(e.sombra instanceof Sombra) || t - e.miro > 20 || t < e.miro) { e.sombra = busca(l, e.getBlockPos()); e.miro = t; caras = ((Sombra) e.sombra).n; }
        float edad = t - e.desde + parcial, queda = e.hasta - t - parcial, k = Mth.clamp(Math.min(edad / 14, queda / 30), 0, 1); Sombra s = (Sombra) e.sombra; Matrix4f m = p.last().pose(); VertexConsumer q = b.getBuffer(RenderType.debugQuads());
        for (int i = 0; i < s.n; i++) { int o = i * 13; float a = s.v[o + 12] * k; for (int j = 0; j < 4; j++) q.vertex(m, s.v[o + j * 3], s.v[o + j * 3 + 1], s.v[o + j * 3 + 2]).color(.02F, .02F, .035F, a).endVertex(); }
        // La llama: un hueco. Se achica cuando le falta poco y no se mece: lo demas es lo que se mueve.
        float cera = 9 - 3 * Mth.clamp(edad / Math.max(1, e.hasta - e.desde), 0, 1), u = 1 / 16F, h = (3.4F + .5F * Mth.sin((t % 100000 + parcial) * .13F)) * k; caja(q, m, .5F - u, cera * u + .5F * u, .5F - u, .5F + u, (cera + h) * u + .5F * u, .5F + u, 0xFF000000);
        float y0 = cera * u + .3F * u, y1 = (cera + h) * u + .9F * u, r = 1.5F * u; for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2) caja(q, m, .5F + x * r - .35F * u, y0 + u * .6F, .5F + z * r - .35F * u, .5F + x * r + .35F * u, y1 - u * .7F, .5F + z * r + .35F * u, 0xFFE8E2D4);
        // El borde se cierra arriba: cuatro barras y el hueco al medio.
        float g = .35F * u, s0 = .5F - r - g, s1 = .5F + r + g, h0 = y1 - u * .7F, h1 = h0 + u * .7F; caja(q, m, s0, h0, s0, s1, h1, s0 + 2 * g, 0xFFE8E2D4); caja(q, m, s0, h0, s1 - 2 * g, s1, h1, s1, 0xFFE8E2D4); caja(q, m, s0, h0, s0 + 2 * g, s0 + 2 * g, h1, s1 - 2 * g, 0xFFE8E2D4); caja(q, m, s1 - 2 * g, h0, s0 + 2 * g, s1, h1, s1 - 2 * g, 0xFFE8E2D4);
    }
    private static void caja(VertexConsumer q, Matrix4f m, float x, float y, float z, float X, float Y, float Z, int c) { float[][] f = {{x, y, z, x, Y, z, X, Y, z, X, y, z}, {x, y, Z, X, y, Z, X, Y, Z, x, Y, Z}, {x, y, z, x, y, Z, x, Y, Z, x, Y, z}, {X, y, z, X, Y, z, X, Y, Z, X, y, Z}, {x, Y, z, x, Y, Z, X, Y, Z, X, Y, z}, {x, y, z, X, y, z, X, y, Z, x, y, Z}}; for (float[] a : f) for (int i = 0; i < 12; i += 3) q.vertex(m, a[i], a[i + 1], a[i + 2]).color(c).endVertex(); }

    /** Las caras enteras que se ven, a cinco bloques o menos. */
    private static Sombra busca(Level l, BlockPos c) {
        Sombra s = new Sombra(); BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos(), v = new BlockPos.MutableBlockPos(); int r = VelaNegra.RADIO; float e = .004F;
        for (int x = -r; x <= r; x++) for (int y = -r; y <= r; y++) for (int z = -r; z <= r; z++) { b.setWithOffset(c, x, y, z); BlockState q = l.getBlockState(b); if (q.isAir() || !q.getFluidState().isEmpty() && !q.canOcclude()) continue; float bajo = 0; if (!q.isCollisionShapeFullBlock(l, b)) { var f = q.getShape(l, b); if (!f.isEmpty()) { var a = f.bounds(); if (a.getXsize() > .99 && a.getZsize() > .99 && a.minY < .01) bajo = (float) a.maxY; } }
            for (Direction d : Direction.values()) { double lejos = Math.sqrt((x + d.getStepX() * .5) * (x + d.getStepX() * .5) + (y + d.getStepY() * .5) * (y + d.getStepY() * .5) + (z + d.getStepZ() * .5) * (z + d.getStepZ() * .5)); int i = (int) lejos; if (i >= PASO.length || s.n >= CABEN) continue; boolean entera = q.isFaceSturdy(l, b, d); if (!entera && (bajo <= 0 || d == Direction.DOWN)) continue; v.setWithOffset(b, d); BlockState w = l.getBlockState(v); if (w.canOcclude() && w.isFaceSturdy(l, v, d.getOpposite())) continue;
                float X = x + (d.getStepX() > 0 ? 1 + e : d.getStepX() < 0 ? -e : 0), Y = y + (d.getStepY() > 0 ? 1 + e : d.getStepY() < 0 ? -e : 0), Z = z + (d.getStepZ() > 0 ? 1 + e : d.getStepZ() < 0 ? -e : 0); if (!entera && d == Direction.UP) Y = y + bajo + e; float T = entera ? y + 1 : y + bajo; float[] a = switch (d.getAxis()) { case X -> new float[] {X, y, z, X, T, z, X, T, z + 1, X, y, z + 1}; case Y -> new float[] {x, Y, z, x + 1, Y, z, x + 1, Y, z + 1, x, Y, z + 1}; default -> new float[] {x, y, Z, x + 1, y, Z, x + 1, T, Z, x, T, Z}; }; int o = s.n++ * 13; System.arraycopy(a, 0, s.v, o, 12); s.v[o + 12] = PASO[i]; } }
        return s;
    }
    @Override public int getViewDistance() { return 48; }
}
