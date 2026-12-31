package com.codecinis.client.fx;

import com.codecinis.magic.SparkEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

/**
 * Chispa, dibujada como una semilla de brasa: cascara oscura, corazon encendido y una colita que la sigue bamboleandose. Al caer prende
 * y echa raices cortas por la cara que toco; se secan desde la punta. Todo son cuadrados de un pixel de bloque.
 */
public final class Semilla {
    private static final float PX = 1 / 16F; private static final int CLARO = 0xFFF3C4, AMBAR = 0xFFB03A, ROJO = 0xE8641C, CASCARA = 0x6A2410, CENIZA = 0x5A504A;
    private static final Set<SparkEntity> VAN = Collections.newSetFromMap(new WeakHashMap<>()); private static final List<Raiz> RAICES = new ArrayList<>(); private static ClientLevel donde;
    /** Un pixel de raiz: donde esta y cuando nace. */ private record Pixel(float x, float y, float z, float nace, float fin) { }
    private static final class Raiz { Vec3 o; int eje, dura = 58; float t; final List<Pixel> son = new ArrayList<>(); }
    private Semilla() { }

    static void vuela(SparkEntity s) { VAN.add(s); }

    /** Echa raices desde ese punto de la cara. {@code largo}: pixeles de cada una. */
    static void prende(ClientLevel l, double x, double y, double z, float nx, float ny, float nz, int cuantas, int largo) {
        if (RAICES.size() > 12) RAICES.remove(0); RandomSource r = l.random; Raiz q = new Raiz(); q.eje = nx != 0 ? 0 : ny != 0 ? 1 : 2; q.o = new Vec3(q.eje == 0 ? x + nx * .006 : snap(x), q.eje == 1 ? y + ny * .006 : snap(y), q.eje == 2 ? z + nz * .006 : snap(z)); Set<Integer> hay = new HashSet<>(); float giro = r.nextFloat() * Mth.TWO_PI;
        for (int i = 0; i < cuantas; i++) {
            float a = giro + i * Mth.TWO_PI / cuantas + (r.nextFloat() - .5F) * .7F, u = 0, v = 0; int n = largo * 2 / 3 + r.nextInt(largo / 2 + 1);
            for (int k = 0; k < n; k++) { a += (r.nextFloat() - .5F) * 1.3F; u += Mth.cos(a); v += Mth.sin(a); int U = Math.round(u), V = Math.round(v); if (!hay.add(U * 64 + V)) continue; Vec3 p = punto(q, U, V); if (!pisa(l, p, nx, ny, nz)) break; q.son.add(new Pixel((float) (p.x - q.o.x), (float) (p.y - q.o.y), (float) (p.z - q.o.z), k * .7F, k / (float) n)); if (k > 1 && r.nextInt(4) == 0) { int W = U + (r.nextBoolean() ? 1 : -1); Vec3 w = punto(q, W, V); if (hay.add(W * 64 + V) && pisa(l, w, nx, ny, nz)) q.son.add(new Pixel((float) (w.x - q.o.x), (float) (w.y - q.o.y), (float) (w.z - q.o.z), k * .7F + 1, k / (float) n)); } }
        }
        q.son.add(new Pixel(0, 0, 0, 0, 0)); RAICES.add(q);
    }
    private static double snap(double v) { return Math.floor(v * 16) / 16; }
    private static Vec3 punto(Raiz q, int u, int v) { double a = u * PX, b = v * PX; return q.eje == 0 ? q.o.add(0, a, b) : q.eje == 1 ? q.o.add(a, 0, b) : q.o.add(a, b, 0); }
    /** Hay bloque debajo y nada encima: la raiz no flota ni se mete en otra cosa. */
    private static boolean pisa(ClientLevel l, Vec3 p, float nx, float ny, float nz) { double c = PX / 2; Vec3 m = p.add(nx == 0 ? c : 0, ny == 0 ? c : 0, nz == 0 ? c : 0); BlockPos b = BlockPos.containing(m.x - nx * .05, m.y - ny * .05, m.z - nz * .05), e = BlockPos.containing(m.x + nx * .05, m.y + ny * .05, m.z + nz * .05); BlockState s = l.getBlockState(b); return s.isSolidRender(l, b) && !l.getBlockState(e).isSolidRender(l, e); }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) { if (e.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return; if (Minecraft.getInstance().level != donde) { donde = Minecraft.getInstance().level; VAN.clear(); RAICES.clear(); } if (RAICES.isEmpty()) return; RAICES.removeIf(q -> ++q.t > q.dura); }

    @SubscribeEvent public static void alMundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || VAN.isEmpty() && RAICES.isEmpty()) return; VAN.removeIf(s -> s.isRemoved()); if (VAN.isEmpty() && RAICES.isEmpty()) return; Vec3 c = e.getCamera().getPosition(); float pa = e.getPartialTick(); PoseStack p = e.getPoseStack(); Matrix4f m = p.last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); for (Raiz q : RAICES) raiz(b, m, q, c, pa); for (SparkEntity s : VAN) semilla(b, m, s, c, pa); var r = b.end();
        RenderSystem.enableDepthTest(); RenderSystem.depthMask(true); RenderSystem.disableBlend(); RenderSystem.disableCull(); RenderSystem.enablePolygonOffset(); RenderSystem.polygonOffset(-1, -10); RenderSystem.setShader(GameRenderer::getPositionColorShader); RenderSystem.setShaderColor(1, 1, 1, 1);
        PoseStack v = RenderSystem.getModelViewStack(); v.pushPose(); v.setIdentity(); RenderSystem.applyModelViewMatrix(); BufferUploader.drawWithShader(r); v.popPose(); RenderSystem.applyModelViewMatrix(); RenderSystem.polygonOffset(0, 0); RenderSystem.disablePolygonOffset(); RenderSystem.enableCull();
    }
    private static void raiz(BufferBuilder b, Matrix4f m, Raiz q, Vec3 c, float pa) {
        float t = q.t + pa, x = (float) (q.o.x - c.x), y = (float) (q.o.y - c.y), z = (float) (q.o.z - c.z), seca = Mth.clamp((t - 26) / 30, 0, 1);
        for (Pixel k : q.son) { float v = t - k.nace; if (v < 0) continue; float queda = 1.15F - k.fin * .75F - seca * 1.25F; if (queda < -.12F) continue; int col = v < 2.5F ? CLARO : queda > .45F ? AMBAR : queda > .2F ? ROJO : queda > .02F ? CASCARA : CENIZA; float X = x + k.x, Y = y + k.y, Z = z + k.z; if (q.eje == 1) cara(b, m, X, Y, Z, X, Y, Z + PX, X + PX, Y, Z + PX, X + PX, Y, Z, col); else if (q.eje == 0) cara(b, m, X, Y, Z, X, Y + PX, Z, X, Y + PX, Z + PX, X, Y, Z + PX, col); else cara(b, m, X, Y, Z, X + PX, Y, Z, X + PX, Y + PX, Z, X, Y + PX, Z, col); }
        float g = Mth.clamp(1 - seca * 1.6F, 0, 1) * 2.4F * PX; if (g > .02F) cubo(b, m, x + PX / 2, y + (q.eje == 1 ? g / 2 : PX / 2), z + PX / 2, g, (int) t % 6 < 3 ? CLARO : AMBAR);
    }
    private static final org.joml.Vector3f CORRE = new org.joml.Vector3f();
    /** Donde se ve a esa distancia recorrida: por su camino, con un bamboleo que nace en cero. */
    private static Vec3 en(SparkEntity s, Vec3 cabeza, Vec3 va, Vec3 lado, Vec3 alto, float lejos, float atras) {
        float f = lejos - atras, k = Mth.clamp(f / 2, 0, 1), id = s.getId() * 1.7F; SparkRenderer.offset(s.getOwner(), Math.max(0, f), CORRE); return cabeza.subtract(va.scale(atras)).add(CORRE.x, CORRE.y, CORRE.z).add(lado.scale(Mth.sin(f * 1.15F + id) * .20F * k)).add(alto.scale(Mth.sin(f * 1.7F + id * 2) * .13F * k));
    }
    private static void semilla(BufferBuilder b, Matrix4f m, SparkEntity s, Vec3 c, float pa) {
        float lejos = s.travelled(pa); Vec3 va = s.getDeltaMovement(); if (lejos <= .05F || va.lengthSqr() < .01) return; va = va.normalize(); Vec3 lado = va.cross(new Vec3(0, 1, 0)); lado = lado.lengthSqr() < .001 ? new Vec3(1, 0, 0) : lado.normalize(); Vec3 alto = lado.cross(va), cab = new Vec3(Mth.lerp(pa, s.xo, s.getX()), Mth.lerp(pa, s.yo, s.getY()) + s.getBbHeight() / 2, Mth.lerp(pa, s.zo, s.getZ())).subtract(c); float g = (s.isWeak() ? .7F : 1) * Mth.clamp(.3F + lejos * .28F, 0, 1); /* junto al ojo no tapa la vista */ int late = (int) (lejos * 2) & 1;
        // La colita: motas sueltas, mas chicas y mas frias mientras mas atras.
        int n = s.isWeak() ? 5 : 9; for (int i = n; i > 0; i--) { float a = .12F + i * .13F; if (a > lejos) continue; Vec3 q = en(s, cab, va, lado, alto, lejos, a); cubo(b, m, (float) q.x, (float) q.y - i * .006F, (float) q.z, PX * g * (1.9F - 1.3F * i / n), i < n * .35F ? AMBAR : i < n * .7F ? ROJO : CASCARA); }
        Vec3 h = en(s, cab, va, lado, alto, lejos, 0), w = h.add(va.scale(.07 * g)); cubo(b, m, (float) w.x, (float) w.y, (float) w.z, PX * 2.9F * g, CASCARA); /* de quien lanza se ve la brasa, no la cascara */ cubo(b, m, (float) (h.x - va.x * .04 * g), (float) (h.y - va.y * .04 * g), (float) (h.z - va.z * .04 * g), PX * 3.3F * g, late == 0 ? CLARO : AMBAR);
    }
    private static void cubo(BufferBuilder b, Matrix4f m, float x, float y, float z, float g, int c) {
        float h = g / 2, x0 = x - h, x1 = x + h, y0 = y - h, y1 = y + h, z0 = z - h, z1 = z + h; int s = mas(c, .82F), t = mas(c, .68F);
        cara(b, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, c); cara(b, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, t); cara(b, m, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, s); cara(b, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, s); cara(b, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, t); cara(b, m, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, t);
    }
    private static int mas(int c, float k) { return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }
    private static void cara(BufferBuilder b, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int c) { int r = c >> 16 & 255, g = c >> 8 & 255, z = c & 255; b.vertex(m, ax, ay, az).color(r, g, z, 255).endVertex(); b.vertex(m, bx, by, bz).color(r, g, z, 255).endVertex(); b.vertex(m, cx, cy, cz).color(r, g, z, 255).endVertex(); b.vertex(m, dx, dy, dz).color(r, g, z, 255).endVertex(); }
}
