package com.codecinis.client.soberano;

import com.codecinis.client.granos.*;
import com.codecinis.core.soberano.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;

/** La máscara, la arena y la materia viva del brazo, sobre cualquier jugador que lleve la clase. Nada flota a su lado. */
public final class CapaSoberano extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final RenderType[] ARENA = new RenderType[6];

    static {
        for (int i = 0; i < 6; i++) ARENA[i] = RenderType.entityCutoutNoCull(Cajas.dibujo("arena/" + i));
    }

    /** Cuánto adelgaza el brazo mientras la materia está afuera. */
    private static final float DELGADO = .3F;
    private final HumanoidModel<AbstractClientPlayer> cuerpo;

    public CapaSoberano(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> padre, EntityModelSet modelos) {
        super(padre);
        cuerpo = new HumanoidModel<>(modelos.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
    }

    @Override
    public void render(PoseStack pila, MultiBufferSource b, int luz, AbstractClientPlayer p, float a, float c, float parcial, float edad, float d, float e) {
        long desde = Reloj.empieza();
        pinta(pila, b, luz, p, a, c, parcial, edad, d, e);
        Reloj.termina(desde);
    }

    private void pinta(PoseStack pila, MultiBufferSource b, int luz, AbstractClientPlayer p, float a, float c, float parcial, float edad, float d, float e) {
        Vista v = VistaSoberano.de(p);
        if (!v.es() || p.isInvisible()) return;
        PlayerModel<AbstractClientPlayer> modelo = getParentModel();
        MateriaViva.Salida s = MateriaViva.de(p, parcial);
        if (s != null) {
            // Mientras la materia está afuera, el brazo va hacia donde ella sale y se ve más delgado. El brazo de siempre
            // quedó oculto antes de dibujar al jugador: aquí se dibuja en su lugar nuevo.
            float apunta = s.apunta(s.edad(parcial));
            ModelPart brazo = modelo.rightArm, manga = modelo.rightSleeve;
            brazo.xRot = Mth.lerp(apunta, brazo.xRot, -Mth.HALF_PI + e * Mth.DEG_TO_RAD);
            brazo.yRot = Mth.lerp(apunta, brazo.yRot, d * Mth.DEG_TO_RAD);
            brazo.zRot = Mth.lerp(apunta, brazo.zRot, 0);
            brazo.xScale = brazo.zScale = 1 - DELGADO * apunta;
            manga.copyFrom(brazo);
            brazo.visible = true;
            manga.visible = p.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
            VertexConsumer piel = b.getBuffer(RenderType.entityTranslucent(p.getSkinTextureLocation()));
            int sobre = LivingEntityRenderer.getOverlayCoords(p, 0);
            brazo.render(pila, piel, luz, sobre);
            manga.render(pila, piel, luz, sobre);
        }
        modelo.copyPropertiesTo(cuerpo);
        cuerpo.setAllVisible(true);
        cuerpo.head.visible = cuerpo.hat.visible = false;
        boolean[] z = com.codecinis.armadura.Traje.zonas(p, 42);
        cuerpo.body.visible = cuerpo.rightArm.visible = cuerpo.leftArm.visible = z[1];
        cuerpo.rightLeg.visible = cuerpo.leftLeg.visible = z[2] || z[3];
        boolean granos = Granos.cuerpos() && Granos.para(p);
        if (granos) costra(modelo, pila, v, p, parcial, edad, luz);
        else cuerpo.renderToBuffer(pila, b.getBuffer(ARENA[v.paso()]), luz, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        if (s != null) {
            modelo.rightArm.xScale = modelo.rightArm.zScale = modelo.rightSleeve.xScale = modelo.rightSleeve.zScale = 1;
            cuerpo.rightArm.xScale = cuerpo.rightArm.zScale = 1;
        }
        pila.pushPose();
        modelo.head.translateAndRotate(pila);
        MascaraViva.dibuja(p, pila, b, luz, parcial, edad, granos);
        pila.popPose();
        // Con la cara a la vista, la capucha cae.
        if (!z[0] || com.codecinis.client.mascara.Abierta.cuanto(p.getId(), parcial) > .4F) { if (granos) Nube.vuelca(b); }
        else if (granos) {
            MascaraViva.manto(p).capucha(pila, modelo.head, parcial, edad, luz);
            Nube.vuelca(b);
        } else capucha(modelo, pila, b, luz, MascaraViva.manto(p).luz(parcial), edad);
        // Nada flota a su lado: la materia vive en la armadura y solo sale por la mano.
        pila.pushPose();
        cuerpo.rightArm.translateAndRotate(pila);
        MateriaViva.brazo(pila, b, luz, p, parcial, Minecraft.getInstance().screen == null);
        pila.popPose();
    }

    /** La capucha, de cajas: arriba sigue a la cabeza; el cuello queda en los hombros. */
    private static void capucha(PlayerModel<?> m, PoseStack pila, MultiBufferSource b, int luz, float brilla, float edad) {
        com.codecinis.client.cuerpos.Piezas c = com.codecinis.client.cuerpos.Piezas.de("capucha");
        c.limpia();
        float k = Mth.clamp(.35F + .65F * brilla + .08F * Mth.sin(edad * .12F), 0, 1);
        for (String g : c.grupos()) {
            pila.pushPose();
            (g.equals("cuello") ? m.body : m.head).translateAndRotate(pila);
            c.parte(g).render(pila, b.getBuffer(c.tipo), luz, OverlayTexture.NO_OVERLAY);
            if (c.luzDe(g).visible) c.luzDe(g).render(pila, b.getBuffer(c.luz), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, k, k, k, 1);
            pila.popPose();
        }
    }

    private static ModelPart miembro(PlayerModel<?> m, String g) {
        return switch (g) { case "torso" -> m.body; case "brazo_d" -> m.rightArm; case "brazo_i" -> m.leftArm; case "pierna_d" -> m.rightLeg; default -> m.leftLeg; };
    }

    private static Nube.Paso paso(Vista v, AbstractClientPlayer p, float parcial, float edad) {
        Nube.Paso w = new Nube.Paso();
        w.edad = edad;
        w.metal = .5F;
        w.vive = 1.2F;
        // La grieta se nota en las junturas, y lo que anda prestado falta en la costra.
        w.fuerza = .25F + .8F * MascaraViva.manto(p).luz(parcial) + v.grieta() * .08F;
        w.falta = v.prestados() * .05F;
        return w;
    }

    private static void costra(PlayerModel<?> m, PoseStack pila, Vista v, AbstractClientPlayer p, float parcial, float edad, int luz) {
        Nube n = Nube.costra();
        Nube.Paso w = paso(v, p, parcial, edad);
        boolean[] z = com.codecinis.armadura.Traje.zonas(p, 42);
        for (String g : n.grupos.keySet()) if (g.startsWith("pierna") ? z[2] || z[3] : z[1]) n.pinta(pila, miembro(m, g), g, luz, w);
    }

    /** La capa se dibuja en el mundo, no en el cuerpo: cuelga de los hombros y llega despues que el. */
    public static void alTerminarJugador(RenderPlayerEvent.Post e) {
        if (!(e.getEntity() instanceof AbstractClientPlayer p) || p.isInvisible() || p.isSpectator() || p.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) > 1600 || !VistaSoberano.de(p).es()) return;
        if (!com.codecinis.armadura.Traje.lleva(p, net.minecraft.world.entity.EquipmentSlot.CHEST, 42) || com.codecinis.client.cuerpos.VistaCuerpos.de(p.getId()) != null || p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() instanceof net.minecraft.world.item.ElytraItem) return;
        long desde = Reloj.empieza();
        float t = e.getPartialTick();
        MascaraViva.manto(p).capa(e.getPoseStack(), e.getMultiBufferSource(), p.getPosition(t), t, p.tickCount + t, e.getPackedLight(), Mth.rotLerp(t, p.yBodyRotO, p.yBodyRot));
        if (Granos.hay()) Nube.vuelca(e.getMultiBufferSource());
        Reloj.termina(desde);
    }

    static void dibuja(Cajas c, PoseStack pila, MultiBufferSource b, int luz) {
        c.todo.render(pila, b.getBuffer(c.tipo), luz, OverlayTexture.NO_OVERLAY);
        c.brillo.render(pila, b.getBuffer(c.luz), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    /** Antes de dibujar a un jugador con la materia afuera se oculta su brazo derecho: la capa lo dibuja apuntando. */
    public static void alDibujarJugador(RenderPlayerEvent.Pre e) {
        if (MateriaViva.de(e.getEntity(), e.getPartialTick()) == null || !VistaSoberano.de(e.getEntity()).es()) return;
        e.getRenderer().getModel().rightArm.visible = false;
        e.getRenderer().getModel().rightSleeve.visible = false;
    }

    private static HumanoidModel<AbstractClientPlayer> manoCascara;
    private static PlayerModel<AbstractClientPlayer> manoAncha, manoFina;

    /**
     * En primera persona, con la mano vacía: el brazo con su armadura de arena y, cuando sale, la materia. Se dibuja en
     * el lugar exacto del brazo de Minecraft, con sus mismos pasos, así no depende de quién dibuje el brazo de siempre.
     */
    public static void alDibujarMano(RenderHandEvent e) {
        long desde = Reloj.empieza();
        AbstractClientPlayer p = Minecraft.getInstance().player;
        if (p != null && e.getHand() == InteractionHand.MAIN_HAND && (e.getItemStack().isEmpty() || com.codecinis.manos.Manos.es(e.getItemStack()) && e.getSwingProgress() > 0) && !p.isInvisible() && p.getMainArm() == HumanoidArm.RIGHT) {
            Vista v = VistaSoberano.de(p);
            if (v.es()) {
                PoseStack pila = e.getPoseStack();
                pila.pushPose();
                // Los mismos pasos con que Minecraft coloca el brazo derecho vacío.
                float golpe = e.getSwingProgress(), raiz = Mth.sqrt(golpe);
                pila.translate(-.3F * Mth.sin(raiz * Mth.PI) + .64000005F, .4F * Mth.sin(raiz * Mth.TWO_PI) - .6F + e.getEquipProgress() * -.6F,
                        -.4F * Mth.sin(golpe * Mth.PI) - .71999997F);
                pila.mulPose(Axis.YP.rotationDegrees(45));
                pila.mulPose(Axis.YP.rotationDegrees(Mth.sin(raiz * Mth.PI) * 70));
                pila.mulPose(Axis.ZP.rotationDegrees(Mth.sin(golpe * golpe * Mth.PI) * -20));
                pila.translate(-1, 3.6F, 3.5F);
                pila.mulPose(Axis.ZP.rotationDegrees(120));
                pila.mulPose(Axis.XP.rotationDegrees(200));
                pila.mulPose(Axis.YP.rotationDegrees(-135));
                pila.translate(5.6F, 0, 0);
                brazoPropio(pila, e.getMultiBufferSource(), e.getPackedLight(), p, v, e.getPartialTick());
                pila.popPose();
                e.setCanceled(true);
            }
        }
        Reloj.termina(desde);
    }

    private static void brazoPropio(PoseStack pila, MultiBufferSource b, int luz, AbstractClientPlayer p, Vista v, float parcial) {
        EntityModelSet modelos = Minecraft.getInstance().getEntityModels();
        if (manoCascara == null) {
            manoCascara = new HumanoidModel<>(modelos.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
            manoAncha = new PlayerModel<>(modelos.bakeLayer(ModelLayers.PLAYER), false);
            manoFina = new PlayerModel<>(modelos.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
        MateriaViva.Salida s = MateriaViva.de(p, parcial);
        float delgado = s == null ? 1 : 1 - DELGADO * s.apunta(s.edad(parcial));
        PlayerModel<AbstractClientPlayer> piel = "slim".equals(p.getModelName()) ? manoFina : manoAncha;
        ModelPart[] partes = {piel.rightArm, piel.rightSleeve, manoCascara.rightArm};
        for (ModelPart parte : partes) {
            // Igual que el brazo de siempre en primera persona, pero más delgado mientras la materia está afuera.
            parte.resetPose();
            parte.zRot = .1F;
            parte.xScale = parte.zScale = delgado;
            parte.visible = true;
        }
        piel.rightArm.render(pila, b.getBuffer(RenderType.entitySolid(p.getSkinTextureLocation())), luz, OverlayTexture.NO_OVERLAY);
        if (p.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE)) {
            piel.rightSleeve.render(pila, b.getBuffer(RenderType.entityTranslucent(p.getSkinTextureLocation())), luz, OverlayTexture.NO_OVERLAY);
        }
        if (Granos.cuerpos()) {
            Nube.costraFina().pinta(pila, manoCascara.rightArm, "brazo_d", luz, paso(v, p, parcial, p.tickCount + parcial));
            Nube.vuelca(b);
        } else manoCascara.rightArm.render(pila, b.getBuffer(ARENA[v.paso()]), luz, OverlayTexture.NO_OVERLAY);
        manoCascara.rightArm.xScale = manoCascara.rightArm.zScale = 1;
        pila.pushPose();
        manoCascara.rightArm.translateAndRotate(pila);
        MateriaViva.brazo(pila, b, luz, p, parcial, true);
        pila.popPose();
    }

    /** Evento del mod. */
    public static void capas(EntityRenderersEvent.AddLayers e) {
        for (String piel : e.getSkins()) if (e.getSkin(piel) instanceof PlayerRenderer r) r.addLayer(new CapaSoberano(r, e.getEntityModels()));
    }
}
