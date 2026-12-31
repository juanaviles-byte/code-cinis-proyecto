package com.codecinis.client.fx;

import com.codecinis.client.libro.Library;
import com.codecinis.magic.SparkEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Chispa en vuelo: una línea roja, corta y muy rápida. Nada más: ni núcleo, ni luz redonda, ni resplandor. Sale de donde
 * flota el libro y en seis bloques se pone en la línea de la mira: así se ve cruzar el centro de la pantalla sin cambiar
 * adónde pega. Por donde pasa deja un rastro que se enfría ({@link Fx#sparkAfter}).
 */
public final class SparkRenderer extends EntityRenderer<SparkEntity> {
    private static final float LENGTH = 1.5F;
    private static final float HALF_WIDTH = 0.045F;
    /** Bloques que tarda en ponerse en la línea de la mira. */
    private static final float SETTLE = 6;
    private static final Vector3f FROM = new Vector3f();
    private static final Vector3f TO = new Vector3f();
    private final Vector3f head = new Vector3f();
    private final Vector3f tail = new Vector3f();
    private final Vector3f side = new Vector3f();

    public SparkRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** Cuánto se corre el dibujo respecto de donde está de verdad: a la izquierda, abajo y un poco adelante de quien lanza. */
    private static void offset(Entity owner, float far, Vector3f out) {
        float keep = owner == null ? 0 : Mth.clamp(1 - far / SETTLE, 0, 1);
        float turn = owner == null ? 0 : owner.getYRot() * Mth.DEG_TO_RAD;
        out.set((Mth.cos(turn) * 0.42F - Mth.sin(turn) * 0.2F) * keep, -0.3F * keep, (Mth.sin(turn) * 0.42F + Mth.cos(turn) * 0.2F) * keep);
    }

    /** Una vez por tick, mientras vuela: deja el rastro del tramo que acaba de recorrer. */
    public static void after(SparkEntity spark, double fromX, double fromY, double fromZ, double before, double now) {
        if (!(spark.level() instanceof ClientLevel level)) {
            return;
        }
        Entity owner = spark.getOwner();
        offset(owner, (float) before, FROM);
        offset(owner, (float) now, TO);
        double lift = spark.getBbHeight() / 2;
        Fx.use(Fx.styleFor(Library.aspectOf(spark.uses())));
        Fx.sparkAfter(level, fromX + FROM.x, fromY + lift + FROM.y, fromZ + FROM.z, spark.getX() + TO.x, spark.getY() + lift + TO.y,
                spark.getZ() + TO.z, spark.isWeak(), before);
    }

    @Override
    public void render(SparkEntity spark, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        long started = Fx.timed ? System.nanoTime() : 0;
        draw(spark, partialTick, pose, buffers);
        if (Fx.timed) {
            Fx.nanos += System.nanoTime() - started;
        }
    }

    private void draw(SparkEntity spark, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        float far = spark.travelled(partialTick);
        Vec3 motion = spark.getDeltaMovement();
        if (far <= 0.05F || motion.lengthSqr() < 0.01) {
            return;
        }
        int style = Fx.styleFor(Library.aspectOf(spark.uses()));
        float length = Math.min(LENGTH * (spark.isWeak() ? 0.6F : 1 + 0.2F * style), far);
        Entity owner = spark.getOwner();
        Vec3 way = motion.normalize();
        offset(owner, far, head);
        offset(owner, far - length, tail);
        tail.sub((float) way.x * length, (float) way.y * length, (float) way.z * length);
        // El ancho se pone de frente a quien mira.
        Vec3 eye = entityRenderDispatcher.camera.getPosition();
        double lift = spark.getBbHeight() / 2;
        float px = (float) (Mth.lerp(partialTick, spark.xo, spark.getX()) - eye.x) + head.x;
        float py = (float) (Mth.lerp(partialTick, spark.yo, spark.getY()) + lift - eye.y) + head.y;
        float pz = (float) (Mth.lerp(partialTick, spark.zo, spark.getZ()) - eye.z) + head.z;
        side.set(head).sub(tail);
        side.set(py * side.z - pz * side.y, pz * side.x - px * side.z, px * side.y - py * side.x);
        if (side.lengthSquared() < 1.0E-6F) {
            side.set(0, 1, 0);
        }
        side.normalize().mul(HALF_WIDTH * (spark.isWeak() ? 0.7F : 1 + 0.15F * style));

        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(Fx.TEXTURE));
        pose.pushPose();
        pose.translate(0, lift, 0);
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        float u0 = (Fx.LINE[0] + 0.02F) / Fx.SHEET_SIZE;
        float u1 = (Fx.LINE[0] + Fx.LINE[2] - 0.02F) / Fx.SHEET_SIZE;
        float v0 = (Fx.LINE[1] + 0.02F) / Fx.SHEET_SIZE;
        float v1 = (Fx.LINE[1] + Fx.LINE[3] - 0.02F) / Fx.SHEET_SIZE;
        // La punta, al rojo blanco, va adelante; hacia atrás se angosta y pasa a ceniza.
        vertex(out, matrix, normal, head.x + side.x, head.y + side.y, head.z + side.z, u0, v0);
        vertex(out, matrix, normal, head.x - side.x, head.y - side.y, head.z - side.z, u0, v1);
        vertex(out, matrix, normal, tail.x - side.x, tail.y - side.y, tail.z - side.z, u1, v1);
        vertex(out, matrix, normal, tail.x + side.x, tail.y + side.y, tail.z + side.z, u1, v0);
        pose.popPose();
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Matrix3f normal, float x, float y, float z, float u, float v) {
        // El juego oscurece lo que no mira hacia arriba, aunque brille: se dibuja como si mirara al cielo.
        out.vertex(matrix, x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0)
                .normal(normal, 0, 1, 0).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(SparkEntity spark) {
        return Fx.TEXTURE;
    }
}
