package com.codecinis.metal.client;

import com.codecinis.client.granos.Nube;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import org.joml.*;
import org.joml.Math;

/** Muestra de la clase de metal vivo. Es solo dibujo: aqui no hay reglas ni daño, lo maneja el guion del banco. */
public final class VistaViva {
    static boolean tapando() { return visor; }
    static final int BLANCO = 0xE8E4DA, ROJO = 0xE8323C, ORO = 0xFFC850, CELESTE = 0x78D2FF;
    private static PlayerModel<AbstractClientPlayer> modelo;
    static void prepara(EntityModelSet m) { Quimera.PECHO = VistaViva::corazonEn; modelo = new PlayerModel<>(m.bakeLayer(ModelLayers.PLAYER), false); }
    private static Vec3 percha, pila; private static float giro; private static boolean puesta, holo, visor; private static int t = 999, a = BLANCO, b = BLANCO, tc = 999, q = 999, tv = 999, tm = 999; private static String que = ""; private static List<Entity> presas = List.of(); private static String[] letrero = {}; private static int tl;

    static void manda(String s) {
        String[] p = s.split(" "); Minecraft mc = Minecraft.getInstance();
        switch (p[0]) {
            case "percha" -> { percha = new Vec3(f(p[1]), f(p[2]), f(p[3])); giro = f(p[4]); NubeViva.grupos(); }
            case "pila" -> pila = new Vec3(f(p[1]), f(p[2]), f(p[3]));
            case "nada" -> { percha = pila = null; }
            case "metales" -> tm = 0;
            case "pone" -> { puesta = true; t = 0; }
            case "ya" -> { puesta = true; t = 500; }
            case "quita" -> { puesta = false; t = 999; }
            case "color" -> { a = b; b = Integer.parseInt(p[1], 16); tc = 0; }
            case "holo" -> { holo = p[1].equals("1"); }
            case "letrero" -> { letrero = p.length < 2 ? new String[0] : s.substring(8).split("/"); tl = 0; }
            case "visor" -> { visor = p[1].equals("1"); tv = 0; }
            case "gesto" -> { que = p[1]; q = 0; presas = new ArrayList<>(); for (Entity e : mc.level.entitiesForRendering()) if (e instanceof LivingEntity && e.getTags() != null && e.getType() == EntityType.ZOMBIE && e.distanceTo(mc.player) < 14) presas.add(e); presas.sort(Comparator.comparingDouble(Entity::getX)); }
            case "mas" -> mandaMas(p);
            case "fierro" -> Fierros.manda(p);
            default -> throw new IllegalArgumentException(s);
        }
    }
    private static float f(String s) { return Float.parseFloat(s); }
    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) { if (e.phase == TickEvent.Phase.END && Minecraft.getInstance().level != null && !Minecraft.getInstance().isPaused()) { t++; tc++; q++; tv++; tl++; tm++; pasaMas(); } }

    private static float pesa(float q, float en, float dura, float sale) { float x = q < 0 ? 0 : q < en ? q / en : q < dura ? 1 : Mth.clamp(1 - (q - dura) / sale, 0, 1); return x * x * (3 - 2 * x); }
    private static void g(ModelPart q, float w, float x, float y, float z) { q.xRot = Mth.lerp(w, q.xRot, x); q.yRot = Mth.lerp(w, q.yRot, y); q.zRot = Mth.lerp(w, q.zRot, z); }

    private static NubeViva.Aire aire(float edad, float parcial) { NubeViva.Aire w = new NubeViva.Aire(); w.edad = edad; w.a = a; w.b = b; float c = tc + parcial; w.frente = c > 60 ? 9 : c * .036F; if (c > 60) w.a = b; return w; }

    // ------------------------------------------------------------------ el jugador

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void alDibujar(RenderPlayerEvent.Pre e) {
        if (!puesta || !(e.getEntity() instanceof AbstractClientPlayer p)) return; if (ta > 112) { e.setCanceled(true); return; } e.setCanceled(true); long n0 = System.nanoTime(); float pa = e.getPartialTick(), k = q + pa, edad = p.tickCount + pa; int luz = e.getPackedLight(); PoseStack s = e.getPoseStack(); MultiBufferSource buf = e.getMultiBufferSource(); PlayerModel<AbstractClientPlayer> m = modelo;
        float cuerpo = Mth.rotLerp(pa, p.yBodyRotO, p.yBodyRot), lado = Mth.rotLerp(pa, p.yHeadRotO, p.yHeadRot) - cuerpo, alza = Mth.lerp(pa, p.xRotO, p.getXRot());
        m.setAllVisible(true); m.young = false; m.crouching = false; m.attackTime = 0; m.riding = false; for (ModelPart x : new ModelPart[] {m.head, m.body, m.leftArm, m.rightArm, m.leftLeg, m.rightLeg}) x.resetPose();
        m.setupAnim(p, p.walkAnimation.position(pa), Math.min(1, p.walkAnimation.speed(pa)), edad, lado, alza); NubeViva.Aire w = aire(edad, pa); w.llega = t > 120 ? 9 : Math.max(0, (t + pa - 34) / 58F * 1.85F); w.llega = Math.min(w.llega, alcanza); if (doble != null) w.llega = Math.min(w.llega, 1.9F * (1 - (doble.t + pa) / 26));
        float gira = 0, dobla = 0, baja = 0, tomo = pesa(t + pa - 16, 12, 66, 14); g(m.head, tomo, .32F, 0, 0); g(m.leftArm, tomo, .12F, 0, -.42F); g(m.rightArm, tomo, .12F, 0, .42F); dobla -= .10F * tomo * Mth.clamp((t + pa - 30) / 10, 0, 1);
        float abre = .62F, crece = 1; boolean brazos = false; float brota = 0;
        switch (que) {
            case "corazon" -> { float x = pesa(k, 8, 62, 10); abre = Mth.lerp(x, .62F, .34F); crece = 1 + .85F * x; w.fuerza = 1 - .55F * x; g(m.head, x, .30F, 0, 0); g(m.leftArm, x, -.55F, .55F, 0); g(m.rightArm, x, -.55F, -.55F, 0); }
            case "espada" -> { float x = pesa(k, 5, 70, 10), c = Mth.clamp((k - 22) / 5, 0, 1), c2 = Mth.clamp((k - 40) / 5, 0, 1); c = c * c * (3 - 2 * c); c2 = c2 * c2 * (3 - 2 * c2); float rx = Mth.lerp(c, -2.35F, -.62F), ry = Mth.lerp(c, .55F, -.95F); rx = Mth.lerp(c2, rx, -1.45F); ry = Mth.lerp(c2, ry, .75F); g(m.rightArm, x, k < 14 ? -1.15F : Mth.lerp(Mth.clamp((k - 14) / 6, 0, 1), -1.15F, rx), k < 14 ? -.1F : ry, k < 14 ? .1F : .15F); g(m.leftArm, x, .35F, 0, -.45F); gira = x * (k < 22 ? -.35F * Mth.clamp((k - 12) / 6, 0, 1) : Mth.lerp(c2, Mth.lerp(c, -.35F, .50F), -.45F)); m.head.yRot -= gira; dobla = .20F * x * Mth.clamp((k - 14) / 8, 0, 1); g(m.leftLeg, x, -.45F, 0, 0); g(m.rightLeg, x, .55F, 0, 0); baja = .10F * x; }
            case "brazos" -> { brazos = true; brota = pesa(k, 16, 84, 14); float x = brota; g(m.leftArm, x, .25F, 0, -.55F); g(m.rightArm, x, .25F, 0, .55F); dobla = .13F * x; g(m.leftLeg, x, -.30F, 0, -.08F); g(m.rightLeg, x, .35F, 0, .08F); baja = .05F * x; }
            case "eriza" -> { float x = pesa(k, 5, 34, 14); w.eriza = x * (1 + .06F * Mth.sin(k * 1.3F)); g(m.leftArm, x, .15F, 0, -.75F); g(m.rightArm, x, .15F, 0, .75F); g(m.head, x, .35F, 0, 0); dobla = .22F * x; baja = .10F * x; g(m.leftLeg, x, -.4F, 0, -.1F); g(m.rightLeg, x, .4F, 0, .1F); }
            case "jaula" -> { float x = pesa(k, 5, 70, 12), ap = Mth.clamp((k - 48) / 8, 0, 1); g(m.rightArm, x, -1.52F, .05F, 0); g(m.leftArm, x, .3F, 0, -.35F); gira = .30F * x; m.head.yRot -= gira; g(m.leftLeg, x, -.3F, 0, 0); g(m.rightLeg, x, .35F, 0, 0); baja = .04F * x + .02F * ap; }
            case "hueco" -> { float x = pesa(k, 2, 7, 10); dobla = -.30F * x; g(m.leftArm, x, -.5F, 0, -.6F); g(m.rightArm, x, -.5F, 0, .6F); if (k < 52) w.hueco.set(.12F, .47F, -.18F, .20F * (k < 2 ? k / 2 : Mth.clamp(1 - (k - 8) / 40, 0, 1))); }
            default -> { }
        }
        float anda = p.walkAnimation.position(pa), kp = llego("patas", pa); if (kp >= 12) baja += (Quimera.cadera((String) CAMBIA.get("patas")[0]) - 12) / 16F * Mth.clamp((kp - 12) / 14, 0, 1);
        s.pushPose(); if (ta >= 0) { float su = Mth.clamp((ta + pa - 66) / 30, 0, 1); s.translate(0, 1.35F * su * su * (3 - 2 * su), 0); } s.mulPose(Axis.YP.rotationDegrees(180 - cuerpo)); s.mulPose(Axis.YP.rotation(-gira)); s.scale(-.9375F, -.9375F, .9375F); s.translate(0, -1.501F + baja, 0);
        boolean[] zo = com.codecinis.armadura.Traje.zonas(p, 44); boolean cubre = w.llega > 2, cp = cubre && (zo[2] || zo[3]), cb = cubre && zo[1], cc = cubre && zo[0]; m.hat.copyFrom(m.head); m.jacket.copyFrom(m.body); m.leftSleeve.copyFrom(m.leftArm); m.rightSleeve.copyFrom(m.rightArm); m.leftPants.copyFrom(m.leftLeg); m.rightPants.copyFrom(m.rightLeg); ModelPart[] alto = {m.head, m.body, m.leftArm, m.rightArm, m.hat, m.jacket, m.leftSleeve, m.rightSleeve}, bajo = {m.leftLeg, m.rightLeg, m.leftPants, m.rightPants}; var tela = RenderType.entityTranslucent(p.getSkinTextureLocation());
        for (ModelPart x : alto) x.visible = false; m.leftLeg.visible = m.rightLeg.visible = !cp; m.leftPants.visible = m.rightPants.visible = !cp; m.renderToBuffer(s, buf.getBuffer(tela), luz, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1); if (zo[2] || zo[3] || CAMBIA.containsKey("patas")) { float lw = w.llega; if (cambio(s, "patas", m.rightLeg, w, luz, edad, anda, pa)) { parte(s, m.rightLeg, "pierna_d", luz, w, 1); parte(s, m.leftLeg, "pierna_i", luz, w, 1); } w.llega = lw; }
        for (ModelPart x : alto) x.visible = !cb || w.hueco.w > 0 && x == m.body; for (ModelPart x : bajo) x.visible = false; m.jacket.visible = m.leftSleeve.visible = m.rightSleeve.visible = !cb; m.head.visible = m.hat.visible = !cc;
        if (Math.abs(dobla) > .001F) { s.translate(0, .75F, 0); s.mulPose(Axis.XP.rotation(dobla)); s.translate(0, -.75F, 0); }
        m.renderToBuffer(s, buf.getBuffer(tela), luz, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1); { Vector4f h = new Vector4f(w.hueco); if (zo[1]) parte(s, m.body, "torso", luz, w, 1); w.hueco.w = 0; float lw = w.llega; if (cambio(s, "brazo_d", m.rightArm, w, luz, edad, anda, pa) && zo[1]) parte(s, m.rightArm, "brazo_d", luz, w, 1); w.llega = lw; if (cambio(s, "brazo_i", m.leftArm, w, luz, edad, anda, pa) && zo[1]) parte(s, m.leftArm, "brazo_i", luz, w, 1); w.llega = lw; if (zo[0]) parte(s, m.head, "cabeza", luz, w, 1); if (llego("espalda", pa) >= 0) { w.llega = Math.min(lw, llego("espalda", pa) / 26 * 1.9F); Quimera.suelta(s, (String) CAMBIA.get("espalda")[0], "espalda", null, w, luz, edad, anda); w.llega = lw; } w.hueco.set(h); }
        if (t > 30 && w.llega > .05F) corazon(s, luz, w, abre, crece, k);
        if (que.equals("espada")) { NubeViva.Aire z = aire(edad, pa); z.repta = .5F; z.a = z.b = ROJO; z.llega = 1.75F * Mth.clamp(k / 13, 0, 1) * Mth.clamp(1 - (k - 72) / 10, 0, 1); z.fuerza = 1.1F; if (z.llega > .01F) parte(s, m.rightArm, "espada", luz, z, 1); }
        com.codecinis.client.armadura.Placas.pinta(s, m, p.getInventory().armor.toArray(new net.minecraft.world.item.ItemStack[4]), buf, luz, 44, edad, t > 60 ? 1 : Mth.clamp((t + pa) / 40, .35F, 1), !CAMBIA.containsKey("patas"));
        if (brazos && brota > .01F) brazos(s, p, w, luz, k, brota, pa);
        if (que.equals("corazon")) paginas(s, w, k);
        Nube.vuelca(buf); s.popPose();
    }
    private static void parte(PoseStack s, ModelPart m, String g, int luz, NubeViva.Aire w, float lado) { if (w.llega <= 0) return; PoseStack q = new PoseStack(); if (m != null) m.translateAndRotate(q); NubeViva.pinta(s, q, g, luz, w, lado); }
    private static void alto(PoseStack s, PlayerModel<?> m, int luz, NubeViva.Aire w) { parte(s, m.body, "torso", luz, w, 1); Vector4f h = new Vector4f(w.hueco); w.hueco.w = 0; parte(s, m.rightArm, "brazo_d", luz, w, 1); parte(s, m.leftArm, "brazo_i", luz, w, 1); parte(s, m.head, "cabeza", luz, w, 1); w.hueco.set(h); }
    private static void corazon(PoseStack s, int luz, NubeViva.Aire w, float abre, float crece, float k) {
        NubeViva.Aire z = new NubeViva.Aire(); z.edad = w.edad; z.a = w.a; z.b = w.b; z.frente = w.frente > .02F ? 9 : -1; z.repta = 0; z.fuerza = (1.0F + .35F * Mth.sin(w.edad * .20F)) * (1 - .72F * (crece - 1)); float lat = 1 + .045F * (float) java.lang.Math.pow(.5 + .5 * Math.sin(w.edad * .20F), 4);
        s.pushPose(); if (donde == null) s.translate(0, 4 / 16F, (-3.35F - 1.0F * (crece - 1)) / 16F); else { s.translate(donde.x / 16, donde.y / 16, donde.z / 16); s.scale(crece, crece, crece); crece = 1; } NubeViva.pinta(s, null, "garras", luz, z, .5F); s.scale(crece * lat, crece * lat, crece * lat);
        s.pushPose(); s.mulPose(Axis.YP.rotation(abre)); NubeViva.pinta(s, null, "hoja_a", luz, z, .5F); s.popPose(); s.pushPose(); s.mulPose(Axis.YP.rotation(-abre)); NubeViva.pinta(s, null, "hoja_b", luz, z, .5F); s.popPose(); s.popPose();
    }
    private static Vector3f donde;
    static void corazonEn(PoseStack s, float x, float y, float z, int luz, NubeViva.Aire w, float lado) { if (Quimera.armado >= 0 || w.holo || w.llega < .1F) return; donde = new Vector3f(x, y, z); corazon(s, luz, w, .62F, lado, 0); donde = null; }

    // ------------------------------------------------------------------ el traje que pelea solo, y todo lo que se arma

    private static final class Doble { Vec3 p, p0, va; float giro, anda, anda0; int t, tg = 999, tf = 999; Quimera.Receta forma, antes; }
    private static Quimera.Receta presta; private static int tp; private static Doble doble; private static final List<Object[]> DESFILE = new ArrayList<>(); private static int ta = -1, tt = -1; private static Quimera.Receta marco;
    static void mandaMas(String[] p) {
        switch (p[1]) {
            case "sale" -> { doble = new Doble(); doble.p = doble.p0 = new Vec3(f(p[2]), f(p[3]), f(p[4])); doble.giro = f(p[5]); }
            case "va" -> doble.va = new Vec3(f(p[2]), f(p[3]), f(p[4]));
            case "golpe" -> doble.tg = 0;
            case "forma" -> { doble.antes = doble.forma; doble.forma = p[2].equals("traje") ? null : Quimera.Receta.de(p[2]); doble.tf = 0; }
            case "fuera" -> doble = null;
            case "desfile" -> DESFILE.add(new Object[] {new Vec3(f(p[2]), f(p[3]), f(p[4])), f(p[5]), f(p[6]), Integer.parseInt(p[7], 16), Quimera.Receta.de(p[8]), Minecraft.getInstance().player.tickCount});
            case "limpia" -> DESFILE.clear();
            case "parte" -> { if (p[2].equals("no")) CAMBIA.clear(); else CAMBIA.put(p[2], new Object[] {p[3], Minecraft.getInstance().player.tickCount}); }
            case "presta" -> { presta = p[2].equals("no") ? null : Quimera.Receta.de(p[2]); tp = 0; }
            case "marco" -> { if (p[2].equals("no")) ta = -1; else { ta = 0; marco = Quimera.Receta.de(p[2]); } }
            case "taller" -> tt = p[2].equals("1") ? 0 : -1;
        }
    }
    /** Partes del cuerpo que ahora son de una criatura. */
    private static final Map<String, Object[]> CAMBIA = new LinkedHashMap<>();
    private static float llego(String rol, float pa) { Object[] c = CAMBIA.get(rol); return c == null ? -1 : Minecraft.getInstance().player.tickCount - (int) c[1] + pa; }
    /** La parte vieja vuelve al corazon y la nueva sale. Devuelve si hay que dibujar la vieja. */
    private static boolean cambio(PoseStack s, String rol, ModelPart en, NubeViva.Aire w, int luz, float edad, float anda, float pa) { float k = llego(rol, pa), antes = w.llega; if (k < 0) return true; if (k < 12) { w.llega = 1.9F * (1 - k / 12); return true; } w.llega = Math.min(antes, (k - 12) / 26 * 1.9F); Quimera.suelta(s, (String) CAMBIA.get(rol)[0], rol, en, w, luz, edad, anda); w.llega = antes; return false; }
    private static void pasaMas() { tp++; if (ta >= 0) ta++; if (tt >= 0) tt++; if (doble != null) { Doble d = doble; d.t++; d.tg++; d.tf++; d.p0 = d.p; d.anda0 = d.anda; if (d.va != null) { Vec3 m = d.va.subtract(d.p); double l = m.length(); if (l < .16) d.va = null; else { d.giro = (float) (Mth.atan2(m.z, m.x) * 180 / Math.PI) - 90; d.p = d.p.add(m.scale(.155 / l)); d.anda += .75F; } } } }

    private static void doble(PoseStack s, Vec3 o, float edad, float pa) {
        Doble d = doble; Vec3 v = d.p0.lerp(d.p, pa); int luz = luzDe(v); float k = d.t + pa, anda = Mth.lerp(pa, d.anda0, d.anda), g = d.tg + pa; NubeViva.Aire w = aire(edad, pa); w.llega = k > 90 ? 9 : Math.max(0, (k - 20) / 46F * 1.85F); base(s, v, o, d.giro); float f = d.tf + pa; boolean cambia = f < 60;
        // De una forma a otra: la vieja vuelve al corazon y la nueva sale de el.
        if (cambia && f < 16) w.llega = 1.9F * (1 - f / 16); else if (cambia) w.llega = (f - 16) / 34 * 1.9F; Quimera.Receta r = cambia && f < 16 ? d.antes : d.forma;
        if (r != null) { s.translate(0, -1.501F, 0); Quimera.dibuja(s, r, w, luz, edad, anda, pesa(g, 3, 6, 8), 1); } else { s.scale(.9375F, .9375F, .9375F); s.translate(0, -1.501F, 0); quieto(modelo, edad); PlayerModel<?> m = modelo; m.head.xRot = 0; float c = Mth.cos(anda * .6662F), mu = d.va != null ? 1 : 0; m.rightLeg.xRot = c * .9F * mu; m.leftLeg.xRot = -c * .9F * mu; m.rightArm.xRot = -c * .7F * mu; m.leftArm.xRot = c * .7F * mu;
            float x = pesa(g, 4, 40, 10), a = Mth.clamp((g - 12) / 5, 0, 1), b2 = Mth.clamp((g - 27) / 5, 0, 1); if (g < 60) { g(m.rightArm, x, Mth.lerp(b2, Mth.lerp(a, -2.3F, -.6F), -1.45F), Mth.lerp(b2, Mth.lerp(a, .5F, -.8F), .7F), .1F); g(m.leftLeg, x, -.4F, 0, 0); g(m.rightLeg, x, .5F, 0, 0); }
            parte(s, m.rightLeg, "pierna_d", luz, w, 1); parte(s, m.leftLeg, "pierna_i", luz, w, 1); parte(s, m.body, "torso", luz, w, 1); parte(s, m.rightArm, "brazo_d", luz, w, 1); parte(s, m.leftArm, "brazo_i", luz, w, 1); parte(s, m.head, "cabeza", luz, w, 1); if (w.llega > .05F) corazon(s, luz, w, .62F, 1, 0);
            if (g < 60) { NubeViva.Aire z = aire(edad, pa); z.repta = .5F; z.a = z.b = ROJO; z.llega = 1.75F * Mth.clamp(g / 9, 0, 1) * Mth.clamp(1 - (g - 46) / 10, 0, 1); if (z.llega > .01F) parte(s, m.rightArm, "espada", luz, z, 1); } }
        s.popPose();
        if (k < 40) { var p = Minecraft.getInstance().player; double y = Math.toRadians(p.yBodyRot); Vec3 A = p.getPosition(pa).add(-Math.sin(y) * .28, 1.2, Math.cos(y) * .28), B = v.add(0, 1.3, 0); float en = Mth.clamp(k / 12, 0, 1), sa = Mth.clamp((k - 24) / 14, 0, 1); s.pushPose(); s.translate(-o.x, -o.y, -o.z); for (int i = 0; i < 4; i++) cable(s.last().pose(), vv(A), vv(A.lerp(B, .5).add(.3 * Mth.sin(i * 2.1F), .35 * Mth.cos(i * 1.7F), 0)), vv(B), .050F - .006F * i, .034F, 300, edad * 2.2F, en, sa, b, luz); s.popPose(); }
    }
    private static final String[] T0 = {"horno", "cobre", "marea", "vaina", "geoda", "yunque"}, C0 = {"creeper", "cabra", "arana", "enjambre", "velo", "devastador", "rastro"}, B0 = {"enderman", "yunque", "golem", "geoda", "cobre", "torre"}, P0 = {"arana", "horno", "vaina", "enderman", "yunque", "velo"}, E0 = {"-", "fantasma", "enjambre", "rastro", "-", "fantasma"};
    /** El taller gira las partes y las va fijando de a una. */
    static Quimera.Receta gira(int t) { int c = Math.min(t, 118) / 4; return new Quimera.Receta(t < 24 ? T0[c % 6] : "geoda", t < 48 ? C0[c % 7] : "cabra", t < 72 ? B0[c % 6] : "golem", t < 72 ? B0[(c + 2) % 6] : "enderman", t < 96 ? P0[c % 6] : "arana", t < 114 ? E0[c % 6] : "fantasma"); }
    private static void todoLoDemas(PoseStack s, Vec3 o, float edad, float pa) {
        if (doble != null) doble(s, o, edad, pa);
        if (presta != null) for (Entity x : Minecraft.getInstance().level.entitiesForRendering()) if (x.getType() == EntityType.IRON_GOLEM) { Vec3 v = x.getPosition(pa); base(s, v, o, ((LivingEntity) x).yBodyRot); s.scale(1.22F, 1.22F, 1.22F); s.translate(0, -1.501F, 0); NubeViva.Aire w = aire(edad, pa); w.llega = Math.max(0, (tp + pa) / 40 * 1.9F); Quimera.dibuja(s, presta, w, luzDe(v), edad, 0, 0, 1); s.popPose(); }
        for (Object[] x : DESFILE) { Vec3 v = (Vec3) x[0]; NubeViva.Aire w = new NubeViva.Aire(); w.edad = edad + (float) v.x * 9; w.a = w.b = (int) x[3]; w.llega = Math.max(0, (Minecraft.getInstance().player.tickCount - (int) x[5] + pa) / 34 * 1.9F); base(s, v, o, (float) x[1]); float e = (float) x[2]; s.scale(e, e, e); s.translate(0, -1.501F, 0); Quimera.dibuja(s, (Quimera.Receta) x[4], w, luzDe(v), w.edad, 0, 0, 1); s.popPose(); }
        if (ta >= 0) { var p = Minecraft.getInstance().player; float k = ta + pa; Vec3 v = p.getPosition(pa); base(s, v, o, p.yBodyRot); s.scale(2.1F, 2.1F, 2.1F); s.translate(0, -1.501F, 0); NubeViva.Aire w = aire(edad, pa); Quimera.armado = k < 110 ? k : -1; Quimera.dibuja(s, marco, w, luzDe(v), edad, 0, pesa(k - 118, 5, 9, 12), 1); Quimera.armado = -1; s.popPose(); }
    }

    /** Del libro abierto salen renglones de granos que suben y se vuelven hebra. */
    private static void paginas(PoseStack s, NubeViva.Aire w, float k) {
        var P = s.last().pose(); Vector3f v = new Vector3f(); float x = pesa(k - 8, 8, 52, 8); if (x <= 0) return;
        for (int i = 0; i < 150; i++) { float r = (i * .618034F) % 1, z = (i * .7548777F) % 1, u = (r + k * .018F) % 1; int ren = i % 5; float an = (ren - 2) * .42F, sube = u * .62F; v.set(Mth.sin(an) * sube * 1.2F + .02F * Mth.sin(u * 20 + i), .25F - sube * (1 - .35F * Math.abs(ren - 2) / 2F) + .10F, -.30F - .30F * Mth.sin(u * Mth.PI)); P.transformPosition(v); float ta = .0085F * x * Mth.sin(u * Mth.PI) * (.6F + z); int c = 0xFF000000 | w.b; Nube.solido(v.x, v.y, v.z, ta, c, LightTexture.FULL_BRIGHT); if (i % 2 == 0) Nube.luz(v.x, v.y, v.z + .003F, ta * 2.2F, 0x30000000 | w.b & 0xFFFFFF); }
    }

    /** Un cable vivo entre tres puntos, en el espacio de la pila. */
    static void cable(Matrix4f P, Vector3f A, Vector3f M, Vector3f B, float r0, float r1, int n, float edad, float hasta, float desde, int acc, int luz) {
        Vector3f v = new Vector3f(), T = new Vector3f(), X = new Vector3f(), Y = new Vector3f();
        for (int i = 0; i < n; i++) {
            float z = (i * .618034F) % 1, h = (i * .7548777F) % 1, u = (z + edad * .012F) % 1; if (u > hasta || u < desde) continue; float o = 1 - u, g = h * Mth.TWO_PI, fib = .5F + .5F * Mth.sin(g * 2 + u * 7 - edad * .05F), gr = Mth.lerp(u, r0, r1) * (.70F + .30F * fib + .34F * Mth.sin(u * 11 - edad * .22F) * Mth.sin(u * 3.1416F) + .22F * (((i * .3819F) % 1) - .5F));
            v.set(A).mul(o * o).fma(2 * u * o, M).fma(u * u, B); T.set(M).sub(A).mul(2 * o).fma(2 * u, new Vector3f(B).sub(M)).normalize(); X.set(T).cross(.21F, .05F, .97F).normalize(); Y.set(T).cross(X); v.fma(Mth.cos(g) * gr, X).fma(Mth.sin(g) * gr, Y); P.transformPosition(v);
            float punta = Math.max(Mth.clamp(1 - (hasta - u) / .10F, 0, 1) * (hasta < 1 ? 1 : 0), 0); boolean ve = Mth.sin(g * 1.0F + u * 6) > .955F; int c = Nube.mezcla(0xFF000000 | NG[(int) (fib * 7)], 0xFF000000 | acc, Math.max(punta, ve ? .9F : 0)); float ta = .031F; Nube.solido(v.x, v.y, v.z, ta, c, punta > .3F || ve ? LightTexture.FULL_BRIGHT : luz); if ((punta > .3F || ve) && i % 2 == 0) Nube.luz(v.x, v.y, v.z + .004F, ta * 2.4F, 0x48000000 | acc & 0xFFFFFF);
        }
    }
    private static final int[] NG = {0x2E3036, 0x3C3F47, 0x4C4F59, 0x5E626E, 0x737784, 0x8A8F9D, 0xA5AAB8, 0xC4C8D4};

    private static final float[][] CODO = {{-.62F, -.42F, .62F}, {.62F, -.42F, .62F}, {-.82F, .12F, .52F}, {.82F, .12F, .52F}}, MANO = {{-.62F, -.62F, -.42F}, {.62F, -.62F, -.42F}, {-.95F, .18F, -.50F}, {.95F, .18F, -.50F}};
    private static final Vec3[] BOCA = new Vec3[4];
    private static void brazos(PoseStack s, AbstractClientPlayer p, NubeViva.Aire w, int luz, float k, float x, float pa) {
        var P = s.last().pose(); Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        for (int i = 0; i < 4; i++) {
            float o = .05F * Mth.sin(w.edad * .13F + i * 1.9F), pat = 0; for (int d = 0; d < 3; d++) { float z = k - (26 + i * 5 + d * 20); if (z >= 0 && z < 7) pat = 1 - z / 7; }
            Vector3f A = new Vector3f((i % 2 == 0 ? -1 : 1) * .14F, i < 2 ? .14F : .42F, .16F), M = new Vector3f(CODO[i]).add(o, o * .7F, 0).mul(1.35F), B = new Vector3f(MANO[i]).add(-o, o, .16F * pat); cable(P, A, M, B, .060F, .034F, 340, w.edad, x, 0, w.b, luz);
            if (x > .9F) { Vector3f v = new Vector3f(); for (int j = 0; j < 110; j++) { float a = j * 2.399F, h = j / 110F, gr = .045F + .075F * h; v.set(B.x + Mth.cos(a) * gr, B.y + Mth.sin(a) * gr, B.z - .15F * h + .02F * Mth.sin(a * 3)); P.transformPosition(v); Nube.solido(v.x, v.y, v.z, .021F, 0xFF000000 | NG[(int) (h * 7)], luz); } for (int j = 0; j < 36; j++) { float a = j * 2.399F, r = .075F * Mth.sqrt(j / 36F); v.set(B.x + Mth.cos(a) * r, B.y + Mth.sin(a) * r, B.z - .10F); P.transformPosition(v); Nube.solido(v.x, v.y, v.z, .020F, 0xFFFF9096, LightTexture.FULL_BRIGHT); if (j % 4 == 0) Nube.luz(v.x, v.y, v.z + .01F, .075F * (1 + 2.4F * pat), 0x70000000 | ROJO); } }
            Vector3f f = P.transformPosition(new Vector3f(B.x, B.y, B.z - .14F)); new Matrix4f(VIS).invert().transformDirection(f); BOCA[i] = cam.add(new Vec3(f.x, f.y, f.z));
        }
    }

    // ------------------------------------------------------------------ en el mundo

    @SubscribeEvent
    public static void alMundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES && e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return; Minecraft mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return; float pa = e.getPartialTick(), edad = mc.player.tickCount + pa; Vec3 o = e.getCamera().getPosition(); PoseStack s = e.getPoseStack(); var buf = mc.renderBuffers().bufferSource();
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) { if (Fierros.hay()) { Fierros.mundo(s, o, pa, LightTexture.FULL_BRIGHT); Nube.vuelca(buf); } if (percha == null && pila == null && doble == null && ta < 0 && presta == null && DESFILE.isEmpty()) return; buf.endBatch(); todoLoDemas(s, o, edad, pa); if (percha != null) percha(s, o, edad, pa); if (pila != null) pila(s, o, edad, pa, e.getCamera()); Nube.vuelca(buf); return; }
        gestos(e, mc.player);
    }
    /** Los disparos y la jaula de un jugador. */
    static void gestos(RenderLevelStageEvent e, AbstractClientPlayer j) {
        Minecraft mc = Minecraft.getInstance(); float pa = e.getPartialTick(); Vec3 o = e.getCamera().getPosition(); PoseStack s = e.getPoseStack(); var buf = mc.renderBuffers().bufferSource();
        float k = q + pa; boolean yo = j == mc.player && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == mc.player; s.pushPose(); s.translate(-o.x, -o.y, -o.z); VertexConsumer c = buf.getBuffer(RenderType.lightning());
        if (que.equals("brazos") && !presas.isEmpty()) for (int i = 0; i < 4; i++) for (int d = 0; d < 3; d++) { float z = k - (26 + i * 5 + d * 20); if (z < 0 || z >= 6 || BOCA[i] == null) continue; Entity x = presas.get(Math.min(presas.size() - 1, i % 2 == 0 ? presas.size() - 1 - i / 2 : i / 2)); Vec3 A = yo ? com.codecinis.client.ingeniero.VistaTraje.mano(j, pa, i % 2 == 0 ? 1.4F : -1.4F) : BOCA[i], B = x.getPosition(pa).add((i - 1.5) * .08, 1.15 + (i % 3) * .16, 0); float v = 1 - z / 6; com.codecinis.client.ingeniero.VistaTraje.tubo(c, s, A, B, o, .055F * v, 255, 225, 220, (int) (255 * v)); com.codecinis.client.ingeniero.VistaTraje.tubo(c, s, A, B, o, .16F * v, 232, 50, 60, (int) (150 * v)); }
        s.popPose(); buf.endBatch(RenderType.lightning());
        if (que.equals("jaula") && !presas.isEmpty() && k < 86) { jaula(s, o, presas.get(0), j, k, pa); Nube.vuelca(buf); }
    }

    private static void base(PoseStack s, Vec3 v, Vec3 o, float g) { s.pushPose(); s.translate(v.x - o.x, v.y - o.y, v.z - o.z); s.mulPose(Axis.YP.rotationDegrees(180 - g)); s.scale(-1, -1, 1); }
    private static int luzDe(Vec3 v) { return LevelRenderer.getLightColor(Minecraft.getInstance().level, net.minecraft.core.BlockPos.containing(v.x, v.y + 1, v.z)); }

    private static void quieto(PlayerModel<?> m, float edad) { for (ModelPart x : new ModelPart[] {m.head, m.body, m.leftArm, m.rightArm, m.leftLeg, m.rightLeg}) x.resetPose(); float o = Mth.sin(edad * .06F) * .02F; m.leftArm.zRot = -.20F - o; m.rightArm.zRot = .20F + o; m.leftLeg.zRot = -.05F; m.rightLeg.zRot = .05F; m.head.xRot = .20F + o; }
    private static void percha(PoseStack s, Vec3 o, float edad, float pa) {
        int luz = luzDe(percha); base(s, percha, o, giro); NubeViva.Aire w = aire(edad, pa); w.repta = 0; w.fuerza = .7F; NubeViva.pinta(s, null, "percha", luz, w, 1);
        float k = t + pa; boolean va = puesta && t < 200; if (!puesta || k < 34) {
            NubeViva.Aire z = aire(edad, pa); z.llega = va ? 1.9F - k / 28F * 1.95F : 9; s.scale(.9375F, .9375F, .9375F); s.translate(0, -1.501F - .11F, 0); quieto(modelo, edad); if (z.llega > 0) { parte(s, modelo.rightLeg, "pierna_d", luz, z, 1); parte(s, modelo.leftLeg, "pierna_i", luz, z, 1); parte(s, modelo.body, "torso", luz, z, 1); parte(s, modelo.rightArm, "brazo_d", luz, z, 1); parte(s, modelo.leftArm, "brazo_i", luz, z, 1); parte(s, modelo.head, "cabeza", luz, z, 1); } if (k < 24 || !va) corazon(s, luz, z, .62F, 1, 0);
        }
        s.popPose();
        if (va && k < 44) { // El traje cruza: tres corrientes que salen del pecho guardado y entran al pecho del jugador.
            var p = Minecraft.getInstance().player; double g = Math.toRadians(giro), y = Math.toRadians(p.yBodyRot); Vec3 A = percha.add(-Math.sin(g) * .25, 1.38, Math.cos(g) * .25), B = p.getPosition(pa).add(-Math.sin(y) * .26, 1.20, Math.cos(y) * .26); s.pushPose(); s.translate(-o.x, -o.y, -o.z); var P = s.last().pose(); Vec3 fr = new Vec3(-Math.sin(g), 0, Math.cos(g));
            float en = Mth.clamp((k - 3) / 12, 0, 1), sa = Mth.clamp((k - 27) / 14, 0, 1); for (int i = 0; i < 4; i++) { Vec3 M = A.lerp(B, .5).add(fr.scale(.42 + .16 * Mth.sin(i * 2.1F + edad * .1F))).add(0, -.28 + .20 * Mth.cos(i * 1.7F) + .06 * Mth.sin(edad * .3F + i), 0); cable(P, vv(A), vv(M), vv(B), .050F - .006F * i, .034F, 300, edad * 2.2F, en, sa, w.b, luz); } s.popPose();
        }
    }
    private static Vector3f vv(Vec3 v) { return new Vector3f((float) v.x, (float) v.y, (float) v.z); }

    private static final int[] METAL = {0xD8DCE6, 0xFFC850, 0x46C8A0};
    private static void pila(PoseStack s, Vec3 o, float edad, float pa, Camera cam) {
        int luz = luzDe(pila); base(s, pila, o, 0); NubeViva.Aire w = aire(edad, pa); w.repta = 0; w.fuerza = .8F; NubeViva.pinta(s, null, "pila", luz, w, 1); w.repta = 1.6F; NubeViva.pinta(s, null, "azogue", luz, w, 1);
        float k = tm + pa; if (k < 70) { var P = s.last().pose(); for (int i = 0; i < 3; i++) { float a = i * Mth.TWO_PI / 3 + .5F, en = Mth.clamp((k - i * 7) / 9, 0, 1), sa = Mth.clamp((k - 46 - i * 3) / 9, 0, 1); if (en <= 0) continue; Vector3f A = new Vector3f(Mth.cos(a) * .62F, -1.75F, Mth.sin(a) * .62F), B = new Vector3f(Mth.cos(a) * .12F, -.90F, Mth.sin(a) * .12F), M = new Vector3f(Mth.cos(a + .5F) * .36F, -1.95F, Mth.sin(a + .5F) * .36F); Vector3f v = new Vector3f(); for (int j = 0; j < 260; j++) { float u = ((j * .618034F) % 1 + edad * .03F) % 1, h = (j * .7548777F) % 1; if (u > en || u < sa) continue; float r = 1 - u, g = h * 6.283F + u * 9; v.set(A).mul(r * r).fma(2 * u * r, M).fma(u * u, B).add(Mth.cos(g) * .035F, 0, Mth.sin(g) * .035F); P.transformPosition(v); int c = Nube.mezcla(0xFF000000 | METAL[i], 0xFFE8ECF4, .55F * h); Nube.solido(v.x, v.y, v.z, .016F + .010F * h, c, LightTexture.FULL_BRIGHT); if (j % 3 == 0) Nube.luz(v.x, v.y, v.z + .003F, .05F, 0x38000000 | METAL[i] & 0xFFFFFF); } } }
        if (tt >= 0) { s.pushPose(); s.translate(0, -.98F, 0); s.mulPose(Axis.YP.rotation(edad * .035F)); s.scale(.42F, .42F, .42F); s.translate(0, -1.5F, 0); NubeViva.Aire z = aire(edad, pa); z.repta = 0; z.fuerza = 1.2F; Quimera.dibuja(s, gira(tt), z, LightTexture.FULL_BRIGHT, edad, 0, 0, 1); s.popPose(); }
        if (holo) { s.pushPose(); s.translate(0, -.98F, 0); s.mulPose(Axis.YP.rotation(edad * .03F)); s.scale(.36F, .36F, .36F); s.translate(0, -1.45F, 0); quieto(modelo, 0); modelo.head.xRot = 0; NubeViva.Aire z = aire(edad, pa); z.holo = true; z.repta = 0; for (var x : Map.of("torso", modelo.body, "cabeza", modelo.head, "brazo_d", modelo.rightArm, "brazo_i", modelo.leftArm, "pierna_d", modelo.rightLeg, "pierna_i", modelo.leftLeg).entrySet()) parte(s, x.getValue(), x.getKey(), luz, z, 1); s.popPose(); }
        s.popPose();
        if (letrero.length > 0) { // La orden, escrita con granos que salen del azogue.
            s.pushPose(); s.translate(pila.x - o.x, pila.y - o.y, pila.z - o.z); s.mulPose(cam.rotation()); s.scale(-1, -1, 1); var P = s.last().pose(); Vector3f v = new Vector3f(), f = new Vector3f(); int i = 0; float kk = tl + pa;
            for (int l = 0; l < letrero.length; l++) { List<float[]> pt = letras(letrero[l]); float an = ancho(letrero[l]) / 2F; for (float[] d : pt) { float h = (i * .618034F) % 1, u = Mth.clamp((kk - 6 - l * 14 - h * 14) / 14, 0, 1); i++; if (u <= 0) continue; u = u * u * (3 - 2 * u); float X = -an * .032F + d[0] * .032F, Y = -2.35F + l * .33F + d[1] * .032F; f.set(.1F * Mth.sin(i * 2.4F), -.92F, 0); v.set(f).lerp(new Vector3f(X, Y, -.15F), u).add(Mth.sin(u * 3.1416F) * .16F * Mth.sin(i), Mth.sin(u * 3.1416F) * -.14F + .0025F * Mth.sin(edad * .2F + i), 0); P.transformPosition(v); int c = l == 0 ? 0xFFF0ECE4 : 0xFF000000 | b; Nube.solido(v.x, v.y, v.z, .0092F, c, LightTexture.FULL_BRIGHT); } }
            s.popPose();
        }
    }

    /** La jaula: los hilos salen de la mano, buscan al rival y se cierran como una red de seis lados. */
    private static void jaula(PoseStack s, Vec3 o, Entity x, AbstractClientPlayer p, float k, float pa) {
        if (com.codecinis.client.ingeniero.VistaTraje.celdas == null) com.codecinis.client.ingeniero.VistaTraje.arma(); Vec3 c = x.getPosition(pa).add(0, 1.0, 0), h = com.codecinis.client.ingeniero.VistaTraje.mano(p, pa, 1), n = h.subtract(c).normalize(); s.pushPose(); s.translate(-o.x, -o.y, -o.z); var P = s.last().pose(); int luz = luzDe(x.position()); float ap = Mth.clamp((k - 46) / 9, 0, 1); ap = ap * ap; float R = 1.42F - .42F * ap, sale = Mth.clamp((k - 74) / 12, 0, 1); Vector3f v = new Vector3f(); int i = 0;
        for (int z = 0; z < 5; z++) { Vec3 fin = c.add(n.scale(R)), m = h.lerp(fin, .5).add(Mth.cos(z * 1.26F) * .5, Mth.sin(z * 1.26F) * .45, 0); cable(P, vv(h), vv(m), vv(fin), .020F, .016F, 90, k * 3, Mth.clamp((k - 6) / 7, 0, 1), Mth.clamp((k - 30) / 14, 0, 1), CELESTE, luz); }
        for (int q = 0; q < com.codecinis.client.ingeniero.VistaTraje.celdas.length; q++) { Vec3[] e = com.codecinis.client.ingeniero.VistaTraje.celdas[q]; for (int j = 0; j < e.length; j++) { Vec3 a = e[j], z = e[(j + 1) % e.length]; if (a.x + a.y * 3.1 + a.z * 7.7 > z.x + z.y * 3.1 + z.z * 7.7) continue; for (int g = 0; g < 7; g++) { float u = (g + .5F) / 7, r = (i++ * .618034F) % 1; Vec3 w = a.lerp(z, u); float lejos = (float) (1 - w.dot(n)) / 2, en = (k - 12 - lejos * 20 - r * 4) / 5; if (en <= 0 || r < sale) continue; float nace = Mth.clamp(1.4F - en * .4F, 0, 1); double rr = R * (1 + .025 * Mth.sin(k * .3F + q)); v.set((float) (c.x + w.x * rr), (float) (c.y + w.y * rr * 1.08), (float) (c.z + w.z * rr)); P.transformPosition(v); boolean l = r < .34F || nace > .4F || ap > 0 && ap < 1; Nube.solido(v.x, v.y, v.z, .019F + .012F * r, l ? Nube.mezcla(0xFF78D2FF, 0xFFFFFFFF, nace * .6F) : 0xFF000000 | NG[2 + (int) (r * 5)], l ? LightTexture.FULL_BRIGHT : luz); if (l && g % 2 == 0) Nube.luz(v.x, v.y, v.z + .004F, .07F, 0x40000000 | CELESTE); } } }
        s.popPose();
    }

    // ------------------------------------------------------------------ letras de granos

    private static NativeImage hoja; private static final Map<Character, List<float[]>> LETRA = new HashMap<>(); private static final Map<Character, Integer> ANCHO = new HashMap<>();
    private static List<float[]> letra(char c) { return LETRA.computeIfAbsent(c, k -> { List<float[]> r = new ArrayList<>(); try { if (hoja == null) hoja = NativeImage.read(Minecraft.getInstance().getResourceManager().open(ResourceLocation.withDefaultNamespace("textures/font/ascii.png"))); } catch (java.io.IOException x) { return r; } int e = hoja.getWidth() / 128, an = 0; for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) if ((hoja.getPixelRGBA((k % 16 * 8 + x) * e, (k / 16 * 8 + y) * e) >>> 24) > 100) { r.add(new float[] {x, y}); an = Math.max(an, x + 1); } ANCHO.put(k, k == ' ' ? 4 : an + 1); return r; }); }
    private static int ancho(String s) { int n = 0; for (char c : s.toCharArray()) { letra(c); n += ANCHO.get(c); } return n; }
    private static List<float[]> letras(String s) { List<float[]> r = new ArrayList<>(); int x = 0; for (char c : s.toCharArray()) { for (float[] p : letra(c)) r.add(new float[] {x + p[0], p[1]}); x += ANCHO.get(c); } return r; }

    // ------------------------------------------------------------------ el visor

    @SubscribeEvent public static void tapa(RenderGuiOverlayEvent.Pre e) { if (visor && !e.getOverlay().id().getPath().equals("vignette")) e.setCanceled(true); }
    private static void punto(GuiGraphics g, float x, float y, float r, int c) { float e = (float) Minecraft.getInstance().getWindow().getGuiScale(); int n = Math.max(1, Math.round(r * 2 * e)), X = Math.round(x * e - n / 2F), Y = Math.round(y * e - n / 2F); g.pose().pushPose(); g.pose().scale(1 / e, 1 / e, 1); g.fill(X, Y, X + n, Y + n, c); g.pose().popPose(); }
    /** px: cuantos puntos de pantalla mide cada punto de la letra. */
    private static void texto(GuiGraphics g, String s, float x, float y, int px, int c, float k, float ox, float oy) { float z = (float) Minecraft.getInstance().getWindow().getGuiScale(), e = px / z; int i = 0; for (float[] d : letras(s)) { float h = (i * .618034F) % 1, u = Mth.clamp((k - h * 9) / 9, 0, 1); i++; if (u <= 0) continue; u = 1 - (1 - u) * (1 - u); float w = (float) Math.sin(u * Math.PI) * 9, X = Math.round(x * z) / z + (d[0] + .5F) * e, Y = Math.round(y * z) / z + (d[1] + .5F) * e; boolean tiembla = u >= 1 && Mth.sin(k * .11F + i * 7.3F) > .992F; punto(g, Mth.lerp(u, ox, X) + w * Mth.sin(i * 1.7F) + (tiembla ? e : 0), Mth.lerp(u, oy, Y) + w * Mth.cos(i * 2.3F), e / 2, c); } }
    @SubscribeEvent
    public static void visor(RenderGuiEvent.Post e) {
        if (!visor) return; Minecraft mc = Minecraft.getInstance(); GuiGraphics g = e.getGuiGraphics(); float pa = e.getPartialTick(), k = tv + pa, W = e.getWindow().getGuiScaledWidth(), H = e.getWindow().getGuiScaledHeight(); int acc = 0xFF000000 | b, bl = 0xFFF0ECE4; float cx = W / 2, cy = H / 2;
        // Vida y enjambre: un corazon de granos abajo a la izquierda. Cada grano es metal que te queda.
        float hx = 44, hy = H - 40; float vida = mc.player.getHealth() / mc.player.getMaxHealth(); for (int i = 0; i < 240; i++) { float r0 = Mth.sqrt(i / 240F), an = i * 2.399F + k * .006F * (1.6F - r0), r = 25 * r0 * (1 + .035F * Mth.sin(k * .2F - r0 * 6)), u = Mth.clamp((k - (i % 17) * .6F) / 12, 0, 1); boolean vivo = i / 240F < vida; float sx = Mth.lerp(u, cx, hx), sy = Mth.lerp(u, H + 20, hy); if (!vivo && i % 3 != 0) continue; int c = !vivo ? 0x60808490 : r0 < .36F ? bl : i % 5 == 0 ? acc : 0xE0000000 | NG[3 + i % 5]; punto(g, sx + Mth.cos(an) * r * u, sy + Mth.sin(an) * r * u, vivo ? 1.0F + .35F * ((i * .37F) % 1) : .6F, c); }
        texto(g, "" + (int) (vida * 100), hx + 32, hy - 11, 4, bl, k - 10, hx, hy); texto(g, "ENJAMBRE", hx + 32, hy + 4, 2, acc, k - 14, hx, hy);
        // Las ordenes: tres renglones. La que se cumple se enciende y suelta granos.
        String[][] or = {{"SI ME RODEAN", "ESPINAS"}, {"SI APUNTO", "JAULA"}, {"SI CAIGO", "RED"}}; for (int i = 0; i < 3; i++) { float y = 26 + i * 25, x = W - 100; boolean on = i == 1 && k > 78; float q = on ? .6F + .4F * Mth.sin(k * .4F) : 0; texto(g, or[i][0], x, y, 2, on ? bl : 0xFFC4C8D4, k - 16 - i * 5, hx, hy); texto(g, or[i][1], x, y + 7, 3, on ? 0xFF000000 | CELESTE : 0xFF000000 | b, k - 20 - i * 5, hx, hy); for (int j = 0; j < 22; j++) { float u = Mth.clamp((k - 14 - i * 5 - j * .3F) / 8, 0, 1); punto(g, x - 7 + (on ? 1.4F * Mth.sin(k * .5F + j) : 0), y + j * .85F * u, on ? 1 : .7F, on ? 0xFF000000 | CELESTE : acc); } }
        // La mira: granos que buscan al rival, lo rodean y leen lo que es.
        LivingEntity z = null; double me = 99; for (Entity x : mc.level.entitiesForRendering()) if (x.getType() == EntityType.ZOMBIE && x.distanceTo(mc.player) < Math.min(me, 14)) { z = (LivingEntity) x; me = x.distanceTo(mc.player); }
        float u = Mth.clamp((k - 34) / 12, 0, 1); u = u * u * (3 - 2 * u); float X = cx, Y = cy, A = 9, B = 9; if (z != null) { float[] s1 = pantalla(z.getPosition(pa).add(0, 2.15, 0), W, H), s0 = pantalla(z.getPosition(pa).add(0, -.05, 0), W, H); if (s1 != null && s0 != null) { float alto = Math.abs(s0[1] - s1[1]) / 2; X = Mth.lerp(u, cx, (s0[0] + s1[0]) / 2); Y = Mth.lerp(u, cy, (s0[1] + s1[1]) / 2); A = Mth.lerp(u, 9, alto * .62F); B = Mth.lerp(u, 9, alto * 1.08F); } }
        int mc0 = k > 78 ? 0xFF000000 | CELESTE : bl; for (int i = 0; i < 132; i++) { float an = i * Mth.TWO_PI / 132 + (1 - u) * k * .05F, l = Math.abs(Mth.sin(an * 3 + .3F)), n = Mth.clamp((k - 4 - (i % 11)) / 9, 0, 1); boolean falta = u > .5F && Math.abs(Mth.sin(an * 2)) < .30F; if (falta || n <= 0) continue; float sa = .8F * Mth.sin(k * .25F + i * 2.1F), hx6 = 1 - .10F * l; punto(g, X + Mth.cos(an) * (A * hx6 + sa) * n, Y + Mth.sin(an) * (B * hx6 + sa) * n, .9F + .4F * ((i * .618F) % 1), i % 4 == 0 ? acc : mc0); }
        if (k > 46 && z != null) { float tx = X + A + 14, ty = Y - B * .55F; for (int i = 0; i < 26; i++) { float v = Mth.clamp((k - 46 - i * .25F) / 5, 0, 1); punto(g, X + A * .93F + (tx - 4 - X - A * .93F) * i / 26F, Y - B * .35F + (ty + 4 - Y + B * .35F) * (i / 26F) * v, .7F, mc0); } texto(g, "ZOMBI", tx, ty, 4, bl, k - 48, X, Y); texto(g, "LENTO", tx, ty + 14, 2, acc, k - 54, X, Y); texto(g, "LE DUELE EL FUEGO", tx, ty + 22, 2, 0xFF000000 | ROJO, k - 60, X, Y); }
    }
    private static final Matrix4f PRO = new Matrix4f(), VIS = new Matrix4f(); private static Vec3 ojo = Vec3.ZERO;
    @SubscribeEvent public static void guarda(RenderLevelStageEvent e) { if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) { PRO.set(e.getProjectionMatrix()); VIS.set(e.getPoseStack().last().pose()); ojo = e.getCamera().getPosition(); } }
    private static float[] pantalla(Vec3 v, float W, float H) { Vector4f p = new Vector4f((float) (v.x - ojo.x), (float) (v.y - ojo.y), (float) (v.z - ojo.z), 1); VIS.transform(p); PRO.transform(p); return p.w <= .05F ? null : new float[] {(p.x / p.w + 1) / 2 * W, (1 - p.y / p.w) / 2 * H}; }

    /** En primera persona: la mano derecha cubierta. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void alDibujarMano(RenderHandEvent e) {
        if (!puesta) return; e.setCanceled(true); if (e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return; var p = Minecraft.getInstance().player; float pa = e.getPartialTick(), edad = p.tickCount + pa, k = q + pa, x = que.equals("jaula") ? pesa(k, 5, 60, 10) : 0; PoseStack s = e.getPoseStack(); NubeViva.Aire w = aire(edad, pa);
        for (int z = -1; z <= 1; z += 2) { float y = Mth.sin(edad * .09F) * .012F * z; s.pushPose(); s.translate(z * .60F - (z > 0 ? .22F * x : 0), -.58F + y + (z > 0 ? .20F * x : 0), -.72F - (z > 0 ? .22F * x : 0)); s.scale(-.8F, -.8F, .8F); s.mulPose(Axis.XP.rotation(-1.30F - (z > 0 ? .2F * x : 0))); s.mulPose(Axis.ZP.rotation(z * -.16F)); if (z > 0 && que.equals("espada")) { float g = pesa(k, 8, 60, 10), c1 = Mth.clamp((k - 22) / 4, 0, 1), c2 = Mth.clamp((k - 40) / 4, 0, 1); s.mulPose(Axis.ZP.rotation(g * Mth.lerp(c2, Mth.lerp(c1, .55F, -.75F), .45F))); s.mulPose(Axis.XP.rotation(g * Mth.lerp(c2, Mth.lerp(c1, .75F, -.10F), .15F))); } NubeViva.pinta(s, null, z > 0 ? "brazo_d" : "brazo_i", e.getPackedLight(), w, 1); if (z > 0 && que.equals("espada")) { NubeViva.Aire f = aire(edad, pa); f.repta = .5F; f.a = f.b = ROJO; f.llega = 1.75F * Mth.clamp(k / 13, 0, 1) * Mth.clamp(1 - (k - 72) / 10, 0, 1); f.fuerza = 1.1F; if (f.llega > .01F) NubeViva.pinta(s, null, "espada", e.getPackedLight(), f, 1); } s.popPose(); }
    }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { puesta = visor = holo = false; percha = pila = null; }

    // ------------------------------------------------------------------ prestar el estado: asi el mismo dibujo sirve para cualquier jugador

    private static float alcanza = 9; private static Object[] antes; private static Map<String, Object[]> antesC;
    static void presta(VistaAzogue.Est v) {
        antes = new Object[] {puesta, t, a, b, tc, q, que, presas, doble, ta, alcanza}; antesC = new LinkedHashMap<>(CAMBIA); CAMBIA.clear(); CAMBIA.putAll(v.cambia);
        // Con el traje afuera o casi sin metal, se le ve el cuerpo.
        puesta = v.puesta; t = v.t; a = v.a; b = v.b; tc = v.tc; q = v.q; que = v.que; presas = v.presas; doble = null; ta = -1; alcanza = v.cuerpo != null ? 1.9F * (1 - v.tcu / 12F) : v.tcu < 26 ? v.tcu / 26F * 1.9F : v.enjambre < 15 ? .62F : v.tope <= 100 - com.codecinis.metal.vivo.Enjambre.PRESTA && v.fuera ? .95F : 9;
    }
    @SuppressWarnings("unchecked") static void devuelve() { Object[] x = antes; puesta = (boolean) x[0]; t = (int) x[1]; a = (int) x[2]; b = (int) x[3]; tc = (int) x[4]; q = (int) x[5]; que = (String) x[6]; presas = (List<Entity>) x[7]; doble = (Doble) x[8]; ta = (int) x[9]; alcanza = (float) x[10]; CAMBIA.clear(); CAMBIA.putAll(antesC); }

    /** El jugador, hecho una criatura entera. */
    static void entera(RenderPlayerEvent.Pre e, VistaAzogue.Est v) {
        e.setCanceled(true); var p = (AbstractClientPlayer) e.getEntity(); float pa = e.getPartialTick(), edad = p.tickCount + pa, k = v.tcu + pa; var c = com.codecinis.metal.core.Especie.entera(v.cuerpo); if (c == null) return; NubeViva.Aire w = aire(edad, pa); w.llega = k > 50 ? 9 : (k - 12) / 30 * 1.9F; float g = que.equals("espada") ? Mth.sin(Mth.clamp((q + pa - 14) / 16 % 1, 0, 1) * Mth.PI) * (q < 50 ? 1 : 0) : 0; PoseStack s = e.getPoseStack();
        base(s, Vec3.ZERO, Vec3.ZERO, Mth.rotLerp(pa, p.yBodyRotO, p.yBodyRot)); s.translate(0, -1.501F, 0); Quimera.dibuja(s, new Quimera.Receta(c.torso(), c.cabeza(), c.bd(), c.bi(), c.patas(), c.espalda()), w, e.getPackedLight(), edad, p.walkAnimation.position(pa), g, 1); s.popPose(); Nube.vuelca(e.getMultiBufferSource());
    }
    static void criatura(PoseStack s, com.codecinis.metal.vivo.Doble d, float pa, int luz) {
        float edad = d.tickCount + pa, anda = d.walkAnimation.position(pa), mu = Math.min(1, d.walkAnimation.speed(pa)), g = d.getAttackAnim(pa); g = Mth.sin(g * Mth.PI); NubeViva.Aire w = new NubeViva.Aire(); w.edad = edad; w.a = w.b = d.color(); w.frente = 9; w.llega = edad > 40 ? 9 : edad / 34 * 1.9F; if (d.deathTime > 0) w.llega = Math.max(.05F, 1.9F * (1 - (d.deathTime + pa) / 18)); if (d.hurtTime > 0) { w.a = w.b = ROJO; }
        base(s, Vec3.ZERO, Vec3.ZERO, Mth.rotLerp(pa, d.yBodyRotO, d.yBodyRot)); var c = com.codecinis.metal.core.Cuerpo6.de(d.receta());
        if (c != null && c.existe()) { s.translate(0, -1.501F, 0); Quimera.dibuja(s, new Quimera.Receta(c.torso(), c.cabeza(), c.bd(), c.bi(), c.patas(), c.espalda()), w, luz, edad, anda, g, 1); }
        else { s.scale(.9375F, .9375F, .9375F); s.translate(0, -1.501F, 0); PlayerModel<?> m = modelo; quieto(m, edad); m.head.xRot = 0; float k = Mth.cos(anda * .6662F) * mu; m.rightLeg.xRot = k * .9F; m.leftLeg.xRot = -k * .9F; m.rightArm.xRot = -k * .7F - 1.6F * g; m.leftArm.xRot = k * .7F; parte(s, m.rightLeg, "pierna_d", luz, w, 1); parte(s, m.leftLeg, "pierna_i", luz, w, 1); alto(s, m, luz, w); if (w.llega > .05F) corazon(s, luz, w, .62F, 1, 0); if (d.isAggressive()) { NubeViva.Aire z = new NubeViva.Aire(); z.edad = edad; z.frente = 9; z.repta = .5F; z.a = z.b = ROJO; z.llega = 1.75F; parte(s, m.rightArm, "espada", luz, z, 1); } }
        s.popPose();
    }
    static void perchaEn(PoseStack s, float g, float edad, int luz, boolean lleno, int color) { base(s, Vec3.ZERO, Vec3.ZERO, g); NubeViva.Aire w = new NubeViva.Aire(); w.edad = edad; w.a = w.b = color; w.frente = 9; w.repta = 0; w.fuerza = .7F; NubeViva.pinta(s, null, "percha", luz, w, 1); if (lleno) { NubeViva.Aire z = new NubeViva.Aire(); z.edad = edad; z.a = z.b = color; z.frente = 9; z.llega = 9; s.scale(.9375F, .9375F, .9375F); s.translate(0, -1.501F - .11F, 0); quieto(modelo, edad); parte(s, modelo.rightLeg, "pierna_d", luz, z, 1); parte(s, modelo.leftLeg, "pierna_i", luz, z, 1); alto(s, modelo, luz, z); corazon(s, luz, z, .62F, 1, 0); } s.popPose(); }
    static void pilaEn(PoseStack s, float g, float edad, int luz) { base(s, Vec3.ZERO, Vec3.ZERO, g); NubeViva.Aire w = new NubeViva.Aire(); w.edad = edad; w.a = w.b = BLANCO; w.frente = 9; w.repta = 0; w.fuerza = .8F; NubeViva.pinta(s, null, "pila", luz, w, 1); w.repta = 1.6F; NubeViva.pinta(s, null, "azogue", luz, w, 1); s.popPose(); }

    /** El visor del juego: el enjambre abajo a la izquierda, las tres ordenes arriba a la derecha y la mira sobre el rival. No tapa la vida ni la barra. */
    static void visorReal(RenderGuiEvent.Post e, VistaAzogue.Est v) {
        Minecraft mc = Minecraft.getInstance(); GuiGraphics g = e.getGuiGraphics(); float pa = e.getPartialTick(), k = v.tv + pa, W = e.getWindow().getGuiScaledWidth(), H = e.getWindow().getGuiScaledHeight(); if (k < 40) return; k -= 40; int px = Math.max(1, (int) e.getWindow().getGuiScale()); g.fill(9, (int) H - 43, 43, (int) H - 9, 0x90101116); int acc = 0xFF000000 | v.b, bl = 0xFFF0ECE4; float hx = 26, hy = H - 26;
        // Diez por diez pixeles: cada uno es un punto de enjambre. Lo prestado al traje o a una parte se ve hueco.
        for (int i = 0; i < 100; i++) { int fx = i % 10, fy = 9 - i / 10; float u = Mth.clamp((k - (i % 17) * .5F) / 8, 0, 1); if (u <= 0) continue; boolean hay = i < v.enjambre, presto = i >= v.tope, vive = hay && Mth.sin(k * .13F + i * 2.4F) > .93F; punto(g, hx - 15 + fx * 3, hy - 15 + fy * 3 + (vive ? -1 : 0), 1, presto ? 0xFF000000 | CELESTE & 0x7F7F7F : !hay ? 0x50808490 : i % 5 == 0 ? acc : 0xFF000000 | NG[5 + i % 3]); }
        texto(g, "" + v.enjambre, hx + 21, hy - 4, px * 2, v.enjambre < 15 ? 0xFF000000 | ROJO : bl, k - 6, hx, hy);
        for (int i = 0, n = 0; i < 3; i++) { if (v.ordenes[i] == 0 || v.ordenes[i + 3] == 0) continue; float y = (mc.player.getActiveEffects().isEmpty() ? 8 : 60) + n++ * 24, x = W - 106; g.fill((int) x - 9, (int) y - 3, (int) W - 4, (int) y + 19, 0x90101116); boolean on = v.cumplida == i && v.tk < 30; texto(g, plano("codecinis.formas.azogue.si") + " " + plano("codecinis.formas.azogue.si." + com.codecinis.metal.core.Orden.id(com.codecinis.metal.core.Orden.Si.values()[v.ordenes[i]])), x, y, px, on ? bl : 0xFFC4C8D4, k - 8 - i * 4, W, y); texto(g, plano("codecinis.formas.azogue.haz." + com.codecinis.metal.core.Orden.id(com.codecinis.metal.core.Orden.Haz.values()[v.ordenes[i + 3]])), x, y + 10, px, on ? 0xFF000000 | CELESTE : acc, k - 12 - i * 4, W, y); for (int j = 0; j < 8; j++) punto(g, x - 6 + (on ? Mth.sin(k * .5F + j) > 0 ? 1 : 0 : 0), y + 1 + j * 2, 1, on ? 0xFF000000 | CELESTE : acc); }
        LivingEntity z = null; double me = .985; Vec3 mira = mc.player.getViewVector(pa), oj = mc.player.getEyePosition(pa); for (Entity x : mc.level.entitiesForRendering()) if (x instanceof LivingEntity l && x != mc.player && !(x instanceof com.codecinis.metal.vivo.Doble) && l.isAlive() && !l.isInvisible() && x.distanceTo(mc.player) < 14) { double d = x.getBoundingBox().getCenter().subtract(oj).normalize().dot(mira); if (d > me) { me = d; z = l; } }
        if (z != null) { float[] p1 = pantalla(z.getPosition(pa).add(0, z.getBbHeight() + .15, 0), W, H), p0 = pantalla(z.getPosition(pa), W, H); if (p1 != null && p0 != null) { float X = (p0[0] + p1[0]) / 2, Y = (p0[1] + p1[1]) / 2, B = Mth.clamp(Math.abs(p0[1] - p1[1]) / 2, 8, H * .4F), A = Math.max(8, B * .62F); int n = 0; for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) for (int j = 0; j < 5; j++) { punto(g, X + sx * (A - j * 2), Y + sy * B, 1, n % 3 == 0 ? acc : bl); punto(g, X + sx * A, Y + sy * (B - j * 2), 1, n++ % 3 == 0 ? acc : bl); } texto(g, limpio(z.getDisplayName().getString()), X + A + 5, Y - B, px, bl, 99, X, Y); int vi = Math.round(10 * z.getHealth() / z.getMaxHealth()); for (int j = 0; j < 10; j++) punto(g, X + A + 6 + j * 3, Y - B + 11, 1, j < vi ? 0xFF000000 | ROJO : 0x60808490); } }
    }
    private static String plano(String k) { return limpio(net.minecraft.client.resources.language.I18n.get(k)); }
    private static String limpio(String s) { String r = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT).replaceAll("[^\\x20-\\x7E]", ""); return r.length() > 24 ? r.substring(0, 24) : r; }
}
