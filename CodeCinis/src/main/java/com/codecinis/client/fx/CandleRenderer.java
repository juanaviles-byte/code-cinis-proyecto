package com.codecinis.client.fx;

import com.codecinis.magic.CandleLightBlockEntity;
import com.codecinis.magic.CandleLights;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * La luz de Candil: una llama que nace pequeña, crece, respira durante sus tres minutos y al final se encoge. Es un solo
 * dibujo animado, sin partículas mientras dura. Hay a lo más tres por jugador.
 */
public final class CandleRenderer implements BlockEntityRenderer<CandleLightBlockEntity> {
    /** Ticks que tardan en juntarse las motas claras del lugar: la llama nace cuando llegan. */
    public static final int ARRIVAL = 12;
    private static final float GROW = 9;
    private static final float FADE = 30;
    /** Cada cuánto se repite la respiración: sus dos vaivenes calzan justo en 200π ticks. */
    private static final double BEAT = 200 * Math.PI;
    /** Ticks que tardan tres llamas en ponerse al mismo compás. */
    private static final float JOIN = 40;
    /** Las últimas llamas dibujadas: dónde, cuándo, y cuánto va cada una al compás de las otras. */
    private static final int SEEN = 8;
    private final int[] seenX = new int[SEEN];
    private final int[] seenY = new int[SEEN];
    private final int[] seenZ = new int[SEEN];
    private final long[] seenAt = new long[SEEN];
    private final double[] drawn = new double[SEEN];
    private final float[] blend = new float[SEEN];

    {
        java.util.Arrays.fill(seenAt, Long.MIN_VALUE);
    }

    private final Matrix3f up = new Matrix3f();
    /** Los dos giros de la llama, guardados: no se crea ninguno nuevo en cada cuadro. */
    private final org.joml.Quaternionf turn = new org.joml.Quaternionf();
    private final org.joml.Quaternionf lean = new org.joml.Quaternionf();

    @Override
    public void render(CandleLightBlockEntity light, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int overlay) {
        long started = Fx.timed ? System.nanoTime() : 0;
        draw(light, partialTick, pose, buffers);
        if (Fx.timed) {
            Fx.nanos += System.nanoTime() - started;
        }
    }

    private void draw(CandleLightBlockEntity light, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        if (light.getLevel() == null) {
            return;
        }
        long now = light.getLevel().getGameTime();
        float age = now - light.born() + partialTick - ARRIVAL;
        boolean weak = light.getBlockState().hasProperty(CandleLights.WEAK) && light.getBlockState().getValue(CandleLights.WEAK);
        float left = light.born() + (weak ? com.codecinis.magic.Spells.WEAK_CANDLE_TICKS : CandleLights.LIFETIME) - now - partialTick;
        int style = Fx.styleFor(com.codecinis.client.libro.Library.aspectOf(light.uses()));
        if (age < 0) {
            return;
        }
        float grow = age < GROW ? overshoot(age / GROW) : 1;
        float fade = left < FADE ? Math.max(0, left / FADE) * (0.82F + 0.18F * Mth.sin(left * 1.9F)) : 1;
        // Cada llama respira a su propio ritmo, según dónde está.
        float phase = Math.floorMod(light.getBlockPos().getX() * 31 + light.getBlockPos().getZ() * 17 + light.getBlockPos().getY() * 7, 97);
        float breathe = 1 + 0.06F * Mth.sin((age + phase) * 0.11F) + 0.03F * Mth.sin((age + phase) * 0.37F + 1);
        float together = together(light.getBlockPos(), now, partialTick);
        if (together > 0) {
            // Tres en triángulo: dejan su ritmo y respiran con el mismo reloj, el del mundo.
            float beat = (float) ((now + (double) partialTick) % BEAT);
            breathe = Mth.lerp(together, breathe, 1 + 0.06F * Mth.sin(beat * 0.11F) + 0.03F * Mth.sin(beat * 0.37F + 1));
        }
        // Al nacer da un respingo; con más fuerza, el respingo es mayor. La luz débil es más chica.
        float pop = age < GROW * 2 ? 1 + 0.22F * style * Mth.sin(Mth.PI * age / (GROW * 2)) : 1;
        float size = grow * fade * pop * (weak ? 0.6F : 1);
        if (size <= 0.01F) {
            return;
        }
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(Fx.TEXTURE));
        pose.pushPose();
        pose.translate(0.5F, 0.36F, 0.5F);
        // El juego oscurece lo que no mira hacia arriba, aunque brille: todo se dibuja como si mirara al cielo.
        up.set(pose.last().normal());

        // El halo: un resplandor suave que mira a la cámara. Poco, para no encandilar.
        pose.pushPose();
        pose.mulPose(camera.rotation());
        float halo = 0.46F * size * (0.96F + 0.08F * Mth.sin((age + phase) * 0.19F))
                * (style == 2 && age < 14 ? 1 + 0.7F * (1 - age / 14) : 1);
        quad(out, pose, -halo, -halo + 0.12F, halo, halo + 0.12F, Fx.HALO, 0, 0.5F * fade);
        pose.popPose();

        // La llama: de pie, gira hacia los lados para seguir a quien mira. Vista desde muy arriba o muy abajo quedaría de
        // canto y casi no se vería: ahí se inclina hasta ponerse de frente.
        float width = 0.15F * size * (2 - breathe);
        float height = 0.6F * size * breathe;
        float middle = height / 2 - 0.14F * size;
        Vec3 eye = camera.getPosition();
        BlockPos at = light.getBlockPos();
        double dx = eye.x - (at.getX() + 0.5);
        double dy = eye.y - (at.getY() + 0.36 + middle);
        double dz = eye.z - (at.getZ() + 0.5);
        float steep = (float) (Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
        float tilt = Mth.clamp((Math.abs(steep) - 30) / 30, 0, 1);
        pose.translate(0, middle, 0);
        pose.mulPose(turn.rotationY(-camera.getYRot() * Mth.DEG_TO_RAD));
        pose.mulPose(lean.rotationX(steep * tilt * Mth.DEG_TO_RAD));
        int frame = Math.floorMod((int) ((age + phase) / 3), 4);
        quad(out, pose, -width, -height / 2, width, height / 2, Fx.FLAME, frame, 1);
        pose.popPose();
    }

    /**
     * Cuánto respira esta llama al compás de otras dos, de 0 a 1. Cada llama anota dónde y cuándo se dibujó; con eso, sin
     * mirar el mundo, se sabe si tres forman un triángulo de lados parecidos (el más largo, a lo más un 40 % mayor que el
     * más corto, y ninguno de más de ocho bloques). Son ocho casillas y unas restas por llama dibujada.
     */
    private float together(BlockPos at, long now, float partialTick) {
        int mine = -1;
        int oldest = 0;
        for (int i = 0; i < SEEN; i++) {
            if (seenAt[i] != Long.MIN_VALUE && seenX[i] == at.getX() && seenY[i] == at.getY() && seenZ[i] == at.getZ()) {
                mine = i;
                break;
            }
            if (seenAt[i] < seenAt[oldest]) {
                oldest = i;
            }
        }
        if (mine < 0) {
            mine = oldest;
            seenX[mine] = at.getX();
            seenY[mine] = at.getY();
            seenZ[mine] = at.getZ();
            blend[mine] = 0;
            seenAt[mine] = Long.MIN_VALUE;
        }
        // Cuánto pasó desde su dibujo anterior: con eso se acerca de a poco, a la misma velocidad con muchos o pocos cuadros.
        double time = now + (double) partialTick;
        float passed = seenAt[mine] == Long.MIN_VALUE ? 0 : (float) Mth.clamp(time - drawn[mine], 0, 2);
        seenAt[mine] = now;
        drawn[mine] = time;
        boolean triangle = false;
        for (int a = 0; a < SEEN && !triangle; a++) {
            if (a == mine || !recent(a, now)) {
                continue;
            }
            int first = side(mine, a);
            for (int b = a + 1; b < SEEN && !triangle; b++) {
                if (b == mine || !recent(b, now)) {
                    continue;
                }
                int second = side(mine, b);
                int third = side(a, b);
                int longest = Math.max(first, Math.max(second, third));
                int shortest = Math.min(first, Math.min(second, third));
                triangle = shortest > 0 && longest <= 64 && longest <= 2 * shortest;
            }
        }
        blend[mine] = Mth.approach(blend[mine], triangle ? 1 : 0, passed / JOIN);
        return blend[mine];
    }

    /** Esa llama se dibujó hace poco. Fuera de la vista no se dibuja: se la recuerda dos segundos. */
    private boolean recent(int i, long now) {
        return seenAt[i] != Long.MIN_VALUE && Math.abs(now - seenAt[i]) <= JOIN;
    }

    /** El lado entre dos llamas anotadas, al cuadrado. */
    private int side(int a, int b) {
        int x = seenX[a] - seenX[b];
        int y = seenY[a] - seenY[b];
        int z = seenZ[a] - seenZ[b];
        return x * x + y * y + z * z;
    }

    /** Crece, se pasa un poco y vuelve: nace con un pequeño respingo. */
    private static float overshoot(float t) {
        float back = t - 1;
        return 1 + 2.70158F * back * back * back + 1.70158F * back * back;
    }

    private void quad(VertexConsumer out, PoseStack pose, float x0, float y0, float x1, float y1, int[] sprite, int frame,
            float alpha) {
        float u0 = (sprite[0] + frame * sprite[2] + 0.02F) / Fx.SHEET_SIZE;
        float u1 = (sprite[0] + (frame + 1) * sprite[2] - 0.02F) / Fx.SHEET_SIZE;
        float v0 = (sprite[1] + 0.02F) / Fx.SHEET_SIZE;
        float v1 = (sprite[1] + sprite[3] - 0.02F) / Fx.SHEET_SIZE;
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = up;
        vertex(out, matrix, normal, x0, y0, u0, v1, alpha);
        vertex(out, matrix, normal, x1, y0, u1, v1, alpha);
        vertex(out, matrix, normal, x1, y1, u1, v0, alpha);
        vertex(out, matrix, normal, x0, y1, u0, v0, alpha);
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Matrix3f normal, float x, float y, float u, float v, float alpha) {
        out.vertex(matrix, x, y, 0).color(1, 1, 1, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0)
                .normal(normal, 0, 1, 0).endVertex();
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}
