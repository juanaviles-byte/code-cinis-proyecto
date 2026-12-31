package com.codecinis.client.ingeniero;

import com.codecinis.client.granos.Nube;
import com.codecinis.ingeniero.Traje;
import com.codecinis.ingeniero.Traje.Accion;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** El jugador con el traje de metal vivo: las poses de lo que hace, la piel hecha de granos y la cuna. */
public final class DibujoTraje {
    private static PlayerModel<AbstractClientPlayer> ancho, delgado;
    public static void prepara(EntityModelSet m) { ancho = new PlayerModel<>(m.bakeLayer(ModelLayers.PLAYER), false); delgado = new PlayerModel<>(m.bakeLayer(ModelLayers.PLAYER_SLIM), true); }
    private DibujoTraje() { }

    /** Cuanto pesa la pose de una accion: entra rapido y sale despacio. */
    private static float pesa(float q, float entra, float dura, float sale) { return q < entra ? q / entra : q < dura ? 1 : Mth.clamp(1 - (q - dura) / sale, 0, 1); }
    private static void a(ModelPart q, float w, float x, float y, float z) { q.xRot = Mth.lerp(w, q.xRot, x); q.yRot = Mth.lerp(w, q.yRot, y); q.zRot = Mth.lerp(w, q.zRot, z); }

    /** De quien es el traje que se esta dibujando. */
    public static int SER;
    static void dibuja(AbstractClientPlayer p, VistaTraje.V v, PoseStack pila, MultiBufferSource b, int luz, float parcial) { SER = p.getId();
        PlayerModel<AbstractClientPlayer> m = p.getModelName().equals("slim") ? delgado : ancho;
        float cuerpo = Mth.rotLerp(parcial, p.yBodyRotO, p.yBodyRot), edad = p.tickCount + parcial, lado = Mth.rotLerp(parcial, p.yHeadRotO, p.yHeadRot) - cuerpo, alza = Mth.lerp(parcial, p.xRotO, p.getXRot());
        int tapa = v != null && v.que == Accion.CAE && v.q < 21 ? OverlayTexture.NO_OVERLAY : LivingEntityRenderer.getOverlayCoords(p, 0); boolean piel = v != null && v.seVe();
        m.setAllVisible(true); m.young = false; m.crouching = p.isCrouching(); m.attackTime = p.getAttackAnim(parcial); m.riding = p.isPassenger();
        for (ModelPart q : new ModelPart[] {m.head, m.body, m.leftArm, m.rightArm, m.leftLeg, m.rightLeg}) q.resetPose();
        m.setupAnim(p, p.walkAnimation.position(parcial), Math.min(1, p.walkAnimation.speed(parcial)), edad, lado, alza);
        if (piel && v.que == Accion.CUNA && v.q < Traje.CUNA) cuna(pila, cuerpo, v.q + parcial, edad, luz);
        pila.pushPose(); pila.mulPose(Axis.YP.rotationDegrees(180 - cuerpo));
        float baja = 0, gira = 0, dobla = 0;
        if (piel && v.que != Accion.NADA) {
            float q = v.q + parcial, mira = alza * Mth.DEG_TO_RAD, l = lado * Mth.DEG_TO_RAD;
            switch (v.que) {
                case PALMA -> { float w = pesa(q, 1.5F, 8, 8), atras = Mth.clamp(1 - Math.abs(q - 2.5F) / 2.5F, 0, 1); gira = w * .18F; a(m.rightArm, w, -Mth.HALF_PI + mira - atras * .35F, l - gira, 0); a(m.leftArm, w, .35F, 0, -.25F); m.head.yRot -= gira; }
                case ATRAPA -> { float w = pesa(q, 2.5F, 13, 7); a(m.leftArm, w, -1.45F + mira, .25F + l, 0); a(m.rightArm, w, .55F, 0, .45F); gira = -w * .30F; m.head.yRot += .3F * w; baja = w * .06F; a(m.leftLeg, w, -.35F, 0, 0); a(m.rightLeg, w, .4F, 0, 0); }
                case SUJETA -> { float w = pesa(q, 1, Traje.SUJETA, 5); a(m.leftArm, w, -1.52F, .15F, 0); a(m.rightArm, w, .95F, 0, .5F); gira = -w * .42F; m.head.yRot += .42F * w; baja = w * .09F; a(m.leftLeg, w, -.45F, 0, 0); a(m.rightLeg, w, .5F, 0, 0); }
                case GOLPE -> { float w = pesa(q, 1, 8, 8), k = Mth.clamp(q / 2.5F, 0, 1); a(m.rightArm, w, Mth.lerp(k, .95F, -1.62F), Mth.lerp(k, 0, -.55F), 0); a(m.leftArm, w, .7F, 0, -.35F); gira = w * Mth.lerp(k, -.42F, .55F); m.head.yRot -= gira; dobla = w * .16F * k; a(m.leftLeg, w, -.55F, 0, 0); a(m.rightLeg, w, .6F, 0, 0); baja = w * .11F; }
                case TIRA -> { float w = pesa(q, 1.5F, 10, 7), k = Mth.clamp((q - 3) / 6, 0, 1); a(m.rightArm, w, Mth.lerp(k, -1.55F + mira, .5F), Mth.lerp(k, l - .25F, .1F), Mth.lerp(k, 0, .35F)); a(m.leftArm, w, -.5F, 0, -.2F); gira = w * Mth.lerp(k, .25F, -.4F); m.head.yRot -= gira; }
                case DOMO -> { float w = pesa(q, 3, 9, 8); dobla = w * .75F; baja = w * .34F; a(m.rightArm, w, -.85F, 0, .05F); a(m.leftArm, w, .7F, 0, -.5F); a(m.rightLeg, w, 1.1F, 0, .05F); a(m.leftLeg, w, -1.05F, 0, -.05F); m.head.xRot -= w * .55F; }
                case CAE -> { float w = pesa(q, .6F, 12, 9); dobla = w * .85F; baja = w * .40F; a(m.rightArm, w, -.80F, 0, .10F); a(m.leftArm, w, 1.25F, 0, -.95F); a(m.rightLeg, w, 1.25F, 0, .15F); a(m.leftLeg, w, -1.15F, 0, -.20F); m.head.xRot -= w * .75F; }
                case CUNA -> { if (q < Traje.CUNA) { float w = Mth.clamp((q - 8) / 14, 0, 1) * Mth.clamp((Traje.CUNA - 14 - q) / 12, 0, 1), o = .05F * Mth.sin(q * .13F); a(m.rightArm, w, .10F, 0, 1.18F + o); a(m.leftArm, w, .10F, 0, -1.18F - o); a(m.rightLeg, w, 0, 0, .10F); a(m.leftLeg, w, 0, 0, -.10F); a(m.head, w * (q > 96 ? 0 : 1), -.16F, 0, 0); baja = -w * (.17F + .02F * Mth.sin(q * .15F)); } }
                default -> { }
            }
        }
        pila.mulPose(Axis.YP.rotation(-gira)); pila.scale(-.9375F, -.9375F, .9375F); pila.translate(0, -1.501F + baja, 0);
        // De la cadera para arriba se dobla; las piernas no.
        ModelPart[] alto = {m.head, m.body, m.leftArm, m.rightArm, m.hat, m.jacket, m.leftSleeve, m.rightSleeve}, bajo = {m.leftLeg, m.rightLeg, m.leftPants, m.rightPants};
        m.hat.copyFrom(m.head); m.jacket.copyFrom(m.body); m.leftSleeve.copyFrom(m.leftArm); m.rightSleeve.copyFrom(m.rightArm); m.leftPants.copyFrom(m.leftLeg); m.rightPants.copyFrom(m.rightLeg);
        var tela = RenderType.entityTranslucent(p.getSkinTextureLocation()); boolean lisa = piel && v.puesta && v.t > VistaTraje.TARDA;
        for (ModelPart q : alto) q.visible = false;
        m.leftPants.visible = m.rightPants.visible = !lisa;
        m.renderToBuffer(pila, b.getBuffer(tela), luz, tapa, 1, 1, 1, 1); if (piel) granos(v, m, true, pila, b, luz, parcial, edad);
        for (ModelPart q : alto) q.visible = true; for (ModelPart q : bajo) q.visible = false;
        if (piel && v.cubre(parcial) > .85F) m.hat.visible = false;
        if (lisa) m.jacket.visible = m.leftSleeve.visible = m.rightSleeve.visible = false;
        if (dobla > .001F) { pila.translate(0, .75F, 0); pila.mulPose(Axis.XP.rotation(dobla)); pila.translate(0, -.75F, 0); }
        m.renderToBuffer(pila, b.getBuffer(tela), luz, tapa, 1, 1, 1, 1); if (piel) granos(v, m, false, pila, b, luz, parcial, edad);
        pila.popPose(); Nube.vuelca(b);
    }

    /** La piel como una capa mas del jugador de siempre, con la pose que ya trae. */
    public static void capa(VistaTraje.V v, PlayerModel<?> m, PoseStack pila, MultiBufferSource b, int luz, float parcial, float edad) {
        granos(v, m, true, pila, b, luz, parcial, edad); granos(v, m, false, pila, b, luz, parcial, edad); Nube.vuelca(b);
    }

    /** El brazo propio, en primera persona, con la pose que ya trae. */
    public static void brazo(AbstractClientPlayer p, VistaTraje.V v, ModelPart brazo, PoseStack pila, MultiBufferSource b, int luz, float parcial) { SER = p.getId();
        PlayerModel<AbstractClientPlayer> m = p.getModelName().equals("slim") ? delgado : ancho; Nube n = Nube.fina(v.modelo, .30F);
        for (String g : n.grupos.keySet()) if (g.startsWith("brazo_d")) { Nube.Paso w = paso(g, v, m, parcial, p.tickCount + parcial); if (w != null) { if (quieto(w)) caja(v, g, brazo, pila, b, luz, p.tickCount + parcial); else n.pinta(pila, brazo, g, luz, w); } }
        Nube.vuelca(b);
    }

    // ------------------------------------------------------------------ hecho de granos

    /** De donde sale cada tramo en la cuna: seis bocas alrededor. */
    private static float boca(String g) { return g.startsWith("brazo_d") ? 2.75F : g.startsWith("brazo_i") ? .39F : g.startsWith("pierna_d") ? 2.2F : g.startsWith("pierna_i") ? .94F : g.startsWith("cabeza") ? 4.71F : (g.charAt(g.length() - 1) % 2 == 0 ? 1.57F : 4.4F); }

    private static Nube.Paso paso(String g, VistaTraje.V v, PlayerModel<?> m, float parcial, float edad) {
        Nube.Paso w = new Nube.Paso(); w.edad = edad; w.onda = 0xFF000000 | v.tinte; w.fuerza = .9F; int n = g.charAt(g.length() - 1) - '0'; float q = v.q + parcial, t = v.t + parcial, ab = v.abierta + parcial; String[] zonas = {"torso", "brazo_d", "brazo_i", "cabeza"};
        if (n == 9) { if (!g.startsWith("brazo_d")) return null; boolean s = v.que == Accion.SUJETA && q < Traje.SUJETA + 2, k = v.que == Accion.GOLPE && q < 16; if (!s && !k) return null; w.viaja = s; w.k = q; w.dura = 13; w.base.set(.1F, .3F, -.1F); w.medio.set(-.35F, .1F, .35F); if (k && q > 8) w.cae = q - 8; w.caliente = 0xFFFFA03C; return w; }
        if (!v.puesta) { w.cae = t; return t > 44 ? null : w; }
        if (v.que == Accion.CUNA && q < Traje.CUNA) { w.viaja = true; w.k = q - 16 - n * 14; w.dura = 30; if (w.k <= 0) return null; float an = boca(g); w.base.set(Mth.cos(an) * .62F, 1.62F, Mth.sin(an) * .62F); w.medio.set(Mth.cos(an) * 1.35F, g.startsWith("pierna") ? 1.0F : g.startsWith("cabeza") ? -.75F : .15F, Mth.sin(an) * 1.25F); }
        else if (t < VistaTraje.TARDA + 6) { w.viaja = true; w.k = t - n * 5; w.dura = 15; if (w.k <= 0) return null; w.base.set(0, .24F, -.20F); ModelPart l = de(m, g); w.medio.set(l.x / 22, l.y / 22 + .15F, -.42F); }
        if (v.abre >= 0 && ab < 42 && g.startsWith(zonas[v.abre])) w.abre = ab;
        return w;
    }

    /** Ya llego y nada lo mueve: va de cajas, con sus pixeles. */
    private static boolean quieto(Nube.Paso w) { return !com.codecinis.client.granos.Granos.cuerpos() && w.cae < 0 && w.abre < 0 && (!w.viaja || w.k >= w.dura); }
    private static void caja(VistaTraje.V v, String g, ModelPart miembro, PoseStack pila, MultiBufferSource b, int luz, float edad) {
        com.codecinis.client.cuerpos.Piezas c = com.codecinis.client.cuerpos.Piezas.de(v.modelo); ModelPart a = c.parte(g), l = c.luzDe(g); if (a == null) return; float k = .82F + .18F * Mth.sin(edad * .12F);
        a.setPos(0, 0, 0); a.setRotation(0, 0, 0); l.setPos(0, 0, 0); l.setRotation(0, 0, 0); pila.pushPose(); miembro.translateAndRotate(pila); a.render(pila, b.getBuffer(c.tipo), luz, OverlayTexture.NO_OVERLAY); if (l.visible) com.codecinis.client.cuerpos.Tinta.luz(c, l, pila, b, SER, v.modelo.equals("piel") ? k : k * (v.tinte >> 16 & 255) / 255F, v.modelo.equals("piel") ? k : k * (v.tinte >> 8 & 255) / 255F, v.modelo.equals("piel") ? k : k * (v.tinte & 255) / 255F); pila.popPose();
    }

    /** Qué partes del traje se fabricaron: casco, peto, pantalones y botas. La pone quien dibuja, justo antes. */
    public static boolean[] ZONA = {true, true, true, true};
    private static boolean va(String g) { return g.startsWith("cabeza") ? ZONA[0] : g.startsWith("pierna") ? ZONA[2] || ZONA[3] : ZONA[1]; }
    private static void granos(VistaTraje.V v, PlayerModel<?> m, boolean piernas, PoseStack pila, MultiBufferSource b, int luz, float parcial, float edad) {
        Nube nu = Nube.de(v.modelo, .55F);
        for (String g : nu.grupos.keySet()) if (g.startsWith("pierna") == piernas && va(g)) { Nube.Paso w = paso(g, v, m, parcial, edad); if (w == null) continue; if (quieto(w)) { caja(v, g, de(m, g), pila, b, luz, edad); continue; } nu.pinta(pila, de(m, g), g, luz, w); if (w.viaja && w.k < w.dura && v.que == Accion.CUNA) brazo(nu, g, de(m, g), pila, w, luz); }
    }

    /** El brazo de metal vivo que trae el tramo: una corriente que no se corta mientras trabaja. */
    private static void brazo(Nube nu, String g, ModelPart l, PoseStack pila, Nube.Paso w, int luz) {
        int[] r = nu.grupos.get(g); if (r[1] - r[0] < 8) return; PoseStack q = new PoseStack(); l.translateAndRotate(q); var fin = new org.joml.Vector3f(); int c = 0; for (int i = r[0]; i < r[1]; i += 7) { fin.add(nu.x[i], nu.y[i], nu.z[i]); c++; } fin.div(c); q.last().pose().transformPosition(fin);
        var P = pila.last().pose(); var a = new org.joml.Vector3f(); float llega = Mth.clamp(w.k / 7, 0, 1), sale = Mth.clamp((w.k - w.dura + 8) / 8, 0, 1);
        for (int i = 0; i < 300; i++) {
            float z = (i * .618034F) % 1, s = (i * .7548777F) % 1, u = ((z + w.edad * .035F) % 1); if (u > llega || u < sale) continue; float x = 1 - u, gr = (.085F * (1 - u) + .022F + (u > .82F ? .10F * (u - .82F) / .18F : 0)) * (.7F + .3F * Mth.sin(u * 26 - w.edad * .5F)), an = s * 6.283F + u * 9 + w.edad * .06F;
            a.set(w.base).mul(x * x).add(w.medio.x * 2 * u * x, w.medio.y * 2 * u * x, w.medio.z * 2 * u * x).add(fin.x * u * u, fin.y * u * u, fin.z * u * u).add(Mth.cos(an) * gr, Mth.sin(an * 1.7F) * gr * .7F, Mth.sin(an) * gr); P.transformPosition(a);
            float cal = Mth.clamp(1.15F - u * 1.1F + .35F * Mth.sin(u * 26 - w.edad * .5F), 0, 1), t = .030F + .016F * s; Nube.solido(a.x, a.y, a.z, t, Nube.mezcla(0xFF6A7084, Nube.mezcla(0xFFFF7A1E, 0xFFFFE9A8, cal), cal), cal > .3F ? LightTexture.FULL_BRIGHT : luz); if (cal > .35F && i % 2 == 0) Nube.luz(a.x, a.y, a.z + .005F, t * 2.3F, (int) (80 * cal) << 24 | 0xFF8A2E);
        }
    }

    /** El suelo que se abre: seis petalos de hierro y un pozo de metal vivo. */
    private static void cuna(PoseStack pila, float cuerpo, float q, float edad, int luz) {
        Nube nu = Nube.de("cuna", .8F); Nube.Paso w = new Nube.Paso(); w.edad = edad; w.vive = .25F; w.fuerza = Mth.clamp(q / 10, 0, 1) * Mth.clamp((Traje.CUNA - q) / 10, 0, 1); float ab = Mth.clamp(q / 15, 0, 1) * Mth.clamp((Traje.CUNA - 4 - q) / 14, 0, 1), sube = Mth.clamp(q / 6, 0, 1) * Mth.clamp((Traje.CUNA - q) / 6, 0, 1); ab = ab * ab * (3 - 2 * ab);
        pila.pushPose(); pila.mulPose(Axis.YP.rotationDegrees(180 - cuerpo)); pila.scale(-1, -1, 1); pila.translate(0, .16F * (1 - sube), 0);
        for (int i = 0; i < 6; i++) { pila.pushPose(); pila.mulPose(Axis.YP.rotationDegrees(i * 60 + 30)); pila.translate(0, 0, .80F); nu.pinta(pila, null, "aro", luz, w); pila.mulPose(Axis.YP.rotationDegrees(180)); pila.mulPose(Axis.XP.rotationDegrees(118 * ab)); nu.pinta(pila, null, "petalo", luz, w); pila.popPose(); }
        var P = pila.last().pose(); var a = new org.joml.Vector3f(); if (ab > .02F) for (int i = 0; i < 420; i++) { float r = Mth.sqrt((i * .618034F) % 1) * .72F * ab, an = i * 2.399F + edad * .05F * (1.4F - r), s = (i * .7548777F) % 1, sal = s > .93F ? ((edad * .04F + i * .37F) % 1) : 0; a.set(Mth.cos(an) * r, -.02F - .03F * Mth.sin(r * 14 - edad * .25F) - sal * 1.1F, Mth.sin(an) * r); P.transformPosition(a); float t = (.040F + .02F * s) * (1 - sal * .8F); Nube.solido(a.x, a.y, a.z, t, Nube.mezcla(0xFFFF6A14, 0xFFFFE08A, (.5F + .5F * Mth.sin(r * 14 - edad * .25F)) * (.5F + .5F * s)), LightTexture.FULL_BRIGHT); if (i % 2 == 0) Nube.luz(a.x, a.y, a.z + .01F, t * 2.6F, 60 << 24 | 0xFF7A1E); }
        pila.popPose();
    }

    private static ModelPart de(PlayerModel<?> m, String g) { return g.startsWith("torso") ? m.body : g.startsWith("cabeza") ? m.head : g.startsWith("brazo_d") ? m.rightArm : g.startsWith("brazo_i") ? m.leftArm : g.startsWith("pierna_d") ? m.rightLeg : m.leftLeg; }
    // ------------------------------------------------------------------ primera persona

    static void manos(AbstractClientPlayer p, VistaTraje.V v, PoseStack pila, MultiBufferSource b, int luz, float parcial) { SER = p.getId();
        PlayerModel<AbstractClientPlayer> m = p.getModelName().equals("slim") ? delgado : ancho; float edad = p.tickCount + parcial, q = v.q + parcial;
        float s = Mth.sin(edad * .09F) * .012F;
        for (int z = -1; z <= 1; z += 2) {
            float x = z * .58F, y = -.55F + s * z, d = -.70F, rx = -1.30F, rz = z * -.16F; boolean ver = z > 0;
            switch (v.que) {
                case PALMA -> { if (z > 0) { float w = pesa(q, 1.5F, 7, 7), k = Mth.clamp(1 - Math.abs(q - 2.5F) / 2.5F, 0, 1); x -= .20F * w; y += .16F * w; d -= .25F * w - .16F * k; rx -= .28F * w + .12F * k; } }
                case ATRAPA, SUJETA -> { float w = pesa(q, 2, v.que == Accion.ATRAPA ? 12 : Traje.SUJETA, 6); if (z < 0) { ver = w > 0; x += .26F * w; y += .22F * w; d -= .34F * w; rx -= .3F * w; } else { x += .10F * w; y -= .10F * w; d += .16F * w; } }
                case GOLPE -> { float w = pesa(q, 1.5F, 6, 8); if (z > 0) { x -= .34F * w; y += .22F * w; d -= .55F * w; rx -= .28F * w; } }
                case TIRA -> { if (z > 0) { float w = pesa(q, 1.5F, 10, 7), k = Mth.clamp((q - 3) / 6, 0, 1); x -= .2F * w * (1 - k); y += (.18F - .3F * k) * w; d += (-.3F + .6F * k) * w; } }
                case DOMO, CAE -> { if (z > 0) { float w = pesa(q, 2, 9, 8); x -= .22F * w; y -= .18F * w; d -= .15F * w; rx += .5F * w; } }
                default -> { }
            }
            if (!ver && v.puesta && v.t < VistaTraje.TARDA) ver = true;
            if (!ver) continue;
            ModelPart a = z > 0 ? m.rightArm : m.leftArm, w = z > 0 ? m.rightSleeve : m.leftSleeve; a.resetPose(); w.copyFrom(a); a.visible = w.visible = true; a.xScale = a.yScale = a.zScale = 1; String g = z > 0 ? "brazo_d" : "brazo_i";
            pila.pushPose(); pila.translate(x, y, d); pila.scale(-.8F, -.8F, .8F); pila.mulPose(Axis.XP.rotation(rx)); pila.mulPose(Axis.ZP.rotation(rz)); pila.translate(-a.x / 16, -a.y / 16, 0);
            var t = b.getBuffer(RenderType.entityTranslucent(p.getSkinTextureLocation())); a.render(pila, t, luz, OverlayTexture.NO_OVERLAY); w.render(pila, t, luz, OverlayTexture.NO_OVERLAY);
            Nube nu = Nube.fina(v.modelo, .30F);
            for (String n : nu.grupos.keySet()) if (n.startsWith(g)) {
                Nube.Paso ps = paso(n, v, m, parcial, edad);
                if (ps == null) continue;
                if (v.que == Accion.CUNA && q < Traje.CUNA) { ps.base.set(a.x / 16, 1.7F, 0); ps.medio.set(a.x / 16 * 2.2F, 1.2F, -.3F); }
                if (quieto(ps)) caja(v, n, a, pila, b, luz, edad); else nu.pinta(pila, a, n, luz, ps);
            }
            Nube.vuelca(b);
            pila.popPose();
        }
    }
}
