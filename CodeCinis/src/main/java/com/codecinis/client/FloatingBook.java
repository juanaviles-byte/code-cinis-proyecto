package com.codecinis.client;

import com.codecinis.CodeCinis;
import com.codecinis.client.libro.Actor;
import com.codecinis.client.libro.Ease;
import com.codecinis.client.libro.Pose;
import com.codecinis.client.libro.Tomo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Dibuja el libro junto a quien juega, sin ninguna entidad. Guardado flota cerrado al costado izquierdo y en
 * primera persona no se ve; activo viene a un costado, abierto, bajo la línea de la vista. A los demás jugadores se les
 * dibuja el suyo, tal como lo cuenta el servidor ({@link RemoteBooks}).
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class FloatingBook {
    /** Bloques por píxel del libro: en primera persona, a un metro y medio de los ojos; en tercera, junto al cuerpo. */
    private static final float FIRST_SCALE = 0.021F;
    private static final float THIRD_SCALE = 0.024F;
    /** A dónde van los ejes del libro (ancho, hacia quien lee y del pie a la cabeza) en cada espacio. */
    public static final Quaternionf OPEN_VIEW = basis(-1, 0, 0, 0, 0, 1, 0, 1, 0);
    public static final Quaternionf CLOSED_VIEW = basis(0, 0, 1, 1, 0, 0, 0, 1, 0);
    private static final Quaternionf OPEN_BODY = basis(1, 0, 0, 0, 0, 1, 0, -1, 0);
    private static final Quaternionf CLOSED_BODY = basis(0, 0, 1, -1, 0, 0, 0, -1, 0);

    /** Solo para medir cuánto cuesta dibujarlo. */
    public static boolean hidden;
    private static boolean drawnThisFrame;
    private static final Pose POSE = new Pose();
    private static final Quaternionf FROM = new Quaternionf();
    private static final Quaternionf TO = new Quaternionf();
    private static final Matrix3f NORMAL = new Matrix3f();
    private static final Vector3f VECTOR = new Vector3f();

    private FloatingBook() {
    }

    /** El de quien juega: puede llevar otro libro aunque el suyo no esté en su lugar. */
    private static Actor actor0() {
        return LiveBook.ACTOR;
    }

    public static Quaternionf basis(float xx, float xy, float xz, float yx, float yy, float yz, float zx, float zy, float zz) {
        return new Quaternionf().setFromNormalized(new Matrix3f(xx, xy, xz, yx, yy, yz, zx, zy, zz));
    }

    static void attach(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new Layer(renderer));
            }
        }
    }

    @SubscribeEvent
    public static void onFrame(TickEvent.RenderTickEvent event) {
        drawnThisFrame = false;
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (drawnThisFrame || hidden || minecraft.player == null || !ClientBook.isCarried() && actor0().otro.isEmpty() || minecraft.player.isSpectator()) {
            return;
        }
        drawnThisFrame = true;
        Actor actor = LiveBook.ACTOR;
        Tomo tomo = actor.tomo();
        float partial = event.getPartialTick();
        Pose p = actor.pose(partial, POSE);
        p.lift = LiveBook.lift(partial);
        // Con la clase nueva, si el portador desoye el aviso de la máscara el libro se cierra y se da vuelta.
        p.open *= 1 - com.codecinis.client.soberano.VistaSoberano.cierra(partial);
        // Arrimado se asoma aunque esté guardado; abierto, se acerca un poco a quien lo lleva. Nunca llega al centro de la vista.
        float peek = Math.max(p.near, LiveBook.hide(partial) * 0.7F);
        if (tomo == null || p.open <= 0 && peek <= 0.01F && p.shake < 0) {
            return;
        }
        float lean = LiveBook.lean(partial);
        float enter = Ease.SALE.apply(Ease.window(p.open, 0, 0.6F));
        float turn = Ease.SUAVE.apply(Ease.window(p.open, 0.05F, 0.7F));
        float bob = Mth.sin(p.time * 1.6F) * 0.012F * (1 - 0.6F * p.dull);
        float recoil = p.cast >= 0 ? 0.045F * Mth.sin(Mth.PI * Math.min(1, p.cast * 1.6F)) : 0;
        // Al negarse se aparta: se va un poco hacia afuera y hacia abajo.
        float away = Pose.refusal(p.refuse) * enter;
        float x = Mth.lerp(enter, Mth.lerp(peek, -1.8F, -1.22F), -1.02F + 0.05F * lean + 0.09F * p.near);
        float y = Mth.lerp(enter, Mth.lerp(peek, -1.1F, -0.7F), -0.5F + 0.02F * lean) + bob - 0.09F * p.dull * enter;
        float z = Mth.lerp(enter, -1.3F, -1.38F + 0.08F * p.near) + recoil;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // Mientras desconfía, o si hoy lo trataron mal, flota un poco más lejos y de lado.
        float aloof = LiveBook.aloof(partial) * enter;
        pose.translate(x - 0.07F * away - 0.16F * aloof, y - 0.06F * away, z - 0.22F * aloof);
        // Con la clase nueva el libro responde a la máscara: se adelanta y gira hacia el peligro. Si no la lleva, todo da cero.
        float ahead = com.codecinis.client.soberano.VistaSoberano.adelanta(partial);
        pose.translate(0.34F * ahead, 0.06F * ahead, 0.12F * ahead);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-com.codecinis.client.soberano.VistaSoberano.giroDelLibro(partial) * 0.55F
                + 160 * com.codecinis.client.soberano.VistaSoberano.cierra(partial)));
        FROM.rotationY(30 * Mth.DEG_TO_RAD).rotateX(-12 * Mth.DEG_TO_RAD).rotateZ(8 * Mth.DEG_TO_RAD).mul(CLOSED_VIEW);
        TO.rotationY((24 + 6 * lean) * Mth.DEG_TO_RAD).rotateX((-46 + 16 * p.dull) * Mth.DEG_TO_RAD).mul(OPEN_VIEW);
        pose.mulPose(FROM.slerp(TO, turn));
        shake(pose, p);
        pose.scale(FIRST_SCALE, FIRST_SCALE, FIRST_SCALE);
        pose.translate(0, -Mth.lerp(turn, 8, 1.5F), -10);
        orient(pose, p, 0, 0.3F, -1);
        tomo.render(pose, event.getMultiBufferSource(), lit(event.getPackedLight(), actor, p), p);
        pose.popPose();
    }

    /**
     * Al recuperar la Brasa se sacude la ceniza: un temblor corto sobre su propio eje. Al negarse dice que no: dos
     * vaivenes lentos y amplios, cerrado.
     */
    public static void shake(PoseStack pose, Pose p) {
        if (p.shake >= 0) {
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(p.shake * Mth.PI * 6) * 12 * (1 - p.shake)));
        }
        if (p.refuse >= 0) {
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(p.refuse * Mth.PI * 4) * 22 * Pose.refusal(p.refuse)));
        }
    }

    /**
     * Le dice a la pose, en el espacio del libro, hacia dónde queda el suelo y hacia dónde se mira. Así las cintas cuelgan
     * de verdad y las brasas salen hacia donde mira quien lanza.
     */
    public static void orient(PoseStack pose, Pose p, float aimX, float aimY, float aimZ) {
        NORMAL.set(pose.last().normal());
        float pitch = Minecraft.getInstance().gameRenderer.getMainCamera().getXRot() * Mth.DEG_TO_RAD;
        NORMAL.transformTranspose(VECTOR.set(0, -Mth.cos(pitch), -Mth.sin(pitch))).normalize();
        p.gravityX = VECTOR.x;
        p.gravityY = VECTOR.y;
        p.gravityZ = VECTOR.z;
        NORMAL.transformTranspose(VECTOR.set(aimX, aimY, aimZ)).normalize();
        p.aimX = VECTOR.x;
        p.aimY = VECTOR.y;
        p.aimZ = VECTOR.z;
    }

    /** El libro nunca queda a oscuras: su Brasa lo deja leerse en una cueva. Sin Brasa se apaga. */
    private static int lit(int light, Actor actor, Pose p) {
        int own = Math.round(7 + 4 * actor.emberLeft * (1 - p.dull) - 3 * p.dull);
        return LightTexture.pack(Math.max(LightTexture.block(light), own), LightTexture.sky(light));
    }

    /** En tercera persona: cerrado al costado izquierdo, o abierto al frente, de cara a quien lo lleva. */
    private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        /** Píxeles de páginas en cada grosor, como en {@code TomoBuilder}: la tapa de atrás queda justo contra la espalda. */
        private static final float[] PAGES = {1.2F, 2.4F, 4, 5.4F, 8.6F};
        private final Pose pose = new Pose();

        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
            // El libro propio, o el de otro jugador tal como lo cuenta el servidor.
            boolean mine = player == Minecraft.getInstance().player;
            Actor other = mine ? null : RemoteBooks.actor(player.getId());
            if (hidden || com.codecinis.metal.client.ConectaMetal.cubre(player.getId()) && (!mine || !ClientBook.isActive()) || player.isInvisible() || player.isSpectator() || (mine ? !ClientBook.isCarried() && actor0().otro.isEmpty() : other == null)) {
                return;
            }
            Actor actor = mine ? LiveBook.ACTOR : other;
            Tomo tomo = actor.tomo();
            if (tomo == null) {
                return;
            }
            Pose p = actor.pose(partialTick, pose);
            p.lift = mine ? LiveBook.lift(partialTick) : 0;
            float enter = Ease.SUAVE.apply(Ease.window(p.open, 0, 0.7F));
            float near = mine ? Math.max(p.near, LiveBook.hide(partialTick)) : p.near;
            float bob = Mth.sin(p.time * 1.6F) * 0.03F * (1 - 0.6F * p.dull);
            float back = enter > 0 ? 0 : com.codecinis.client.piel.PielLayer.espalda(player);
            if (back > 0 && !com.codecinis.client.piel.PielLayer.LIBRO_EN_LA_ESPALDA) {
                return;
            }
            stack.pushPose();
            if (back > 0) {
                // Con la segunda piel puesta no flota: descansa en su marco, pegado a la espalda, y se mueve con el cuerpo.
                getParentModel().body.translateAndRotate(stack);
                stack.translate(0, 5.5F / 16, back + (PAGES[actor.otro.isEmpty() ? Mth.clamp(actor.thickness, 1, 5) - 1 : 3] / 2 + 1) * THIRD_SCALE);
                stack.mulPose(CLOSED_BODY);
                shake(stack, p);
                stack.scale(THIRD_SCALE, THIRD_SCALE, THIRD_SCALE);
                stack.translate(0, -8, -10);
                orient(stack, p, 0, 0, 0);
                p.aimX = 0;
                p.aimY = -0.8F;
                p.aimZ = 0.6F;
                tomo.render(stack, buffers, lit(light, actor, p), p);
                stack.popPose();
                return;
            }
            // Aquí el eje Y apunta hacia abajo, el frente del jugador es -Z y su izquierda es +X.
            // Guardado flota al costado izquierdo, a la altura del brazo; activo pasa al frente y se abre.
            // Quien lleva la clase nueva tiene el brazo y el hombro más anchos: el libro activo se le aparta, para no
            // meterse en ellos, y gira un poco hacia donde mira la máscara.
            float wide = com.codecinis.client.soberano.VistaSoberano.de(player).es() ? enter : 0;
            stack.translate(Mth.lerp(enter, 0.68F - 0.1F * near, 0.52F) + 0.22F * wide, Mth.lerp(enter, 0.3F - 0.05F * near, 0.3F) + bob + 0.1F * p.dull
                    - 0.06F * wide, Mth.lerp(enter, 0.04F, -0.6F) - 0.2F * wide);
            if (mine && wide > 0) {
                stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(com.codecinis.client.soberano.VistaSoberano.giroDelLibro(partialTick) * 0.6F * wide));
            }
            FROM.rotationY(-38 * Mth.DEG_TO_RAD).rotateZ(8 * Mth.DEG_TO_RAD).mul(CLOSED_BODY);
            TO.rotationY(-34 * Mth.DEG_TO_RAD).rotateX((34 - 14 * p.dull) * Mth.DEG_TO_RAD).mul(OPEN_BODY);
            stack.mulPose(FROM.slerp(TO, enter));
            shake(stack, p);
            stack.scale(THIRD_SCALE, THIRD_SCALE, THIRD_SCALE);
            stack.translate(0, -Mth.lerp(enter, 8, 1.5F), -10);
            // Las brasas salen hacia delante de quien lee, que es el lado de las tapas.
            orient(stack, p, 0, 0, 0);
            p.aimX = 0;
            p.aimY = -0.8F;
            p.aimZ = 0.6F;
            tomo.render(stack, buffers, lit(light, actor, p), p);
            stack.popPose();
        }
    }
}
