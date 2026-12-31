package com.codecinis.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Un dibujo propio de los efectos: un recorte de la hoja, animado por cuadros, que crece o se achica, se apaga y cae o
 * flota. Mira a la cámara o se pega a una cara de bloque. No choca con nada, para no costar.
 */
public final class FxParticle extends Particle {
    private static final Quaternionf TURN = new Quaternionf();
    private static final Vector3f CORNER = new Vector3f();

    private final int u;
    private final int v;
    private final int width;
    private final int height;
    private int frames = 1;
    /** Si es mayor que cero, los cuadros se repiten cada tantos ticks; si no, se reparten en la vida del dibujo. */
    private int frameTicks;
    private float sizeFrom = 0.1F;
    private float sizeTo = 0.1F;
    private float alphaFrom = 1;
    private float alphaTo = 1;
    private float drag = 0.96F;
    private float spin;
    /** La cara a la que se pega; si es cero, mira a la cámara. */
    private float nx;
    private float ny;
    private float nz;
    /** Una cinta tendida a lo largo de una dirección, como la línea de Chispa: su eje y la mitad de su grosor. */
    private float ax;
    private float ay;
    private float az;
    private float thick;
    /** La cinta no se adelgaza de lejos ni de cerca: para las ondas de Llamado, que son anchas. */
    private boolean band;
    /** Tendido en el suelo, con el largo hacia esa dirección: el abanico de Aliento de Brasa, los surcos, las huellas. */
    private float gx;
    private float gz;
    /** Acompaña a esa criatura: se mueve lo mismo que ella. Así las gotas de Rocío siguen a quien sana. */
    private net.minecraft.world.entity.Entity anchor;
    private double anchorX;
    private double anchorY;
    private double anchorZ;
    /** Si es mayor que cero, llega a su tamaño y a su brillo finales en esos ticks y ahí se queda: la nube que se hincha. */
    private int settleTicks;
    /** Si es mayor que cero, se desvanece en sus últimos ticks. */
    private int fadeTicks;

    FxParticle(ClientLevel level, double x, double y, double z, int[] sprite) {
        super(level, x, y, z);
        this.u = sprite[0];
        this.v = sprite[1];
        this.width = sprite[2];
        this.height = sprite[3];
        this.hasPhysics = false;
        this.gravity = 0;
        this.lifetime = 10;
        this.roll = this.oRoll = level.random.nextFloat() * Mth.TWO_PI;
    }

    FxParticle life(int ticks, int delay) {
        lifetime = ticks;
        age = -delay;
        return this;
    }

    FxParticle frames(int count, int everyTicks) {
        frames = count;
        frameTicks = everyTicks;
        return this;
    }

    FxParticle size(float from, float to) {
        sizeFrom = from;
        sizeTo = to;
        return this;
    }

    FxParticle alpha(float from, float to) {
        alphaFrom = from;
        alphaTo = to;
        return this;
    }

    FxParticle move(double vx, double vy, double vz, float gravity, float drag) {
        xd = vx;
        yd = vy;
        zd = vz;
        this.gravity = gravity;
        this.drag = drag;
        return this;
    }

    FxParticle spin(float perTick) {
        spin = perTick;
        return this;
    }

    FxParticle upright() {
        roll = oRoll = 0;
        return this;
    }

    FxParticle onFace(float x, float y, float z) {
        nx = x;
        ny = y;
        nz = z;
        return upright();
    }

    /** Tendido a lo largo de esa dirección: el tamaño pasa a ser la mitad del largo, y el grosor es fijo. */
    FxParticle along(double x, double y, double z, float halfThickness) {
        double length = Math.sqrt(x * x + y * y + z * z);
        if (length > 1.0E-6) {
            ax = (float) (x / length);
            ay = (float) (y / length);
            az = (float) (z / length);
            thick = halfThickness;
        }
        return upright();
    }

    /** Echado sobre el suelo, con su largo hacia esa dirección. El frente del dibujo es su lado izquierdo. */
    FxParticle ground(double x, double z) {
        double length = Math.sqrt(x * x + z * z);
        if (length > 1.0E-6) {
            gx = (float) (x / length);
            gz = (float) (z / length);
        }
        return onFace(0, 1, 0);
    }

    /** Crece y toma su brillo en esos ticks, se queda así, y se desvanece en los últimos {@code fade}. Para lo que dura mucho. */
    FxParticle settle(int ticks, int fade) {
        settleTicks = ticks;
        fadeTicks = fade;
        return this;
    }

    /** Como {@link #along}, pero con su ancho entero siempre: una banda que avanza de frente, como una onda. */
    FxParticle band(double x, double y, double z, float halfWidth) {
        band = true;
        return along(x, y, z, halfWidth);
    }

    /** Derecho, pero inclinado ese ángulo y sin girar: los tallos de un ramillete. */
    FxParticle tilt(float angle) {
        roll = oRoll = angle;
        return this;
    }

    /** Se mueve junto con esa criatura mientras viva. */
    FxParticle follow(net.minecraft.world.entity.Entity entity) {
        anchor = entity;
        anchorX = entity.getX();
        anchorY = entity.getY();
        anchorZ = entity.getZ();
        return this;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        if (anchor != null) {
            if (anchor.isRemoved()) {
                anchor = null;
            } else {
                x += anchor.getX() - anchorX;
                y += anchor.getY() - anchorY;
                z += anchor.getZ() - anchorZ;
                anchorX = anchor.getX();
                anchorY = anchor.getY();
                anchorZ = anchor.getZ();
            }
        }
        if (age <= 0) {
            return;
        }
        yd -= 0.04 * gravity;
        x += xd;
        y += yd;
        z += zd;
        xd *= drag;
        yd *= drag;
        zd *= drag;
        roll += spin;
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        if (age < 0) {
            return;
        }
        float life = Mth.clamp((age + partialTick) / lifetime, 0, 1);
        float grown = settleTicks > 0 ? Mth.clamp((age + partialTick) / settleTicks, 0, 1) : life;
        float size = Mth.lerp(grown, sizeFrom, sizeTo);
        float alpha = Mth.lerp(grown, alphaFrom, alphaTo);
        if (fadeTicks > 0) {
            alpha *= Mth.clamp((lifetime - age - partialTick) / fadeTicks, 0, 1);
        }
        if (alpha <= 0.01F || size <= 0) {
            return;
        }
        int frame = frameTicks > 0 ? (age / frameTicks) % frames : Math.min(frames - 1, (int) (life * frames));
        float u0 = (u + frame * width + 0.02F) / Fx.SHEET_SIZE;
        float u1 = (u + (frame + 1) * width - 0.02F) / Fx.SHEET_SIZE;
        float v0 = (v + 0.02F) / Fx.SHEET_SIZE;
        float v1 = (v + height - 0.02F) / Fx.SHEET_SIZE;
        Vec3 eye = camera.getPosition();
        float px = (float) (Mth.lerp(partialTick, xo, x) - eye.x);
        float py = (float) (Mth.lerp(partialTick, yo, y) - eye.y);
        float pz = (float) (Mth.lerp(partialTick, zo, z) - eye.z);
        float distance = Mth.sqrt(px * px + py * py + pz * pz);
        if (thick > 0) {
            // Una cinta: el largo sigue su eje y el ancho se pone de frente a quien mira.
            float sx = py * az - pz * ay;
            float sy = pz * ax - px * az;
            float sz = px * ay - py * ax;
            float side = sx * sx + sy * sy + sz * sz;
            if (side < 1.0E-6F) {
                // Viene justo de frente: se vería como un punto. Se le da el ancho hacia arriba.
                sx = 0;
                sy = 1;
                sz = 0;
                side = 1;
            }
            float wide = (band ? thick : Math.min(thick, distance * 0.03F)) * Mth.invSqrt(side);
            sx *= wide;
            sy *= wide;
            sz *= wide;
            float fx = ax * size;
            float fy = ay * size;
            float fz = az * size;
            vertex(buffer, px + fx + sx, py + fy + sy, pz + fz + sz, u0, v0, alpha);
            vertex(buffer, px + fx - sx, py + fy - sy, pz + fz - sz, u0, v1, alpha);
            vertex(buffer, px - fx - sx, py - fy - sy, pz - fz - sz, u1, v1, alpha);
            vertex(buffer, px - fx + sx, py - fy + sy, pz - fz + sz, u1, v0, alpha);
            return;
        }
        // De cerca nunca tapa la vista ni encandila: su tamaño en pantalla tiene tope.
        boolean lying = gx != 0 || gz != 0;
        if (!lying) {
            size = Math.min(size, distance * (nx != 0 || ny != 0 || nz != 0 ? 0.42F : 0.26F));
        }
        float tall = size * height / width;
        if (nx != 0 || ny != 0 || nz != 0) {
            // Pegado a la cara: dos direcciones sobre ella.
            float ax;
            float ay;
            float az;
            if (lying) {
                ax = gx;
                ay = 0;
                az = gz;
            } else if (Math.abs(ny) > 0.9F) {
                ax = 1;
                ay = 0;
                az = 0;
            } else {
                float inverse = Mth.invSqrt(nx * nx + nz * nz);
                ax = -nz * inverse;
                ay = 0;
                az = nx * inverse;
            }
            float bx = ny * az - nz * ay;
            float by = nz * ax - nx * az;
            float bz = nx * ay - ny * ax;
            vertex(buffer, px - ax * size - bx * tall, py - ay * size - by * tall, pz - az * size - bz * tall, u1, v1, alpha);
            vertex(buffer, px - ax * size + bx * tall, py - ay * size + by * tall, pz - az * size + bz * tall, u1, v0, alpha);
            vertex(buffer, px + ax * size + bx * tall, py + ay * size + by * tall, pz + az * size + bz * tall, u0, v0, alpha);
            vertex(buffer, px + ax * size - bx * tall, py + ay * size - by * tall, pz + az * size - bz * tall, u0, v1, alpha);
            return;
        }
        TURN.set(camera.rotation());
        float angle = Mth.lerp(partialTick, oRoll, roll);
        if (angle != 0) {
            TURN.rotateZ(angle);
        }
        corner(buffer, -1, -1, size, tall, px, py, pz, u1, v1, alpha);
        corner(buffer, -1, 1, size, tall, px, py, pz, u1, v0, alpha);
        corner(buffer, 1, 1, size, tall, px, py, pz, u0, v0, alpha);
        corner(buffer, 1, -1, size, tall, px, py, pz, u0, v1, alpha);
    }

    private static void corner(VertexConsumer buffer, float x, float y, float size, float tall, float px, float py, float pz, float u,
            float v, float alpha) {
        CORNER.set(x * size, y * tall, 0).rotate(TURN);
        vertex(buffer, px + CORNER.x, py + CORNER.y, pz + CORNER.z, u, v, alpha);
    }

    private static void vertex(VertexConsumer buffer, float x, float y, float z, float u, float v, float alpha) {
        buffer.vertex(x, y, z).uv(u, v).color(1, 1, 1, alpha).uv2(0xF000F0).endVertex();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return Fx.SHEET;
    }
}
