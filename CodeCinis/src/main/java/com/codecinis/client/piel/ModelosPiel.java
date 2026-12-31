package com.codecinis.client.piel;

import com.codecinis.core.piel.Arma;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/** Las formas. La piel es el mismo cuerpo, un poco más grueso; el Caparazón suma placas. Las armas nacen del antebrazo. */
public final class ModelosPiel {
    public static final ModelLayerLocation CENIDA = capa("cenida"), CAPARAZON = capa("caparazon"), ARMAS = capa("armas");

    /** La parte del arma que se mueve sola, y a qué altura del brazo empieza la hoja. */
    static final String MUEVE = "mueve", MARCO = "marco";
    private static final float HOJA_EN = 10;

    private ModelosPiel() {
    }

    private static ModelLayerLocation capa(String nombre) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("codecinis", "piel"), nombre);
    }

    public static LayerDefinition cenida() {
        return LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(.28f), false), 64, 64);
    }

    public static LayerDefinition caparazon() {
        MeshDefinition m = PlayerModel.createMesh(new CubeDeformation(.55f), false);
        PartDefinition r = m.getRoot(), torso = r.getChild("body");
        CubeDeformation g = new CubeDeformation(.2f);
        torso.addOrReplaceChild("peto", CubeListBuilder.create().texOffs(18, 18).addBox(-4.4f, .6f, -3.6f, 8.8f, 5.4f, 1.4f, g), PartPose.ZERO);
        torso.addOrReplaceChild("concha", CubeListBuilder.create().texOffs(18, 18).addBox(-4.2f, .2f, 2.2f, 8.4f, 9.4f, 1.8f, g), PartPose.ZERO);
        torso.addOrReplaceChild("cierre", CubeListBuilder.create().texOffs(22, 21).addBox(-1, 1.6f, -4.1f, 2, 4, 1), PartPose.ZERO);
        for (int s = -1; s <= 1; s += 2) {
            PartDefinition brazo = r.getChild(s < 0 ? "right_arm" : "left_arm");
            float x = s < 0 ? -4.4f : -.8f;
            brazo.addOrReplaceChild("hombro", CubeListBuilder.create().texOffs(18, 18).addBox(x, -3.3f, -3, 5.2f, 3.6f, 6, g), PartPose.ZERO);
            r.getChild(s < 0 ? "right_leg" : "left_leg").addOrReplaceChild("rodilla", CubeListBuilder.create().texOffs(18, 18).addBox(-1.8f, 4.2f, -3.2f, 3.6f, 3, 1, g), PartPose.ZERO);
        }
        return LayerDefinition.create(m, 64, 64);
    }

    /** Coordenadas del brazo derecho: la mano está en y = 10 y el arma sigue hacia abajo. */
    public static LayerDefinition armas() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition r = m.getRoot();
        // La hoja y la punta del taladro van aparte, colgadas de su arma: una se estira y la otra gira.
        CubeListBuilder espada = CubeListBuilder.create(), filo = CubeListBuilder.create();
        espada.texOffs(0, 0).addBox(-3.4f, 5, -2.4f, 4.8f, 5.6f, 4.8f);
        float[][] hoja = {{10, 5, 4.4f}, {15, 5, 3.6f}, {20, 4, 2.6f}, {24, 3, 1.4f}};
        for (float[] h : hoja) {
            filo.texOffs(0, 4).addBox(-1.5f, h[0] - HOJA_EN, -h[2] / 2, 1, h[1], h[2]);
            filo.texOffs(0, 24).addBox(-1.3f, h[0] - HOJA_EN, -h[2] / 2 - .7f, .6f, h[1], .8f);
        }
        r.addOrReplaceChild(Arma.ESPADA.id(), espada, PartPose.ZERO).addOrReplaceChild(MUEVE, filo, PartPose.offset(0, HOJA_EN, 0));
        r.addOrReplaceChild(Arma.MAZO.id(), CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.4f, 4, -2.4f, 4.8f, 7, 4.8f)
                .texOffs(0, 4).addBox(-2.2f, 11, -1.2f, 2.4f, 5, 2.4f)
                .texOffs(0, 0).addBox(-4.5f, 15, -3.5f, 7, 7, 7)
                .texOffs(32, 24).addBox(-4.7f, 18, -3.7f, 7.4f, 1, 7.4f)
                .texOffs(0, 24).addBox(-3.5f, 21.8f, -2.5f, 5, 1.2f, 5), PartPose.ZERO);
        r.addOrReplaceChild(Arma.BALLESTA.id(), CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.4f, 4, -2.4f, 4.8f, 7, 4.8f)
                .texOffs(0, 4).addBox(-1.8f, 9, -3.4f, 1.6f, 8, 1.6f)
                .texOffs(0, 0).addBox(-7, 13, -3.6f, 12, 1.4f, 1.8f)
                .texOffs(0, 0).addBox(-9, 11, -3.4f, 2.4f, 2.6f, 1.4f)
                .texOffs(0, 0).addBox(4.6f, 11, -3.4f, 2.4f, 2.6f, 1.4f)
                .texOffs(32, 24).addBox(-1.4f, 9, -4.2f, .8f, 9, .8f), PartPose.ZERO);
        CubeListBuilder taladro = CubeListBuilder.create().texOffs(0, 0).addBox(-3.6f, 4, -2.6f, 5.2f, 6, 5.2f).texOffs(32, 24).addBox(-3.8f, 9.6f, -2.8f, 5.6f, .8f, 5.6f), punta = CubeListBuilder.create();
        for (int i = 0; i < 5; i++) {
            float a = 5 - i;
            punta.texOffs(0, i % 2 == 0 ? 0 : 24).addBox(-a / 2, 10.4f + i * 2.2f, -a / 2, a, 2.2f, a);
        }
        // El marco donde descansa el libro, pegado a la espalda: dos rieles, dos topes y un cierre encendido.
        r.addOrReplaceChild(MARCO, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, .8f, 0, .8f, 9.4f, 1.6f)
                .texOffs(0, 0).addBox(3.2f, .8f, 0, .8f, 9.4f, 1.6f)
                .texOffs(0, 4).addBox(-3.2f, .8f, 0, 6.4f, .8f, 1.6f)
                .texOffs(0, 4).addBox(-3.2f, 9.4f, 0, 6.4f, .8f, 1.6f)
                .texOffs(32, 24).addBox(-.8f, 9.2f, .3f, 1.6f, 1.2f, 1.6f), PartPose.ZERO);
        r.addOrReplaceChild(Arma.TALADRO.id(), taladro, PartPose.ZERO).addOrReplaceChild(MUEVE, punta, PartPose.offset(-1, 0, 0));
        return LayerDefinition.create(m, 64, 32);
    }
}
