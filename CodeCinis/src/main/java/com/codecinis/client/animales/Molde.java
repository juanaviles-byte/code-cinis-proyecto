package com.codecinis.client.animales;

import com.codecinis.core.animales.*;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** El cuerpo de una especie, quieto: que pixel del dibujo cae en que parte, y donde le puede crecer algo. Se saca una vez. */
final class Molde {
    final int w, h; final Pelaje.Cuerpo cuerpo; final int caras; /** Por cara: el centro de su alto y su largo, hacia donde mira y cuanto mide de lado, en dieciseisavos. */ final float[] alto, largo, ny, nz, nx, anchoA, anchoB; private final float yMin, yMax, zMin, zMax;
    /** Uno que brota: en que cara, donde, cuanto sale, cuanto mide y de que color. */ record Mata(int cara, float a, float b, float sale, float mide, int color, boolean brilla, boolean cuelga) { }
    private final Map<Integer, Mata[]> matas = new HashMap<>();

    Molde(EntityModel<?> m, int w, int h) {
        this.w = w; this.h = h; cuerpo = new Pelaje.Cuerpo(w, h); Calco c = new Calco(); boolean era = m.young; m.young = false; try { m.renderToBuffer(new PoseStack(), c, 0, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1); } finally { m.young = era; }
        caras = c.caras(); float a = 99, b = -99, e = 99, f = -99; for (int i = 0; i < c.n; i++) { a = Math.min(a, c.d[i * 8 + 1]); b = Math.max(b, c.d[i * 8 + 1]); e = Math.min(e, c.d[i * 8 + 2]); f = Math.max(f, c.d[i * 8 + 2]); } yMin = a; yMax = Math.max(b, a + .05F); zMin = e; zMax = Math.max(f, e + .05F); cuerpo.escala = Math.max(8, Math.max(yMax - yMin, (zMax - zMin) * .8F) * 16);
        alto = new float[caras]; largo = new float[caras]; nx = new float[caras]; ny = new float[caras]; nz = new float[caras]; anchoA = new float[caras]; anchoB = new float[caras]; float[] mejor = new float[w * h]; Arrays.fill(mejor, -9);
        for (int q = 0; q < caras; q++) {
            int o = q * 32; float[] d = c.d; float x0 = d[o], y0 = d[o + 1], z0 = d[o + 2], ax = d[o + 8] - x0, ay = d[o + 9] - y0, az = d[o + 10] - z0, bx = d[o + 24] - x0, by = d[o + 25] - y0, bz = d[o + 26] - z0, u0 = d[o + 3], v0 = d[o + 4], au = d[o + 11] - u0, av = d[o + 12] - v0, bu = d[o + 27] - u0, bv = d[o + 28] - v0; nx[q] = d[o + 5]; ny[q] = -d[o + 6]; nz[q] = d[o + 7]; alto[q] = Y(y0 + (ay + by) / 2); largo[q] = Z(z0 + (az + bz) / 2); anchoA[q] = (float) Math.sqrt(ax * ax + ay * ay + az * az) * 16; anchoB[q] = (float) Math.sqrt(bx * bx + by * by + bz * bz) * 16;
            float det = au * bv - av * bu; if (Math.abs(det) < 1e-9) continue; float us = Math.min(Math.min(u0, u0 + au), Math.min(u0 + bu, u0 + au + bu)), ue = Math.max(Math.max(u0, u0 + au), Math.max(u0 + bu, u0 + au + bu)), vs = Math.min(Math.min(v0, v0 + av), Math.min(v0 + bv, v0 + av + bv)), ve = Math.max(Math.max(v0, v0 + av), Math.max(v0 + bv, v0 + av + bv));
            for (int j = Math.max(0, (int) Math.floor(vs * h)); j < Math.min(h, Math.ceil(ve * h)); j++) for (int i = Math.max(0, (int) Math.floor(us * w)); i < Math.min(w, Math.ceil(ue * w)); i++) { float pu = (i + .5F) / w - u0, pv = (j + .5F) / h - v0, s = (pu * bv - pv * bu) / det, t = (au * pv - av * pu) / det; if (s < 0 || t < 0 || s > 1 || t > 1) continue; int k = j * w + i; /* dos partes que comparten dibujo: manda la de mas arriba */ float y = Y(y0 + ay * s + by * t); if (y <= mejor[k]) continue; mejor[k] = y; cuerpo.hay[k] = true; cuerpo.x[k] = (x0 + ax * s + bx * t) * 16 / cuerpo.escala; cuerpo.y[k] = y; cuerpo.z[k] = (z0 + az * s + bz * t) * 16 / cuerpo.escala; cuerpo.nx[k] = nx[q]; cuerpo.ny[k] = ny[q]; cuerpo.nz[k] = nz[q]; }
        }
    }
    /** En el cuerpo la y va hacia abajo: 0 son los pies y 1 lo mas alto. */ private float Y(float y) { return (yMax - y) / (yMax - yMin); } private float Z(float z) { return (z - zMin) / (zMax - zMin); }

    /** Lo que le crece a uno de esa tierra, siempre en el mismo lugar del cuerpo. */
    Mata[] matas(Tierra t, int manera, int mal, int cuantas) { return matas.computeIfAbsent(t.ordinal() << 16 | manera << 12 | mal << 10 | cuantas / 2, k -> siembra(t, new Random(manera * 7717L + t.ordinal() * 31L), mal, cuantas)); }
    private Mata[] siembra(Tierra t, Random r, int mal, int cuantas) {
        List<Mata> l = new ArrayList<>(); float total = 0; float[] peso = new float[caras];
        for (int q = 0; q < caras; q++) { boolean cara = nz[q] < -.5F && largo[q] < .30F; if (cara || anchoA[q] < 1.9F || anchoB[q] < 1.9F) continue; float arriba = ny[q] > .5F ? 1 : 0, abajo = ny[q] < -.5F ? 1 : 0, lado = 1 - arriba - abajo; float p = switch (t.brote) { case PELO -> arriba + lado * .8F + abajo * .5F; case HIELO -> arriba * .7F + abajo * 1.3F; case LIANA -> arriba * .8F + lado * .5F; case MUSGO, PASTO -> arriba + lado * .25F; case PIEDRA, BRASA, CORAL, CONCHA -> arriba + lado * .45F; case ESPINA -> arriba + lado * .6F; default -> arriba + lado * .15F; }; if (alto[q] < .30F) p *= .15F; peso[q] = p * anchoA[q] * anchoB[q]; total += peso[q]; }
        if (total <= 0) return new Mata[0];
        // Salen en grupos: un manchon aqui, otro alla, no repartido como sal.
        int quedan = cuantas; while (quedan > 0) {
            float v = r.nextFloat() * total; int q = 0; while (q < caras - 1 && (v -= peso[q]) > 0) q++; if (peso[q] <= 0) continue; float ca = r.nextFloat(), cb = r.nextFloat(); int grupo = switch (t.brote) { case PELO -> 7; case PASTO, MUSGO -> 6; case HONGO, FLOR, CONCHA -> -1; case LIANA, HIELO -> 3; default -> 3; } + r.nextInt(3); if (t.brote == Tierra.Brote.HONGO || t.brote == Tierra.Brote.FLOR || t.brote == Tierra.Brote.CONCHA) { grupo = 1 + r.nextInt(2); quedan -= 8; }
            for (int g = 0; g < grupo && quedan > 0; g++, quedan--) brota(l, t, r, q, cuadra(ca + (r.nextFloat() - .5F) * 5 / anchoA[q], anchoA[q]), cuadra(cb + (r.nextFloat() - .5F) * 5 / anchoB[q], anchoB[q]));
        }
        // Lo corrupto saca costras negras entre lo que crecia.
        for (int i = 0; i < mal * cuantas / 7; i++) { float v = r.nextFloat() * total; int q = 0; while (q < caras - 1 && (v -= peso[q]) > 0) q++; if (peso[q] <= 0) continue; boolean vena = r.nextInt(5) == 0; l.add(new Mata(q, cuadra(r.nextFloat(), anchoA[q]), cuadra(r.nextFloat(), anchoB[q]), .8F + r.nextFloat() * (1 + mal * .7F), 1, vena ? 0x9A4CF0 : r.nextBoolean() ? 0x17101F : 0x2E2240, vena, false)); }
        return l.toArray(Mata[]::new);
    }
    /** Cae en un pixel del dibujo, sin salirse de la cara. */ private static float cuadra(float v, float ancho) { float n = Math.max(1, Math.round(ancho)); return Math.max(.5F, Math.min(n - .5F, (float) Math.floor(v * n) + .5F)) / n; }
    private void brota(List<Mata> l, Tierra t, Random r, int q, float a, float b) {
        int c = r.nextInt(3) == 0 ? t.b : t.a; c = Pelaje.por(c, .82F + .36F * r.nextFloat()); boolean abajo = ny[q] < -.5F, arriba = ny[q] > .5F;
        switch (t.brote) {
            case PASTO, MUSGO -> l.add(new Mata(q, a, b, t.brote == Tierra.Brote.PASTO ? .7F + r.nextFloat() * 1.6F : .5F + r.nextFloat() * .7F, t.brote == Tierra.Brote.PASTO ? .5F : 1, t.brilla != 0 && r.nextInt(7) == 0 ? t.brilla : c, t.brilla != 0 && false, false));
            case PELO -> l.add(new Mata(q, a, b, .5F + r.nextFloat() * .9F, 1, Pelaje.mezcla(Pelaje.rampa(t.pelo, .35F + .5F * r.nextFloat()), t.a, .35F), false, !arriba && !abajo));
            case HIELO -> { if (abajo) l.add(new Mata(q, a, b, .8F + r.nextFloat() * 2, .5F, t.b, false, true)); else l.add(new Mata(q, a, b, .5F + r.nextFloat() * .5F, 1, t.a, false, false)); }
            case FLOR -> { l.add(new Mata(q, a, b, 1.1F, .4F, 0x5E8A3C, false, false)); l.add(new Mata(q, a, b, 1.7F, 1.2F, c, false, false)); l.add(new Mata(q, a, b, 1.95F, .5F, 0xFBE27A, false, false)); }
            case HONGO -> { float s = 1 + r.nextFloat() * .9F; l.add(new Mata(q, a, b, s, .5F, 0xE6DCC8, false, false)); l.add(new Mata(q, a, b, s + .8F, 1.6F, c, false, false)); if (t.brilla != 0) l.add(new Mata(q, a, b, s + 1, .5F, t.brilla, true, false)); }
            case HOJA -> l.add(new Mata(q, a, b, .35F + r.nextFloat() * .3F, 1, c, false, false));
            case LIANA -> { l.add(new Mata(q, a, b, .6F + r.nextFloat() * .5F, 1, c, false, false)); if (!arriba) l.add(new Mata(q, a, b, 1 + r.nextFloat() * 2.4F, .5F, Pelaje.por(c, .8F), false, true)); }
            case PIEDRA -> l.add(new Mata(q, a, b, .5F + r.nextFloat() * 1.1F, r.nextBoolean() ? 1 : 1.5F, c, false, false));
            case ESPINA -> l.add(new Mata(q, a, b, .8F + r.nextFloat() * .9F, .3F, r.nextInt(3) == 0 ? t.a : t.b, false, false));
            case CONCHA -> l.add(new Mata(q, a, b, .5F, 1, c, false, false)); case CORAL -> l.add(new Mata(q, a, b, .8F + r.nextFloat() * 1.8F, .5F, c, false, false));
            case BRASA -> { boolean f = r.nextInt(3) == 0; l.add(new Mata(q, a, b, .5F + r.nextFloat() * .8F, 1, f ? t.b : t.a, f, false)); }
        }
    }
}
