package com.codecinis.client.story;

import com.codecinis.CodeCinis;
import com.codecinis.beast.CinisWolf;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * El cuerpo del Lobo de Cinis, hecho con las piezas de Minecraft: cabeza con hocico y orejas, tronco con la cresta que
 * arde, cuatro patas y cola. Cojea de la pata trasera derecha, se echa y gruñe con la cabeza baja. Dónde va cada pieza en
 * la textura (64 por 32) está también en tools/lobo/dibujar.py.
 */
public final class CinisWolfModel extends EntityModel<CinisWolf> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "lobo_de_cinis"), "main");
    /** Cuánto baja el cuerpo al echarse, en píxeles del modelo. */
    private static final float LIE_DOWN = 5;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart frontRight;
    private final ModelPart frontLeft;
    private final ModelPart hindRight;
    private final ModelPart hindLeft;

    public CinisWolfModel(ModelPart root) {
        this.root = root;
        head = root.getChild("cabeza");
        body = root.getChild("tronco");
        tail = root.getChild("cola");
        frontRight = root.getChild("pata_delantera_derecha");
        frontLeft = root.getChild("pata_delantera_izquierda");
        hindRight = root.getChild("pata_trasera_derecha");
        hindLeft = root.getChild("pata_trasera_izquierda");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("cabeza", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3, -3, -4, 6, 6, 4)
                .texOffs(0, 10).addBox(-1.5F, 0, -7, 3, 3, 3)
                .texOffs(46, 0).addBox(-3, -5, -2, 2, 2, 1)
                .texOffs(46, 0).addBox(1, -5, -2, 2, 2, 1), PartPose.offset(0, 12, -6));
        root.addOrReplaceChild("tronco", CubeListBuilder.create()
                .texOffs(18, 14).addBox(-3, -3, -6, 6, 6, 12)
                .texOffs(21, 0).addBox(-1, -5, -5, 2, 2, 10), PartPose.offset(0, 14, 0));
        root.addOrReplaceChild("cola", CubeListBuilder.create().texOffs(56, 14).addBox(-1, 0, -1, 2, 8, 2),
                PartPose.offsetAndRotation(0, 12, 6, 0.9F, 0, 0));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 18).addBox(-1, 0, -1, 2, 8, 2);
        // La pata quemada tiene su propio trozo de textura.
        CubeListBuilder burnt = CubeListBuilder.create().texOffs(8, 18).addBox(-1, 0, -1, 2, 8, 2);
        root.addOrReplaceChild("pata_delantera_derecha", leg, PartPose.offset(-2, 16, -5));
        root.addOrReplaceChild("pata_delantera_izquierda", leg, PartPose.offset(2, 16, -5));
        root.addOrReplaceChild("pata_trasera_derecha", burnt, PartPose.offset(-2, 16, 5));
        root.addOrReplaceChild("pata_trasera_izquierda", leg, PartPose.offset(2, 16, 5));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(CinisWolf wolf, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float swing = Mth.cos(limbSwing * 0.6662F) * 1.2F * limbSwingAmount;
        frontRight.xRot = swing;
        frontLeft.xRot = -swing;
        hindLeft.xRot = swing;
        hindRight.xRot = -swing;
        tail.xRot = 0.9F + limbSwingAmount * 0.5F;
        tail.yRot = Mth.cos(age * 0.12F) * 0.15F;
        if (wolf.isLimping()) {
            // La pata quemada va recogida y casi no pisa; el cuerpo se hunde a cada paso.
            hindRight.xRot = 0.7F - swing * 0.2F;
            hindRight.y -= 1.5F;
            float dip = Math.abs(Mth.sin(limbSwing * 0.6662F)) * limbSwingAmount * 1.2F;
            body.y += dip;
            head.y += dip * 0.6F;
            body.zRot = -0.06F;
        }
        if (wolf.isLying()) {
            float breath = Mth.sin(age * 0.07F) * 0.3F;
            body.y += LIE_DOWN + breath;
            head.y += LIE_DOWN + 1 + breath;
            head.xRot += 0.25F;
            tail.y += LIE_DOWN;
            tail.xRot = 1.45F;
            for (ModelPart leg : new ModelPart[] {frontRight, frontLeft}) {
                leg.y += LIE_DOWN - 1;
                leg.xRot = -Mth.HALF_PI;
            }
            for (ModelPart leg : new ModelPart[] {hindRight, hindLeft}) {
                leg.y += LIE_DOWN - 1;
                leg.xRot = Mth.HALF_PI;
            }
            hindRight.y = hindLeft.y;
        }
        if (wolf.gesture() == CinisWolf.GROWL) {
            // Gruñe: cabeza baja, que tiembla, y la cola tiesa.
            head.xRot += 0.35F;
            head.y += 1;
            head.zRot = Mth.sin(age * 1.6F) * 0.04F;
            tail.xRot = 1.5F;
            tail.yRot = 0;
        } else if (wolf.gesture() == CinisWolf.STILL) {
            // Se queda quieto: orejas arriba, cola quieta.
            head.xRot -= 0.15F;
            tail.yRot = 0;
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        root.render(pose, buffer, light, overlay, red, green, blue, alpha);
    }
}
