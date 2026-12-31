package com.codecinis.client.pulso;

import com.codecinis.client.cuerpos.Grano;
import com.codecinis.core.pulso.*;
import com.codecinis.pulso.Cosas;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;
import org.jetbrains.annotations.Nullable;

/**
 * Hilos de luz granate. Son tramos rectos de seccion cuadrada, no particulas, y entre todos nunca pasan de veinticuatro. En reposo
 * casi no se ven; al latir se encienden por orden, de una punta a la otra.
 */
public final class Hebras {
    private static final int TOPE = 24, OSCURO = 0x5A0E1C, VIVO = 0xE0304A, CLARO = 0xFF9A90;
    private static final class Hebra { int a, b, edad, dura, tira; @Nullable Vec3 punto; String tipo; Vec3 ultA, ultB; }
    private static final List<Hebra> SON = new ArrayList<>(); private static ListTag tazas = new ListTag();
    /** Para medir lo que cuesta. */ public static long nanos; public static int cuadros, tramos;
    private Hebras() { }
    static void olvida() { SON.clear(); tazas = new ListTag(); }
    static void llega(CompoundTag t) {
        Hebra h = new Hebra(); h.a = t.contains("a") ? t.getInt("a") : -1; h.b = t.contains("b") ? t.getInt("b") : -1; h.dura = t.getInt("d"); h.tipo = t.getString("t"); if (t.contains("x")) h.punto = new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"));
        for (Hebra o : SON) if (o.tipo.equals(h.tipo) && o.a == h.a && o.b == h.b && (h.b >= 0 || h.punto != null && h.punto.equals(o.punto))) { h.edad = Math.min(o.edad, 6); h.dura += h.edad; SON.remove(o); break; } SON.add(0, h); while (SON.size() > 8) SON.remove(SON.size() - 1);
    }
    /** El dolor paso por ese hilo: se tensa. */
    static void tira(CompoundTag t) { int a = t.getInt("a"), b = t.getInt("b"); for (Hebra h : SON) if (h.tipo.equals("une") && (h.a == a && h.b == b || h.a == b && h.b == a)) h.tira = 8; }
    static void tazas(CompoundTag t) { tazas = t.getList("c", Tag.TAG_COMPOUND); }

    static void pasa() {
        for (Iterator<Hebra> i = SON.iterator(); i.hasNext(); ) { Hebra h = i.next(); if (h.tira > 0) h.tira--; if (++h.edad > h.dura) { i.remove(); if (!h.tipo.equals("guia")) suelta(h); } }
        ClientLevel l = Minecraft.getInstance().level; if (l == null || !Latido24.late(l.getGameTime())) return;
        // Un Cuenco que recuerda late cuando lo ven.
        for (Tag x : tazas) { CompoundTag q = (CompoundTag) x; if (q.getInt("e") == Taza.RECUERDA) { BlockPos b = BlockPos.of(q.getLong("b")); if (b.distSqr(Minecraft.getInstance().player.blockPosition()) < 49) { l.playLocalSound(b, net.minecraft.sounds.SoundEvents.WARDEN_HEARTBEAT, net.minecraft.sounds.SoundSource.BLOCKS, .35F, .9F, false); for (int i = 0; i < 5; i++) { float a = l.random.nextFloat() * Mth.TWO_PI; Grano.suelta(l, b.getX() + .5 + Mth.cos(a) * .25, b.getY() + .5, b.getZ() + .5 + Mth.sin(a) * .25, Mth.cos(a) * .01, .05, Mth.sin(a) * .01, i % 2 == 0 ? VIVO : OSCURO, .045F, .5F, 14, true); } } } }
    }
    private static final class Latido24 { static boolean late(long h) { return h % 24 == 0; } }
    /** Al soltarse, el hilo cae en unos pocos pixeles. */
    private static void suelta(Hebra h) { ClientLevel l = Minecraft.getInstance().level; if (l == null || h.ultA == null) return; for (int i = 0; i < 8; i++) { Vec3 v = h.ultA.lerp(h.ultB, i / 7.0); Grano.suelta(l, v.x, v.y, v.z, (l.random.nextFloat() - .5) * .04, .02, (l.random.nextFloat() - .5) * .04, i % 3 == 0 ? VIVO : OSCURO, .045F, .6F, 14 + l.random.nextInt(8), false); } }

    @Nullable private static Vec3 pecho(ClientLevel l, int id, @Nullable Vec3 si, float t) {
        Entity e = id < 0 ? null : l.getEntity(id); if (e == null) return si; Minecraft m = Minecraft.getInstance(); Vec3 p = e.getPosition(t);
        // En primera persona sale de abajo de la vista, para no tapar nada.
        if (e == m.player && m.options.getCameraType().isFirstPerson()) return m.gameRenderer.getMainCamera().getPosition().add(new Vec3(m.gameRenderer.getMainCamera().getLookVector()).scale(.9)).add(0, -.62, 0);
        return p.add(0, e.getBbHeight() * .62, 0);
    }

    @SubscribeEvent public static void alDibujar(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return; Minecraft m = Minecraft.getInstance(); ClientLevel l = m.level; if (l == null || m.player == null) return; ItemStack s = m.player.getMainHandItem(); boolean huso = s.is(Cosas.HUSO.get()), ve = huso || VistaPulso.lleva(); int hilos = SON.size();
        List<CompoundTag> ver = new ArrayList<>(); int lazos = 0; if (ve) for (Tag x : tazas) { CompoundTag q = (CompoundTag) x; if (BlockPos.of(q.getLong("b")).distSqr(m.player.blockPosition()) < 400) { ver.add(q); lazos += q.getIntArray("h").length / 5; } }
        boolean tiende = huso && s.hasTag() && s.getTag().contains("desde") && s.getTag().getString("mundo").equals(l.dimension().location().toString()); int todos = hilos + lazos + (tiende ? 1 : 0); if (todos == 0) return; long ya = System.nanoTime();
        // Los tramos se reparten: con muchos hilos, cada uno es mas simple. Nunca pasan de veinticuatro.
        int cada = Math.max(1, Math.min(12, TOPE / todos)); int[] queda = {TOPE}; float t = e.getPartialTick(); Vec3 cam = e.getCamera().getPosition(); ox = (float) cam.x; oy = (float) cam.y; oz = (float) cam.z; PoseStack p = e.getPoseStack(); p.pushPose(); p.translate(-cam.x, -cam.y, -cam.z); Matrix4f k = p.last().pose();
        RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.disableCull(); RenderSystem.enableDepthTest(); RenderSystem.depthMask(false); RenderSystem.setShader(GameRenderer::getPositionColorShader); BufferBuilder b = Tesselator.getInstance().getBuilder(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); float hora = l.getGameTime() + t; int per = VistaPulso.periodo();
        for (Hebra h : SON) {
            Vec3 x = pecho(l, h.a, h.ultA, t), y = h.b >= 0 ? pecho(l, h.b, h.punto != null ? h.punto : h.ultB, t) : h.punto; if (x == null || y == null) continue; h.ultA = x; h.ultB = y; float v = Math.min(1, (h.edad + t) / 4) * Math.min(1, (h.dura - h.edad - t) / 6);
            if (h.tipo.equals("nudo")) { anillo(b, k, l.getEntity(h.a), y, Math.min(cada, 8), queda, v, hora, per); continue; }
            float llega = h.tipo.equals("sale") ? Math.min(1, (h.edad + t) / 3) : 1; hilo(b, k, x, x.lerp(y, llega), cada, queda, h.tipo.equals("sale") || h.tira > 0 ? 0 : h.tipo.equals("guia") ? .25F : .5F, h.tipo.equals("sale") || h.tira > 0 ? 1 : .45F, v, hora, per, h.tipo.equals("guia") ? .016F : .026F);
        }
        for (CompoundTag q : ver) { BlockPos c = BlockPos.of(q.getLong("b")); int[] h = q.getIntArray("h"); for (int i = 0; i + 4 < h.length; i += 5) hilo(b, k, new Vec3(c.getX() + .5, c.getY() + .5, c.getZ() + .5), h[i] == Taza.Lazo.PUERTA.ordinal() ? new Vec3(c.getX() + .5, c.getY() + .5, c.getZ() + .5).add(new Vec3(h[i + 1] - c.getX(), 1.5, h[i + 3] - c.getZ()).normalize().scale(2.2)) : new Vec3(h[i + 1] + .5, h[i + 2] + .7, h[i + 3] + .5), cada, queda, .35F, h[i + 4] == 1 ? .3F : .08F, h[i + 4] == 1 ? 1 : .35F, hora, 24, .018F); }
        if (tiende) { BlockPos c = BlockPos.of(s.getTag().getLong("desde")); Vec3 y = pecho(l, m.player.getId(), null, t), x = new Vec3(c.getX() + .5, c.getY() + .5, c.getZ() + .5); if (x.distanceToSqr(y) > 900) x = y.add(x.subtract(y).normalize().scale(30)); hilo(b, k, x, y, cada, queda, .4F, .6F, 1, hora, per, .022F); }
        BufferUploader.drawWithShader(b.end()); RenderSystem.depthMask(true); RenderSystem.enableCull(); RenderSystem.disableBlend(); p.popPose(); nanos += System.nanoTime() - ya; cuadros++; tramos = TOPE - queda[0];
    }
    /** @param cuelga cuanto cede al medio; {@code base} cuanto se ve en reposo */
    private static void hilo(BufferBuilder b, Matrix4f m, Vec3 x, Vec3 y, int n, int[] queda, float cuelga, float base, float v, float hora, int per, float w) {
        n = Math.min(n, queda[0]); if (n <= 0 || v <= .02F) return; queda[0] -= n; double largo = x.distanceTo(y); if (largo < .05) return; float onda = hora % per / (per * .5F); Vec3 a = x;
        for (int i = 1; i <= n; i++) { float f = i / (float) n; Vec3 c = x.lerp(y, f).add(0, -Math.sin(Math.PI * f) * cuelga * Math.min(1.6, largo * .12), 0); float d = Math.abs((f - .5F / n) - onda), e = Math.max(0, 1 - d * Math.max(3, n * .6F)); int col = e > .6F ? mezcla(VIVO, CLARO, (e - .6F) * 2.5F) : mezcla(OSCURO, VIVO, Math.max(e * 1.6F, (base - .3F))); tramo(b, m, a, c, w * (1 + e * .7F), col, (int) (255 * v * Math.min(1, base + e))); a = c; }
    }
    /** Un nudo: un cuadrado que se cierra alrededor, y late. */
    private static void anillo(BufferBuilder b, Matrix4f m, @Nullable Entity q, Vec3 c, int n, int[] queda, float v, float hora, int per) {
        n = Math.min(Math.max(4, n), queda[0]); if (n < 4) return; queda[0] -= n; float w = (q == null ? .5F : q.getBbWidth() * .5F) * (1.15F + .5F * (1 - v)) + .06F, e = Latido.fuerza(hora, per); Vec3 a = null; int lados = n >= 8 ? 8 : 4;
        for (int i = 0; i <= lados; i++) { float g = i * Mth.TWO_PI / lados + Mth.PI / lados; Vec3 d = c.add(Mth.cos(g) * w * 1.3, (i % 2 == 0 ? .05 : -.05), Mth.sin(g) * w * 1.3); if (a != null) tramo(b, m, a, d, .034F + e * .012F, mezcla(VIVO, CLARO, e * .8F), (int) (255 * v * (.75F + .25F * e))); a = d; }
    }
    static int mezcla(int a, int b, float f) { f = Mth.clamp(f, 0, 1); return (int) Mth.lerp(f, a >> 16 & 255, b >> 16 & 255) << 16 | (int) Mth.lerp(f, a >> 8 & 255, b >> 8 & 255) << 8 | (int) Mth.lerp(f, a & 255, b & 255); }
    /** Una caja larga entre dos puntos: cuatro caras planas, con las de arriba mas claras. Cerca de los ojos se afina, para no tapar. */
    private static void tramo(BufferBuilder b, Matrix4f m, Vec3 p, Vec3 q, float w, int c, int alfa) {
        float x = (float) p.x, y = (float) p.y, z = (float) p.z, X = (float) q.x, Y = (float) q.y, Z = (float) q.z, dx = X - x, dy = Y - y, dz = Z - z, l = Mth.sqrt(dx * dx + dy * dy + dz * dz); if (l < 1e-3F) return; dx /= l; dy /= l; dz /= l;
        float sx, sy = 0, sz; if (Math.abs(dy) > .95F) { sx = 1; sz = 0; } else { float k = Mth.sqrt(dx * dx + dz * dz); sx = -dz / k; sz = dx / k; } float rx = -sz * dy + sy * dz, ry = sz * dx - sx * dz, rz = sx * dy - sy * dx; if (ry < 0) { rx = -rx; ry = -ry; rz = -rz; } float u = w * cerca(x, y, z), v = w * cerca(X, Y, Z);
        for (int i = 0; i < 4; i++) { float a = A[i], e = B[i], f = A[i + 1], h = B[i + 1], k = LUZ[i]; int R = (int) ((c >> 16 & 255) * k), G = (int) ((c >> 8 & 255) * k), D = (int) ((c & 255) * k);
            b.vertex(m, x + (sx * a + rx * e) * u, y + (sy * a + ry * e) * u, z + (sz * a + rz * e) * u).color(R, G, D, alfa).endVertex(); b.vertex(m, x + (sx * f + rx * h) * u, y + (sy * f + ry * h) * u, z + (sz * f + rz * h) * u).color(R, G, D, alfa).endVertex(); b.vertex(m, X + (sx * f + rx * h) * v, Y + (sy * f + ry * h) * v, Z + (sz * f + rz * h) * v).color(R, G, D, alfa).endVertex(); b.vertex(m, X + (sx * a + rx * e) * v, Y + (sy * a + ry * e) * v, Z + (sz * a + rz * e) * v).color(R, G, D, alfa).endVertex(); }
    }
    private static final float[] A = {1, -1, -1, 1, 1}, B = {1, 1, -1, -1, 1}, LUZ = {1, .8F, .6F, .8F}; private static float ox, oy, oz;
    private static float cerca(float x, float y, float z) { x -= ox; y -= oy; z -= oz; return Mth.clamp((x * x + y * y + z * z) / 9, .22F, 1); }
}
