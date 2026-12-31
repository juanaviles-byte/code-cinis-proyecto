package com.codecinis.client.interfaz;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.joml.Matrix4f;

/**
 * Los pixeles del material de la clase que saltan en la barra de objetos. Salen por un hecho y nunca de adorno: doce a la vez
 * como máximo y menos de 0,8 segundos. No suben hasta los corazones y no pasan por delante de ningún objeto.
 */
public final class Chispas {
    static final int TOPE = 12, VIDA = 16;
    /** Lo más alto que llegan sobre el borde de abajo: justo bajo los corazones y el hambre. */
    static final int TECHO = 30;
    private static final float PESO = .17F;
    private static final RandomSource AZAR = RandomSource.create();
    private static final float[] X = new float[TOPE], Y = new float[TOPE], VX = new float[TOPE], VY = new float[TOPE];
    private static final int[] EDAD = new int[TOPE], DURA = new int[TOPE], LADO = new int[TOPE], COLOR = new int[TOPE];
    private static int vivas, ultima = -1;

    private Chispas() { }

    static void olvida() { vivas = 0; ultima = -1; }

    /** Para las pruebas: cuántas hay, y cómo fue la última salida. */
    public static int vivas() { return vivas; }
    public static int ultima() { return ultima; }

    /** Las medidas van desde la esquina de la barra: x de 0 a 182, y de 0 (arriba) a 22. */
    public static void elige(int casilla) { suelta(20 * casilla + 11, 12, 3 + AZAR.nextInt(4)); }
    static void gasta(int cuanto) { suelta(zurdo() ? -6 : 188, 5, Math.min(6, 2 + cuanto / 8 + AZAR.nextInt(2))); }
    static void raro(int casilla) { suelta(casilla < 0 ? 91 : 20 * casilla + 11, casilla < 0 ? 60 : 12, 6 + AZAR.nextInt(3)); }
    public static void sube() { suelta(91, 90, 10 + AZAR.nextInt(3)); }

    private static boolean zurdo() { var p = Minecraft.getInstance().player; return p != null && p.getMainArm() == HumanoidArm.LEFT; }

    private static void suelta(float x, float ancho, int cuantas) {
        Hoja h = Gustos.chispas() && Gustos.barra() ? Hoja.de(Estado.clase()) : null;
        if (h == null) return;
        if (com.codecinis.client.ClientPrefs.calmFx()) cuantas = Math.max(2, cuantas / 2);
        // Cantidad, dirección y pieza: nunca las tres iguales a las de la vez anterior.
        int lado, pieza, seña;
        do {
            lado = AZAR.nextInt(3) - 1;
            pieza = AZAR.nextInt(h.granos.length);
            seña = cuantas * 100 + (lado + 1) * 10 + pieza;
            if (seña == ultima) cuantas = Math.max(2, cuantas - 1);
        } while (seña == ultima);
        ultima = seña;
        for (int i = 0; i < cuantas; i++) {
            int k = vivas < TOPE ? vivas++ : AZAR.nextInt(TOPE);
            X[k] = x + (AZAR.nextFloat() * 2 - 1) * ancho;
            Y[k] = AZAR.nextFloat() * 2;
            VX[k] = lado * .45F + (AZAR.nextFloat() * 2 - 1) * .75F;
            VY[k] = -.5F - AZAR.nextFloat() * .8F;
            EDAD[k] = 0;
            DURA[k] = 9 + AZAR.nextInt(VIDA - 9);
            LADO[k] = AZAR.nextInt(3) == 0 ? 3 : 2;
            // Más de la pieza que tocó, y algo de las otras.
            COLOR[k] = h.granos[AZAR.nextInt(3) > 0 ? pieza : AZAR.nextInt(h.granos.length)];
        }
    }

    static void tic() {
        for (int i = vivas - 1; i >= 0; i--) {
            X[i] += VX[i];
            Y[i] += VY[i];
            VY[i] += PESO;
            if (++EDAD[i] >= DURA[i] || Y[i] > 22) {
                int u = --vivas;
                X[i] = X[u]; Y[i] = Y[u]; VX[i] = VX[u]; VY[i] = VY[u]; EDAD[i] = EDAD[u]; DURA[i] = DURA[u]; LADO[i] = LADO[u]; COLOR[i] = COLOR[u];
            }
        }
    }

    /** Va después de la barra de experiencia, para que no las tape. Sin ninguna viva, no hace nada. */
    public static void dibuja(ForgeGui gui, GuiGraphics g, float parcial, int ancho, int alto) {
        if (vivas == 0 || !BarraClase.puesta() || Minecraft.getInstance().options.hideGui) return;
        long t = BarraClase.mide ? System.nanoTime() : 0;
        Matrix4f a = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        boolean algo = false;
        for (int i = 0; i < vivas; i++) {
            // Tampoco pasan por delante del número del nivel.
            int x = Math.round(X[i] + VX[i] * parcial), y = Math.max(22 - TECHO + 1, Math.round(Y[i] + VY[i] * parcial)), l = LADO[i];
            if (Hoja.dentro(x, y) || Hoja.dentro(x + l - 1, y + l - 1) || Hoja.dentro(x + l - 1, y) || Hoja.dentro(x, y + l - 1) || y < 0 && x > 76 && x < 104) continue;
            int X0 = ancho / 2 - 91 + x, Y0 = alto - 22 + y, c = COLOR[i];
            // Un borde oscuro, para que se lean igual sobre nieve, de noche y sobre lava.
            pinta(b, a, X0 - 1, Y0 - 1, l + 2, (c >> 16 & 255) / 5, (c >> 8 & 255) / 5, (c & 255) / 5);
            pinta(b, a, X0, Y0, l, c >> 16 & 255, c >> 8 & 255, c & 255);
            algo = true;
        }
        BufferBuilder.RenderedBuffer lista = b.endOrDiscardIfEmpty();
        if (algo && lista != null) {
            RenderSystem.disableDepthTest();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferUploader.drawWithShader(lista);
        }
        if (BarraClase.mide) BarraClase.nanosChispas += System.nanoTime() - t;
    }

    private static void pinta(BufferBuilder b, Matrix4f a, int x, int y, int l, int rojo, int verde, int azul) {
        b.vertex(a, x, y, 0).color(rojo, verde, azul, 255).endVertex();
        b.vertex(a, x, y + l, 0).color(rojo, verde, azul, 255).endVertex();
        b.vertex(a, x + l, y + l, 0).color(rojo, verde, azul, 255).endVertex();
        b.vertex(a, x + l, y, 0).color(rojo, verde, azul, 255).endVertex();
    }
}
