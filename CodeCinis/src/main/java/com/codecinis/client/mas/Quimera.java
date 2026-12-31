package com.codecinis.client.mas;

import com.codecinis.client.cuerpos.Piezas;
import com.codecinis.core.partes.Partes;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;

/**
 * El taller: cualquier criatura leida se separa en torso, cabeza, brazos, patas y espalda, y cada parte calza con las demas. Usa
 * las cajas y el dibujo que cada criatura ya trae; solo cambian la costura y el color de la clase. Agregar otra es una linea.
 */
public final class Quimera {
    private record Pieza(ModelPart m, RenderType tipo, ModelPart luz, RenderType tipoLuz, float x, float y, float z) { }
    private static final class Lee { final Map<String, Pieza> eje = new LinkedHashMap<>(); String torso, cabeza, bd, bi; final List<String> patas = new ArrayList<>(), espalda = new ArrayList<>(); float escala = 1, cadera = 16, ancho = 4, alto = 12, frente = -2; boolean bajo; }
    private static final Map<String, Lee> LEIDAS = new HashMap<>();
    private static final String[] PROPIAS = {"cobre", "enjambre", "escriba", "geoda", "horno", "marea", "rastro", "rodador", "torre", "vaina", "velo", "yunque"};
    private static final RenderType BLANCO = RenderType.entityCutoutNoCull(Piezas.dibujo("blanco")), BLANCO_LUZ = RenderType.eyes(Piezas.dibujo("blanco"));
    private static ModelPart pixel;
    private Quimera() { }

    /** Se vuelve a leer cuando cambian los recursos. */
    public static void olvida() { LEIDAS.clear(); pixel = null; }

    private static void ordena(String n, Lee m, float ancho, float alto, float frente, boolean bajo) {
        for (String g : m.eje.keySet()) { if (g.equals("torso") || g.equals("cuerpo")) m.torso = g; else if (g.startsWith("cabeza")) m.cabeza = g; else if (g.equals("brazo_d")) m.bd = g; else if (g.equals("brazo_i")) m.bi = g; else if (g.startsWith("pierna") || g.startsWith("pata") || g.equals("falda")) m.patas.add(g); else if (g.startsWith("ala") || g.equals("cola")) m.espalda.add(g); }
        float h = 0; for (String g : m.patas) h += m.eje.get(g).y; if (!m.patas.isEmpty()) m.cadera = h / m.patas.size(); m.ancho = ancho; m.alto = alto; m.frente = frente; m.bajo = bajo; LEIDAS.put(n, m);
    }
    private static void prepara() {
        if (!LEIDAS.isEmpty()) return;
        MeshDefinition d = new MeshDefinition(); d.getRoot().addOrReplaceChild("p", CubeListBuilder.create().texOffs(0, 0).addBox(-.5F, -.5F, -.5F, 1, 1, 1), PartPose.ZERO); pixel = LayerDefinition.create(d, 8, 8).bakeRoot().getChild("p");
        for (String n : PROPIAS) {
            Lee m = new Lee(); Piezas p = Piezas.de(n); for (String g : p.grupos()) { if (g.contains(".")) continue; PartPose q = p.parte(g).getInitialPose(); ModelPart l = p.luzDe(g); m.eje.put(g, new Pieza(p.parte(g), p.tipo, l != null && l.visible ? l : null, p.luz, q.x, q.y, q.z)); }
            m.escala = n.equals("torre") ? .62F : n.equals("yunque") ? .80F : n.equals("escriba") ? 1.6F : 1; ordena(n, m, n.equals("torre") || n.equals("horno") || n.equals("yunque") ? 6 : 4.5F, 12, -3, n.equals("rastro") || n.equals("escriba"));
        }
        String[] dos = {"cabeza=head", "torso=body", "brazo_d=right_arm", "brazo_i=left_arm", "pierna_d=right_leg", "pierna_i=left_leg"}, cuatro = {"cabeza=head", "torso=body", "pata_d0=right_front_leg", "pata_i0=left_front_leg", "pata_d1=right_hind_leg", "pata_i1=left_hind_leg"};
        String[] ocho = {"cabeza=head", "torso=body0", "torso.9=body1", "pata_d0=right_front_leg", "pata_i0=left_front_leg", "pata_d1=right_middle_front_leg", "pata_i1=left_middle_front_leg", "pata_d2=right_middle_hind_leg", "pata_i2=left_middle_hind_leg", "pata_d3=right_hind_leg", "pata_i3=left_hind_leg"};
        lee("zombie", ModelLayers.ZOMBIE, "zombie/zombie", 1, 4, 12, false, dos); lee("husk", ModelLayers.HUSK, "zombie/husk", 1, 4, 12, false, dos); lee("drowned", ModelLayers.DROWNED, "zombie/drowned", 1, 4, 12, false, dos);
        lee("skeleton", ModelLayers.SKELETON, "skeleton/skeleton", 1, 4, 12, false, dos); lee("stray", ModelLayers.STRAY, "skeleton/stray", 1, 4, 12, false, dos); lee("wither_skeleton", ModelLayers.WITHER_SKELETON, "skeleton/wither_skeleton", 1.1F, 4, 12, false, dos);
        lee("spider", ModelLayers.SPIDER, "spider/spider", 1, 5, 8, true, ocho); lee("cave_spider", ModelLayers.CAVE_SPIDER, "spider/cave_spider", .8F, 5, 8, true, ocho); lee("creeper", ModelLayers.CREEPER, "creeper/creeper", 1, 4, 12, false, cuatro); lee("enderman", ModelLayers.ENDERMAN, "enderman/enderman", 1, 4, 12, false, dos);
        lee("slime", ModelLayers.SLIME, "slime/slime", 1.5F, 4, 8, false, "torso=cube"); lee("magma_cube", ModelLayers.MAGMA_CUBE, "slime/magmacube", 1.4F, 4, 8, false, "torso=inside_cube", "torso.1=cube0", "torso.2=cube1", "torso.3=cube2", "torso.4=cube3", "torso.5=cube4", "torso.6=cube5", "torso.7=cube6", "torso.8=cube7");
        lee("blaze", ModelLayers.BLAZE, "blaze", 1, 4, 12, false, "cabeza=head"); lee("phantom", ModelLayers.PHANTOM, "phantom", 1.2F, 3, 6, false, "cabeza=body/head", "ala_d=body/right_wing_base", "ala_i=body/left_wing_base"); lee("guardian", ModelLayers.GUARDIAN, "guardian", .62F, 6, 12, false, "cabeza=head");
        lee("hoglin", ModelLayers.HOGLIN, "hoglin/hoglin", .8F, 7, 14, true, cuatro); lee("ravager", ModelLayers.RAVAGER, "illager/ravager", .62F, 7, 16, true, "cabeza=neck/head", "torso=body", "pata_d0=right_front_leg", "pata_i0=left_front_leg", "pata_d1=right_hind_leg", "pata_i1=left_hind_leg"); lee("shulker", ModelLayers.SHULKER, "shulker/shulker", .75F, 7, 14, false, "torso=lid", "torso.1=base"); lee("iron_golem", ModelLayers.IRON_GOLEM, "iron_golem/iron_golem", .82F, 8, 14, false, dos);
        com.mojang.logging.LogUtils.getLogger().info("QUIMERA: {} criaturas leidas", LEIDAS.size());
    }
    /** Lee una criatura de Minecraft tal como viene. */
    private static void lee(String n, ModelLayerLocation capa, String dibujo, float escala, float ancho, float alto, boolean bajo, String... mapa) {
        Lee m = new Lee(); m.escala = escala; RenderType t = RenderType.entityCutoutNoCull(new ResourceLocation("textures/entity/" + dibujo + ".png"));
        try { ModelPart raiz = Minecraft.getInstance().getEntityModels().bakeLayer(capa); for (String q : mapa) { String[] p = q.split("="); ModelPart w = raiz; for (String h : p[1].split("/")) w = w.getChild(h); float x = w.x, y = w.y, z = w.z; if (n.equals("phantom")) { y = 6; z = 0; } if (n.equals("ravager") && p[0].equals("cabeza")) { y = 0; z = -8; } if (n.equals("shulker")) y = 24; if (n.equals("slime") || n.equals("magma_cube")) y = 20; m.eje.put(p[0], new Pieza(w, t, null, null, x, y, z)); } }
        catch (RuntimeException e) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: no se pudo separar {}", n, e); }
        ordena(n, m, ancho, alto, -2, bajo); if (n.contains("spider")) m.cadera = 15;
    }
    private static Lee de(String id) { int i = id.lastIndexOf('_'); return id.isEmpty() || i < 0 ? null : LEIDAS.get(id.substring(0, i)); }

    /** Como esta el cuerpo en este cuadro. */
    public static final class Pose { public float edad, anda, paso, golpeD, golpeI, mira, inclina, armado = -1, tendido; public boolean cierra; }

    /** Con los pies en el origen y mirando al norte, en la escala del mundo. */
    public static void dibuja(PoseStack s, MultiBufferSource b, String[] r, Partes.Hecho h, String bloque, Pose p, int luz, int tapa) {
        prepara(); s.pushPose(); s.scale(-1, -1, 1); s.translate(0, -1.501F, 0); if (p.tendido > 0) { s.translate(0, 1.35F * p.tendido, 0); s.mulPose(Axis.XP.rotationDegrees(-90 * p.tendido)); s.translate(0, -.75F * p.tendido, 0); }
        float[] c = tono(h); int l = h == Partes.Hecho.LUZ ? LightTexture.FULL_BRIGHT : luz; Lee T = de(r[0]), H = de(r[1]), R = de(r[2]), I = de(r[3]), P = de(r[4]), E = de(r[5]); boolean bT = r[0].startsWith("bloque_"), bH = r[1].startsWith("bloque_"), bP = r[4].startsWith("bloque_");
        float et = T == null ? 1 : T.escala, ep = P == null ? 1 : P.escala, cad = P == null ? 12 : P.cadera; boolean flota = P == null && !bP; float arr = flota ? 14 : bP ? 12 : 24 - (24 - cad) * ep, anda = p.anda, paso = Math.min(1, p.paso), aire = Mth.sin(p.edad * .09F) * .04F;
        s.translate(0, (flota ? Mth.sin(p.edad * .08F) * .8F : -Math.abs(Mth.sin(anda * .6662F)) * .5F * paso) / 16, 0); int turno = 0;
        Pieza t = T == null || T.torso == null ? null : T.eje.get(T.torso); float hip = T == null ? 12 : T.patas.isEmpty() ? (T.bajo ? t == null ? 12 : t.y + 4 : 12) : T.cadera, ty = t == null ? arr - 12 : arr + (t.y - hip) * et; boolean suelto = T != null && (r[0].startsWith("slime") || r[0].startsWith("magma")); if (suelto) ty = arr;
        float cierra = p.cierra ? .72F : 1;
        if (t != null) { String base = T.torso; for (var e : T.eje.entrySet()) if (e.getKey().equals(base) || e.getKey().startsWith("torso.")) { Pieza q = e.getValue(); float y = suelto ? arr + (q.y - 24) * et + 1 : r[0].startsWith("shulker") ? arr + 3 : arr + (q.y - hip) * et; pon(s, b, q, q.x * et, y, q.z * et, 0, 0, 0, et * cierra, l, tapa, c, p.armado, turno); } turno++; }
        else if (bT) { bloque(s, b, bloque, 0, arr - 12, 0, 8, 12, 5, 0, l, tapa, p.armado, turno++); }
        Pieza hc = T == null || T.cabeza == null ? null : T.eje.get(T.cabeza); float hx = hc == null ? 0 : hc.x * et, hz = hc == null ? (suelto ? -2 : 0) : hc.z * et, hy = hc == null ? arr - (T == null ? 12 : T.alto * et) + (suelto ? 2 : 0) : arr + (hc.y - hip) * et;
        if (H != null && H.cabeza != null) pon(s, b, H.eje.get(H.cabeza), hx, r[1].startsWith("guardian") ? hy - 14 * H.escala : r[1].startsWith("blaze") || r[1].startsWith("phantom") ? hy - 3 : hy, hz, p.inclina * .0174533F + .05F * Mth.sin(p.edad * .05F), p.mira * .0174533F, 0, H.escala, l, tapa, c, p.armado, turno++);
        else if (bH) bloque(s, b, bloque, 0, hy - 8, hz, 8, 8, 8, p.mira, l, tapa, p.armado, turno++);
        float an = Mth.cos(anda * .6662F) * paso, wa = T == null ? 4 : T.ancho; costura(s, b, h, hx, hy, hz, 3, l, tapa, p.armado);
        for (int z = -1; z <= 1; z += 2) {
            Lee B = z < 0 ? R : I; String id = r[z < 0 ? 2 : 3]; if (id.isEmpty()) continue; float g = z < 0 ? p.golpeD : p.golpeI, sw = Mth.sin(g * Mth.PI), rx = z * an * .7F - sw * 1.9F, rz = z * -(.1F + aire); String de = T == null ? null : z < 0 ? T.bd : T.bi; Pieza so = de == null ? null : T.eje.get(de);
            float x = so == null ? z * (wa + 1.5F) * et : so.x * et, y = so == null ? hy + 3 : arr + (so.y - hip) * et, zz = so == null ? T != null && T.bajo ? hz + 3 : 0 : so.z * et; boolean muerto = r[0].startsWith("zombie") && r[1].startsWith("zombie") && sw == 0;
            if (id.startsWith("bloque_")) bloque(s, b, bloque, x, y - 2, zz, 4, 12, 4, rx * 57.3F, l, tapa, p.armado, turno++); else if (B != null) { String k = z < 0 ? B.bd : B.bi; if (k == null) continue; pon(s, b, B.eje.get(k), x, y, zz, rx - (muerto ? .9F : .1F), 0, rz, B.escala, l, tapa, c, p.armado, turno++); } costura(s, b, h, x - z * 1.2F, y, zz, 1.6F, l, tapa, p.armado);
        }
        if (bP) { for (int z = -1; z <= 1; z += 2) bloque(s, b, bloque, z * 2, 12, 0, 4, 12, 4, z * an * 45, l, tapa, p.armado, turno); turno++; }
        else if (P != null && !P.patas.isEmpty()) {
            float ax = Mth.clamp(wa * et / Math.max(2, P.ancho * ep), .7F, 1.4F); int i = 0; boolean ar = r[4].contains("spider"); for (String g : P.patas) { Pieza e = P.eje.get(g); float sig = g.contains("_d") ? -1 : 1, fase = (i / 2) * 2.1F + (sig > 0 ? Mth.PI : 0), m = Mth.cos(anda * (ar ? 1.3F : .6662F) + fase) * paso;
                pon(s, b, e, e.x * ep * (ar ? 1 : ax), arr + (e.y - cad) * ep, e.z * ep, ar || g.equals("falda") ? 0 : m * .8F, ar ? sig * -(-.7F + (i / 2) * .47F) + m * .25F : 0, ar ? sig * (.62F + Math.max(0, Mth.sin(anda * 1.3F + fase)) * .3F * paso) : 0, ep, l, tapa, c, p.armado, turno); i++; } turno++;
            costura(s, b, h, 0, arr, 0, 3, l, tapa, p.armado);
        }
        if (E != null) for (String g : E.espalda) { Pieza e = E.eje.get(g); float sig = g.contains("_d") ? 1 : -1; boolean ala = g.startsWith("ala"), fan = r[5].startsWith("phantom"); float al = ala ? Mth.sin(p.edad * (fan ? .3F : 1)) * .4F * sig : 0; pon(s, b, e, ala ? -sig * 2.5F : 0, ala ? hy + 5 : arr - 1, ala ? 2.8F : 3, ala ? -.2F : .15F, ala ? 0 : Mth.sin(p.edad * .13F) * .25F, al, E.escala * (ala ? 1.1F : 1), l, tapa, c, p.armado, turno); }
        s.popPose();
    }
    static float[] tono(Partes.Hecho h) { return switch (h) { case CARNE -> new float[] {1, .94F, .93F}; case BLOQUE -> new float[] {.95F, .95F, .95F}; case SOMBRA -> new float[] {.34F, .27F, .46F}; case LUZ -> new float[] {.82F, .95F, 1}; case METAL -> new float[] {.80F, .82F, .92F}; case HONGO -> new float[] {.96F, .90F, .74F}; }; }
    /** Cada parte sale de lejos y llega en su turno mientras se arma. */
    private static boolean armando(PoseStack s, float armado, int turno) { if (armado < 0) return true; float k = Mth.clamp((armado - turno * 7) / 14, 0, 1); if (k <= 0) return false; k = 1 - (1 - k) * (1 - k); float o = Math.round((1 - k) * 32) / 32F, a = turno * 2.4F; s.translate(Mth.cos(a) * 1.6F * o, -1 * o, 1.3F * o * (turno % 2 == 0 ? 1 : -.5F)); s.mulPose(Axis.XP.rotation(o * 2)); return true; }
    private static void pon(PoseStack s, MultiBufferSource b, Pieza q, float x, float y, float z, float rx, float ry, float rz, float e, int luz, int tapa, float[] c, float armado, int turno) {
        if (q == null) return; s.pushPose(); if (!armando(s, armado, turno)) { s.popPose(); return; } s.translate(x / 16, y / 16, z / 16); PartPose i = q.m.getInitialPose(); s.mulPose(new Quaternionf().rotationZYX(rz, ry, rx)); s.scale(e, e, e);
        uno(q.m, i, s, b.getBuffer(q.tipo), luz, tapa, c); if (q.luz != null) uno(q.luz, i, s, b.getBuffer(q.tipoLuz), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, c); s.popPose();
    }
    /** La pieza sin su lugar pero con su giro de fabrica; despues queda como estaba. */
    private static void uno(ModelPart m, PartPose i, PoseStack s, VertexConsumer v, int luz, int tapa, float[] c) { PartPose ya = m.storePose(); boolean ve = m.visible; float a = m.xScale, d = m.yScale, e = m.zScale; m.visible = true; m.loadPose(PartPose.rotation(i.xRot, i.yRot, i.zRot)); m.xScale = m.yScale = m.zScale = 1; m.render(s, v, luz, tapa, c[0], c[1], c[2], 1); m.loadPose(ya); m.xScale = a; m.yScale = d; m.zScale = e; m.visible = ve; }
    static org.joml.Vector3f costuraDe(Partes.Hecho h) { return switch (h) { case CARNE -> new org.joml.Vector3f(.66F, .14F, .16F); case BLOQUE -> new org.joml.Vector3f(.95F, .75F, .35F); case SOMBRA -> new org.joml.Vector3f(.66F, .43F, 1); case LUZ -> new org.joml.Vector3f(.85F, 1, 1); case METAL -> new org.joml.Vector3f(1, .55F, .15F); case HONGO -> new org.joml.Vector3f(.93F, .85F, .62F); }; }
    /** Las puntadas: pixeles alternados alrededor de la union. */
    private static void costura(PoseStack s, MultiBufferSource b, Partes.Hecho h, float x, float y, float z, float r, int luz, int tapa, float armado) {
        if (armado >= 0) return; org.joml.Vector3f c = costuraDe(h);
        boolean brilla = h != Partes.Hecho.CARNE && h != Partes.Hecho.HONGO; VertexConsumer v = b.getBuffer(brilla ? BLANCO_LUZ : BLANCO); int n = r > 2 ? 6 : 3; for (int i = 0; i < n; i++) { float a = (i - (n - 1) / 2F) * 1.5F; s.pushPose(); s.translate((x + a * r / 3) / 16, (y + (i % 2 == 0 ? .5F : -.5F)) / 16, (z - r * .72F - .6F) / 16); s.scale(.9F, .9F, .9F); pixel.render(s, v, brilla ? LightTexture.FULL_BRIGHT : luz, brilla ? OverlayTexture.NO_OVERLAY : tapa, c.x, c.y, c.z, 1); s.popPose(); }
    }
    private static void bloque(PoseStack s, MultiBufferSource b, String id, float x, float y, float z, float w, float h, float d, float giro, int luz, int tapa, float armado, int turno) {
        BlockState q = id.isEmpty() ? net.minecraft.world.level.block.Blocks.STONE.defaultBlockState() : BuiltInRegistries.BLOCK.get(new ResourceLocation(id)).defaultBlockState(); s.pushPose(); if (!armando(s, armado, turno)) { s.popPose(); return; } s.translate(x / 16, y / 16, z / 16); s.mulPose(h == 8 ? Axis.YP.rotationDegrees(giro) : Axis.XP.rotationDegrees(giro)); s.scale(w / 16, -h / 16, d / 16); s.translate(-.5F, -1, -.5F); Minecraft.getInstance().getBlockRenderer().renderSingleBlock(q, s, b, luz, tapa); s.popPose();
    }
}
