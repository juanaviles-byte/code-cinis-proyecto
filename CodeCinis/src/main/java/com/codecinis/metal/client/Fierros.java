package com.codecinis.metal.client;

import com.codecinis.client.granos.Nube;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.*;
import org.joml.Math;

/** Lo que cada clase le hace a una cosa comun de Minecraft. Los pixeles son los del dibujo original: aqui solo se mueven y se tiñen. */
final class Fierros {
    private static final Map<String, int[][]> L = new HashMap<>();
    /** x, y, color de cada pixel con tinta. */
    private static int[][] lee(String n) { return L.computeIfAbsent(n, k -> { List<int[]> r = new ArrayList<>(); try (NativeImage m = NativeImage.read(Minecraft.getInstance().getResourceManager().open(ResourceLocation.withDefaultNamespace("textures/item/" + n + ".png")))) { for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int c = m.getPixelRGBA(x, y); if ((c >>> 24) > 100) r.add(new int[] {x, y, 0xFF000000 | (c & 255) << 16 | c & 0xFF00 | c >> 16 & 255}); } } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); } return r.toArray(new int[0][]); }); }
    private static float az(int a, int b) { float s = Mth.sin(a * 12.9898F + b * 78.233F) * 43758.547F; return s - Mth.floor(s); }
    private static float tri(float x) { x = x - Mth.floor(x); return x < .5F ? x * 2 : 2 - x * 2; }

    private static Matrix4f P; private static int luz; private static final Vector3f V = new Vector3f();
    private static void p(float x, float y, float z, int c, boolean brilla) { V.set((x - 7.5F) / 16, (7.5F - y) / 16, z / 16); P.transformPosition(V); Nube.solido(V.x, V.y, V.z, .034F, c, brilla ? LightTexture.FULL_BRIGHT : luz); }

    /** t: ticks. q: cuanto se nota, de 0 a 1. */
    static void dibuja(PoseStack s, String clase, String cosa, float t, float q, int l) {
        P = s.last().pose(); luz = l; t = Mth.floor(t / 2) * 2; int[][] a = lee(cosa); boolean hoja = cosa.endsWith("sword");
        for (int i = 0; i < a.length; i++) {
            int x = a[i][0], y = a[i][1], c = a[i][2]; float r = az(x, y), f = (x + 15 - y) / 30F, lomo = x - (15 - y); boolean metal = !hoja || f > .34F; float X = x, Y = y, Z = 0; boolean b = false;
            if (!metal) { p(X, Y, Z, c, false); continue; }
            switch (clase) {
                case "botanico" -> { float sube = (t * .012F) % 1.6F; if (Math.abs(lomo) < 1 + .8F * Mth.sin(f * 20) && f < sube && q > r * .8F) { c = Nube.mezcla(0xFF3D7A31, 0xFF7CC961, r); } if (r > .72F && f < sube - .05F) { float u = Mth.clamp((sube - f) * 4, 0, 1) * q; p(x + (lomo > 0 ? 1 : -1) * 1.2F * u, y - .6F * u, .8F * u, 0xFF62B34E, false); if (r > .88F) p(x + (lomo > 0 ? 2 : -2) * 1.1F * u, y - 1.4F * u, .8F, 0xFFE9D48A, true); } }
                case "filo" -> { float o = (f * 9 - t * .55F) % 7; o = o < 0 ? o + 7 : o; if (o < 1.1F && q > .1F) { c = 0xFFDCF6FF; b = true; if (r > .45F) p(x + (r - .7F) * 9 * q, y + (az(y, x) - .5F) * 7 * q, 1, 0xFF8FE8FF, true); } }
                case "juez" -> { float w = tri(t * .010F) * 34 - 2; boolean noche = x + y * .4F < w; if (noche) c = Nube.mezcla(c, 0xFF241A3A, .78F * q); else { c = Nube.mezcla(c, 0xFFFFE9A8, .55F * q); b = q > .4F; } if (Math.abs(x + y * .4F - w) < 1) { c = 0xFFFFFFFF; b = true; } }
                case "monarca" -> { for (int k = 1; k <= 2; k++) { float d = k * (1.6F + .8F * tri(t * .014F)) * q; if ((x + y + k) % 2 == 0 || r > .4F) p(x - d, y + d * .35F, -1.5F * k, k == 1 ? 0xFF2A2140 : 0xFF17132A, false); } if (r > .9F) { c = 0xFFA86EFF; b = true; } }
                case "baluarte" -> { float g = Math.abs(Mth.sin(x * 1.7F + y * .9F) + Mth.sin(y * 1.9F - x * .6F)); if (g < .32F && r < q) { c = Nube.mezcla(0xFFB07A1E, 0xFFFFE08A, tri(t * .02F + f)); b = true; } }
                case "alquimista" -> { float h = 1 - f, on = .5F * Mth.sin(x * .9F + t * .12F) / 9; if (h + on > 1 - q * .92F) { int k = (int) ((h + on) * 5); c = new int[] {0xFFFF9632, 0xFF46C8A0, 0xFFFFC850, 0xFF3B82E6, 0xFFFF9632, 0xFF46C8A0}[Mth.clamp(k, 0, 5)]; b = r > .7F; } if (r > .90F) { float g = (t * .05F + r * 9) % 1; p(x, y + g * 7, .5F, 0xFFFF9632, true); } }
                case "crisol" -> { float cal = tri(t * .008F) * q; int k = cal > .75F ? 0xFFFFF0B0 : cal > .5F ? 0xFFFFB14A : cal > .3F ? 0xFFFF6A1E : 0xFF9A3B22; c = Nube.mezcla(c, k, Math.min(1, cal * 1.6F)); b = cal > .4F; Y += cal > .6F ? (cal - .6F) * 4 * tri(x * .21F) : 0; }
                case "espora" -> { if (r > .55F && q > (r - .55F) * 2) { c = Nube.mezcla(0xFF1F8C86, 0xFF7CF0DC, az(y, x)); } if (r > .86F) { float u = q; p(x + .5F, y - 1.0F * u, 1, 0xFFEDE3C8, false); p(x + .5F, y - 2.0F * u, 1, 0xFF46D8C8, true); p(x - .5F, y - 2.0F * u, 1, 0xFF2BA79C, false); p(x + 1.5F, y - 2.0F * u, 1, 0xFF2BA79C, false); } }
                case "mascara" -> { float g = Math.abs(Mth.sin(x * 1.3F - y * .8F) + Mth.sin(y * 1.5F + x * .5F)); c = Nube.mezcla(c, 0xFF1C1826, .85F * Mth.clamp(q * 2 - r, 0, 1)); if (g < .22F && q > r) { c = tri(t * .03F - f) > .5F ? 0xFFC79BFF : 0xFF8A50E6; b = true; } if (r > .82F) { float u = (t * .03F + r * 5) % 1; p(x + Mth.sin(u * 6 + r * 9), y - u * 5 * q, .5F, 0xFF2F2A3D, false); } }
                case "metal" -> { X += Mth.sin(y * .8F + t * .25F) * .5F * q; if (tri(f * 2 - t * .03F) > .86F) { c = 0xFFFFFFFF; b = true; } else if (r > .55F) c = 0xFF3E4048; }
                default -> { }
            }
            p(X, Y, Z, c, b); p(X, Y, -1, Nube.mezcla(c, 0xFF000000, .35F), false);
        }
    }
    /** El metal vivo pasa de una cosa a otra: los mismos pixeles buscan su lugar nuevo. */
    static void funde(PoseStack s, String de, String a, float k, float t, int l) {
        P = s.last().pose(); luz = l; int[][] A = lee(de), B = lee(a); int n = Math.max(A.length, B.length);
        for (int i = 0; i < n; i++) { int[] u = A[i % A.length], v = B[(i * 7) % B.length]; float r = az(i, 3), w = Mth.clamp((k - r * .45F) / .55F, 0, 1); w = w * w * (3 - 2 * w); float g = Mth.sin(w * Mth.PI), an = r * 40 + t * .1F; int c = Nube.mezcla(u[2], v[2], w); boolean b = g > .15F && r > .4F; p(Mth.lerp(w, u[0], v[0]) + Mth.cos(an) * g * 2.6F, Mth.lerp(w, u[1], v[1]) + Mth.sin(an) * g * 2.6F, g * 2 * (r - .5F), b ? 0xFFF2F4FA : c, b); }
    }

    private static final List<Object[]> PUESTOS = new ArrayList<>(); private static int t0;
    static void manda(String[] p) { if (p[1].equals("limpia")) { PUESTOS.clear(); return; } PUESTOS.add(new Object[] {Float.parseFloat(p[2]), Float.parseFloat(p[3]), Float.parseFloat(p[4]), Float.parseFloat(p[5]), p[6], p[7], p.length > 8 ? p[8] : null}); t0 = Minecraft.getInstance().player.tickCount; }
    static boolean hay() { return !PUESTOS.isEmpty(); }
    static void mundo(PoseStack s, net.minecraft.world.phys.Vec3 o, float pa, int l) {
        float t = Minecraft.getInstance().player.tickCount - t0 + pa;
        for (Object[] q : PUESTOS) { s.pushPose(); s.translate((float) q[0] - o.x, (float) q[1] - o.y + .04 * Mth.sin(t * .08F + (float) q[0]), (float) q[2] - o.z); float e = (float) q[3]; s.scale(e, e, e); s.mulPose(Axis.YP.rotation(.16F * Mth.sin(t * .05F + (float) q[0]))); if (q[6] != null) funde(s, (String) q[5], (String) q[6], tri(Math.max(0, t - 24) * .009F) * 1.5F - .25F, t, l); else dibuja(s, (String) q[4], (String) q[5], t, Mth.clamp((t - 24) / 40, 0, 1), l); s.popPose(); }
    }
}
