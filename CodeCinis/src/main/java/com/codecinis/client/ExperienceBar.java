package com.codecinis.client;

import com.codecinis.CodeCinis;
import com.codecinis.client.libro.Bars;
import com.codecinis.client.xp.XpBars;
import com.codecinis.client.xp.XpDrawing;
import com.codecinis.client.xp.XpGrains;
import com.codecinis.client.xp.XpMath;
import com.codecinis.client.xp.XpPlace;
import com.codecinis.client.xp.XpState;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * La barra de experiencia de la clase, en el lugar de la de Minecraft. La Brasa es lo que se gasta; la experiencia, lo que
 * va quedando: no arde, se acumula grano a grano. Solo muestra: el nivel, el avance, las mesas de encantar y los comandos
 * siguen siendo los del juego, y aquí nunca se cambian.
 *
 * <p>Se llena de izquierda a derecha. Lo que ya llegó es el dibujo de la clase, que se va destapando; los granos que
 * vienen en camino caen hacia la izquierda con la materia de Nexo ({@code nexo.materia}), sesenta a la vez como máximo.
 * Se mueve solo al ganar o perder experiencia: a los tres segundos queda quieta y no hace más que dibujarse. Aparece y
 * cambia de clase con el barrido de granos. En creativo, como espectador o montando algo que salta, no está: ahí el
 * juego usa ese lugar a su manera. En la Contratapa se puede volver a la barra de Minecraft.
 *
 * <p>No pisa nada de Minecraft: el marco se recorta en pantalla donde tocaría los corazones, el hambre o la barra de
 * objetos. Qué se recorta lo decide {@link XpPlace}.
 *
 * <p>Los trozos del marco y el dibujo lleno salen de la misma imagen, así que van juntos en una sola orden a la gráfica:
 * quieta, la barra es una orden (dos si la materia es oscura y hay que aclarar su frente), más el número del nivel, que
 * se dibuja igual que el de Minecraft. Cada trozo ocupa el mismo lugar y muestra lo mismo que antes.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class ExperienceBar {
    /** La imagen: arriba el marco, de 194 por 14; desde el renglón 15, las muestras del dibujo lleno, de 180 por 6. */
    private static final int FRAME_WIDTH = XpPlace.FRAME_WIDTH;
    private static final int FRAME_HEIGHT = XpPlace.FRAME_HEIGHT;
    private static final int SHEET_HEIGHT = 87;
    private static final int INSIDE_X = XpPlace.INSIDE_X;
    private static final int INSIDE_Y = XpPlace.INSIDE_Y;
    private static final int SAMPLES_Y = 15;
    private static final int COLUMNS = XpMath.COLUMNS;
    private static final int ROWS = XpMath.ROWS;
    private static final int SWEEP = 10;
    private static final int CHANGE = 20;
    /** Pasos de los granos por cuadro, como máximo: si el juego va lento, los granos van más lento, no más caros. */
    private static final int MAX_STEPS = 4;
    private static final ResourceLocation GRAINS = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "experiencia_granos");

    private static final XpState STATE = new XpState();
    private static final int[] PIXELS = new int[COLUMNS * ROWS];
    /** Los trozos del marco que hoy se pueden dibujar sin pisar nada de Minecraft. Se recortan de nuevo solo si algo cambia. */
    private static final int[] PIECES = new int[XpPlace.MAX_PIECES * 4];
    private static int pieces;
    private static int around = -1;
    @Nullable
    private static DynamicTexture grainsTexture;
    @Nullable
    private static XpBars.Bar current;
    @Nullable
    private static XpBars.Bar previous;
    private static int changing = -1;
    private static float shown;
    private static float shownBefore;
    private static long lastStep;
    private static double stepsDue;
    /** Solo para las pruebas y las capturas: obliga a mostrar ese nivel y ese avance. Negativo es lo de verdad. */
    private static int demoLevel = -1;
    private static float demoProgress = -1;

    private ExperienceBar() {
    }

    /** Solo para medir cuánto cuesta dibujarla: escondida no dibuja nada, y tampoco deja ver la de Minecraft. */
    public static boolean hidden;

    /** El cronómetro propio: con {@code timed}, suma lo que tarda en dibujarse y cuenta los cuadros. Para medir su costo. */
    public static boolean timed;
    public static long nanos;
    public static int frames;

    /** Cuántas órdenes a la gráfica usó la última vez que se dibujó, sin contar el número del nivel. Para las pruebas. */
    public static int lastOrders;
    private static int orders;
    /** La pasada en curso: todos los trozos de una misma imagen, que se mandan juntos. Nulo si no hay ninguna abierta. */
    @Nullable
    private static BufferBuilder pass;

    /** Dónde quedó dibujada la última vez: izquierda, arriba, ancho y alto, en píxeles de la interfaz. Para las pruebas. */
    public static final int[] LAST_PLACE = new int[4];

    /** Para capturas: muestra ese nivel y ese avance, de 0 a 1. Con negativos vuelve a lo de verdad. No toca la experiencia. */
    public static void demo(int level, float progress) {
        demoLevel = level;
        demoProgress = progress;
    }

    /** Si hoy ocupa el lugar de la barra de Minecraft. */
    public static boolean replaces() {
        return current != null;
    }

    /** Si está quieta: entonces solo se dibuja. Para las pruebas. */
    public static boolean resting() {
        return STATE.resting();
    }

    /** Cuántas columnas del dibujo se ven, de 0 a 180. Para las pruebas. */
    public static int columns() {
        return STATE.shown();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            drop();
        } else if (!minecraft.isPaused()) {
            tick(minecraft, player);
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        drop();
    }

    /** Deja el lugar a la barra de Minecraft y olvida lo que mostraba. */
    private static void drop() {
        if (current != null || previous != null) {
            current = previous = null;
            changing = -1;
            shown = shownBefore = 0;
            lastStep = 0;
            STATE.forget();
        }
    }

    private static void tick(Minecraft minecraft, LocalPlayer player) {
        // Donde Minecraft no muestra su barra (creativo, espectador) o pone la del salto (caballo), esta tampoco está.
        boolean wanted = ClientPrefs.xpOwn() && minecraft.gameMode != null && minecraft.gameMode.hasExperience()
                && player.jumpableVehicle() == null;
        // La misma fuente que la barra de Brasa: el libro que se lleva, o el que el muestrario hace flotar.
        XpBars.Bar now = wanted ? XpBars.of(LiveBook.barId()) : null;
        if (now == null) {
            drop();
            return;
        }
        shownBefore = shown;
        shown = Math.min(1, shown + 1F / SWEEP);
        if (current == null || !now.id().equals(current.id())) {
            // Cambio de clase: la barra no se vacía. La materia nueva reemplaza a la antigua de izquierda a derecha.
            previous = current;
            changing = previous == null ? -1 : 0;
            STATE.material(now.drawing().material());
        } else if (changing >= 0 && ++changing > CHANGE) {
            changing = -1;
            previous = null;
        }
        current = now;
        // Solo se lee. La experiencia la lleva el juego.
        STATE.tick(demoLevel >= 0 ? demoLevel : player.experienceLevel, demoProgress >= 0 ? demoProgress : player.experienceProgress);
    }

    /** La capa de Minecraft no se dibuja cuando está la propia: nunca las dos. Si otro mod ya la quitó, esta tampoco sale. */
    @SubscribeEvent
    public static void onLayer(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay() != VanillaGuiOverlay.EXPERIENCE_BAR.type() || !replaces()) {
            return;
        }
        event.setCanceled(true);
        long started = timed ? System.nanoTime() : 0;
        render(event.getGuiGraphics(), event.getPartialTick(), event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight());
        if (timed) {
            nanos += System.nanoTime() - started;
            frames++;
        }
    }

    private static void render(GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        XpBars.Bar bar = current;
        if (hidden || bar == null || player == null || minecraft.options.hideGui) {
            return;
        }
        advance(minecraft);
        fit(minecraft, player);
        int x = XpPlace.left(width);
        int y = XpPlace.top(height);
        LAST_PLACE[0] = x;
        LAST_PLACE[1] = y;
        LAST_PLACE[2] = FRAME_WIDTH;
        LAST_PLACE[3] = FRAME_HEIGHT;
        int columns = STATE.shown();
        // El dibujo avanza solo mientras la barra se mueve: quieta, se queda en la muestra en que estaba.
        int sample = STATE.age() * XpBars.perSecond / 20 % XpBars.samples;
        float reveal = Mth.lerp(partialTick, shownBefore, shown);
        XpDrawing drawing = bar.drawing();
        int gesture = STATE.gesture();
        float gestureAt = gesture < 0 ? -1 : Math.min(1, (gesture + partialTick) / XpMath.GESTURE_TICKS);

        // Lo mismo que prepara Minecraft antes de cada capa de la interfaz.
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        graphics.setColor(1, 1, 1, 1);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        orders = 0;
        if (reveal < 0.999F) {
            sweep(graphics, bar, null, sample, columns, reveal);
        } else if (changing >= 0 && previous != null) {
            sweep(graphics, bar, previous, sample, columns, (changing + partialTick) / CHANGE);
        } else if (gestureAt >= 0) {
            begin();
            frame(graphics, 0, FRAME_WIDTH, 0, FRAME_HEIGHT);
            end(bar);
            gesture(graphics, bar, sample, gestureAt);
        } else {
            // El marco recortado y el dibujo lleno, juntos en una sola orden.
            begin();
            frame(graphics, 0, FRAME_WIDTH, 0, FRAME_HEIGHT);
            fill(graphics, sample, 0, columns, 0, ROWS);
            end(bar);
            // Aquí va el rescoldo quieto del trato con una deidad, al comienzo de la barra, cuando el mod guarde ese dato.
            if (!STATE.resting()) {
                grains(graphics);
            }
            if (columns > 0 && columns < COLUMNS && drawing.dark()) {
                // El frente siempre se ve: si la materia es oscura, su último borde se aclara.
                tint(graphics, INSIDE_X + columns - 1, INSIDE_X + columns, 0x80FFFFFF);
            }
        }
        lastOrders = orders;
        graphics.pose().popPose();
        // El nivel, donde siempre y del mismo tamaño, con el color de la clase.
        int level = demoLevel >= 0 ? demoLevel : player.experienceLevel;
        if (level > 0) {
            boolean lifted = gestureAt > 0.75F && drawing.gesture() == XpDrawing.Gesture.SUBE;
            number(graphics, minecraft.font, String.valueOf(level), width, height - 31 - 4 - (lifted ? 1 : 0), drawing.number());
        }
        RenderSystem.enableBlend();
    }

    /** Los pasos de los granos van por el reloj, no por los cuadros. Quieta o en pausa, ninguno. */
    private static void advance(Minecraft minecraft) {
        XpGrains grains = STATE.grains();
        if (grains == null || STATE.resting() || STATE.gesture() >= 0 || minecraft.isPaused()) {
            lastStep = 0;
            stepsDue = 0;
            return;
        }
        long now = Util.getNanos();
        if (lastStep != 0) {
            stepsDue = Math.min(MAX_STEPS, stepsDue + (now - lastStep) * 1e-9 * grains.stepsPerSecond());
        }
        lastStep = now;
        while (stepsDue >= 1) {
            stepsDue--;
            STATE.step();
        }
    }

    /**
     * Mira qué hay alrededor y recorta el marco para no pisarlo: los corazones y el hambre cuando tiemblan, la casilla
     * elegida, la mano libre y el indicador de ataque. Son las mismas cuentas con que Minecraft los dibuja.
     */
    private static void fit(Minecraft minecraft, LocalPlayer player) {
        boolean heartsShake = Mth.ceil(player.getHealth()) + Mth.ceil(player.getAbsorptionAmount()) <= 4;
        boolean foodShake = player.getFoodData().getSaturationLevel() <= 0
                && minecraft.gui.getGuiTicks() % (player.getFoodData().getFoodLevel() * 3 + 1) == 0;
        // La mano libre va al lado contrario del brazo principal, y el indicador de ataque «en la barra», al otro. El de
        // la derecha queda más allá del marco; el de la izquierda, no.
        boolean offhandLeft = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
        boolean offhand = !player.getOffhandItem().isEmpty();
        boolean indicator = minecraft.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR;
        int now = XpPlace.around(heartsShake, foodShake, player.getInventory().selected, offhandLeft ? offhand : indicator,
                !offhandLeft && offhand);
        if (now != around) {
            around = now;
            pieces = XpPlace.pieces(now, PIECES);
        }
    }

    /** Empieza una pasada: los trozos que se agreguen hasta {@link #end} son de una misma imagen y se mandan juntos. */
    private static void begin() {
        pass = Tesselator.getInstance().getBuilder();
        pass.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
    }

    /**
     * Un trozo de la imagen de la barra en la pasada: el mismo rectángulo, con el mismo recorte de la imagen y en el mismo
     * orden de esquinas, que dibujaría {@code GuiGraphics.blit}. Toma el lugar y la escala del momento en que se agrega.
     */
    private static void quad(GuiGraphics graphics, int x, int y, int width, int height, int u, int v) {
        if (pass == null) {
            return;
        }
        org.joml.Matrix4f at = graphics.pose().last().pose();
        float u0 = u / (float) FRAME_WIDTH;
        float u1 = (u + width) / (float) FRAME_WIDTH;
        float v0 = v / (float) SHEET_HEIGHT;
        float v1 = (v + height) / (float) SHEET_HEIGHT;
        pass.vertex(at, x, y, 0).uv(u0, v0).endVertex();
        pass.vertex(at, x, y + height, 0).uv(u0, v1).endVertex();
        pass.vertex(at, x + width, y + height, 0).uv(u1, v1).endVertex();
        pass.vertex(at, x + width, y, 0).uv(u1, v0).endVertex();
    }

    /** Termina la pasada: una sola orden a la gráfica con todos sus trozos, con el color que tenga la interfaz en ese momento. */
    private static void end(XpBars.Bar bar) {
        BufferBuilder done = pass;
        pass = null;
        if (done == null) {
            return;
        }
        // Sin ningún trozo no se manda nada.
        BufferBuilder.RenderedBuffer built = done.endOrDiscardIfEmpty();
        if (built == null) {
            return;
        }
        RenderSystem.setShaderTexture(0, bar.texture());
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        BufferUploader.drawWithShader(built);
        orders++;
    }

    /** Un trozo del marco, en las medidas de la imagen: solo lo que quedó después de recortar. Va en la pasada en curso. */
    private static void frame(GuiGraphics graphics, int x0, int x1, int y0, int y1) {
        for (int i = 0; i < pieces * 4; i += 4) {
            boolean own = com.codecinis.client.interfaz.BarraClase.puesta();
            int left = Math.max(own ? Math.max(6, x0) : x0, PIECES[i]);
            int top = Math.max(y0, PIECES[i + 1]);
            int right = Math.min(own ? Math.min(188, x1) : x1, PIECES[i + 2]);
            int bottom = Math.min(y1, PIECES[i + 3]);
            if (right > left && bottom > top) {
                quad(graphics, left, top, right - left, bottom - top, left, top);
            }
        }
    }

    /**
     * Un trozo del dibujo lleno: de una columna a otra y de un renglón a otro, contados dentro del marco. Va en la pasada
     * en curso.
     */
    private static void fill(GuiGraphics graphics, int sample, int from, int to, int top, int bottom) {
        if (to > from && bottom > top) {
            quad(graphics, INSIDE_X + from, INSIDE_Y + top, to - from, bottom - top, from, SAMPLES_Y + sample * ROWS + top);
        }
    }

    /** Un trozo del dibujo lleno, solo, en su propia orden: para los gestos, que le cambian el color o la forma. */
    private static void fill(GuiGraphics graphics, XpBars.Bar bar, int sample, int from, int to, int top, int bottom) {
        begin();
        fill(graphics, sample, from, to, top, bottom);
        end(bar);
    }

    /** Un trozo de la barra entera, marco y dibujo, en las medidas de la imagen: para el barrido. Va en la pasada en curso. */
    private static void strip(GuiGraphics graphics, int sample, int columns, int x0, int x1, int y0, int y1) {
        frame(graphics, x0, x1, y0, y1);
        fill(graphics, sample, Math.max(0, x0 - INSIDE_X), Math.min(columns, x1 - INSIDE_X), Math.max(0, y0 - INSIDE_Y),
                Math.min(ROWS, y1 - INSIDE_Y));
    }

    /** Los granos que vienen en camino: una sola imagen de 180 por 6 que se vuelve a pintar solo si algo se movió. */
    private static void grains(GuiGraphics graphics) {
        XpGrains grains = STATE.grains();
        if (grains == null) {
            return;
        }
        if (grainsTexture == null) {
            grainsTexture = new DynamicTexture(COLUMNS, ROWS, true);
            Minecraft.getInstance().getTextureManager().register(GRAINS, grainsTexture);
        }
        NativeImage image = grainsTexture.getPixels();
        if (image != null && grains.paint(PIXELS)) {
            for (int i = 0; i < PIXELS.length; i++) {
                int color = PIXELS[i];
                // La materia pinta en AARRGGBB; la imagen guarda AABBGGRR.
                image.setPixelRGBA(i % COLUMNS, i / COLUMNS, color & 0xFF00FF00 | (color >> 16 & 0xFF) | (color & 0xFF) << 16);
            }
            grainsTexture.upload();
        }
        if (grains.alive() > 0) {
            graphics.blit(GRAINS, INSIDE_X, INSIDE_Y, 0, 0, COLUMNS, ROWS, COLUMNS, ROWS);
            orders++;
        }
    }

    /**
     * El gesto al subir de nivel: un segundo y medio sobre la barra llena, sin salir de su espacio; después parte de nuevo.
     * {@code at} va de 0 a 1.
     */
    private static void gesture(GuiGraphics graphics, XpBars.Bar bar, int sample, float at) {
        switch (bar.drawing().gesture()) {
            case QUEMA -> {
                // Arde y se apaga: se enciende de a poco y después se desvanece con su resplandor.
                float burn = Math.min(1, at / 0.45F);
                float out = Mth.clamp((at - 0.45F) / 0.55F, 0, 1);
                graphics.setColor(1, 1, 1, 1 - out);
                fill(graphics, bar, sample, 0, COLUMNS, 0, ROWS);
                graphics.setColor(1, 1, 1, 1);
                int glow = (int) (150 * burn * (1 - out));
                if (glow > 0) {
                    tint(graphics, INSIDE_X, INSIDE_X + COLUMNS, glow << 24 | 0xFF8A1E);
                }
            }
            case SUBE -> {
                // Corre al centro y sube al número: se recoge desde las dos puntas, cada vez más rápido.
                float in = Math.min(1, at / 0.8F);
                int gone = Math.round(in * in * COLUMNS / 2);
                fill(graphics, bar, sample, gone, COLUMNS - gone, 0, ROWS);
            }
            case ONDA -> {
                // Una onda la vacía: avanza de izquierda a derecha y no deja nada detrás.
                int wave = Math.round(at * (COLUMNS + 2));
                fill(graphics, bar, sample, Math.min(wave, COLUMNS), COLUMNS, 0, ROWS);
                if (wave < COLUMNS) {
                    tint(graphics, INSIDE_X + wave, INSIDE_X + Math.min(COLUMNS, wave + 2), 0x90FFFFFF);
                }
            }
            case RECORRE -> {
                // Un destello la recorre, y después la barra se desvanece.
                float run = Math.min(1, at / 0.6F);
                float out = Mth.clamp((at - 0.6F) / 0.4F, 0, 1);
                graphics.setColor(1, 1, 1, 1 - out);
                fill(graphics, bar, sample, 0, COLUMNS, 0, ROWS);
                graphics.setColor(1, 1, 1, 1);
                if (run < 1) {
                    int glint = Math.round(run * COLUMNS);
                    tint(graphics, INSIDE_X + Math.max(0, glint - 3), INSIDE_X + Math.min(COLUMNS, glint + 1), 0x90FFFFFF);
                }
            }
            case APAGA -> {
                // Se deshace de a poco: se va por trozos, cada uno a su tiempo.
                int start = -1;
                begin();
                for (int chunk = 0; chunk <= COLUMNS / ROWS; chunk++) {
                    boolean left = chunk < COLUMNS / ROWS && at < 0.1F + 0.8F * ((chunk * 73 + 19) % 31) / 31F;
                    if (left && start < 0) {
                        start = chunk;
                    } else if (!left && start >= 0) {
                        fill(graphics, sample, start * ROWS, chunk * ROWS, 0, ROWS);
                        start = -1;
                    }
                }
                end(bar);
            }
            case VOLTEA -> {
                // Se da vuelta: se angosta hasta quedar de canto, y del otro lado está vacía.
                float turn = at < 0.5F ? Mth.cos(at * Mth.PI) : 0;
                if (turn > 0.02F) {
                    float middle = INSIDE_Y + ROWS / 2F;
                    graphics.pose().pushPose();
                    graphics.pose().translate(0, middle, 0);
                    graphics.pose().scale(1, turn, 1);
                    graphics.pose().translate(0, -middle, 0);
                    fill(graphics, bar, sample, 0, COLUMNS, 0, ROWS);
                    graphics.pose().popPose();
                }
            }
        }
    }

    /**
     * El barrido: un borde irregular que avanza de izquierda a derecha. A su izquierda queda la barra nueva; a su derecha,
     * la anterior si la hay. Sobre el borde saltan granos del color de la clase. Es el mismo de la barra de Brasa.
     */
    private static void sweep(GuiGraphics graphics, XpBars.Bar bar, @Nullable XpBars.Bar old, int sample, int columns, float progress) {
        int reach = Math.round(progress * (FRAME_WIDTH + 8));
        // Una pasada por imagen: primero todo lo de la barra nueva, después todo lo de la anterior. No se pisan.
        begin();
        for (int y = 0; y < FRAME_HEIGHT; y += 2) {
            int cut = Mth.clamp(reach - ragged(y), 0, FRAME_WIDTH);
            if (cut > 0) {
                strip(graphics, sample, columns, 0, cut, y, y + 2);
            }
        }
        end(bar);
        if (old != null) {
            begin();
            for (int y = 0; y < FRAME_HEIGHT; y += 2) {
                int cut = Mth.clamp(reach - ragged(y), 0, FRAME_WIDTH);
                if (cut < FRAME_WIDTH) {
                    strip(graphics, sample, columns, cut, FRAME_WIDTH, y, y + 2);
                }
            }
            end(old);
        }
        if (reach > 0 && reach < FRAME_WIDTH + 8) {
            int grain = bar.drawing().number();
            graphics.setColor((grain >> 16 & 0xFF) / 255F, (grain >> 8 & 0xFF) / 255F, (grain & 0xFF) / 255F, 1);
            // Los granos del barrido saltan solo dentro de los seis renglones del dibujo: no salen del marco.
            for (int y = INSIDE_Y; y <= INSIDE_Y + ROWS - 4; y += 2) {
                int jump = (y * 31 + reach * 7) % 5;
                int at = reach - (y * 73 % 7) + jump - 3;
                if (at >= 0 && at <= FRAME_WIDTH - 4 && (y / 2 + reach) % 2 == 0) {
                    graphics.blit(Bars.OVER, at, y, 4, 4, (y / 3 + reach) % 4 * 4, 24, 4, 4, 128, 32);
                    orders++;
                }
            }
            graphics.setColor(1, 1, 1, 1);
        }
    }

    /** Un color sobre los seis renglones del dibujo, de una columna a otra del marco. Es una orden aparte: no lleva imagen. */
    private static void tint(GuiGraphics graphics, int x0, int x1, int color) {
        graphics.fill(x0, INSIDE_Y, x1, INSIDE_Y + ROWS, color);
        orders++;
    }

    /** Cuánto se atrasa el borde del barrido en ese renglón: lo hace irregular. */
    private static int ragged(int y) {
        return (y * 73 + 11 * (y / 2 % 3)) % 7;
    }

    /** El número del nivel, como lo dibuja Minecraft: con su borde negro. Solo cambia el color. */
    private static void number(GuiGraphics graphics, Font font, String text, int width, int y, int color) {
        int x = (width - font.width(text)) / 2;
        graphics.drawString(font, text, x + 1, y, 0, false);
        graphics.drawString(font, text, x - 1, y, 0, false);
        graphics.drawString(font, text, x, y + 1, 0, false);
        graphics.drawString(font, text, x, y - 1, 0, false);
        graphics.drawString(font, text, x, y, color, false);
    }

    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class XpRegistration {
        private XpRegistration() {
        }

        /**
         * No puede llamarse igual que el de {@code BookClient.Registration}: Forge nombra sus avisos por carpeta, nombre corto
         * de la clase, método y evento, y con dos iguales el segundo reemplaza al primero dentro del JAR (en el juego de
         * desarrollo no pasa). Así la biblioteca de libros no se cargaba y el libro y la barra de Brasa no se dibujaban.
         */
        @SubscribeEvent
        public static void onXpReloadListeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener(new XpBars());
        }
    }
}
