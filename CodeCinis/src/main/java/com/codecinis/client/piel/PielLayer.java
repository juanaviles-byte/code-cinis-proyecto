package com.codecinis.client.piel;

import com.codecinis.core.piel.Arma;
import com.codecinis.core.piel.Armadura;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderArmEvent;

/**
 * La segunda piel sobre el jugador. El avance no se calcula: son 16 dibujos hechos, y el número de partes puestas elige uno.
 * Por eso cubrirse, abrirse con un golpe y darle piel al arma son la misma cosa. Cuesta dos dibujos por jugador, y tres con arma.
 */
public final class PielLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final int PASOS = 16;
    private static final RenderType[] PIEL = new RenderType[PASOS], VENAS = new RenderType[PASOS];
    private static final RenderType ARMA = RenderType.entityCutoutNoCull(textura("arma"));
    private static final Map<PlayerRenderer, PielLayer> CAPAS = new WeakHashMap<>();
    private static boolean enMano;

    static {
        for (int i = 0; i < PASOS; i++) {
            PIEL[i] = RenderType.entityCutoutNoCull(textura(String.format("piel_%02d", i)));
            VENAS[i] = RenderType.entityCutoutNoCull(textura(String.format("venas_%02d", i)));
        }
    }

    private static ResourceLocation textura(String nombre) {
        return ResourceLocation.fromNamespaceAndPath("codecinis", "textures/piel/" + nombre + ".png");
    }

    private final HumanoidModel<AbstractClientPlayer> cenida, caparazon;
    private final ModelPart armas;

    public PielLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> padre, EntityModelSet modelos) {
        super(padre);
        cenida = new HumanoidModel<>(modelos.bakeLayer(ModelosPiel.CENIDA));
        caparazon = new HumanoidModel<>(modelos.bakeLayer(ModelosPiel.CAPARAZON));
        cenida.hat.visible = caparazon.hat.visible = false;
        armas = modelos.bakeLayer(ModelosPiel.ARMAS);
    }

    /** Paso que corresponde a lo cubierto; −1 si no hay piel. */
    static int paso(float cubre) {
        return cubre <= 0 ? -1 : Math.min(PASOS - 1, (int) (cubre * PASOS));
    }

    /**
     * Con la piel puesta, si el libro cerrado se dibuja en un marco de la espalda. En {@code false} no se dibuja: ni flota al
     * costado ni va en la espalda. Abierto se ve igual que siempre.
     */
    public static final boolean LIBRO_EN_LA_ESPALDA = true;
    /** Desde qué paso la piel ya llegó a la espalda y tiene el marco del libro. */
    private static final int CON_MARCO = 7;

    /** Hasta dónde sobresale la espalda de esa armadura, en bloques desde el eje del cuerpo. */
    private static float fondo(Armadura a) {
        return (a == Armadura.CAPARAZON ? 4.2f : 2.3f) / 16;
    }

    /** Dónde descansa el libro en la espalda de ese jugador, en bloques desde el eje del cuerpo; 0 si no lleva la piel puesta. */
    public static float espalda(AbstractClientPlayer jugador) {
        VistaPiel v = VistaPiel.DE.apply(jugador);
        return paso(v.cubre()) < CON_MARCO || !com.codecinis.armadura.Traje.lleva(jugador, net.minecraft.world.entity.EquipmentSlot.CHEST, 43) ? 0 : fondo(v.armadura());
    }

    private HumanoidModel<AbstractClientPlayer> modelo(Armadura a) {
        return a == Armadura.CAPARAZON ? caparazon : cenida;
    }

    private static void placas(HumanoidModel<?> m, int paso) {
        if (m.body.hasChild("peto")) {
            m.body.getChild("cierre").visible = false;
            m.body.getChild("peto").visible = paso >= 5;
            m.body.getChild("concha").visible = paso >= 7;
            m.rightArm.getChild("hombro").visible = m.leftArm.getChild("hombro").visible = paso >= 8;
            m.rightLeg.getChild("rodilla").visible = m.leftLeg.getChild("rodilla").visible = paso >= 11;
        }
    }

    @Override
    public void render(PoseStack pila, MultiBufferSource buffers, int luz, AbstractClientPlayer jugador, float a, float b, float parcial, float c, float d, float e) {
        long desde = com.codecinis.client.soberano.Reloj.empieza();
        pinta(pila, buffers, luz, jugador, parcial);
        com.codecinis.client.soberano.Reloj.termina(desde);
    }

    private void pinta(PoseStack pila, MultiBufferSource buffers, int luz, AbstractClientPlayer jugador, float parcial) {
        boolean[] z = com.codecinis.armadura.Traje.zonas(jugador, 43); com.codecinis.client.ingeniero.DibujoTraje.ZONA = z;
        com.codecinis.client.ingeniero.VistaTraje.V conGranos = com.codecinis.client.ingeniero.VistaTraje.conGranos(jugador);
        if (conGranos != null && !jugador.isInvisible()) com.codecinis.client.ingeniero.DibujoTraje.SER = jugador.getId();
        if (conGranos != null && !jugador.isInvisible()) com.codecinis.client.ingeniero.DibujoTraje.capa(conGranos, getParentModel(), pila, buffers, luz, parcial, jugador.tickCount + parcial);
        VistaPiel v = VistaPiel.DE.apply(jugador);
        int paso = paso(v.cubre());
        if (paso < 0 || jugador.isInvisible()) return;
        HumanoidModel<AbstractClientPlayer> m = modelo(v.armadura());
        getParentModel().copyPropertiesTo(m);
        placas(m, paso);
        m.head.visible = m.hat.visible = z[0]; m.body.visible = m.rightArm.visible = m.leftArm.visible = z[1]; m.rightLeg.visible = m.leftLeg.visible = z[2] || z[3];
        if (conGranos == null) {
            m.renderToBuffer(pila, buffers.getBuffer(PIEL[paso]), luz, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            venas(m, pila, buffers, paso, v.alRojo());
        }
        if (LIBRO_EN_LA_ESPALDA && paso >= CON_MARCO && z[1]) {
            pila.pushPose();
            getParentModel().body.translateAndRotate(pila);
            pila.translate(0, 0, fondo(v.armadura()));
            armas.getChild(ModelosPiel.MARCO).render(pila, buffers.getBuffer(ARMA), luz, OverlayTexture.NO_OVERLAY);
            pila.popPose();
        }
        if (v.arma() != null && v.arma().lista() && v.crece() > 0) {
            pila.pushPose();
            getParentModel().rightArm.translateAndRotate(pila);
            arma(pila, buffers, luz, v);
            pila.popPose();
        }
    }

    /** Las placas del Caparazón no llevan venas, solo el cierre sobre el peto. Al rojo, se dibujan blancas con el destello de daño del juego. */
    private static void venas(HumanoidModel<?> m, PoseStack pila, MultiBufferSource buffers, int paso, boolean alRojo) {
        placas(m, -1);
        if (m.body.hasChild("cierre")) m.body.getChild("cierre").visible = paso >= 5;
        m.renderToBuffer(pila, buffers.getBuffer(VENAS[paso]), LightTexture.FULL_BRIGHT, blancas(alRojo), 1, 1, 1, 1);
    }

    private static int blancas(boolean alRojo) {
        return OverlayTexture.pack(OverlayTexture.u(alRojo ? .8f : 0), OverlayTexture.v(false));
    }

    /** Sale del antebrazo estirándose y se pone al rojo tiñendo el mismo dibujo. */
    private void arma(PoseStack pila, MultiBufferSource buffers, int luz, VistaPiel v) {
        float t = v.crece();
        pila.pushPose();
        pila.translate(0, 5 / 16f * (1 - t), 0);
        pila.scale(.7f + .3f * t, t, .7f + .3f * t);
        boolean r = v.alRojo();
        ModelPart a = armas.getChild(v.arma().id());
        if (a.hasChild(ModelosPiel.MUEVE)) {
            ModelPart m = a.getChild(ModelosPiel.MUEVE);
            m.yScale = v.arma() == Arma.ESPADA ? v.estira() : 1;
            m.yRot = v.arma() == Arma.TALADRO ? v.giro() : 0;
        }
        a.render(pila, buffers.getBuffer(ARMA), r ? LightTexture.FULL_BRIGHT : luz, OverlayTexture.NO_OVERLAY, 1, r ? .62f : 1, r ? .34f : 1, 1);
        pila.popPose();
    }

    /** En primera persona el juego dibuja solo el brazo: se dibuja igual y encima va la piel. */
    public static void alDibujarBrazo(RenderArmEvent e) {
        long desde = com.codecinis.client.soberano.Reloj.empieza();
        pintaBrazo(e);
        com.codecinis.client.soberano.Reloj.termina(desde);
    }

    private static void pintaBrazo(RenderArmEvent e) {
        if (enMano || e.getArm() != HumanoidArm.RIGHT) return;
        AbstractClientPlayer jugador = e.getPlayer();
        VistaPiel v = VistaPiel.DE.apply(jugador);
        int paso = paso(v.cubre());
        if (paso < 0 || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(jugador) instanceof PlayerRenderer pr)) return;
        PielLayer capa = CAPAS.get(pr);
        if (capa == null) return;
        enMano = true;
        // El brazo de siempre lo dibuja el juego, con piel o sin ella: su tiempo no es de la piel y no se le cuenta.
        long antes = System.nanoTime();
        try {
            pr.renderRightHand(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), jugador);
        } finally {
            enMano = false;
            com.codecinis.client.soberano.Reloj.nanos -= System.nanoTime() - antes;
        }
        HumanoidModel<AbstractClientPlayer> m = capa.modelo(v.armadura());
        ModelPart brazo = m.rightArm;
        brazo.copyFrom(pr.getModel().rightArm);
        placas(m, paso);
        if (brazo.hasChild("hombro")) brazo.getChild("hombro").visible = false;
        PoseStack pila = e.getPoseStack();
        com.codecinis.client.ingeniero.VistaTraje.V conGranos = com.codecinis.client.ingeniero.VistaTraje.conGranos(jugador);
        if (conGranos != null) com.codecinis.client.ingeniero.DibujoTraje.brazo(jugador, conGranos, brazo, pila, e.getMultiBufferSource(), e.getPackedLight(), Minecraft.getInstance().getFrameTime());
        else {
            brazo.render(pila, e.getMultiBufferSource().getBuffer(PIEL[paso]), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
            brazo.render(pila, e.getMultiBufferSource().getBuffer(VENAS[paso]), LightTexture.FULL_BRIGHT, blancas(v.alRojo()));
        }
        if (v.arma() != null && v.arma().lista() && v.crece() > 0) {
            pila.pushPose();
            brazo.translateAndRotate(pila);
            capa.arma(pila, e.getMultiBufferSource(), e.getPackedLight(), v);
            pila.popPose();
        }
        e.setCanceled(true);
    }

    /** Eventos del mod: {@code modBus.addListener}. */
    public static void formas(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(ModelosPiel.CENIDA, ModelosPiel::cenida);
        e.registerLayerDefinition(ModelosPiel.CAPARAZON, ModelosPiel::caparazon);
        e.registerLayerDefinition(ModelosPiel.ARMAS, ModelosPiel::armas);
    }

    public static void capas(EntityRenderersEvent.AddLayers e) {
        com.codecinis.client.ingeniero.DibujoTraje.prepara(e.getEntityModels());
        for (String piel : e.getSkins()) {
            PlayerRenderer r = e.getSkin(piel);
            if (r == null) continue;
            PielLayer capa = new PielLayer(r, e.getEntityModels());
            r.addLayer(capa);
            CAPAS.put(r, capa);
        }
    }
}
