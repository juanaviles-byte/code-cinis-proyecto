package com.codecinis.client.granos;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import org.joml.Math;

/**
 * La capucha y la capa de la 42. No son tela: son granos que se sostienen entre ellos. La capa cuelga de una red de puntos que cae con
 * peso, viento y movimiento; el borde se deshace solo. Reacciona: se alarga al conjurar, se cierra al recibir y se eriza si hay alguien detras.
 */
public final class Manto {
    static final int A = 9, B = 13; private static final int GC = 2000;
    /** Puntos de la red, en el mundo. */
    private final Vec3[][] p = new Vec3[A][B], a = new Vec3[A][B]; private boolean nacido; float largo = 1, largo0 = 1, eriza, eriza0, cierra, cierra0, luz = .35F, luz0 = .35F; private Vec3 hacia = Vec3.ZERO; private LivingEntity detras; private float giro;
    private static float[] gu, gv, gr, gs;

    static { Random r = new Random(7); gu = new float[GC]; gv = new float[GC]; gr = new float[GC]; gs = new float[GC]; for (int i = 0; i < GC; i++) { gu[i] = r.nextFloat(); gv[i] = (float) java.lang.Math.pow(r.nextFloat(), .92); gr[i] = r.nextFloat(); gs[i] = r.nextFloat(); } }

    /** El cuello y los hombros: de donde cuelga. i va de hombro a hombro. */
    private static Vec3 cuelga(AbstractClientPlayer q, int i, float giro, Vec3 pos) { float u = i / (A - 1F) * 2 - 1, x = u * .36F, z = -.155F + .20F * (float) java.lang.Math.pow(java.lang.Math.abs(u), 2.2), y = (q.isCrouching() ? 1.18F : 1.43F) - .055F * u * u; float s = Mth.sin(giro * Mth.DEG_TO_RAD), c = Mth.cos(giro * Mth.DEG_TO_RAD); return pos.add(-x * c - z * s, y, -x * s + z * c); }

    /** Cuanto brilla ahora, de 0 a 1. */
    public float luz(float t) { return Mth.lerp(t, luz0, luz); }

    /** Una vez por tick. */
    public void pasa(AbstractClientPlayer q, boolean conjura, boolean herido, float corta) {
        float g = q.yBodyRot; Vec3 pos = q.position(); float s = Mth.sin(g * Mth.DEG_TO_RAD), c = Mth.cos(g * Mth.DEG_TO_RAD); Vec3 de = new Vec3(-s, 0, c), la = new Vec3(-c, 0, -s);
        if (!nacido || p[0][0].distanceToSqr(pos) > 36) { nacido = true; for (int i = 0; i < A; i++) for (int j = 0; j < B; j++) a[i][j] = p[i][j] = cuelga(q, i, g, pos).add(de.scale(-.02 * j)).add(0, -j * .11, 0); }
        largo0 = largo; eriza0 = eriza; cierra0 = cierra; luz0 = luz;
        if (q.tickCount % 4 == 0 || detras != null && !detras.isAlive()) detras = Minecraft.getInstance().level.getEntitiesOfClass(LivingEntity.class, q.getBoundingBox().inflate(6), w -> !(w instanceof net.minecraft.world.entity.player.Player) && !(w instanceof com.codecinis.soberano.Corrupto) && w.isAlive() && w.position().subtract(pos).normalize().dot(de) < -.25).stream().min(Comparator.comparingDouble(w -> w.distanceToSqr(q))).orElse(null); LivingEntity e = detras; giro = g; mira(q);
        largo += ((conjura ? 1.26F : 1) * (1 - corta) - largo) * .12F; eriza += ((e != null ? 1 : 0) - eriza) * (e != null ? .16F : .07F); cierra += ((herido ? 1 : 0) - cierra) * .14F; luz += ((conjura ? 1 : e != null ? .7F : .32F) - luz) * .15F; if (e != null) hacia = e.getEyePosition();
        double viento = q.tickCount * .045;
        Vec3[][] n = new Vec3[A][B];
        for (int i = 0; i < A; i++) for (int j = 0; j < B; j++) {
            if (j == 0) { n[i][0] = cuelga(q, i, g, pos); continue; }
            Vec3 v = p[i][j].subtract(a[i][j]).scale(.90); float f = j / (B - 1F), u = i / (A - 1F) * 2 - 1;
            v = v.add(0, -.020, 0).add(de.scale(-.0042 * f * (1 + java.lang.Math.sin(viento * 1.7 + i * .5)))).add(la.scale(.0042 * f * java.lang.Math.sin(viento * 2.3 + j * .4 + i * .3)));
            if (conjura) v = v.add(0, .011 * f, 0).add(de.scale(-.016 * f)).add(la.scale(u * .022 * f)).add(0, .012 * f * java.lang.Math.sin(q.tickCount * .33 + i * 1.1), 0);
            if (cierra > .05F) v = v.add(de.scale(.040 * f * cierra * java.lang.Math.abs(u))).add(la.scale(-u * .012 * cierra * f));
            // Tres dedos se levantan hacia el que esta detras.
            if (eriza > .05F && f > .45F) { double dedo = java.lang.Math.max(0, java.lang.Math.cos((i - 4) * 1.57)); Vec3 h = hacia.subtract(p[i][j]); double l = h.length(); if (l > .5) v = v.add(h.scale(.055 * eriza * (f - .45) * dedo / l)).add(0, .030 * eriza * (f - .45) * dedo * (1 + .5 * java.lang.Math.sin(q.tickCount * .4 + i)), 0); }
            n[i][j] = p[i][j].add(v);
        }
        double alto = 1.36 / (B - 1) * largo;
        for (int it = 0; it < 5; it++) for (int i = 0; i < A; i++) for (int j = 1; j < B; j++) {
            Vec3 d = n[i][j].subtract(n[i][j - 1]); double l = d.length(); if (l > 1e-5) { Vec3 k = d.scale((l - alto) / l * (j == 1 ? 1 : .5)); n[i][j] = n[i][j].subtract(k); if (j > 1) n[i][j - 1] = n[i][j - 1].add(k); }
            if (i > 0) { double ancho = (.74 + .72 * java.lang.Math.pow(j / (B - 1.0), .8)) / (A - 1); d = n[i][j].subtract(n[i - 1][j]); l = d.length(); if (l > 1e-5 && (l > ancho || l < ancho * .84)) { Vec3 k = d.scale((l - (l > ancho ? ancho : ancho * .84)) / l * .5); n[i][j] = n[i][j].subtract(k); n[i - 1][j] = n[i - 1][j].add(k); } }
            // No atraviesa el cuerpo ni el suelo.
            Vec3 r = n[i][j].subtract(pos); double z = r.dot(de), x = r.dot(la), fuera = java.lang.Math.abs(x) < .30 ? -.185 : java.lang.Math.abs(x) < .50 ? -.12 : 9; double pie = r.y < .75 ? -.03 : 0; if (z > fuera + pie && java.lang.Math.abs(x) < .50) n[i][j] = n[i][j].add(de.scale(fuera + pie - z)); if (n[i][j].y < pos.y + .03 && q.onGround()) n[i][j] = new Vec3(n[i][j].x, pos.y + .03, n[i][j].z);
        }
        for (int i = 0; i < A; i++) for (int j = 0; j < B; j++) { a[i][j] = p[i][j]; p[i][j] = n[i][j]; }
    }

    private static final Vector3f V = new Vector3f(), W = new Vector3f(), U = new Vector3f(), N = new Vector3f(), ARR = new Vector3f();
    private Vector3f nudo(int i, int j, float t, Vec3 o, Vector3f s) { Vec3 x = a[i][j], y = p[i][j]; return s.set((float) (Mth.lerp(t, x.x, y.x) - o.x), (float) (Mth.lerp(t, x.y, y.y) - o.y), (float) (Mth.lerp(t, x.z, y.z) - o.z)); }

    private static final float[] PL = new float[GC], BO = new float[GC], VE = new float[GC], CO = new float[GC]; private static final byte[] QUE = new byte[GC];
    static { for (int g = 0; g < GC; g++) { float u = gu[g], v = gv[g], r = gr[g], borde = .80F + .20F * Mth.sin(u * 23) * Mth.sin(u * 9 + 1) + .06F * r; if (v > borde) v = gv[g] = borde * gs[g]; v = gv[g] = Math.min(.9999F, v); gu[g] = u = Math.min(.9999F, u); PL[g] = u * 31 + v * 2.2F; CO[g] = Mth.cos(PL[g]); BO[g] = Mth.clamp((v - .52F) / .48F, 0, 1) * .62F; VE[g] = Math.abs(Mth.sin(u * 14 + Mth.sin(v * 9 + u * 4) * 1.4F)); QUE[g] = (byte) (Math.abs(u - .5F) < .016F && v > .06F && v < .74F ? 1 : Math.abs(u - .5F) < .052F && v < .74F && (v * 15) % 1 < .30F ? 2 : 0); } }
    private final float[] red = new float[A * B * 3], nor = new float[A * B * 3];

    private static final net.minecraft.client.renderer.RenderType TELA = net.minecraft.client.renderer.RenderType.entityCutoutNoCull(com.codecinis.client.cuerpos.Piezas.dibujo("capa")), BRILLO = net.minecraft.client.renderer.RenderType.eyes(com.codecinis.client.cuerpos.Piezas.dibujo("capa_luz"));

    /** La capa: una tela con sus pixeles sobre la misma red de puntos. Solo lo que se suelta del borde y lo que va a las invocaciones son particulas. */
    public void capa(PoseStack mundo, net.minecraft.client.renderer.MultiBufferSource b, Vec3 pies, float t, float edad, int claro, float giroVisto) {
        if (Granos.cuerpos()) { capa(mundo, pies, t, edad, claro, giroVisto); return; }
        if (!nacido) return; Matrix4f m = mundo.last().pose(); float va = Mth.wrapDegrees(giroVisto - giro); if (Math.abs(va) > 45) m = new Matrix4f(m).rotateY(-va * Mth.DEG_TO_RAD);
        for (int i = 0; i < A; i++) for (int j = 0; j < B; j++) { nudo(i, j, t, pies, V); float f = j / (B - 1F), pl = (.012F + .035F * f) * Mth.sin(i * 1.9F + edad * .05F + f * 3); m.transformPosition(V); int q = (i * B + j) * 3; red[q] = V.x; red[q + 1] = V.y; red[q + 2] = V.z + pl * 0; }
        org.joml.Matrix3f nm = mundo.last().normal(); float lz = Mth.lerp(t, luz0, luz), pulso = Mth.clamp(lz * (.75F + .25F * Mth.sin(edad * .11F)), 0, 1);
        for (int paso = 0; paso < 2; paso++) {
            var v = b.getBuffer(paso == 0 ? TELA : BRILLO); int uv2 = paso == 0 ? claro : LightTexture.FULL_BRIGHT; float k = paso == 0 ? 1 : pulso;
            for (int i = 0; i < A - 1; i++) for (int j = 0; j < B - 1; j++) {
                int q = (i * B + j) * 3, d = q + B * 3; float ux = red[d] - red[q], uy = red[d + 1] - red[q + 1], uz = red[d + 2] - red[q + 2], wx = red[q + 3] - red[q], wy = red[q + 4] - red[q + 1], wz = red[q + 5] - red[q + 2]; N.set(wy * uz - wz * uy, wz * ux - wx * uz, wx * uy - wy * ux).normalize();
                float u0 = i / (A - 1F), u1 = (i + 1) / (A - 1F), v0 = j / (B - 1F), v1 = (j + 1) / (B - 1F); punta(v, q, u0, v0, uv2, k); punta(v, q + 3, u0, v1, uv2, k); punta(v, d + 3, u1, v1, uv2, k); punta(v, d, u1, v0, uv2, k);
            }
        }
        if (!Granos.hay()) return;
        for (int g = 0; g < 90; g++) {
            float s = gs[g], vi = (edad * (.010F + .012F * s) + gr[g] * 37) % 1; int i = (int) (gu[g] * (A - 1.001F)), q = (i * B + B - 1 - (int) (s * 3)) * 3; float x = red[q] + (gr[g] - .5F) * .14F + .10F * Mth.sin(edad * .06F + s * 50) * vi, y = red[q + 1] + (s > .5F ? .32F : -.12F) * vi * vi, z = red[q + 2];
            Nube.solido(x, y, z, .031F * (vi > .7F ? .5F : 1), g % 7 == 0 ? 0xFF8A50E6 : Nube.tinta(47, 44, 56, .7F + .5F * s), g % 7 == 0 ? LightTexture.FULL_BRIGHT : claro);
        }
        hebras(m, pies, t, edad, claro);
    }
    private void punta(com.mojang.blaze3d.vertex.VertexConsumer v, int q, float u, float w, int luz, float k) { v.vertex(red[q], red[q + 1], red[q + 2]).color(k, k, k, 1).uv(u, w).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(luz).normal(N.x, N.y, N.z).endVertex(); }

    /** mundo: la pila sin girar, con el origen en los pies. */
    public void capa(PoseStack mundo, Vec3 pies, float t, float edad, int claro, float giroVisto) {
        if (!nacido) return; Matrix4f m = mundo.last().pose();
        // En una pantalla del juego el cuerpo se dibuja girado a mano: la capa gira con el.
        float va = Mth.wrapDegrees(giroVisto - giro); if (Math.abs(va) > 45) m = new Matrix4f(m).rotateY(-va * Mth.DEG_TO_RAD); ARR.set(0, 1, 0); m.transformDirection(ARR); float er = Mth.lerp(t, eriza0, eriza), lz = Mth.lerp(t, luz0, luz), ax = ARR.x, ay = ARR.y, az = ARR.z;
        for (int i = 0; i < A; i++) for (int j = 0; j < B; j++) { nudo(i, j, t, pies, V); m.transformPosition(V); int q = (i * B + j) * 3; red[q] = V.x; red[q + 1] = V.y; red[q + 2] = V.z; }
        for (int i = 0; i < A - 1; i++) for (int j = 0; j < B - 1; j++) { int q = (i * B + j) * 3, d = q + B * 3, h = q + 3; float ux = red[d] - red[q], uy = red[d + 1] - red[q + 1], uz = red[d + 2] - red[q + 2], wx = red[h] - red[q], wy = red[h + 1] - red[q + 1], wz = red[h + 2] - red[q + 2], nx = wy * uz - wz * uy, ny = wz * ux - wx * uz, nz = wx * uy - wy * ux, l = 1 / (Mth.sqrt(nx * nx + ny * ny + nz * nz) + 1e-6F); nor[q] = nx * l; nor[q + 1] = ny * l; nor[q + 2] = nz * l; }
        int hasta = Granos.pocos() ? GC / 2 : GC; float gordo = Granos.pocos() ? 1.38F : 1;
        for (int g = 0; g < hasta; g++) {
            float u = gu[g], v = gv[g], r = gr[g], s = gs[g], x = u * (A - 1), y = v * (B - 1); int i = (int) x, j = (int) y, q = (i * B + j) * 3, d = q + B * 3; x -= i; y -= j; float c00 = (1 - x) * (1 - y), c10 = x * (1 - y), c01 = (1 - x) * y, c11 = x * y;
            float px = red[q] * c00 + red[d] * c10 + red[q + 3] * c01 + red[d + 3] * c11, py = red[q + 1] * c00 + red[d + 1] * c10 + red[q + 4] * c01 + red[d + 4] * c11, pz = red[q + 2] * c00 + red[d + 2] * c10 + red[q + 5] * c01 + red[d + 5] * c11, nx = nor[q], ny = nor[q + 1], nz = nor[q + 2], ux = red[d] - red[q], uy = red[d + 1] - red[q + 1], uz = red[d + 2] - red[q + 2];
            // Pliegues que respiran, y el borde que se va deshaciendo.
            float pl = Mth.sin(PL[g] + Mth.sin(edad * .05F + v * 3) * .6F), ho = (.012F + .040F * v) * pl, in = -5.4F * CO[g] * (.3F + v); px += nx * ho; py += ny * ho; pz += nz * ho; nx += ux * in; ny += uy * in; nz += uz * in; float l = 1 / Mth.sqrt(nx * nx + ny * ny + nz * nz); nx *= l; ny *= l; nz *= l;
            float tam = (.030F + .015F * s) * (1 - .30F * v) * gordo;
            if (r < BO[g]) { float vi = (edad * (.010F + .012F * s) + r * 37) % 1, up = -.05F * vi + .30F * vi * vi * (s > .5F ? 1 : -.35F), la = .10F * vi * Mth.sin(edad * .06F + s * 50), fu = .22F * vi; px += ax * up + ux * la * 8 + nx * fu; py += ay * up + uy * la * 8 + ny * fu; pz += az * up + uz * la * 8 + nz * fu; tam *= 1 - vi * .85F; }
            float fr = -(nx * px + ny * py + nz * pz) / Mth.sqrt(px * px + py * py + pz * pz), ar = nx * ax + ny * ay + nz * az; if (fr < 0) { fr = -fr; ar = -ar; }
            float som = .42F + .30F * Math.max(0, ar) + .46F * fr + .20F * pl; int c = Nube.tinta(47, 44, 53, som * (.78F + .5F * s));
            boolean vena = VE[g] < .055F + .05F * er && v > .10F && s < .75F; if (QUE[g] == 0 && !vena) { Nube.solido(px, py, pz, tam, c, claro); continue; }
            float pulso = Mth.clamp(Mth.sin(v * 9 - edad * .11F) * .5F + .5F, 0, 1);
            if (QUE[g] == 1) { float f = lz * (.55F + .45F * pulso); Nube.solido(px, py, pz, tam, Nube.mezcla(c, 0xFFB47CFF, Math.min(1, .35F + f)), LightTexture.FULL_BRIGHT); Nube.luz(px, py, pz + .006F, tam * 2.4F, (int) (100 * Math.min(1, f)) << 24 | 0xA86EFF); }
            else if (QUE[g] == 2) Nube.solido(px, py, pz + .004F, tam, Nube.tinta(150, 142, 160, som * .9F + .1F), claro);
            else { float f = lz * pulso * (.4F + .6F * v); if (f <= .12F) { Nube.solido(px, py, pz, tam, c, claro); continue; } Nube.solido(px, py, pz, tam, Nube.mezcla(c, 0xFF8A50E6, Math.min(1, f * 1.2F)), LightTexture.FULL_BRIGHT); Nube.luz(px, py, pz + .004F, tam * 1.9F, (int) (70 * f) << 24 | 0x8A50E6); }
        }
        hebras(m, pies, t, edad, claro);
    }

    /** La forma de la capucha: u va de un borde de la abertura al otro, por detras; b, de la coronilla a los hombros. Se siembra una vez. */
    static void siembra(Nube n, Random az, int cuantos) {
        Vector3f q = new Vector3f();
        for (int g = 0; g < cuantos; g++) {
            float u = g % 6 == 0 ? (az.nextBoolean() ? 1 : -1) * (.93F + .07F * az.nextFloat()) : az.nextFloat() * 2 - 1, b = az.nextFloat(), s = az.nextFloat(), an = u * 2.05F, cs = Mth.cos(an), sn = Mth.sin(an), sup = 1 / (float) java.lang.Math.pow(java.lang.Math.pow(Math.abs(cs), 3.2) + java.lang.Math.pow(Math.abs(sn), 3.2), 1 / 3.2);
            float th = Math.min(1, b * 1.75F) * 1.5705F, ro = (float) java.lang.Math.pow(Mth.sin(th), .72), baja = Math.max(0, b - .571F) / .429F, y0 = -9.35F + 5.2F * (1 - (float) java.lang.Math.pow(java.lang.Math.max(0, Mth.cos(th)), .8)) + baja * 5.3F;
            float X = 5.55F * sn * sup * ro, Z = 5.7F * cs * sup * ro, cola = Math.max(0, cs) * Mth.sin(Math.min(1, b * 1.6F) * 3.14F); Z += .9F + 1.7F * cola; y0 += .5F * cola;
            if (baja > 0) { float ab = baja * baja; X *= 1 + .30F * ab; Z = Mth.lerp(ab, Z, Z * .72F + .5F); }
            float orilla = Mth.clamp((Math.abs(u) - .84F) / .16F, 0, 1); X *= 1 + .05F * orilla; Z -= .5F * orilla * (1 - baja);
            float pl = Mth.sin(an * 7 + b * 3) * (.10F + .34F * b); q.set(sn, -Mth.cos(th) * 1.1F, cs).normalize(); X += q.x * pl; Z += q.z * pl;
            boolean filo = orilla > .72F, costura = Math.abs(u) < .022F && b > .25F, punto = Math.abs(u) < .07F && b > .25F && (b * 9) % 1 < .30F; float t = (.78F + .5F * s) * (1 + .22F * Mth.cos(an * 7 + b * 3));
            float cuello = Mth.clamp(baja * 1.25F, 0, 1);
            n.siembra(X / 16, y0 / 16, Z / 16, q, punto ? Nube.tinta(140, 133, 150, 1) : filo ? Nube.tinta(88, 82, 104, t) : Nube.tinta(51, 48, 57, t), costura ? 0xFFA86EFF : 0, az); n.peso[n.n - 1] = 1 - cuello * cuello;
        }
    }

    /** cuerpo: la pila del modelo. La capucha sigue a la cabeza arriba y a los hombros abajo. */
    public void capucha(PoseStack cuerpo, ModelPart cabeza, float t, float edad, int claro) {
        Nube.Paso w = new Nube.Paso(); w.edad = edad; w.metal = 0; w.vive = 1 + 2 * Mth.lerp(t, eriza0, eriza); w.fuerza = .15F + Mth.lerp(t, luz0, luz); w.dosCaras = true; w.centro.set(0, -.6F, .4F); Nube.capucha().pinta(cuerpo, cabeza, "capucha", claro, w);
    }

    // ------------------------------------------------------------------ lo que sale de la capa y lo que vuelve a ella

    /** Un hilo de granos entre la capa y una invocacion: al llamarla va, al deshacerse vuelve. */
    private static final class Hebra { final Vec3 lugar; final float ancho, alto; final boolean vuelve; int t; Hebra(Vec3 l, float an, float al, boolean v) { lugar = l; ancho = an; alto = al; vuelve = v; } }
    public static final int VIAJA = 24;
    private final List<Hebra> hebras = new ArrayList<>(); private final Map<Integer, com.codecinis.soberano.Corrupto> suyas = new HashMap<>();

    /** Las que aparecen a su lado nacen de la capa. Las que se deshacen cerca vuelven a ella. */
    private void mira(AbstractClientPlayer q) {
        hebras.removeIf(h -> ++h.t > VIAJA);
        for (var c : Minecraft.getInstance().level.getEntitiesOfClass(com.codecinis.soberano.Corrupto.class, q.getBoundingBox().inflate(14))) if (c.tickCount < 6 && c.distanceToSqr(q) < 36 && suyas.putIfAbsent(c.getId(), c) == null) hebras.add(new Hebra(c.position(), c.getBbWidth(), c.getBbHeight(), false));
        for (var i = suyas.values().iterator(); i.hasNext(); ) { var c = i.next(); if (!c.isRemoved()) continue; i.remove(); if (c.distanceToSqr(q) < 200 && hebras.size() < 4) hebras.add(new Hebra(c.position(), c.getBbWidth(), c.getBbHeight(), true)); }
    }

    private void hebras(Matrix4f m, Vec3 pies, float parcial, float edad, int claro) {
        for (Hebra h : hebras) {
            float k = (h.t + parcial) / VIAJA; int n = Granos.pocos() ? 170 : 340;
            for (int g = 0; g < n; g++) {
                float r = gr[g], s = gs[g], ini = r * .42F, w = Mth.clamp((k - ini) / .40F, 0, 1); if (w <= 0) { if (!h.vuelve) continue; } if (h.vuelve) w = 1 - w; if (w <= .01F && h.vuelve) continue;
                int i = (int) (gu[g] * (A - 1)), j = B - 1 - (int) (s * 5); Vec3 de = p[i][j].subtract(pies), a = h.lugar.subtract(pies);
                float an = s * 6.283F + edad * .22F + r * 9, sube = (r * 7.3F) % 1, ra = h.ancho * (.42F + .16F * s) * (.75F + .25F * Mth.sin(sube * 3.14F));
                double x = a.x + Mth.cos(an) * ra, y = a.y + sube * h.alto, z = a.z + Mth.sin(an) * ra; float u = w * w * (3 - 2 * w), v = 1 - u, al = Mth.sin(u * Mth.PI) * (.35F + .5F * s);
                V.set((float) (de.x * v + x * u) + Mth.cos(an * 1.7F) * al * .22F, (float) (de.y * v + y * u) + al * .55F, (float) (de.z * v + z * u) + Mth.sin(an * 1.7F) * al * .22F); m.transformPosition(V);
                float fin = h.vuelve ? 1 : 1 - Mth.clamp((k - .78F) / .22F, 0, 1), tam = (.034F + .022F * s) * fin; if (tam < .004F) continue;
                boolean viva = r < .22F; int c = viva ? 0xFF9A66F0 : Nube.tinta(58, 53, 70, .7F + .6F * s); Nube.solido(V.x, V.y, V.z, tam, c, viva ? LightTexture.FULL_BRIGHT : claro); if (viva) Nube.luz(V.x, V.y, V.z + .005F, tam * 2.0F, (int) (42 * fin) << 24 | 0x8A50E6);
            }
        }
    }
}
