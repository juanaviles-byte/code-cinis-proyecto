package com.codecinis.client.mas;

import com.codecinis.client.cuerpos.Grano;
import com.codecinis.hilo.Hilo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

/** Los pixeles sueltos que pide el servidor: de donde salen, cuantos, que tan lejos y de que colores. */
final class Pixeles {
    private Pixeles() { }
    static void conecta() {
        Hilo.escucha("pixeles", t -> {
            Minecraft m = Minecraft.getInstance(); ClientLevel l = m.level; int[] c = t.getIntArray("c"); if (l == null || c.length == 0) return; double x = t.getDouble("x"), y = t.getDouble("y"), z = t.getDouble("z"); if (m.gameRenderer.getMainCamera().getPosition().distanceToSqr(x, y, z) > com.codecinis.client.calidad.Topes.lejos2(48)) return;
            float w = t.getFloat("w"), f = t.getFloat("f"); var r = l.random; for (int n = Math.min(60, t.getInt("n")); n > 0; n--) { double a = (r.nextDouble() * 2 - 1) * w, b = (r.nextDouble() * 2 - 1) * w, d = (r.nextDouble() * 2 - 1) * w; Grano.suelta(l, x + a, y + b, z + d, r.nextGaussian() * f, r.nextGaussian() * f + f * .4, r.nextGaussian() * f, c[r.nextInt(c.length)], .06F, f > .06F ? .35F : 0, 10 + r.nextInt(12), r.nextInt(3) == 0); }
        });
    }
}
