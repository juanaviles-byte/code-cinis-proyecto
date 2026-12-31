package com.codecinis.metal.client;

import com.codecinis.client.granos.Nube;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.*;
import net.minecraft.util.Mth;
import org.joml.*;
import org.joml.Math;

/** El taller: cualquier criatura leida se separa en cabeza, torso, brazos, patas y espalda, y cada parte calza con las demas. */
final class Quimera {
    private static final class Lee { final Map<String, float[]> eje = new LinkedHashMap<>(); String torso, cabeza, bd, bi; final List<String> patas = new ArrayList<>(), espalda = new ArrayList<>(); float escala = 1, cadera, frente = -3, ancho = 4; }
    /** Lo que cada clase quiera poner en el pecho. Puede no haber nada. */
    interface Pecho { void pon(PoseStack s, float x, float y, float z, int luz, NubeViva.Aire w, float lado); } static Pecho PECHO;
    private static final Map<String, Lee> LEIDAS = new LinkedHashMap<>();
    static final String[] PROPIAS = {"cobre", "enjambre", "escriba", "geoda", "horno", "marea", "rastro", "rodador", "torre", "vaina", "velo", "yunque"};

    private static void ordena(String n, Lee m) {
        for (String g : m.eje.keySet()) { if (g.startsWith("torso") || g.equals("cuerpo")) m.torso = g; else if (g.startsWith("cabeza")) m.cabeza = g; else if (g.equals("brazo_d")) m.bd = g; else if (g.equals("brazo_i")) m.bi = g; else if (g.startsWith("pierna") || g.startsWith("pata") || g.equals("falda")) m.patas.add(g); else if (!g.startsWith("mano")) m.espalda.add(g); }
        float h = 0; for (String g : m.patas) h += m.eje.get(g)[1]; m.cadera = m.patas.isEmpty() ? 16 : h / m.patas.size(); LEIDAS.put(n, m);
    }
    static void prepara() {
        if (!LEIDAS.isEmpty()) return; NubeViva.grupos();
        for (String n : PROPIAS) {
            Lee m = new Lee(); try (BufferedReader r = new BufferedReader(new InputStreamReader(Quimera.class.getResourceAsStream("/assets/codecinis/cuerpos/" + n + ".txt"), StandardCharsets.UTF_8))) { for (String l; (l = r.readLine()) != null; ) { String[] p = l.split(" "); if (p[0].equals("grupo")) m.eje.put(p[1], new float[] {Float.parseFloat(p[2]), Float.parseFloat(p[3]), Float.parseFloat(p[4])}); } } catch (IOException e) { throw new UncheckedIOException(e); }
            m.escala = n.equals("torre") ? .62F : n.equals("yunque") ? .80F : n.equals("escriba") ? 1.6F : 1; ordena(n, m); Nube nu = Nube.de(n, 1);
            for (String g : m.eje.keySet()) { int[] r = nu.grupos.get(g); if (r == null) continue; float[] mira = {-3, 4}; NubeViva.mete(n + "/" + g, r[1] - r[0], (i, o) -> { int k = r[0] + i, c = nu.col[k]; float lum = ((c >> 16 & 255) * .3F + (c >> 8 & 255) * .6F + (c & 255) * .1F) / 255; o[0] = nu.x[k] * 16; o[1] = nu.y[k] * 16; o[2] = nu.z[k] * 16; o[3] = nu.nx[k]; o[4] = nu.ny[k]; o[5] = nu.nz[k]; o[6] = .38F + 1.05F * lum; o[7] = lum; o[8] = 0; o[9] = nu.brillo[k] != 0 ? 1 : 0; if (g.equals(m.torso) && Math.abs(o[0]) < 1.5F) mira[0] = Math.min(mira[0], o[2]); if (g.equals(m.torso)) mira[1] = Math.max(mira[1], Math.abs(o[0])); }, g.equals(m.torso) ? 0 : g.equals(m.cabeza) ? .28F : m.patas.contains(g) ? .5F : .34F); if (g.equals(m.torso)) { m.frente = mira[0]; m.ancho = mira[1]; } }
        }
        EntityModelSet s = Minecraft.getInstance().getEntityModels();
        vanilla("creeper", s.bakeLayer(ModelLayers.CREEPER), 1, "cabeza=head", "torso=body", "pata_d0=right_front_leg", "pata_i0=left_front_leg", "pata_d1=right_hind_leg", "pata_i1=left_hind_leg");
        vanilla("golem", s.bakeLayer(ModelLayers.IRON_GOLEM), .82F, "cabeza=head", "torso=body", "brazo_d=right_arm", "brazo_i=left_arm", "pierna_d=right_leg", "pierna_i=left_leg");
        vanilla("arana", s.bakeLayer(ModelLayers.SPIDER), 1, "cabeza=head", "torso=body0", "vientre=body1", "pata_d0=right_front_leg", "pata_i0=left_front_leg", "pata_d1=right_middle_front_leg", "pata_i1=left_middle_front_leg", "pata_d2=right_middle_hind_leg", "pata_i2=left_middle_hind_leg", "pata_d3=right_hind_leg", "pata_i3=left_hind_leg");
        vanilla("enderman", s.bakeLayer(ModelLayers.ENDERMAN), 1, "cabeza=head", "torso=body", "brazo_d=right_arm", "brazo_i=left_arm", "pierna_d=right_leg", "pierna_i=left_leg");
        vanilla("cabra", s.bakeLayer(ModelLayers.GOAT), .9F, "cabeza=head", "torso=body", "pata_d0=right_front_leg", "pata_i0=left_front_leg", "pata_d1=right_hind_leg", "pata_i1=left_hind_leg");
        vanilla("fantasma", s.bakeLayer(ModelLayers.PHANTOM), 1, "torso=body", "ala_i=body/left_wing_base", "ala_d=body/right_wing_base");
        vanilla("piglin", s.bakeLayer(ModelLayers.PIGLIN), 1, "cabeza=head", "torso=body", "brazo_d=right_arm", "brazo_i=left_arm", "pierna_d=right_leg", "pierna_i=left_leg");
        vanilla("devastador", s.bakeLayer(ModelLayers.RAVAGER), .62F, "cabeza=neck/head", "torso=body");
        vanilla("zombi", s.bakeLayer(ModelLayers.ZOMBIE), 1, "cabeza=head", "torso=body", "brazo_d=right_arm", "brazo_i=left_arm", "pierna_d=right_leg", "pierna_i=left_leg");
        com.mojang.logging.LogUtils.getLogger().info("QUIMERA: {} criaturas leidas", LEIDAS.size()); long[] c = new long[6]; c[5] = 1; for (Lee m : LEIDAS.values()) { if (m.torso != null) c[0]++; if (m.cabeza != null) c[1]++; if (m.bd != null) c[2]++; if (m.bi != null) c[3]++; if (!m.patas.isEmpty()) c[4]++; if (!m.espalda.isEmpty()) c[5]++; } com.mojang.logging.LogUtils.getLogger().info("QUIMERA: torsos {} cabezas {} brazos {} {} patas {} espaldas {} = {}", c[0], c[1], c[2], c[3], c[4], c[5], c[0] * c[1] * c[2] * c[3] * c[4] * c[5]);
    }
    /** Lee un monstruo de Minecraft tal como viene: sus cajas se vuelven granos. */
    private static void vanilla(String n, ModelPart raiz, float escala, String... mapa) {
        Lee m = new Lee(); m.escala = escala; Random az = new Random(n.hashCode());
        for (String q : mapa) {
            String[] p = q.split("="); ModelPart w = raiz; for (String h : p[1].split("/")) w = w.getChild(h); float[] eje = {w.x, w.y, w.z}; if (n.equals("fantasma") && p[0].startsWith("ala")) eje = new float[] {w.x, 4, 2}; if (n.equals("devastador") && p[0].equals("cabeza")) eje = new float[] {0, 0, -4}; float hombro = !n.equals("golem") ? 0 : p[0].equals("brazo_d") ? -8.5F : p[0].equals("brazo_i") ? 8.5F : 0; eje[0] += hombro; m.eje.put(p[0], eje); w.x = w.y = w.z = 0; if (p[0].startsWith("ala")) w.zRot = p[0].endsWith("d") ? .35F : -.35F;
            List<float[]> gr = new ArrayList<>(); float[] mayor = new float[8]; boolean cab = p[0].equals("cabeza"), tor = p[0].equals("torso"), solo = n.equals("fantasma") && tor;
            PoseStack pila = new PoseStack(); w.visit(pila, (pose, ruta, i, c) -> { if (solo && ruta.length() > 0) return; Matrix4f M = new Matrix4f(pose.pose()); float W = c.maxX - c.minX, H = c.maxY - c.minY, D = c.maxZ - c.minZ, vol = W * H * D; if (vol > mayor[0]) { mayor[0] = vol; mayor[1] = W; mayor[2] = H; mayor[3] = c.minZ; mayor[4] = (c.minX + c.maxX) / 2; mayor[5] = c.minY; }
                boolean grande = vol >= mayor[0]; NubeViva.caja2(az, c.minX, c.minY, c.minZ, Math.max(.8F, W), Math.max(.8F, H), Math.max(.8F, D), .9F, 1, (v, nn, cara) -> { float fib = .5F + .5F * Mth.sin((float) Mth.atan2(v.z, v.x) * 4 + v.y * .5F), x = v.x, y = v.y; boolean ojo = cab && grande && nn.z < -.5F && (int) Math.floor((Math.abs(x - mayor[4]))) == Math.max(1, Math.round(W * .24F)) && (int) Math.floor(y - c.minY) == Math.round(H * .45F); Vector3f a = new Vector3f(v).fma(fib > .7F ? .2F : 0, nn).div(16); M.transformPosition(a); Vector3f b = M.transformDirection(new Vector3f(nn)).normalize(); float vena = Math.abs(Mth.sin(v.y * .45F + (float) Mth.atan2(v.z, v.x) * 2)) < .10F && !cab ? .9F : 0; gr.add(new float[] {a.x * 16, a.y * 16, a.z * 16, b.x, b.y, b.z, .45F + .55F * fib, fib, vena, ojo ? 1 : 0}); }); });
            // El golem tiene el hombro en el centro del pecho: se lleva al borde, para que el brazo calce en cualquier torso.
            if (hombro != 0) for (float[] g : gr) g[0] -= hombro;
            if (n.equals("cabra") && cab) for (float[] g : gr) { g[2] += 6; g[1] += 3; g[0] += .5F; }
            NubeViva.mete(n + "/" + p[0], gr.size(), (i, o) -> System.arraycopy(gr.get(i), 0, o, 0, 10), tor ? 0 : cab ? .28F : p[0].startsWith("p") ? .5F : .34F); if (tor) { for (float[] g : gr) if (Math.abs(g[0]) < 1.5F) m.frente = Math.min(m.frente, g[2]); m.ancho = 1; for (float[] g : gr) m.ancho = Math.max(m.ancho, Math.abs(g[0])); }
        }
        ordena(n, m); if (n.equals("arana")) m.cadera = 15;
    }

    /** Las partes de una criatura armada: torso, cabeza, brazo derecho, brazo izquierdo, patas y espalda. «-» si no lleva. */
    record Receta(String torso, String cabeza, String bd, String bi, String patas, String espalda) { static Receta de(String s) { String[] p = s.split(","); return new Receta(p[0], p[1], p[2], p[3], p[4], p[5]); } }

    static void dibuja(PoseStack s, Receta q, NubeViva.Aire w, int luz, float edad, float anda, float golpe, float lado) {
        prepara(); turno = 0; boolean presta = q.torso.startsWith("~"); if (presta) q = new Receta(q.torso.substring(1), q.cabeza, q.bd, q.bi, q.patas, q.espalda); Lee T = LEIDAS.get(q.torso), H = LEIDAS.get(q.cabeza), R = LEIDAS.get(q.bd), I = LEIDAS.get(q.bi), P = LEIDAS.get(q.patas), E = LEIDAS.get(q.espalda); float et = T.escala, cad = presta ? T.cadera : P == null ? 18 : P.cadera; boolean flota = !presta && (P == null || P.patas.isEmpty() || q.patas.equals("velo") || q.patas.equals("enjambre"));
        float[] t = T.eje.get(T.torso); boolean bajo = q.torso.equals("rastro") || q.torso.equals("arana") || q.torso.equals("cabra") || q.torso.equals("escriba"); float hip = T.patas.isEmpty() ? t[1] + 4 : T.cadera; float ep = presta ? et : P == null ? 1 : P.escala, largo = 24 - cad; if (flota) largo = 9; float arr = 24 - largo * ep; // donde queda la cadera
        float aire = Mth.sin(edad * .09F) * .04F, vaiven = flota ? Mth.sin(edad * .08F) * .8F : Math.abs(Mth.sin(anda * .6662F)) * .5F; s.pushPose(); s.translate(0, (vaiven - 0) / 16, 0);
        if (!presta) pon(s, q.torso, T.torso, t[0] * et, arr + (t[1] - hip) * et, t[2] * et, 0, 0, 0, et, luz, w, lado);
        float[] hc = T.cabeza == null ? new float[] {0, t[1] - 8, 0} : T.eje.get(T.cabeza); float hy = arr + (hc[1] - hip) * et;
        if (H != null && H.cabeza != null) pon(s, q.cabeza, H.cabeza, hc[0] * et, hy, hc[2] * et, .06F * Mth.sin(edad * .05F), .22F * Mth.sin(edad * .037F), 0, H.escala, luz, w, lado);
        float an = Mth.cos(anda * .6662F);
        for (int z = -1; z <= 1; z += 2) { Lee B = z < 0 ? R : I; String bn = z < 0 ? q.bd : q.bi; if (B == null) continue; String g = z < 0 ? B.bd : B.bi; if (g == null) continue; float[] so = (z < 0 ? T.bd : T.bi) == null ? new float[] {z * (T.ancho + .5F), hc[1] + 3, bajo ? hc[2] + 4 : 0} : T.eje.get(z < 0 ? T.bd : T.bi); pon(s, bn, g, so[0] * et, arr + (so[1] - hip) * et, so[2] * et, z * an * .5F - (z < 0 ? golpe * 1.8F : golpe * .5F) - .12F, 0, z * -(.12F + aire), B.escala, luz, w, lado); }
        if (P != null && !P.patas.isEmpty()) { float ax = Mth.clamp(T.ancho * et / Math.max(2, P.ancho * ep), .7F, 1.5F); int i = 0; for (String g : P.patas) { float[] e = P.eje.get(g); boolean ar = q.patas.equals("arana"); float sig = g.contains("_d") ? -1 : 1, fase = (i / 2) * 2.1F + (sig > 0 ? Mth.PI : 0), m = Mth.cos(anda * (ar ? 1.3F : .6662F) + fase); pon(s, q.patas, g, e[0] * ep * (ar ? 1 : ax), arr + (e[1] - cad) * ep, e[2] * ep, ar || g.equals("falda") ? 0 : m * .6F, ar ? sig * (-.7F + (i / 2) * .47F) * -1 + m * .25F : 0, ar ? sig * (.62F + Math.max(0, Mth.sin(anda * 1.3F + fase)) * .3F) : 0, ep, luz, w, lado); i++; } }
        if (E != null) for (String g : E.espalda) { float[] e = E.eje.get(g); float sig = g.contains("_d") ? 1 : -1, al = g.startsWith("ala") ? Mth.sin(edad * (q.espalda.equals("fantasma") ? .22F : 1.0F)) * .38F * sig : 0; float ex = g.startsWith("ala") ? 1.25F : 1; boolean cola = !g.startsWith("ala"); pon(s, q.espalda, g, e[0] * et, cola ? arr - 1 : hy + 5, (T.eje.containsKey(T.torso) ? t[2] : 0) * et + (cola ? 3 : 2.5F), cola ? .15F : -.25F, cola ? Mth.sin(edad * .13F) * .25F : 0, al, E.escala * ex, luz, w, lado); }
        // El corazon va en el pecho, sea cual sea el pecho.
        float fz = t[2] * et + T.frente * et; if (PECHO != null) PECHO.pon(s, 0, bajo ? hy + 1.5F * et : hy + 5.5F * et, fz - .4F, luz, w, .8F); s.popPose();
    }
    /** -1: entera. Si no, el tiempo de armado: cada parte sale de lejos y llega en su turno. */
    static float armado = -1; private static int turno;
    static float cadera(String n) { prepara(); return LEIDAS.get(n).cadera; }
    /** Una sola parte, puesta en el cuerpo del jugador. */
    static void suelta(PoseStack s, String n, String rol, ModelPart en, NubeViva.Aire w, int luz, float edad, float anda) {
        prepara(); Lee m = LEIDAS.get(n); float e = m.escala; turno = 0;
        if (rol.equals("brazo_d")) pon(s, n, m.bd, en.x, en.y, en.z, en.xRot, en.yRot, en.zRot, e, luz, w, 1); else if (rol.equals("brazo_i")) pon(s, n, m.bi, en.x, en.y, en.z, en.xRot, en.yRot, en.zRot, e, luz, w, 1);
        else if (rol.equals("patas")) { int i = 0; for (String g : m.patas) { float[] j = m.eje.get(g); boolean ar = n.equals("arana"); float sig = g.contains("_d") ? -1 : 1, fa = (i / 2) * 2.1F + (sig > 0 ? Mth.PI : 0); pon(s, n, g, j[0] * e * (ar ? .7F : 1), 12 + (j[1] - m.cadera) * e, j[2] * e * (ar ? .7F : 1), ar ? 0 : Mth.cos(anda * .67F + fa) * .6F, ar ? -sig * (-.7F + (i / 2) * .47F) + .12F * Mth.sin(edad * .22F + fa) : 0, ar ? sig * (.62F + .10F * Mth.sin(edad * .22F + fa)) : 0, e, luz, w, 1); i++; } }
        else for (String g : m.espalda) { float sig = g.contains("_d") ? 1 : -1; pon(s, n, g, 0, 3, 3, -.25F, 0, Mth.sin(edad * .20F) * .40F * sig, e * 1.35F, luz, w, 1); }
    }
    private static void pon(PoseStack s, String n, String g, float x, float y, float z, float rx, float ry, float rz, float e, int luz, NubeViva.Aire w, float lado) {
        PoseStack q = new PoseStack(); if (armado >= 0) { float k = Mth.clamp((armado - turno * 7) / 16, 0, 1); int i = turno++; if (k <= 0) return; k = 1 - (1 - k) * (1 - k) * (1 - k); float o = 1 - k, a = i * 2.4F; q.translate(Mth.cos(a) * 2.2F * o, -1.2F * o - .7F * Mth.sin(k * 3.1416F), 1.9F * o * (i % 2 == 0 ? 1 : .4F)); rx += o * 2.2F; rz += o * (i % 2 == 0 ? 1.6F : -1.6F); }
        q.translate(x / 16, y / 16, z / 16); q.mulPose(new Quaternionf().rotationZYX(rz, ry, rx)); q.scale(e, e, e); NubeViva.pinta(s, q, n + "/" + g, luz, w, lado); }
}
