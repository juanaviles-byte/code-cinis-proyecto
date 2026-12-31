package com.codecinis.client.grimorios;

import com.codecinis.client.armadura.Vetas;
import com.codecinis.core.grimorios.*;
import com.codecinis.core.grimorios.Golpe.Forma;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.*;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

/** Lo que un duelo dibuja en el suelo: el borde de pixeles, mitad de cada libro, y la forma del conjuro que viene. No pone ningun bloque. */
final class Campo {
    /** Los costos, para medir. */ static long nanos; static int cuadros;
    final Vec3 c; final int uno, otro; private final double hacia; private int[][] alto; private VertexBuffer lista; private float hecho = -1; int edad, cierra = -1;
    private static final int PARTES = 352;

    Campo(Vec3 c, int uno, int otro, double hacia) { this.c = c; this.uno = uno; this.otro = otro; this.hacia = hacia; }
    /** De 0 a 1: cuanto hay de campo. */
    float hay(float parcial) { float k = Math.min(1, (edad + parcial) / Fuerza.ENTRA); if (cierra >= 0) k = Math.min(k, 1 - (edad + parcial - cierra) / Fuerza.SALE); return Mth.clamp(k, 0, 1); }
    boolean termino() { return cierra >= 0 && edad - cierra > Fuerza.SALE; }
    void suelta() { if (lista != null) lista.close(); lista = null; }

    /** El piso mas cercano a esa altura, o NaN. */
    static double piso(ClientLevel l, double x, double y, double z, int sube, int baja) {
        BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(y) + sube, Mth.floor(z)); boolean libre = false; for (int i = 0; i <= sube + baja; i++, b.move(0, -1, 0)) { VoxelShape s = l.getBlockState(b).getCollisionShape(l, b); if (s.isEmpty()) { libre = true; continue; } if (libre || i == 0) return b.getY() + s.max(Direction.Axis.Y); } return Double.NaN;
    }
    private void mide(ClientLevel l) {
        // La altura del suelo se busca una sola vez, al abrir.
        alto = new int[PARTES][]; double antes = c.y; for (int i = 0; i < PARTES; i++) { double a = i * Math.PI * 2 / PARTES, y = piso(l, c.x + Math.cos(a) * Fuerza.RADIO, antes, c.z + Math.sin(a) * Fuerza.RADIO, 6, 9); if (Double.isNaN(y)) y = antes; antes = y; alto[i] = new int[] {(int) Math.round((y - c.y) * 16), 2 + Math.floorMod(i * 31 + i / 7 * 17, 5) / 2 + (i % 11 == 0 ? 2 : 0)}; }
    }
    private int color(int i, int j) { double a = i * Math.PI * 2 / PARTES; double d = Math.cos(a - hacia) + (Math.floorMod(i * 13 + j * 7, 10) - 4.5) * .05; int base = d > 0 ? otro : uno; int o = Math.floorMod(i * 7 + j * 5, 6); return o == 0 ? Vetas.color(base, true) : o < 3 ? oscuro(color1(base), .78F) : color1(base); }
    private static int color1(int clase) { return clase < 0 ? 0xE8D8B0 : Vetas.color(clase, false); }
    static int oscuro(int c, float k) { return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }
    static int mezcla(int a, int b, float k) { return (int) Mth.lerp(k, a >> 16 & 255, b >> 16 & 255) << 16 | (int) Mth.lerp(k, a >> 8 & 255, b >> 8 & 255) << 8 | (int) Mth.lerp(k, a & 255, b & 255); }
    /** Se arma dando la vuelta desde cada lado, y despues queda guardado en la tarjeta. */
    private void arma(ClientLevel l, float k) {
        if (alto == null) mide(l); BufferBuilder b = Tesselator.getInstance().getBuilder(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); float t = 1 / 16F;
        for (int i = 0; i < PARTES; i++) { double a = i * Math.PI * 2 / PARTES; float llega = (float) Math.abs(Math.cos(a - hacia)); float q = Mth.clamp(k * 2 - (1 - llega), 0, 1); int n = Math.round(alto[i][1] * q); if (n <= 0) continue; float x = Math.round(Math.cos(a) * Fuerza.RADIO * 16) / 16F, z = Math.round(Math.sin(a) * Fuerza.RADIO * 16) / 16F, y = alto[i][0] / 16F;
            for (int j = 0; j < n; j++) { int co = color(i, j); float s = j == n - 1 && i % 11 != 0 ? t * 1.5F : t * 2; caja(b, x - s, y + j * t * 4 + (j > 0 ? t : 0), z - s, s * 2, j == n - 1 ? t * 2 : t * 4, co); } }
        BufferBuilder.RenderedBuffer r = b.end(); if (lista == null) lista = new VertexBuffer(VertexBuffer.Usage.DYNAMIC); lista.bind(); lista.upload(r); VertexBuffer.unbind(); hecho = k;
    }
    private static void caja(VertexConsumer v, float x, float y, float z, float w, float h, int c) {
        float X = x + w, Y = y + h, Z = z + w; cara(v, c, 1, x, Y, z, x, Y, Z, X, Y, Z, X, Y, z); cara(v, c, .72F, x, y, z, x, Y, z, X, Y, z, X, y, z); cara(v, c, .72F, X, y, Z, X, Y, Z, x, Y, Z, x, y, Z); cara(v, c, .58F, x, y, Z, x, Y, Z, x, Y, z, x, y, z); cara(v, c, .58F, X, y, z, X, Y, z, X, Y, Z, X, y, Z);
    }
    private static void cara(VertexConsumer v, int c, float k, float... p) { int r = (int) ((c >> 16 & 255) * k), g = (int) ((c >> 8 & 255) * k), b = (int) ((c & 255) * k); for (int i = 0; i < 12; i += 3) v.vertex(p[i], p[i + 1], p[i + 2]).color(r, g, b, 255).endVertex(); }

    // ------------------------------------------------------------------ el conjuro que viene

    /** Una forma en el suelo que se va llenando: cuando se llena, cae. */
    static final class Aviso {
        final int ser; final Golpe g; final int dura; final boolean mio; final int color, luz; int edad; private final List<float[]> celdas = new ArrayList<>(); final Vec3 o, a;
        Aviso(ClientLevel l, int ser, Golpe g, int dura, Vec3 o, Vec3 a, boolean mio, int color, int luz) {
            this.ser = ser; this.g = g; this.dura = dura; this.mio = mio; this.color = color; this.luz = luz; this.o = o; this.a = a; if (g.propio() || g.forma() == Forma.MARCA) return;
            double r = g.forma() == Forma.CIRCULO || g.forma() == Forma.PASO ? g.ancho() : g.alcance(), cx = g.forma() == Forma.CIRCULO || g.forma() == Forma.PASO ? a.x : o.x, cz = g.forma() == Forma.CIRCULO || g.forma() == Forma.PASO ? a.z : o.z, y = g.forma() == Forma.CIRCULO || g.forma() == Forma.PASO ? a.y : o.y, paso = r > 4.8 && g.forma() != Forma.LINEA ? .5 : .25; Map<Long, Double> pisos = new HashMap<>();
            for (double x = Math.floor((cx - r - .5) / paso) * paso; x <= cx + r + .5; x += paso) for (double z = Math.floor((cz - r - .5) / paso) * paso; z <= cz + r + .5; z += paso) {
                double px = x + paso / 2, pz = z + paso / 2; if (!g.toca(o.x, o.z, a.x, a.z, px, pz, 0)) continue; boolean borde = !(g.toca(o.x, o.z, a.x, a.z, px + paso, pz, 0) && g.toca(o.x, o.z, a.x, a.z, px - paso, pz, 0) && g.toca(o.x, o.z, a.x, a.z, px, pz + paso, 0) && g.toca(o.x, o.z, a.x, a.z, px, pz - paso, 0));
                int ix = (int) Math.round(x / paso), iz = (int) Math.round(z / paso); if (!borde && (ix + iz & 1) != 0) continue; double h = pisos.computeIfAbsent(BlockPos.asLong(Mth.floor(px), 0, Mth.floor(pz)), k -> piso(l, px, y, pz, 3, 4)); if (Double.isNaN(h)) continue; double d = Math.hypot(px - (g.forma() == Forma.CIRCULO || g.forma() == Forma.PASO ? a.x : o.x), pz - (g.forma() == Forma.CIRCULO || g.forma() == Forma.PASO ? a.z : o.z)) / r; celdas.add(new float[] {(float) (x - o.x), (float) (h - o.y), (float) (z - o.z), (float) paso, borde ? -1 : (float) Mth.clamp(d, 0, 1), Math.floorMod(ix * 7 + iz * 13, 4)}); if (celdas.size() > 1400) return;
            }
        }
        void dibuja(BufferBuilder b, Vec3 cam, float parcial) {
            float k = Math.min(1, (edad + parcial) / dura); boolean apura = k > .72F && (edad / 3 & 1) == 0; float ox = (float) (o.x - cam.x), oy = (float) (o.y - cam.y) + .025F, oz = (float) (o.z - cam.z);
            for (float[] q : celdas) { boolean borde = q[4] < 0; if (!borde && q[4] > k) continue; int c = borde ? mio ? 0xF0C860 : apura ? 0xFFD0A0 : 0xE0402C : q[5] == 0 ? luz : q[5] == 1 ? oscuro(color, .8F) : color; float m = q[3] * (borde ? 0 : .14F), x = ox + q[0] + m, y = oy + q[1], z = oz + q[2] + m, w = q[3] - m * 2; int r = c >> 16 & 255, g = c >> 8 & 255, bl = c & 255, al = mio ? 150 : borde ? 235 : 215; b.vertex(x, y, z).color(r, g, bl, al).endVertex(); b.vertex(x, y, z + w).color(r, g, bl, al).endVertex(); b.vertex(x + w, y, z + w).color(r, g, bl, al).endVertex(); b.vertex(x + w, y, z).color(r, g, bl, al).endVertex(); }
        }
        List<float[]> celdas() { return celdas; }
    }

    void dibuja(PoseStack pila, Matrix4f proyecta, Vec3 cam, float parcial, List<Aviso> avisos) {
        Minecraft m = Minecraft.getInstance(); if (m.level == null || cam.distanceToSqr(c) > 72 * 72) return; long antes = System.nanoTime(); float k = hay(parcial); if (k != hecho && (hecho < 0 || k == 1 || k == 0 || Math.abs(k - hecho) > .03F)) arma(m.level, k);
        RenderSystem.enableDepthTest(); RenderSystem.disableCull(); RenderSystem.setShader(GameRenderer::getPositionColorShader); float luz = .55F + .45F * Math.max(m.level.getMaxLocalRawBrightness(BlockPos.containing(c).above()) / 15F, .2F);
        if (lista != null && k > 0) { RenderSystem.disableBlend(); RenderSystem.setShaderColor(luz, luz, luz, 1); pila.pushPose(); pila.translate(c.x - cam.x, c.y - cam.y, c.z - cam.z); lista.bind(); lista.drawWithShader(pila.last().pose(), proyecta, GameRenderer.getPositionColorShader()); VertexBuffer.unbind(); pila.popPose(); RenderSystem.setShaderColor(1, 1, 1, 1); }
        boolean hay = false; for (Aviso a : avisos) hay |= !a.celdas.isEmpty(); if (hay) { RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.depthMask(false); PoseStack v = RenderSystem.getModelViewStack(); v.pushPose(); v.mulPoseMatrix(pila.last().pose()); RenderSystem.applyModelViewMatrix(); BufferBuilder b = Tesselator.getInstance().getBuilder(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); for (Aviso a : avisos) a.dibuja(b, cam, parcial); BufferUploader.drawWithShader(b.end()); v.popPose(); RenderSystem.applyModelViewMatrix(); RenderSystem.depthMask(true); RenderSystem.disableBlend(); }
        RenderSystem.enableCull(); nanos += System.nanoTime() - antes; cuadros++;
    }
}
