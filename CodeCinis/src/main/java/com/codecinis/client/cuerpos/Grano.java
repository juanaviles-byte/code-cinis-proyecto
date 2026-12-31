package com.codecinis.client.cuerpos;

import com.codecinis.client.fx.Fx;
import com.codecinis.client.granos.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Un grano suelto: un cuadrado de un color, como los pixeles del juego. Cae o sube y se achica. Sin textura. */
public final class Grano extends Particle {
    private static final ParticleRenderType CUADROS = new ParticleRenderType() {
        @Override public void begin(BufferBuilder b, TextureManager t) {
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            redondo = false;
            if (redondo) {
                RenderSystem.setShader(Nube::sueltos);
                b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP);
                return;
            }
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        }
        @Override public void end(Tesselator t) { t.end(); }
        @Override public String toString() { return "codecinis_granos"; }
    };
    private static boolean redondo;
    private static final Vector3f ESQUINA = new Vector3f();
    private final float tamano;
    private final boolean brilla;

    private Grano(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, int color, float tamano, float cae, int dura, boolean brilla) {
        super(l, x, y, z);
        xd = vx;
        yd = vy;
        zd = vz;
        rCol = (color >> 16 & 255) / 255F;
        gCol = (color >> 8 & 255) / 255F;
        bCol = (color & 255) / 255F;
        gravity = cae;
        lifetime = dura;
        friction = .92F;
        hasPhysics = cae > 0;
        this.tamano = tamano;
        this.brilla = brilla;
    }

    /** Respeta el ajuste de partículas del juego: en «Mínimas» no sale ninguno de adorno. */
    public static void suelta(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, int color, float tamano, float cae, int dura, boolean brilla) {
        if (Fx.frills()) Minecraft.getInstance().particleEngine.add(new Grano(l, x, y, z, vx, vy, vz, color, tamano, cae, dura, brilla));
    }

    @Override public void render(VertexConsumer b, Camera c, float parcial) {
        float px = (float) (Mth.lerp(parcial, xo, x) - c.getPosition().x), py = (float) (Mth.lerp(parcial, yo, y) - c.getPosition().y), pz = (float) (Mth.lerp(parcial, zo, z) - c.getPosition().z);
        float k = Nube.PIXEL, luz = 1;
        if (!brilla) {
            int n = getLightColor(parcial);
            luz = Math.max(.18F, Math.max(n >> 4 & 15, n >> 20 & 15) / 15F);
        }
        for (int i = 0; i < 4; i++) {
            ESQUINA.set(i < 2 ? -k : k, i == 0 || i == 3 ? -k : k, 0).rotate(c.rotation()).add(px, py, pz);
            if (redondo) b.vertex(ESQUINA.x, ESQUINA.y, ESQUINA.z).color(rCol * luz, gCol * luz, bCol * luz, 1).uv(i < 2 ? -1 : 1, i == 0 || i == 3 ? -1 : 1).uv2(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT).endVertex();
            else b.vertex(ESQUINA.x, ESQUINA.y, ESQUINA.z).color(rCol * luz, gCol * luz, bCol * luz, 1).endVertex();
        }
    }

    @Override public ParticleRenderType getRenderType() { return CUADROS; }
}
