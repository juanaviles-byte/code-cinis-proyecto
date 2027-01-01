package com.codecinis.client.animales;

import com.codecinis.client.calidad.Calidad;
import com.codecinis.core.animales.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.monster.*;

/** El animal de su tierra, encima del de siempre y con el mismo cuerpo: la piel, lo que brilla, lo que se le pego y lo que le crece. */
final class CapaAnimal<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation LANA = new ResourceLocation("textures/entity/sheep/sheep_fur.png"); static long nanos; static int dibujo; private static final Calco VIVO = new Calco();
    private final RenderLayerParent<T, M> padre; /** La lana va aparte, sobre la de siempre. */ private final SheepFurModel<Sheep> lana;
    CapaAnimal(RenderLayerParent<T, M> p, EntityModelSet m, boolean lana) { super(p); padre = p; this.lana = lana ? new SheepFurModel<>(m.bakeLayer(ModelLayers.SHEEP_FUR)) : null; }

    @Override @SuppressWarnings("unchecked") public void render(PoseStack s, MultiBufferSource b, int luz, T e, float an, float fu, float pa, float edad, float giro, float cabeza) {
        if (e.isInvisible() || !VistaAnimales.va()) return; VistaAnimales.Uno u = VistaAnimales.de(e); if (u == null || u.tierra == null) return; long t0 = System.nanoTime(); int golpe = LivingEntityRenderer.getOverlayCoords(e, e instanceof Creeper c ? blanco(c.getSwelling(pa)) : 0);
        try {
            if (lana != null) { Sheep o = (Sheep) e; if (o.isSheared() || o.hasCustomName() && "jeb_".equals(o.getName().getString())) return; ((EntityModel<T>) getParentModel()).copyPropertiesTo((EntityModel<T>) (Object) lana); lana.prepareMobModel(o, an, fu, pa); lana.setupAnim(o, an, fu, edad, giro, cabeza); boolean blanca = o.getColor() == net.minecraft.world.item.DyeColor.WHITE; Pinturas.Hecha h = Pinturas.pide(lana, LANA, u.tierra, u.manera, u.mal, blanca ? 1 : .45F); if (h == null || h.piel == null) return; float[] c = blanca ? new float[] {1, 1, 1} : Sheep.getColorArray(o.getColor()); pinta(s, b, luz, e, u, lana, LANA, h, golpe, c, true); return; }
            ResourceLocation de = padre.getTextureLocation(e); EntityModel<T> m = getParentModel(); Pinturas.Hecha h = e instanceof TropicalFish || u.fuerza <= 0 ? null : Pinturas.pide(m, de, u.tierra, u.manera, u.mal, u.fuerza); if (h != null && h.piel == null) h = null; u.piel = h != null ? h : u.piel; boolean conLana = e instanceof Sheep o && !o.isSheared(); pinta(s, b, luz, e, u, m, de, h, golpe, UNO, !conLana && u.fuerza > 0 && !(e instanceof Shulker || e instanceof Ghast || e instanceof Slime || e instanceof Blaze) && !com.codecinis.client.monstruos.VistaMonstruos.vestido(e));
        } finally { nanos += System.nanoTime() - t0; dibujo++; }
    }
    /** El aviso del creeper se ve igual que siempre. */ private static float blanco(float f) { return (int) (f * 10) % 2 == 0 ? 0 : net.minecraft.util.Mth.clamp(f, .5F, 1); }
    private static final float[] UNO = {1, 1, 1};
    private static void pinta(PoseStack s, MultiBufferSource b, int luz, LivingEntity e, VistaAnimales.Uno u, EntityModel<?> m, ResourceLocation de, Pinturas.Hecha h, int golpe, float[] c, boolean crece) {
        if (h != null) { m.renderToBuffer(s, b.getBuffer(h.tipo), luz, golpe, c[0], c[1], c[2], 1); if (h.brilla != null) { float k = .78F + .22F * (float) Math.sin(e.tickCount * .08F + e.getId()); m.renderToBuffer(s, b.getBuffer(h.brilla), LightTexture.FULL_BRIGHT, golpe, k, k, k, 1); } }
        Molde q = Pinturas.molde(m, de); if (q == null) return; double d = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(e.position());
        // Mojado se ve mas oscuro. Despues, lo de abajo y lo de arriba.
        if (u.agua > .25F && h != null) m.renderToBuffer(s, b.getBuffer(RenderType.entityTranslucent(h.piel)), luz, golpe, .30F, .34F, .42F, .55F * u.agua);
        int n = Math.round(u.abajo * 3); if (n > 0) m.renderToBuffer(s, b.getBuffer(Pinturas.pega(q, false, n)), luz, golpe, (u.colorAbajo >> 16 & 255) / 255F, (u.colorAbajo >> 8 & 255) / 255F, (u.colorAbajo & 255) / 255F, 1);
        n = Math.round(u.arriba * 3); if (n > 0) m.renderToBuffer(s, b.getBuffer(Pinturas.pega(q, true, n)), luz, golpe, (u.colorArriba >> 16 & 255) / 255F, (u.colorArriba >> 8 & 255) / 255F, (u.colorArriba & 255) / 255F, 1);
        if (!crece || !Calidad.desde(Calidad.NORMAL)) return; double lejos = Calidad.desde(Calidad.ALTO) ? 32 : 20; if (d > lejos * lejos) return; int cuantas = Calidad.desde(Calidad.MAXIMO) ? 84 : Calidad.desde(Calidad.ALTO) ? 60 : 34; if (d > 8 * 8) cuantas = cuantas * 2 / 3; if (d > 15 * 15) cuantas /= 2; cuantas = Math.max(8, (int) (cuantas * Math.min(1.3F, e.getBbWidth() * e.getBbHeight() + .12F))); if (e.isBaby()) cuantas /= 3;
        Molde.Mata[] l = q.matas(u.tierra, u.manera, u.mal, cuantas); if (l.length == 0) return; VIVO.limpia(); m.renderToBuffer(s, VIVO, luz, golpe, 1, 1, 1, 1); if (VIVO.caras() != q.caras) return; VertexConsumer v = b.getBuffer(RenderType.entityCutoutNoCull(Pinturas.blanco())); for (Molde.Mata x : l) caja(v, x, luz, golpe);
        // Lo que cayo del cielo tambien hace bulto.
        if (u.arriba > .5F) { Molde.Mata[] w = q.matas(Tierra.NIEVE, 0, 0, cuantas / 2); for (Molde.Mata x : w) if (!x.cuelga() && q.ny[x.cara()] > .5F) caja(v, new Molde.Mata(x.cara(), x.a(), x.b(), .4F + u.arriba * .5F, 1, u.colorArriba, false, false), luz, golpe); }
    }
    /** Una cajita parada sobre la cara, donde la cara este ahora: se mueve con la pata, la cabeza o la cola. */
    private static void caja(VertexConsumer v, Molde.Mata x, int luz, int golpe) {
        float[] d = VIVO.d; int o = x.cara() * 32; float ax = d[o + 8] - d[o], ay = d[o + 9] - d[o + 1], az = d[o + 10] - d[o + 2], bx = d[o + 24] - d[o], by = d[o + 25] - d[o + 1], bz = d[o + 26] - d[o + 2], px = d[o] + ax * x.a() + bx * x.b(), py = d[o + 1] + ay * x.a() + by * x.b(), pz = d[o + 2] + az * x.a() + bz * x.b(), la = (float) Math.sqrt(ax * ax + ay * ay + az * az), lb = (float) Math.sqrt(bx * bx + by * by + bz * bz); if (la < 1e-5F || lb < 1e-5F) return; ax /= la; ay /= la; az /= la; bx /= lb; by /= lb; bz /= lb;
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx; if (nx * d[o + 5] + ny * d[o + 6] + nz * d[o + 7] < 0) { nx = -nx; ny = -ny; nz = -nz; } float g = x.mide() / 32, s = x.sale() / 16, hx = nx * s, hy = ny * s, hz = nz * s; int c = x.color(), q = x.brilla() ? LightTexture.FULL_BRIGHT : luz; float r = (c >> 16 & 255) / 255F, e = (c >> 8 & 255) / 255F, z = (c & 255) / 255F; ax *= g; ay *= g; az *= g; bx *= g; by *= g; bz *= g;
        // Lo que cuelga de un costado se apoya y baja, no apunta hacia afuera.
        if (x.cuelga() && Math.abs(ny) < .6F) { float k = s * .85F; hx = nx * .035F; hy = ny * .035F; hz = nz * .035F; cara(v, px - ax + hx, py - ay + hy, pz - az + hz, ax * 2, ay * 2, az * 2, 0, -k, 0, nx, ny, nz, r, e, z, q, golpe); return; }
        cara(v, px - ax - bx + hx, py - ay - by + hy, pz - az - bz + hz, ax * 2, ay * 2, az * 2, bx * 2, by * 2, bz * 2, nx, ny, nz, r, e, z, q, golpe); float k = .86F; r *= k; e *= k; z *= k;
        cara(v, px - ax - bx, py - ay - by, pz - az - bz, ax * 2, ay * 2, az * 2, hx, hy, hz, -bx / g, -by / g, -bz / g, r, e, z, q, golpe); cara(v, px - ax + bx, py - ay + by, pz - az + bz, ax * 2, ay * 2, az * 2, hx, hy, hz, bx / g, by / g, bz / g, r, e, z, q, golpe); cara(v, px - ax - bx, py - ay - by, pz - az - bz, bx * 2, by * 2, bz * 2, hx, hy, hz, -ax / g, -ay / g, -az / g, r, e, z, q, golpe); cara(v, px + ax - bx, py + ay - by, pz + az - bz, bx * 2, by * 2, bz * 2, hx, hy, hz, ax / g, ay / g, az / g, r, e, z, q, golpe);
    }
    private static void cara(VertexConsumer v, float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float nx, float ny, float nz, float r, float g, float b, int luz, int golpe) { v.vertex(x, y, z, r, g, b, 1, .5F, .5F, golpe, luz, nx, ny, nz); v.vertex(x + ax, y + ay, z + az, r, g, b, 1, .5F, .5F, golpe, luz, nx, ny, nz); v.vertex(x + ax + bx, y + ay + by, z + az + bz, r, g, b, 1, .5F, .5F, golpe, luz, nx, ny, nz); v.vertex(x + bx, y + by, z + bz, r, g, b, 1, .5F, .5F, golpe, luz, nx, ny, nz); }
}
