package com.codecinis.client.monstruos;

import com.codecinis.client.vestuario.CapaVestuario;
import com.codecinis.core.monstruos.*;
import com.codecinis.core.monstruos.Pose;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraftforge.client.event.EntityRenderersEvent;

/**
 * Los cuerpos del juego, con las mismas partes, que después de su postura de siempre dejan que se sume un gesto. Si otro mod ya
 * cambió el modelo de un monstruo, a ese no se lo toca: se viste si se puede, pero no gesticula.
 */
final class Cuerpos {
    private Cuerpos() { }

    /** Las partes que cambian, con la letra que tienen en los datos, en el orden de {@link Pose}, y sus medidas de paso. */
    private static final class Partes {
        final int cuerpo; final String letras; final ModelPart[] p; final float[][] h; private final Quien.Hueso[] hueso;
        Partes(int cuerpo, String letras, ModelPart... p) { this.cuerpo = cuerpo; this.letras = letras; this.p = p; h = new float[p.length][6]; hueso = new Quien.Hueso[p.length]; }
        void suelta() { for (ModelPart q : p) { q.resetPose(); q.skipDraw = false; } }
        void posa(LivingEntity e, float paso, float anda, boolean manos) { long desde = System.nanoTime(); pone(e, paso, anda, manos); VistaMonstruos.nanos += System.nanoTime() - desde; }
        private void pone(LivingEntity e, float paso, float anda, boolean manos) {
            boolean forma = VistaMonstruos.seForma(e);
            for (int i = 0; i < p.length; i++) { ModelPart q = p[i]; float[] a = h[i]; a[0] = q.x; a[1] = q.y; a[2] = q.z; a[3] = q.xRot; a[4] = q.yRot; a[5] = q.zRot;
                Quien.Hueso w = hueso[i] = forma ? VistaMonstruos.hueso(e, letras.charAt(i)) : null; if (w != null) { a[0] += w.dx(); a[1] += w.dy(); a[2] += w.dz(); a[3] += w.rx(); a[4] += w.ry(); a[5] += w.rz(); } }
            if (!VistaMonstruos.posa(e, cuerpo, h, Minecraft.getInstance().getFrameTime(), paso, anda, manos)) return;
            for (int i = 0; i < p.length; i++) { ModelPart q = p[i]; float[] a = h[i]; q.x = a[0]; q.y = a[1]; q.z = a[2]; q.xRot = a[3]; q.yRot = a[4]; q.zRot = a[5]; Quien.Hueso w = hueso[i]; if (w != null) { q.xScale = w.sx(); q.yScale = w.sy(); q.zScale = w.sz(); q.skipDraw = w.oculta(); } }
        }
    }
    private static Partes humano(HumanoidModel<?> m) { return new Partes(Pose.HUMANO, "CTDIEZ", m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg); }
    private static ModelPart raiz(HumanoidModel<?> m) { return new ModelPart(List.of(), Map.of("head", m.head, "hat", m.hat, "body", m.body, "right_arm", m.rightArm, "left_arm", m.leftArm, "right_leg", m.rightLeg, "left_leg", m.leftLeg)); }
    private static Partes con(int cuerpo, String letras, ModelPart r, String... rutas) { ModelPart[] p = new ModelPart[rutas.length]; for (int i = 0; i < p.length; i++) { ModelPart q = r; for (String n : rutas[i].split("/")) q = q.getChild(n); p[i] = q; } return new Partes(cuerpo, letras, p); }
    private static boolean usa(LivingEntity e) { return e.isUsingItem() || e instanceof Mob m && m.isAggressive() && !(e instanceof Zombie); }

    private static final class DeZombi extends ZombieModel<Zombie> { final Partes p; DeZombi(HumanoidModel<?> m) { super(raiz(m)); p = humano(this); }
        @Override public void setupAnim(Zombie e, float a, float b, float c, float d, float f) { p.suelta(); super.setupAnim(e, a, b, c, d, f); p.posa(e, a, b, usa(e)); hat.copyFrom(head); } }
    private static final class DeAhogado extends DrownedModel<Drowned> { final Partes p; DeAhogado(HumanoidModel<?> m) { super(raiz(m)); p = humano(this); }
        @Override public void setupAnim(Drowned e, float a, float b, float c, float d, float f) { p.suelta(); super.setupAnim(e, a, b, c, d, f); if (!e.isVisuallySwimming()) p.posa(e, a, b, usa(e)); hat.copyFrom(head); } }
    private static final class DeEsqueleto extends SkeletonModel<AbstractSkeleton> { final Partes p; DeEsqueleto(HumanoidModel<?> m) { super(raiz(m)); p = humano(this); }
        @Override public void setupAnim(AbstractSkeleton e, float a, float b, float c, float d, float f) { p.suelta(); super.setupAnim(e, a, b, c, d, f); p.posa(e, a, b, usa(e)); hat.copyFrom(head); } }
    private static final class DeEnderman extends EndermanModel<EnderMan> { final Partes p; DeEnderman(HumanoidModel<?> m) { super(raiz(m)); p = humano(this); }
        @Override public void setupAnim(EnderMan e, float a, float b, float c, float d, float f) { p.suelta(); super.setupAnim(e, a, b, c, d, f); float y = head.y, h = hat.y; p.posa(e, a, b, usa(e) || carrying); hat.copyFrom(head); hat.y = head.y + h - y; } }
    private static final class DeArana extends SpiderModel<Spider> { final Partes p; DeArana(ModelPart r) { super(r); p = con(Pose.ARANA, "CTBabcdefgh", r, "head", "body0", "body1", "right_front_leg", "left_front_leg", "right_middle_front_leg", "left_middle_front_leg", "right_middle_hind_leg", "left_middle_hind_leg", "right_hind_leg", "left_hind_leg"); }
        @Override public void setupAnim(Spider e, float a, float b, float c, float d, float f) { p.suelta(); super.setupAnim(e, a, b, c, d, f); p.posa(e, a, b, false); } }
    private static final class DeCreeper extends CreeperModel<Creeper> { final Partes p; DeCreeper(ModelPart r) { super(r); p = con(Pose.CREEPER, "CTabcd", r, "head", "body", "right_front_leg", "left_front_leg", "right_hind_leg", "left_hind_leg"); }
        @Override public void setupAnim(Creeper e, float a, float b, float c, float d, float f) { p.suelta(); super.setupAnim(e, a, b, c, d, f); p.posa(e, a, b, false); } }
    private static final class DeBruja extends WitchModel<Witch> { final Partes p; final ModelPart copa; DeBruja(ModelPart r) { super(r); p = con(Pose.BRUJA, "CTMEZS", r, "head", "body", "arms", "right_leg", "left_leg", "head/hat"); copa = r.getChild("head").getChild("hat").getChild("hat2"); }
        @Override public void setupAnim(Witch e, float a, float b, float c, float d, float f) { p.suelta(); super.setupAnim(e, a, b, c, d, f); p.posa(e, a, b, e.isDrinkingPotion()); copa.visible = !p.p[5].skipDraw; } }
    private static final class DeFantasma extends PhantomModel<Phantom> { final Partes p; DeFantasma(ModelPart r) { super(r); p = con(Pose.FANTASMA, "TCDPIQLN", r, "body", "body/head", "body/right_wing_base", "body/right_wing_base/right_wing_tip", "body/left_wing_base", "body/left_wing_base/left_wing_tip", "body/tail_base", "body/tail_base/tail_tip"); }
        @Override public void setupAnim(Phantom e, float a, float b, float c, float d, float f) { p.suelta(); super.setupAnim(e, a, b, c, d, f); p.posa(e, a, b, false); } }

    /** Su gelatina se achica sobre el suelo para dejarle lugar al molde. Sirve igual para la de adentro y la de afuera. */
    private static final class DeSlime extends SlimeModel<Slime> { final ModelPart[] p; DeSlime(ModelPart r) { super(r); List<ModelPart> l = new ArrayList<>(); for (String n : new String[] {"cube", "right_eye", "left_eye", "mouth"}) if (r.hasChild(n)) l.add(r.getChild(n)); p = l.toArray(new ModelPart[0]); }
        @Override public void setupAnim(Slime e, float a, float b, float c, float d, float f) { super.setupAnim(e, a, b, c, d, f); Quien.Hueso w = VistaMonstruos.seForma(e) ? VistaMonstruos.hueso(e, 'K') : null; for (ModelPart q : p) { q.resetPose(); if (w != null) { q.xScale = w.sx(); q.yScale = w.sy(); q.zScale = w.sz(); q.y += 24 * (1 - w.sy()); } } } }

    /** El mismo cuerpo, que gesticula. Nulo si no es el del juego o no hace falta. */
    private static EntityModel<?> nuestro(Object m, boolean afuera) {
        Class<?> c = m.getClass();
        if (c == ZombieModel.class) return new DeZombi((HumanoidModel<?>) m); if (c == DrownedModel.class) return new DeAhogado((HumanoidModel<?>) m); if (c == SkeletonModel.class) return new DeEsqueleto((HumanoidModel<?>) m); if (c == EndermanModel.class) return new DeEnderman((HumanoidModel<?>) m);
        if (c == CreeperModel.class) return new DeCreeper(((CreeperModel<?>) m).root()); if (c == SlimeModel.class) return new DeSlime(((SlimeModel<?>) m).root());
        if (afuera) return null;
        if (c == SpiderModel.class) return new DeArana(((SpiderModel<?>) m).root()); if (c == WitchModel.class) return new DeBruja(((WitchModel<?>) m).root()); if (c == PhantomModel.class) return new DeFantasma(((PhantomModel<?>) m).root());
        return null;
    }
    /** Cambia un modelo guardado en un campo, por su tipo y no por su nombre: así sirve igual en el juego armado. */
    private static boolean cambia(Object donde, Class<?> clase, boolean afuera) throws IllegalAccessException {
        for (Field f : clase.getDeclaredFields()) if (EntityModel.class.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) { f.setAccessible(true); Object m = f.get(donde); EntityModel<?> n = m == null ? null : nuestro(m, afuera); if (n != null) { f.set(donde, n); return true; } }
        return false;
    }

    /** Qué monstruos quedaron con gestos: para revisar. */
    static final Set<EntityType<?>> LISTOS = new HashSet<>();

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void cambia(EntityRenderersEvent.AddLayers e, EntityType<?> tipo) {
        try {
            if (!((EntityRenderer) e.getRenderer((EntityType) tipo) instanceof LivingEntityRenderer r)) return; List<RenderLayer> capas = null;
            for (Field f : LivingEntityRenderer.class.getDeclaredFields()) if (f.getType() == List.class) { f.setAccessible(true); capas = (List<RenderLayer>) f.get(r); }
            if (tipo == EntityType.SLIME) { // lo de adentro va antes que su gelatina, o no se vería
                if (capas != null) for (int i = 1; i < capas.size(); i++) if (capas.get(i) instanceof CapaVestuario) { capas.add(0, capas.remove(i)); break; } }
            if (!cambia(r, LivingEntityRenderer.class, false)) { LogUtils.getLogger().info("Code Cinis: el modelo de {} es de otro mod; no gesticula", tipo); return; }
            if (capas != null) for (RenderLayer c : capas) if (c.getClass().getName().startsWith("net.minecraft.")) cambia(c, c.getClass(), true); LISTOS.add(tipo);
        } catch (RuntimeException | IllegalAccessException x) { LogUtils.getLogger().warn("Code Cinis: {} no puede gesticular", tipo, x); }
    }
}
