package com.codecinis.client;

import com.codecinis.client.libro.Bars;
import com.codecinis.core.CodeCinisPlayerData;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/**
 * La barra de Brasa y Deuda en la pantalla, a un lado de la barra de objetos. Se llena de izquierda a derecha; una línea
 * clara marca hasta dónde llega la Brasa, lo gastado se ve apagado con la misma forma, y la Deuda es ceniza gris que
 * avanza desde la derecha (si se cruza con la Brasa, cubre solo la mitad de abajo). Sin números.
 *
 * <p>Se ve con el libro activo, al cambiar la Brasa o si hay Deuda, y se esconde a los cinco segundos de estar llena y sin
 * Deuda. Aparece, se va y cambia de clase con un barrido: un borde irregular de granos del color de la clase. Escondida
 * no avanza ni cuesta nada.
 */
public final class BrasaBar {
    /** Lo que mide la barra de objetos desde el centro, y el espacio que se deja con ella. */
    private static final int HOTBAR_HALF = 91;
    private static final int GAP = 8;
    private static final int HIDE_AFTER = 100;
    private static final int SWEEP = 10;
    private static final int CHANGE = 20;
    private static final float BIG = 1.5F;
    private static final int OVER_W = 128;
    private static final int OVER_H = 32;

    private static int ticks;
    private static int quiet;
    private static int lastEmber = -1;
    private static float shown;
    private static float shownBefore;
    private static Bars.Bar current;
    private static Bars.Bar previous;
    private static int changing = -1;
    /** Solo para las pruebas y las capturas: obliga a mostrar esos valores (de 0 a 1). Negativo es lo de verdad. */
    private static float demoEmber = -1;
    private static float demoDebt = -1;

    private BrasaBar() {
    }

    /** Solo para medir cuánto cuesta dibujarla: escondida no dibuja nada. Como {@code FloatingBook.hidden}. */
    public static boolean hidden;

    /** Para capturas: muestra la barra con esa Brasa y esa Deuda, de 0 a 1. Con negativos vuelve a lo de verdad. */
    public static void demo(float ember, float debt) {
        demoEmber = ember;
        demoDebt = debt;
    }

    /** Cuánto se ve ahora, de 0 a 1. Para las pruebas. */
    public static float shown() {
        return shown;
    }

    /** Dónde quedó dibujada la última vez: izquierda, arriba, ancho y alto, en píxeles de la interfaz. Para las pruebas. */
    public static final int[] LAST_PLACE = new int[4];

    static void tick(LocalPlayer player) {
        shownBefore = shown;
        boolean carried = ClientBook.isCarried() && !player.isSpectator();
        int ember = ClientBook.ember();
        int debt = ClientBook.state().debt();
        boolean busy = ClientBook.isActive() || com.codecinis.client.pulso.VistaPulso.prestados() > 0 || debt > 0 || ember < CodeCinisPlayerData.MAX_EMBER || demoEmber >= 0;
        if (busy || ember != lastEmber) {
            quiet = 0;
        } else if (quiet < HIDE_AFTER) {
            quiet++;
        }
        lastEmber = ember;
        boolean want = carried && quiet < HIDE_AFTER;
        shown = Mth.clamp(shown + (want ? 1F : -1F) / SWEEP, 0, 1);
        if (shown <= 0 && shownBefore <= 0) {
            // Escondida: no avanza, y si cambió de clase no hay nada que mostrar.
            current = null;
            changing = -1;
            return;
        }
        ticks++;
        Bars.Bar now = Bars.of(LiveBook.barId());
        if (now != current) {
            previous = current;
            current = now;
            changing = previous == null ? -1 : 0;
        } else if (changing >= 0 && ++changing > CHANGE) {
            changing = -1;
            previous = null;
        }
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        Bars.Bar bar = current;
        float reveal = Mth.lerp(partialTick, shownBefore, shown);
        if (hidden || bar == null || player == null || reveal <= 0.001F || minecraft.options.hideGui) {
            return;
        }
        // A cada lado de la barra de objetos el juego puede poner algo: la mano libre va al lado contrario del brazo
        // principal, y el indicador de ataque, si está elegido «en la barra», al otro. La barra de Brasa les deja su lugar.
        boolean left = ClientPrefs.barLeft();
        boolean offhandLeft = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
        int taken = left == offhandLeft ? (player.getOffhandItem().isEmpty() ? 0 : 29)
                : minecraft.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR ? 22 : 0;
        taken += com.codecinis.client.interfaz.BarraClase.corre(left, taken, width);
        float room = width / 2F - HOTBAR_HALF - GAP - taken - 2;
        float scale = Math.min(ClientPrefs.barBig() ? BIG : 1, room / Bars.WIDTH);
        if (scale < 0.4F) {
            // No cabe sin tapar algo: no se dibuja. El número sigue en la cinta Hoy.
            return;
        }
        float x = left ? width / 2F - HOTBAR_HALF - GAP - taken - Bars.WIDTH * scale : width / 2F + HOTBAR_HALF + GAP + taken;
        float y = height - 1 - Bars.HEIGHT * scale;
        LAST_PLACE[0] = (int) x;
        LAST_PLACE[1] = (int) y;
        LAST_PLACE[2] = (int) Math.ceil(Bars.WIDTH * scale);
        LAST_PLACE[3] = (int) Math.ceil(Bars.HEIGHT * scale);

        // Con el Libro del Pulso va su hilo en este lugar, y la Brasa queda como una linea fina.
        if (com.codecinis.client.pulso.VistaPulso.lleva()) { com.codecinis.client.pulso.BarraPulso.dibuja(graphics, x, y, scale, partialTick, ClientBook.ember() / (float) CodeCinisPlayerData.MAX_EMBER, reveal); return; }
        float emberShare = demoEmber >= 0 ? demoEmber : ClientBook.ember() / (float) CodeCinisPlayerData.MAX_EMBER;
        float debtShare = demoDebt >= 0 ? demoDebt : ClientBook.state().debt() / (float) CodeCinisPlayerData.MAX_EMBER;
        int level = Math.round(Bars.WIDTH * Mth.clamp(emberShare, 0, 1));
        int ash = Math.round(Bars.WIDTH * Mth.clamp(debtShare, 0, 1));
        int frame = Bars.frame((ticks + partialTick) / 20F);
        Bars.touch(bar);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        boolean whole = reveal >= 0.999F && changing < 0;
        if (whole) {
            span(graphics, bar, frame, 0, Bars.WIDTH, 0, Bars.HEIGHT, level);
        } else if (changing >= 0 && previous != null) {
            // Cambio de clase: el borde de granos recorre la barra, consume la anterior y deja la nueva.
            Bars.touch(previous);
            sweep(graphics, bar, previous, frame, level, (changing + partialTick) / CHANGE);
        } else {
            sweep(graphics, bar, null, frame, level, reveal);
        }
        if (whole || changing >= 0) {
            over(graphics, bar, level, ash);
        }
        graphics.pose().popPose();
    }

    /** Un trozo de la barra: encendida hasta el nivel y apagada desde ahí. */
    private static void span(GuiGraphics graphics, Bars.Bar bar, int frame, int x0, int x1, int y0, int y1, int level) {
        int sheet = Bars.frames * Bars.HEIGHT;
        int middle = Mth.clamp(level, x0, x1);
        if (middle > x0) {
            graphics.blit(bar.texture(), x0, y0, middle - x0, y1 - y0, x0, frame * Bars.HEIGHT + y0, middle - x0, y1 - y0, Bars.SHEET_WIDTH, sheet);
        }
        if (x1 > middle) {
            graphics.blit(bar.texture(), middle, y0, x1 - middle, y1 - y0, Bars.WIDTH + middle, frame * Bars.HEIGHT + y0, x1 - middle, y1 - y0,
                    Bars.SHEET_WIDTH, sheet);
        }
    }

    /**
     * El barrido: un borde irregular que avanza de izquierda a derecha. A su izquierda queda la barra nueva; a su derecha,
     * la anterior si la hay. Sobre el borde saltan granos encendidos del color de la clase.
     */
    private static void sweep(GuiGraphics graphics, Bars.Bar bar, Bars.Bar old, int frame, int level, float progress) {
        int reach = Math.round(progress * (Bars.WIDTH + 8));
        for (int y = 0; y < Bars.HEIGHT; y += 2) {
            int ragged = (y * 73 + 11 * (y / 2 % 3)) % 7;
            int cut = Mth.clamp(reach - ragged, 0, Bars.WIDTH);
            if (cut > 0) {
                span(graphics, bar, frame, 0, cut, y, y + 2, level);
            }
            if (old != null && cut < Bars.WIDTH) {
                span(graphics, old, frame, cut, Bars.WIDTH, y, y + 2, level);
            }
        }
        if (reach > 0 && reach < Bars.WIDTH + 8) {
            int grain = bar.grain();
            graphics.setColor((grain >> 16 & 0xFF) / 255F, (grain >> 8 & 0xFF) / 255F, (grain & 0xFF) / 255F, 1);
            for (int y = 3; y < Bars.HEIGHT - 5; y += 3) {
                int jump = (y * 31 + reach * 7) % 5;
                int at = reach - (y * 73 % 7) + jump - 3;
                if (at >= -2 && at < Bars.WIDTH && (y + reach) % 2 == 0) {
                    graphics.blit(Bars.OVER, at, y, 4, 4, (y / 3 + reach) % 4 * 4, 24, 4, 4, OVER_W, OVER_H);
                }
            }
            graphics.setColor(1, 1, 1, 1);
        }
    }

    /** Lo que va encima: la ceniza de la Deuda con su borde encendido, la línea clara del nivel y la punta caliente. */
    private static void over(GuiGraphics graphics, Bars.Bar bar, int level, int ash) {
        if (ash > 0) {
            int from = Bars.WIDTH - ash;
            // Donde se cruza con la Brasa cubre solo la mitad de abajo: la Brasa que queda se sigue viendo.
            int full = Math.max(from, level);
            if (full < Bars.WIDTH) {
                graphics.blit(Bars.OVER, full, 5, Bars.WIDTH - full, 13, full, 5, Bars.WIDTH - full, 13, OVER_W, OVER_H);
            }
            boolean crossed = from < level;
            if (crossed) {
                graphics.blit(Bars.OVER, from, 11, level - from, 7, from, 11, level - from, 7, OVER_W, OVER_H);
            }
            int edge = 96 + ticks / 3 % 4 * 4;
            int top = crossed ? 11 : 5;
            graphics.blit(Bars.OVER, from - 4, top, 4, 18 - top, edge, top, 4, 18 - top, OVER_W, OVER_H);
        }
        if (level > 0) {
            if (bar.hotTip() && level > 6) {
                graphics.blit(Bars.OVER, level - 7, 0, 6, Bars.HEIGHT, 116 + ticks / 4 % 2 * 6, 0, 6, Bars.HEIGHT, OVER_W, OVER_H);
            }
            graphics.blit(Bars.OVER, Mth.clamp(level - 2, 0, Bars.WIDTH - 3), 0, 3, Bars.HEIGHT, 112, 0, 3, Bars.HEIGHT, OVER_W, OVER_H);
        }
    }
}
