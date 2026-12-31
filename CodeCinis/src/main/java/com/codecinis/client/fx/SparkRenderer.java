package com.codecinis.client.fx;

import com.codecinis.client.libro.Library;
import com.codecinis.magic.SparkEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;

/**
 * Chispa en vuelo: una semilla de brasa ({@link Semilla}). Sale de donde flota el libro y en seis bloques se pone en la
 * línea de la mira, sin cambiar adónde pega. Por donde pasa suelta ceniza ({@link Fx#sparkAfter}).
 */
public final class SparkRenderer extends EntityRenderer<SparkEntity> {
    /** Bloques que tarda en ponerse en la línea de la mira. */
    private static final float SETTLE = 6;
    private static final Vector3f FROM = new Vector3f();
    private static final Vector3f TO = new Vector3f();

    public SparkRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** Cuánto se corre el dibujo respecto de donde está de verdad: a la izquierda, abajo y un poco adelante de quien lanza. */
    static void offset(Entity owner, float far, Vector3f out) {
        float keep = owner == null ? 0 : Mth.clamp(1 - far / SETTLE, 0, 1);
        float turn = owner == null ? 0 : owner.getYRot() * Mth.DEG_TO_RAD;
        out.set((Mth.cos(turn) * 0.42F - Mth.sin(turn) * 0.2F) * keep, -0.3F * keep, (Mth.sin(turn) * 0.42F + Mth.cos(turn) * 0.2F) * keep);
    }

    /** Una vez por tick, mientras vuela: deja el rastro del tramo que acaba de recorrer. */
    public static void after(SparkEntity spark, double fromX, double fromY, double fromZ, double before, double now) {
        if (!(spark.level() instanceof ClientLevel level)) {
            return;
        }
        Semilla.vuela(spark);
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
        // La dibuja Semilla, despues de las criaturas.
    }

    @Override
    public ResourceLocation getTextureLocation(SparkEntity spark) {
        return Fx.TEXTURE;
    }
}
