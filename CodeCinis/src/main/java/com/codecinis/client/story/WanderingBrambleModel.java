package com.codecinis.client.story;

import com.codecinis.CodeCinis;
import com.codecinis.beast.WanderingBramble;
import com.codecinis.story.Wind;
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
 * El cuerpo de la Zarza Errante: un nudo bajo de raíces oscuras con tres gotas de ámbar, seis matas de pasto que lo tapan,
 * cuatro raíces tendidas en el suelo y dos flores blancas medio escondidas. Quieta, el pasto se mece apenas con el viento
 * y el nudo respira. Cuando alguien se acerca, el pasto se inclina contra el viento. Al atrapar, las raíces se levantan.
 * Dónde va cada pieza en la textura (64 por 32) está también en tools/lobo/dibujar.py.
 */
public final class WanderingBrambleModel extends EntityModel<WanderingBramble> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "zarza_errante"), "main");
    private static final int BLADES = 6;
    private static final int ROOTS = 4;
    /** Dónde nace cada mata (x, z) y cuánto está girada. */
    private static final float[][] BLADE_AT = {{-3, -3, 0.4F}, {3, -2, -0.5F}, {-2, 3, 1.2F}, {3, 3, 2.0F}, {0, 0, 0.8F}, {0, -4, 1.6F}};

    private final ModelPart root;
    private final ModelPart knot;
    private final ModelPart[] stems = new ModelPart[BLADES];
    private final ModelPart[] roots = new ModelPart[ROOTS];
    /** La hoja que mira de reojo. */
    private final ModelPart peeker;

    public WanderingBrambleModel(ModelPart root) {
        this.root = root;
        knot = root.getChild("nudo");
        for (int i = 0; i < BLADES; i++) {
            stems[i] = root.getChild("mata_" + i);
        }
        for (int i = 0; i < ROOTS; i++) {
            roots[i] = root.getChild("raiz_" + i);
        }
        peeker = stems[5].getChild("hoja");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("nudo", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -5, -4, 8, 5, 8)
                .texOffs(52, 0).addBox(-3, -6, 1, 1, 1, 1)
                .texOffs(52, 0).addBox(2, -6, -3, 1, 1, 1)
                .texOffs(52, 0).addBox(1, -6, 3, 1, 1, 1), PartPose.offset(0, 24, 0));
        root.addOrReplaceChild("flores", CubeListBuilder.create()
                .texOffs(52, 4).addBox(-6.5F, -1, 1, 2, 1, 2)
                .texOffs(52, 4).addBox(4, -1, -3, 2, 1, 2), PartPose.offset(0, 24, 0));
        for (int i = 0; i < BLADES; i++) {
            // La mata se inclina desde su pie, sin girar; la hoja, dentro, lleva el giro. Así todas se inclinan hacia el mismo lado.
            PartDefinition stem = root.addOrReplaceChild("mata_" + i, CubeListBuilder.create(), PartPose.offset(BLADE_AT[i][0], 24, BLADE_AT[i][1]));
            stem.addOrReplaceChild("hoja", CubeListBuilder.create().texOffs(0, 13).addBox(-4, -10, 0, 8, 10, 0),
                    PartPose.rotation(0, BLADE_AT[i][2], 0));
        }
        for (int i = 0; i < ROOTS; i++) {
            float turn = Mth.HALF_PI * i + Mth.PI / 4;
            root.addOrReplaceChild("raiz_" + i, CubeListBuilder.create().texOffs(32, 0).addBox(-0.5F, -1, 0, 1, 1, 8),
                    PartPose.offsetAndRotation(Mth.sin(turn) * 3.5F, 24, Mth.cos(turn) * 3.5F, 0, turn, 0));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(WanderingBramble bramble, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean stirring = bramble.isStirring();
        // Mirada de frente y sin un golpe, se hace la planta: tiesa, con el pasto a favor del viento y sin mecerse.
        float still = bramble.posing(age - (int) age);
        knot.yScale = 1 + Mth.sin(age * (stirring ? 0.16F : 0.07F)) * (stirring ? 0.1F : 0.05F) * (1 - still);
        for (int i = 0; i < BLADES; i++) {
            // Positivo: contra el viento. Negativo y suave: a favor, como cualquier pasto.
            float lean = stirring ? Mth.lerp(still, 0.45F + 0.12F * Mth.sin(age * 0.5F + i * 1.7F), -0.08F)
                    : -(0.08F + 0.05F * Mth.sin(age * 0.05F + i * 1.7F));
            stems[i].zRot = -lean * (float) Wind.X;
            stems[i].xRot = -lean * (float) Wind.Z;
        }
        if (still > 0) {
            // Y mira de reojo: una sola hoja se da vuelta un instante y vuelve a su lugar.
            float glance = Mth.sin(age * 0.35F);
            peeker.yRot += still * 0.7F * Math.max(0, glance - 0.6F) / 0.4F;
        }
        float lash = bramble.lash(age - (int) age);
        for (int i = 0; i < ROOTS; i++) {
            roots[i].visible = i < bramble.roots();
            // Tendidas en el suelo; al atrapar se levantan de golpe y vuelven a caer.
            roots[i].xRot = lash * 1.3F + (stirring ? (Mth.sin(age * 0.3F + i) * 0.05F + 0.05F) * (1 - still) : 0);
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        root.render(pose, buffer, light, overlay, red, green, blue, alpha);
    }
}
