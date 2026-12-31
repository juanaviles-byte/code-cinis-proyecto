package com.codecinis.client.cuerpos;

import com.codecinis.core.cuerpos.*;
import com.codecinis.core.cuerpos.Cambio.Fase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** Dibuja al jugador mientras cambia y ya cambiado. Reemplaza por completo al cuerpo normal, con armadura y capas incluidas. */
public final class DibujoCuerpo {
    private static PlayerModel<AbstractClientPlayer> ancho, delgado;
    private static final RenderType[] GRIETA = new RenderType[4], COSTRA = new RenderType[4];
    private static final RenderType MATERIA = RenderType.entityCutoutNoCull(Piezas.dibujo("blanco"));
    static { for (int i = 0; i < 4; i++) { GRIETA[i] = RenderType.eyes(VistaCuerpos.dibujo("grietas" + i)); COSTRA[i] = RenderType.entityCutoutNoCull(VistaCuerpos.dibujo("costra" + i)); } }

    // La pose del dolor. Columnas: 0, .12, .30, .48, .62, .78, .90 y 1 del cambio.
    private static final float[] EN = {0, .12F, .30F, .48F, .62F, .78F, .90F, 1};
    private static final float[] TORSO = {0, .12F, .80F, .55F, -.50F, -.30F, .85F, 0}, CABEZA = {0, .45F, .45F, .35F, -.85F, -.60F, .50F, 0},
        IX = {0, -1.45F, -1.15F, -.70F, -.35F, -.60F, -.90F, 0}, IZ = {0, .35F, .10F, -.55F, -1.35F, -1.10F, -.25F, 0},
        DX = {0, -.95F, -1.25F, -.80F, -.35F, -.60F, -.90F, 0}, DZ = {0, -.50F, -.40F, .20F, 1.35F, 1.10F, .25F, 0},
        BAJA = {0, 0, 2.5F, 3.5F, 1.5F, 2.5F, 5, 0}, ABRE = {0, .05F, .30F, .35F, .22F, .30F, .55F, 0};

    private DibujoCuerpo() { }

    static void prepara(EntityModelSet m) { ancho = new PlayerModel<>(m.bakeLayer(ModelLayers.PLAYER), false); delgado = new PlayerModel<>(m.bakeLayer(ModelLayers.PLAYER_SLIM), true); for (Cuerpo f : Cuerpo.values()) Piezas.de(f.id()); }

    /** Lo que ese jugador lleva en la cabeza mientras todavía es la suya: lo pone la clase. */
    public interface Cabeza { void dibuja(AbstractClientPlayer p, PoseStack pila, MultiBufferSource b, int luz, float parcial, float edad); }
    public static Cabeza cabeza = (p, pila, b, luz, parcial, edad) -> { };

    private static float k(float[] c, float p) { for (int i = 1; i < EN.length; i++) if (p <= EN[i]) { float q = (p - EN[i - 1]) / (EN[i] - EN[i - 1]); return Mth.lerp(q * q * (3 - 2 * q), c[i - 1], c[i]); } return c[c.length - 1]; }

    static void dibuja(AbstractClientPlayer p, VistaCuerpos.V v, PoseStack pila, MultiBufferSource b, int luz, float parcial) {
        Piezas c = Piezas.de(v.cuerpo.id());
        c.limpia();
        float cuerpo = Mth.rotLerp(parcial, p.yBodyRotO, p.yBodyRot), edad = p.tickCount + parcial;
        // Mientras cambia no se tiñe de rojo: el dolor ya se ve en el cuerpo.
        int tapa = v.fase == Fase.DENTRO ? LivingEntityRenderer.getOverlayCoords(p, 0) : OverlayTexture.NO_OVERLAY;
        pila.pushPose();
        pila.mulPose(Axis.YP.rotationDegrees(180 - cuerpo));
        pila.scale(-1, -1, 1);
        if (v.fase == Fase.DENTRO) {
            float s = v.cuerpo.escala;
            // Al terminar llega un poco pasado de tamaño y se acomoda.
            float q = v.t + parcial; if (q < 8) s *= 1 + .10F * Mth.sin(q / 8 * Mth.PI);
            pila.scale(s, s, s); pila.translate(0, -1.501F, 0);
            float gira = v.cuerpo == Cuerpo.RODADOR ? edad - v.giro : 99;
            // Hecho un disco: rueda sobre si mismo cuatro vueltas y se abre al final. Con R2, una vuelta entera.
            if (gira >= 0 && gira < 26) { float q2 = Math.min(1, Math.min(gira / 4, (26 - gira) / 5)); pila.translate(0, .80F + .25F * q2, 0); pila.mulPose(Axis.YP.rotationDegrees(gira * 62)); pila.scale(1 + .12F * q2, 1 - .34F * q2, 1 + .12F * q2); pila.translate(0, -.80F, 0); }
            else if (v.cuerpo == Cuerpo.RODADOR && p.getAttackAnim(parcial) > 0) pila.mulPose(Axis.YP.rotationDegrees(p.getAttackAnim(parcial) * 360));
            anima(c, p, v.cuerpo, parcial, edad, Mth.rotLerp(parcial, p.yHeadRotO, p.yHeadRot) - cuerpo, Mth.lerp(parcial, p.xRotO, p.getXRot()), pila);
            if (com.codecinis.client.granos.Granos.cuerpos() && com.codecinis.client.granos.Granos.para(p) && p.hurtTime <= 0) granos(c, v.cuerpo, pila, b, luz, edad, v.t + parcial);
            else pinta(p.getId(), c, pila, b, luz, tapa);
        } else {
            float a = v.avance(parcial);
            mezcla(c, p, v, v.fase == Fase.SALE ? 1 - a : a, pila, b, luz, tapa, edad, v.fase == Fase.SALE, parcial);
        }
        pila.popPose();
    }

    /** De cerca, el mismo cuerpo hecho de granos: respira y su luz late. Recien llegado, los granos terminan de juntarse. */
    private static void granos(Piezas c, Cuerpo f, PoseStack pila, MultiBufferSource b, int luz, float edad, float t) {
        com.codecinis.client.granos.Nube n = com.codecinis.client.granos.Nube.de(f.id(), f.grande() ? .80F : f.chico() ? .45F : .62F);
        com.codecinis.client.granos.Nube.Paso w = new com.codecinis.client.granos.Nube.Paso();
        w.edad = edad;
        w.vive = .7F;
        w.metal = .4F;
        w.fuerza = .8F + .2F * Mth.sin(edad * .12F);
        w.onda = 0xFF000000 | f.brillo;
        for (String g : n.grupos.keySet()) if (c.parte(g) != null && c.parte(g).visible) n.pinta(pila, c.parte(g), g, luz, w);
        com.codecinis.client.granos.Nube.vuelca(b);
    }

    private static void pinta(int ser, Piezas c, PoseStack pila, MultiBufferSource b, int luz, int tapa) {
        c.todo.render(pila, b.getBuffer(c.tipo), luz, tapa);
        Tinta.luz(c, c.brillo, pila, b, ser, 1, 1, 1);
    }

    /** Mitad jugador, mitad criatura. Cada zona se hincha, revienta y queda la nueva en su lugar. */
    private static void mezcla(Piezas c, AbstractClientPlayer p, VistaCuerpos.V v, float a, PoseStack pila, MultiBufferSource b, int luz, int tapa, float edad, boolean sale, float parcial) {
        PlayerModel<AbstractClientPlayer> m = p.getModelName().equals("slim") ? delgado : ancho;
        float tiembla = Mth.sin(edad * 2.7F) * .035F * (sale ? .4F : 1), s = Mth.lerp(a * a, .9375F, v.cuerpo.escala), pose = sale ? .30F * Mth.sin(a * Mth.PI) : a;
        m.setAllVisible(true); m.young = false; m.crouching = false;
        for (ModelPart q : new ModelPart[] {m.head, m.body, m.leftArm, m.rightArm, m.leftLeg, m.rightLeg}) { q.resetPose(); q.xScale = q.yScale = q.zScale = 1; }
        m.leftArm.xRot = k(IX, pose) + tiembla; m.leftArm.zRot = k(IZ, pose) - tiembla; m.rightArm.xRot = k(DX, pose) - tiembla; m.rightArm.zRot = k(DZ, pose) + tiembla;
        m.head.xRot = k(CABEZA, pose) + tiembla; m.head.zRot = tiembla * 2;
        float abre = k(ABRE, pose); m.leftLeg.xRot = -abre; m.rightLeg.xRot = abre; m.leftLeg.zRot = -abre * .25F; m.rightLeg.zRot = abre * .25F;
        ModelPart[] mia = {m.leftArm, m.body, m.head, m.rightArm};
        for (int z = 0; z < 5; z++) {
            float n = Cambio.avance(z, a);
            boolean ya = n > .45F;
            float hincha = 1 + .16F * Mth.sin(Mth.clamp(n / .45F, 0, 1) * Mth.HALF_PI);
            if (z < 4) { mia[z].visible = !ya; mia[z].xScale = mia[z].zScale = ya ? 1 : hincha; } else { m.leftLeg.visible = m.rightLeg.visible = !ya; m.leftLeg.xScale = m.rightLeg.xScale = m.leftLeg.zScale = m.rightLeg.zScale = hincha; }
            float g = ya ? Mth.lerp(Mth.clamp((n - .45F) / .55F, 0, 1), .62F, 1) * (1 + .12F * Mth.sin((n - .45F) / .55F * Mth.PI)) : 0;
            for (int i = 0; i < c.zona.length; i++) {
                if (c.zona[i] != z) continue;
                ModelPart q = c.parte[i], l = c.luces[i];
                q.visible = ya;
                l.visible = ya && c.conBrillo[i];
                if (ya) q.xScale = q.yScale = q.zScale = l.xScale = l.yScale = l.zScale = g;
            }
        }
        for (int i = 0; i < c.zona.length; i++) if (c.parte[i].visible) switch (c.zona[i]) {
            case 0 -> c.gira(c.nombre[i], m.leftArm.xRot * .8F, 0, m.leftArm.zRot * .8F);
            case 2 -> c.gira(c.nombre[i], m.head.xRot * .8F, 0, m.head.zRot);
            case 3 -> c.gira(c.nombre[i], m.rightArm.xRot * .8F, 0, m.rightArm.zRot * .8F);
            default -> { }
        }
        copia(m);
        float baja = k(BAJA, pose) / 16, dobla = k(TORSO, pose) + tiembla * .5F;
        // Piernas: no se doblan con el torso.
        pila.pushPose();
        pila.scale(s, s, s); pila.translate(0, -1.501F + baja * .35F, 0);
        boolean[] pies = ver(m, true); piel(m, p, pila, b, luz, tapa, a); vuelve(m, pies);
        solo(c, true, pila, b, luz, tapa);
        // De la cintura para arriba.
        pila.translate(0, baja * .65F + .75F, 0); pila.mulPose(Axis.XP.rotation(dobla)); pila.translate(0, -.75F, 0);
        boolean[] arriba = ver(m, false); piel(m, p, pila, b, luz, tapa, a); vuelve(m, arriba);
        solo(c, false, pila, b, luz, tapa);
        if (m.head.visible) {
            pila.pushPose();
            m.head.translateAndRotate(pila);
            cabeza.dibuja(p, pila, b, luz, parcial, edad);
            pila.popPose();
        }
        pila.popPose();
    }

    /** Dibuja solo las piernas, o solo lo demás. */
    private static void solo(Piezas c, boolean piernas, PoseStack pila, MultiBufferSource b, int luz, int tapa) {
        var a = b.getBuffer(c.tipo);
        for (int i = 0; i < c.zona.length; i++) if (c.parte[i].visible && (c.zona[i] == 4) == piernas) c.parte[i].render(pila, a, luz, tapa);
        var l = b.getBuffer(c.luz);
        for (int i = 0; i < c.zona.length; i++) if (c.luces[i].visible && (c.zona[i] == 4) == piernas) c.luces[i].render(pila, l, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    private static ModelPart[] partes(PlayerModel<?> m) { return new ModelPart[] {m.head, m.body, m.leftArm, m.rightArm, m.leftLeg, m.rightLeg, m.hat, m.jacket, m.leftSleeve, m.rightSleeve, m.leftPants, m.rightPants}; }
    private static void copia(PlayerModel<?> m) { ModelPart[] q = partes(m); for (int i = 0; i < 6; i++) { q[i + 6].copyFrom(q[i]); q[i + 6].xScale = q[i].xScale; q[i + 6].zScale = q[i].zScale; q[i + 6].visible = q[i].visible; } }
    private static boolean[] ver(PlayerModel<?> m, boolean piernas) { ModelPart[] q = partes(m); boolean[] r = new boolean[12]; for (int i = 0; i < 12; i++) { r[i] = q[i].visible; if ((i % 6 >= 4) != piernas) q[i].visible = false; } return r; }
    private static void vuelve(PlayerModel<?> m, boolean[] r) { ModelPart[] q = partes(m); for (int i = 0; i < 12; i++) q[i].visible = r[i]; }

    private static void piel(PlayerModel<AbstractClientPlayer> m, AbstractClientPlayer p, PoseStack pila, MultiBufferSource b, int luz, int tapa, float a) {
        // Desde el primer cuadro lo cubre su propia materia: la piel de siempre no se ve nunca.
        m.renderToBuffer(pila, b.getBuffer(MATERIA), luz, tapa, .17F, .15F, .22F, 1);
        int e = Mth.clamp((int) (1 + a * 4.5F), 1, 3);
        // Costra y grietas: un pelo por fuera de la piel.
        pila.pushPose(); pila.scale(1.012F, 1.004F, 1.012F);
        m.renderToBuffer(pila, b.getBuffer(COSTRA[e]), luz, tapa, 1, 1, 1, 1);
        pila.scale(1.004F, 1.002F, 1.004F);
        m.renderToBuffer(pila, b.getBuffer(GRIETA[e]), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pila.popPose();
    }

    // ------------------------------------------------------------------ moverse con el cuerpo nuevo

    private static void anima(Piezas c, AbstractClientPlayer p, Cuerpo f, float parcial, float edad, float lado, float alza, PoseStack pila) {
        float paso = p.walkAnimation.position(parcial), cuanto = Math.min(1, p.walkAnimation.speed(parcial)), golpe = p.getAttackAnim(parcial), g = Mth.sin(golpe * Mth.PI), aire = Mth.sin(edad * .09F) * .04F;
        float w = Mth.cos(paso * .6662F) * cuanto;
        c.gira("cabeza", Mth.clamp(alza, -60, 60) * Mth.DEG_TO_RAD * .8F, Mth.clamp(lado, -60, 60) * Mth.DEG_TO_RAD, 0);
        switch (f) {
            case GEODA, COBRE, RODADOR, MAREA, TORRE -> {
                boolean alto = f == Cuerpo.TORRE;
                float an = alto ? .55F : .8F, reposo = f == Cuerpo.GEODA ? -.35F : 0;
                c.gira("pierna_d", w * an, 0, 0);
                c.gira("pierna_i", -w * an, 0, 0);
                c.gira("pierna_c", Mth.sin(paso * .6662F) * cuanto * .5F + .2F, 0, 0);
                c.gira("brazo_d", -w * an * .7F + reposo - g * 1.7F, 0, .10F + aire + g * .2F);
                c.gira("brazo_i", w * an * .7F + reposo - (alto ? g * 1.7F : 0), 0, -.10F - aire);
                if (alto) pila.mulPose(Axis.ZP.rotation(Mth.sin(paso * .6662F) * cuanto * .035F));
            }
            case VAINA, RASTRO -> {
                for (int i = 0; i < 2; i++) {
                    c.gira("pata_d" + i, (i == 0 ? w : -w) * .7F, 0, 0);
                    c.gira("pata_i" + i, (i == 0 ? -w : w) * .7F, 0, 0);
                }
                c.gira("brazo_d", -.25F + aire - g * 1.6F, 0, .2F + aire * 2);
                c.gira("brazo_i", -.25F - aire, 0, -.2F - aire * 2);
                c.gira("cola", aire * 2, Mth.sin(edad * .13F) * .25F, 0);
                if (f == Cuerpo.RASTRO) c.gira("cabeza", Mth.clamp(alza, -40, 40) * Mth.DEG_TO_RAD * .6F + g * .5F, Mth.clamp(lado, -50, 50) * Mth.DEG_TO_RAD, 0);
            }
            case VELO -> {
                pila.translate(0, -.12F + Mth.sin(edad * .07F) * .05F, 0);
                c.gira("falda", cuanto * .5F + aire * 2, 0, aire);
                c.gira("brazo_d", -.15F - g * 1.8F, 0, .12F + aire * 2);
                c.gira("brazo_i", -.15F, 0, -.12F - aire * 2);
            }
            case ENJAMBRE -> {
                pila.translate(0, -.35F + Mth.sin(edad * .12F) * .06F, 0);
                float al = Mth.sin(edad * 1.1F) * .45F;
                for (int i = 0; i < 2; i++) {
                    float q = al * (i == 0 ? 1 : -.8F);
                    c.gira("ala_d" + i, -.3F, 0, q);
                    c.gira("ala_i" + i, -.3F, 0, -q);
                }
                c.gira("cola", -.15F + cuanto * .4F, 0, 0);
            }
            case HORNO, YUNQUE -> {
                boolean cuatro = f == Cuerpo.YUNQUE;
                float an = cuatro ? .55F : .8F, reposo = cuatro ? -.15F : 0;
                c.gira("pierna_d", w * an, 0, 0);
                c.gira("pierna_i", -w * an, 0, 0);
                c.gira("brazo_d", -w * an * .7F + reposo - g * 1.7F, 0, .10F + aire + g * .2F);
                c.gira("brazo_i", w * an * .7F + reposo - (cuatro ? g * 1.7F : 0), 0, -.10F - aire);
                c.gira("mano_d", -.1F + w * .2F, 0, 0);
                c.gira("mano_i", -.1F - w * .2F, 0, 0);
                if (cuatro) pila.mulPose(Axis.ZP.rotation(Mth.sin(paso * .6662F) * cuanto * .035F));
            }
            case ESCRIBA -> {
                for (int i = 0; i < 3; i++) {
                    float q = Mth.cos(paso * 1.6F + i * 2.1F) * cuanto * .6F;
                    c.gira("pata_d" + i, 0, q, 0);
                    c.gira("pata_i" + i, 0, q, 0);
                }
                c.gira("cola", aire * 3, 0, 0);
            }
        }
    }

    // ------------------------------------------------------------------ primera persona

    static void mano(AbstractClientPlayer p, VistaCuerpos.V v, boolean derecha, PoseStack pila, MultiBufferSource b, int luz, float parcial, float golpe) {
        if (!derecha) return; // las dos se dibujan juntas
        float edad = p.tickCount + parcial;
        Piezas c = Piezas.de(v.cuerpo.id());
        c.limpia();
        if (v.fase == Fase.ENTRA) {
            float a = v.avance(parcial), n = Cambio.avance(0, a), sube = Mth.clamp(a / .12F, 0, 1), tiembla = Mth.sin(edad * 2.7F) * .03F;
            pila.pushPose();
            pila.translate(-.42F + tiembla * .3F, -1.05F + sube * .48F, -.80F);
            pila.scale(-1, -1, 1); pila.mulPose(Axis.XP.rotation(-2.35F + tiembla)); pila.mulPose(Axis.ZP.rotation(-.45F)); pila.mulPose(Axis.YP.rotation(.5F));
            if (n <= .45F) {
                PlayerModel<AbstractClientPlayer> m = p.getModelName().equals("slim") ? delgado : ancho; ModelPart q = m.leftArm; q.resetPose(); q.visible = true; float h = 1 + .16F * n / .45F; q.xScale = q.zScale = h;
                pila.translate(-q.x / 16, -q.y / 16, 0); int e = Mth.clamp((int) (a / .17F * 3.9F), 0, 3);
                e = Math.max(1, e);
                q.render(pila, b.getBuffer(MATERIA), luz, OverlayTexture.NO_OVERLAY, .17F, .15F, .22F, 1);
                { q.xScale = q.zScale = h * 1.03F; q.render(pila, b.getBuffer(COSTRA[e]), luz, OverlayTexture.NO_OVERLAY); q.xScale = q.zScale = h * 1.04F; q.render(pila, b.getBuffer(GRIETA[e]), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY); }
                q.xScale = q.zScale = 1;
            } else brazo(c, c.tiene("brazo_i") ? "brazo_i" : c.tiene("pata_i0") ? "pata_i0" : "ala_i0", pila, b, luz, (v.cuerpo.alto > 2.2F ? .55F : .8F) + .2F * Mth.sin((n - .45F) / .55F * Mth.HALF_PI));
            pila.popPose();
            return;
        }
        if (v.fase != Fase.DENTRO) return;
        String d = c.tiene("brazo_d") ? "brazo_d" : c.tiene("pata_d0") ? "pata_d0" : "ala_d0", i = c.tiene("brazo_i") ? "brazo_i" : c.tiene("pata_i0") ? "pata_i0" : "ala_i0";
        float g = Mth.sin(golpe * Mth.PI), s = Mth.sin(edad * .09F) * .015F, k = v.cuerpo.alto > 2.2F ? .60F : v.cuerpo.alto < 1 ? .55F : .8F;
        for (int z = -1; z <= 1; z += 2) {
            float q = z > 0 || v.cuerpo == Cuerpo.YUNQUE ? g : 0;
            pila.pushPose();
            pila.translate(z * (.60F - q * .22F), -.52F + s * z + q * .18F, -.66F - q * .28F);
            pila.scale(-1, -1, 1); pila.mulPose(Axis.XP.rotation(-1.30F - q * .45F)); pila.mulPose(Axis.ZP.rotation(z * -.16F));
            brazo(c, z > 0 ? d : i, pila, b, luz, k);
            pila.popPose();
        }
    }

    private static void brazo(Piezas c, String g, PoseStack pila, MultiBufferSource b, int luz, float k) {
        ModelPart q = c.parte(g);
        if (q == null) return;
        if (g.startsWith("ala")) pila.scale(.7F, .7F, .7F);
        pila.scale(k, k, k); pila.translate(-q.x / 16, -q.y / 16, -q.z / 16);
        q.render(pila, b.getBuffer(c.tipo), luz, OverlayTexture.NO_OVERLAY);
        if (c.luzDe(g).visible) Tinta.luz(c, c.luzDe(g), pila, b, net.minecraft.client.Minecraft.getInstance().player.getId(), 1, 1, 1);
    }
}
