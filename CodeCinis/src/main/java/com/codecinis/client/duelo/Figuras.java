package com.codecinis.client.duelo;

import com.codecinis.CodeCinis;
import com.codecinis.core.duelo.Naipes;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.item.*;

/** El cuerpo de cada carta. Las criaturas de Minecraft usan el suyo; las de la baraja, cajas escritas en {@code duelo/figuras.txt}. */
final class Figuras {
    static final int LUZ = LightTexture.FULL_BRIGHT; private static final ResourceLocation PIXEL = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/duelo/pixel.png");
    private record Caja(float x, float y, float z, float a, float h, float f, int color, boolean tinta, boolean luz) { }
    private static final class Parte { String n, padre; float x, y, z; final List<Caja> cajas = new ArrayList<>(); final List<Parte> hijas = new ArrayList<>(); }
    private static final class Molde { String tipo; float escala = 1, alto, ancho; final List<Parte> raiz = new ArrayList<>(); final Map<String, Parte> todas = new LinkedHashMap<>(); int[] colores; }
    private static Map<String, Molde> moldes;
    /** Como esta el cuerpo en este cuadro. */
    static final class Pose { float t, anda, paso, golpe, guardia, rompe, arma = 1, dano, vuela; boolean lejos; }

    static void olvida() { moldes = null; }
    private static Map<String, Molde> moldes() {
        if (moldes != null) return moldes; moldes = new HashMap<>(); Molde m = null; Parte p = null;
        for (String[] q : Naipes.lee("figuras.txt", 1)) try {
            if (q[0].startsWith("=")) { m = new Molde(); m.tipo = q[1]; m.escala = Float.parseFloat(q[2]); moldes.put(q[0].substring(1), m); p = null; }
            else if (q[0].startsWith("*")) { p = new Parte(); p.n = q[0].substring(1); p.x = Float.parseFloat(q[1]) / 16; p.y = Float.parseFloat(q[2]) / 16; p.z = Float.parseFloat(q[3]) / 16; p.padre = q.length > 4 ? q[4] : ""; m.todas.put(p.n, p); Parte a = m.todas.get(p.padre); if (a == null || a == p) m.raiz.add(p); else a.hijas.add(p); }
            else { String b = q.length > 7 ? q[7] : ""; p.cajas.add(new Caja(Float.parseFloat(q[0]) / 16, Float.parseFloat(q[1]) / 16, Float.parseFloat(q[2]) / 16, Float.parseFloat(q[3]) / 16, Float.parseFloat(q[4]) / 16, Float.parseFloat(q[5]) / 16, Integer.parseInt(q[6], 16), b.contains("t"), b.contains("l"))); }
        } catch (RuntimeException e) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: renglon de figura que no se entiende: {}", String.join("|", q)); }
        for (Molde o : moldes.values()) { Set<Integer> c = new LinkedHashSet<>(); for (Parte a : o.todas.values()) for (Caja k : a.cajas) { o.alto = Math.max(o.alto, k.y + k.h); o.ancho = Math.max(o.ancho, Math.max(Math.abs(k.x), Math.abs(k.x + k.a))); if (!k.tinta) c.add(k.color); } o.colores = c.stream().limit(6).mapToInt(i -> i).toArray(); if (o.colores.length == 0) o.colores = new int[] {0xE8D8B0}; }
        return moldes;
    }

    /** Un cuerpo listo para dibujar. */
    static final class Cuerpo {
        final String id; final int tinta; private final Molde molde; private LivingEntity ser; private float escala = 1; float alto = 1, ancho = .5F; int[] colores; final boolean vuela;
        Cuerpo(String id, int costo, int tinta) {
            this.id = id; this.tinta = tinta; Molde m = null; boolean v = false; float mide = 1.05F + .27F * costo;
            if (id.startsWith("m_")) {
                Entity e = null; EntityType<?> k = BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(id.substring(2))); try { e = k.create(Minecraft.getInstance().level); } catch (RuntimeException x) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: sin cuerpo para {}", id, x); }
                if (e instanceof LivingEntity l) { ser = l; viste(l); float a = Math.max(l.getBbHeight(), l.getBbWidth() * .85F); if (l instanceof Squid || l instanceof Phantom) a = 1.4F; if (l instanceof net.minecraft.world.entity.monster.Ghast) a *= 1.25F; escala = mide / Math.max(.2F, a); alto = l.getBbHeight() * escala; ancho = Math.max(.4F, l.getBbWidth() * escala * .6F); v = l instanceof FlyingMob || l instanceof FlyingAnimal || l instanceof net.minecraft.world.entity.ambient.Bat || l instanceof net.minecraft.world.entity.animal.allay.Allay || l instanceof Blaze || l instanceof Squid || l instanceof Guardian || l instanceof AbstractFish || l instanceof Dolphin; SpawnEggItem h = SpawnEggItem.byId(k); colores = h == null ? new int[] {0xC8B8A0} : new int[] {h.getColor(0), h.getColor(1), h.getColor(0)}; }
            }
            if (ser == null) { m = moldes().get(id); if (m == null) m = moldes().values().stream().findFirst().orElse(new Molde()); escala = m.escala * Math.min(1.35F, mide / Math.max(.5F, m.alto * m.escala)); if (escala < m.escala) escala = m.escala; alto = m.alto * escala; ancho = Math.max(.35F, m.ancho * escala); colores = m.colores == null ? new int[] {0xE8D8B0} : m.colores; v = "vuela".equals(m.tipo); }
            molde = m; vuela = v; int[] c = Arrays.copyOf(colores, colores.length + 2); c[c.length - 1] = c[c.length - 2] = tinta; colores = c;
        }
        private static void viste(LivingEntity l) {
            if (l instanceof Slime s) s.setSize(2, true); if (l instanceof Mob q) q.setNoAi(true); l.setSilent(true); if (l instanceof net.minecraft.world.entity.ambient.Bat b) b.setResting(false);
            ItemStack a = l instanceof AbstractSkeleton && !(l instanceof WitherSkeleton) ? new ItemStack(Items.BOW) : l instanceof WitherSkeleton ? new ItemStack(Items.STONE_SWORD) : l instanceof net.minecraft.world.entity.monster.piglin.Piglin ? new ItemStack(Items.CROSSBOW) : l instanceof ZombifiedPiglin ? new ItemStack(Items.GOLDEN_SWORD) : l instanceof Drowned ? new ItemStack(Items.TRIDENT) : ItemStack.EMPTY; if (!a.isEmpty()) l.setItemSlot(EquipmentSlot.MAINHAND, a); if (l instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin p) p.setImmuneToZombification(true);
        }
        /** Con los pies en el origen, mirando al norte. */
        void dibuja(PoseStack s, MultiBufferSource b, Pose p, float grande) {
            s.pushPose(); float e = escala * grande; if (ser != null) { float k = (1 - p.rompe) * p.arma; s.scale(e * (.35F + .65F * k), e * k, e * (.35F + .65F * k)); if (k > .02F) vivo(s, b, p); } else { s.scale(e, e, e); for (Parte q : molde.raiz) parte(s, b.getBuffer(RenderType.entityCutoutNoCull(PIXEL)), q, p); } s.popPose();
        }
        private void vivo(PoseStack s, MultiBufferSource b, Pose p) {
            LivingEntity l = ser; int tic = (int) p.t; float pa = p.t - tic; l.tickCount = tic; l.yBodyRot = l.yBodyRotO = l.yHeadRot = l.yHeadRotO = 180 + Mth.sin(p.t * .045F) * (p.paso > .1F ? 0 : 7); l.yBodyRot = l.yBodyRotO = 180; l.setYRot(180); l.yRotO = 180; l.setXRot(0); l.xRotO = 0; l.hurtTime = p.dano > 0 ? 5 : 0; l.hurtDuration = 10; l.deathTime = 0;
            l.walkAnimation.setSpeed(p.paso); l.walkAnimation.update(p.paso, 1); l.attackAnim = l.oAttackAnim = p.golpe; l.swinging = p.golpe > 0; if (l instanceof Mob m) m.setAggressive(p.golpe > 0 || p.lejos); if (l instanceof Phantom || l instanceof Squid) l.setXRot(0);
            if (l instanceof Squid q) { q.xBodyRot = q.xBodyRotO = 0; q.tentacleAngle = q.oldTentacleAngle = Mth.abs(Mth.sin(p.t * .12F)) * .8F; s.translate(0, .6F, 0); }
            var d = Minecraft.getInstance().getEntityRenderDispatcher(); d.setRenderShadow(false); boolean hb = d.shouldRenderHitBoxes(); d.setRenderHitBoxes(false); try { d.render(l, 0, 0, 0, 180, pa, s, b, LUZ); } catch (RuntimeException x) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: {} no se deja dibujar", id, x); } d.setRenderShadow(true); d.setRenderHitBoxes(hb);
        }
        private void parte(PoseStack s, VertexConsumer v, Parte q, Pose p) {
            s.pushPose(); s.translate(q.x, q.y, q.z); gira(s, q.n, p); s.translate(-q.x, -q.y, -q.z); int i = 0; for (Caja k : q.cajas) { if (p.rompe > 0 || p.arma < 1) suelta(s, v, q, k, i, p); else caja(s.last(), v, k.x, k.y, k.z, k.a, k.h, k.f, tono(k), p.dano > 0, k.luz); i++; } for (Parte h : q.hijas) parte(s, v, h, p); s.popPose();
        }
        private int tono(Caja k) { return !k.tinta ? k.color : (k.color >> 16 & 255) * (tinta >> 16 & 255) / 235 << 16 & 0xFF0000 | Math.min(255, (k.color >> 8 & 255) * (tinta >> 8 & 255) / 235) << 8 | Math.min(255, (k.color & 255) * (tinta & 255) / 235); }
        /** Al nacer, cada caja llega por su lado; al caer, se va por el suyo. */
        private void suelta(PoseStack s, VertexConsumer v, Parte q, Caja k, int i, Pose p) {
            int h = (q.n.hashCode() * 31 + i * 7919) & 0xFFFF; float a = (h & 255) / 255F * Mth.TWO_PI, f = .5F + (h >> 8 & 255) / 255F, x, y, z, e;
            if (p.rompe > 0) { float r = p.rompe; x = Mth.cos(a) * f * r * 1.5F; z = Mth.sin(a) * f * r * 1.5F; y = f * r * 1.7F - r * r * 3.2F; if (k.y + y < 0) y = -k.y; e = 1 - r; } else { float r = Mth.clamp(p.arma * 1.7F - f * .45F, 0, 1); r = 1 - (1 - r) * (1 - r); if (r <= 0) return; x = Mth.cos(a) * (1 - r) * 1.3F; z = Mth.sin(a) * (1 - r) * 1.3F; y = -(k.y + .05F) * (1 - r); e = r; }
            float cx = k.x + k.a / 2 + x, cy = k.y + k.h / 2 + y, cz = k.z + k.f / 2 + z; caja(s.last(), v, cx - k.a / 2 * e, cy - k.h / 2 * e, cz - k.f / 2 * e, k.a * e, k.h * e, k.f * e, tono(k), p.dano > 0, k.luz);
        }
        private void gira(PoseStack s, String n, Pose p) {
            float t = p.t, x = 0, y = 0, z = 0, g = Mth.sin(p.golpe * Mth.PI); boolean d = n.contains("_d"); float lado = d ? 1 : -1;
            if (n.startsWith("pata")) { char u = n.charAt(n.length() - 1); int k = Character.isDigit(u) ? u - '1' : 0; x = Mth.cos(p.anda + (d ? 0 : Mth.PI) + k * 2.2F) * p.paso * ("anda8".equals(molde.tipo) ? .25F : .75F); if ("anda8".equals(molde.tipo)) z = Math.max(0, Mth.sin(p.anda + (d ? 0 : Mth.PI) + k * 2.2F)) * p.paso * .35F * lado; if (vuela) x = -.5F * p.vuela; }
            else if (n.startsWith("ala")) z = -lado * (.25F + Mth.sin(t * (p.vuela > .5F ? .9F : .16F)) * (p.vuela > .5F ? .75F : .10F) + g * .5F); else if (n.equals("cabeza")) { y = Mth.sin(t * .05F) * .14F; x = Mth.sin(t * .08F) * .04F + g * .28F * (p.lejos ? 1 : -1); } else if (n.equals("boca")) x = g * .6F;
            else if (n.equals("brazo_d")) { x = Mth.cos(p.anda + Mth.PI) * p.paso * .6F + g * 2.1F - p.guardia * .35F; z = Mth.sin(t * .07F) * .03F + .04F; } else if (n.equals("brazo_i")) { x = Mth.cos(p.anda) * p.paso * .6F + p.guardia * 1.15F + g * .4F; z = -Mth.sin(t * .07F) * .03F - .04F; y = p.guardia * .45F; }
            else if (n.equals("cola")) { y = Mth.sin(t * .12F) * .28F; x = -g * .3F; } else if (n.equals("cola2")) y = Mth.sin(t * .12F - .9F) * .32F; else if (n.startsWith("tramo")) { int k = n.charAt(5) - '0'; y = Mth.sin(t * (.12F + p.paso * .4F) + k * .9F) * (.10F + p.paso * .12F); } else if (n.equals("cuerpo")) { x = -g * .16F; z = Mth.sin(t * .06F) * .012F; } else if (n.equals("arma")) x = -g * .5F;
            if (z != 0) s.mulPose(Axis.ZP.rotation(z)); if (y != 0) s.mulPose(Axis.YP.rotation(y)); if (x != 0) s.mulPose(Axis.XP.rotation(x));
        }
    }

    /** Una caja con un pixel del tamaño de los del juego. */
    static void caja(PoseStack.Pose m, VertexConsumer v, float x, float y, float z, float a, float h, float f, int c, boolean roja, boolean luz) {
        float X = x + a, Y = y + h, Z = z + f; int o = roja ? OverlayTexture.pack(0, true) : OverlayTexture.NO_OVERLAY; int k = luz ? 0xFFFFFF : 0;
        cara(m, v, c, o, 0, 1, 0, a, f, x, Y, z, x, Y, Z, X, Y, Z, X, Y, z); cara(m, v, c, o, 0, -1, 0, a, f, x, y, Z, x, y, z, X, y, z, X, y, Z); cara(m, v, c, o, 0, 0, -1, a, h, X, y, z, x, y, z, x, Y, z, X, Y, z); cara(m, v, c, o, 0, 0, 1, a, h, x, y, Z, X, y, Z, X, Y, Z, x, Y, Z); cara(m, v, c, o, -1, 0, 0, f, h, x, y, z, x, y, Z, x, Y, Z, x, Y, z); cara(m, v, c, o, 1, 0, 0, f, h, X, y, Z, X, y, z, X, Y, z, X, Y, Z);
    }
    private static void cara(PoseStack.Pose m, VertexConsumer v, int c, int o, float nx, float ny, float nz, float an, float al, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3) {
        float u = ((c * 7) & 15) / 16F, w = ((c * 13) & 15) / 16F, U = u + an, W = w + al; int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        v.vertex(m.pose(), x0, y0, z0).color(r, g, b, 255).uv(u, W).overlayCoords(o).uv2(LUZ).normal(m.normal(), nx, ny, nz).endVertex(); v.vertex(m.pose(), x1, y1, z1).color(r, g, b, 255).uv(U, W).overlayCoords(o).uv2(LUZ).normal(m.normal(), nx, ny, nz).endVertex(); v.vertex(m.pose(), x2, y2, z2).color(r, g, b, 255).uv(U, w).overlayCoords(o).uv2(LUZ).normal(m.normal(), nx, ny, nz).endVertex(); v.vertex(m.pose(), x3, y3, z3).color(r, g, b, 255).uv(u, w).overlayCoords(o).uv2(LUZ).normal(m.normal(), nx, ny, nz).endVertex();
    }
}
