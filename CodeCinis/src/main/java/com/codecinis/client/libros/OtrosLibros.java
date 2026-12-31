package com.codecinis.client.libros;

import com.codecinis.client.FloatingBook;
import com.codecinis.client.LiveBook;
import com.codecinis.client.libro.Ease;
import com.codecinis.client.libro.Hojas;
import com.codecinis.client.libro.Library;
import com.codecinis.client.libro.Pose;
import com.codecinis.client.libro.Tomo;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import org.joml.Quaternionf;

/**
 * Los libros que no son el Code Cinis. Cada uno se nombra por su archivo de {@code assets/codecinis/libros}.
 * Quien los usa (el vacio, el pulso, un rival con su grimorio) solo llama aqui.
 */
public final class OtrosLibros {
    public static final String FALTA = "libro_que_falta", KRAVHUL = "kravhul";
    /** Latidos por segundo de quien no ha dicho otra cosa: un corazón tranquilo. */
    private static final float CALMA = 1;
    /** Hasta dónde un libro que late siente a quien juega, en bloques. */
    private static final float CERCA = 8;
    private static final Pose POSE = new Pose();
    private static final Quaternionf FROM = new Quaternionf(), TO = new Quaternionf();
    /** Los libros que otros jugadores llevan en vez del suyo, por su entidad. */
    private static final Map<Integer, String> OTROS = new HashMap<>();
    private static float ritmo = CALMA, fase, antes;
    /** Solo para medir cuánto cuesta dibujarlos. */
    public static long nanos;
    public static int veces;

    private OtrosLibros() { }

    public static void conecta(IEventBus bus) {
        MinecraftForge.EVENT_BUS.addListener(OtrosLibros::tic);
    }

    private static void tic(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        antes = fase >= 1 ? fase - 1 : fase;
        fase = antes + ritmo / 20;
        if (Minecraft.getInstance().level == null) { OTROS.clear(); lleva("", 1); ritmo = CALMA; }
    }

    /** El libro que lleva a la vista quien juega, en vez del suyo. Vacio: ninguno. {@code etapa} de 1 a 5. */
    public static void lleva(String cual, int etapa) {
        LiveBook.ACTOR.otro = cual == null || !Library.hay(cual) ? "" : cual;
        if (LiveBook.ACTOR.otro.isEmpty()) LiveBook.ACTOR.otroAbierto = -1;
        LiveBook.ACTOR.otraEtapa = Mth.clamp(etapa, 1, 5);
    }

    /** Abre (1) o cierra (0) el libro que se lleva en vez del propio, sin tocar el propio. Negativo: como esté el suyo. */
    public static void abre(int como) { LiveBook.ACTOR.otroAbierto = como; }

    public static String lleva() { return LiveBook.ACTOR.otro; }

    /** Lo mismo para otro jugador que está a la vista, por el número de su entidad. Vacio: el suyo. */
    public static void llevaOtro(int entidad, String cual, int etapa) {
        if (cual == null || !Library.hay(cual)) OTROS.remove(entidad); else OTROS.put(entidad, Mth.clamp(etapa, 1, 5) + cual);
    }

    /** Lo que lleva ese jugador: la etapa en la primera letra y el libro después. Nulo si lleva el suyo. */
    public static String deOtro(int entidad) { return OTROS.get(entidad); }

    /** A qué ritmo laten los libros que laten, en latidos por segundo. Cero los deja quietos; negativo vuelve al de siempre. */
    public static void late(float porSegundo) { ritmo = porSegundo < 0 ? CALMA : Math.min(porSegundo, 5); }

    /** De 0 a 1, cuánto está latiendo ahora: dos golpes seguidos y un descanso. */
    public static float pulso(float parcial) {
        if (ritmo <= 0) return 0;
        float f = Mth.frac(Mth.lerp(parcial, antes, fase));
        return Math.max(golpe(f, 0, 0.17F), 0.7F * golpe(f, 0.22F, 0.17F));
    }

    private static float golpe(float f, float desde, float dura) {
        return f < desde || f > desde + dura ? 0 : Mth.sin(Mth.PI * (f - desde) / dura);
    }

    /**
     * Dibuja un libro cualquiera, tambien los de clase, en el origen de {@code p} y de un bloque de alto. {@code abierto} de 0 a 1.
     * Se para en el origen, centrado, con la cabeza hacia +Y; la tapa, o las hojas si está abierto, miran hacia +Z.
     * En los libros de clase la etapa es el grosor. {@code edad} va en segundos y mueve lo que cuelga.
     */
    public static void dibuja(String cual, int etapa, float abierto, float edad, PoseStack p, MultiBufferSource b, int luz) {
        // Late solo si quien juega está cerca. En una pantalla, siempre.
        var m = p.last().pose();
        boolean mundo = RenderSystem.getProjectionMatrix().m23() != 0;
        boolean cerca = !mundo || m.m30() * m.m30() + m.m31() * m.m31() + m.m32() * m.m32() < CERCA * CERCA;
        dibuja(cual, etapa, abierto, edad, cerca ? pulso(Minecraft.getInstance().getFrameTime()) : 0, -1, p, b, luz);
    }

    /** Lo mismo, con el latido puesto a mano (0 a 1) y con el gesto de lanzar: {@code lanza} de 0 a 1, o negativo si no lanza. */
    public static void dibuja(String cual, int etapa, float abierto, float edad, float latido, float lanza, PoseStack p, MultiBufferSource b, int luz) {
        boolean aparte = Library.aparte(cual);
        Tomo tomo = Library.tomo(cual, aparte ? 4 : Mth.clamp(etapa, 1, 5), aparte ? Mth.clamp(etapa, 1, 5) : 1);
        if (tomo == null) return;
        long t0 = System.nanoTime();
        Pose q = POSE.reset();
        q.open = Mth.clamp(abierto, 0, 1);
        q.time = tomo.quieto() ? 0 : edad;
        q.pulso = latido;
        q.cast = lanza;
        if (!aparte) {
            // Su emblema, o los dos conjuros que tiene cualquiera: un libro ajeno abierto nunca se ve en blanco.
            q.leftGlyph = Library.glyph("libro:" + cual);
            if (q.leftGlyph < 0) { q.leftGlyph = Library.glyph("codecinis:chispa"); q.rightGlyph = Library.glyph("codecinis:candil"); }
        }
        float gira = Ease.SUAVE.apply(Ease.window(q.open, 0.05F, 0.7F));
        p.pushPose();
        p.scale(1 / 20F, 1 / 20F, 1 / 20F);
        p.mulPose(FROM.set(FloatingBook.CLOSED_VIEW).slerp(TO.set(FloatingBook.OPEN_VIEW), gira));
        p.translate(0, -Mth.lerp(gira, 8, 1.5F), 0);
        if (RenderSystem.getProjectionMatrix().m23() != 0) FloatingBook.orient(p, q, 0, 0, -1);
        tomo.render(p, b, luz, q);
        p.popPose();
        nanos += System.nanoTime() - t0;
        veces++;
    }

    /**
     * Las dos hojas abiertas de un libro, para escribir encima: papel, bordes, cintas y su dibujo tenue (constelaciones, o el
     * corazón y el árbol). Las cintas cuelgan un poco por debajo de {@code alto}: ver {@link #cinta}.
     */
    public static void pagina(GuiGraphics g, String cual, int etapa, int x, int y, int ancho, int alto) {
        Hojas.dibuja(g, cual, Mth.clamp(etapa, 1, 5), false, x, y, ancho, alto);
    }

    /** Las mismas hojas con toda su tinta y sus renglones, para mirarlas sin nada encima. */
    public static void lamina(GuiGraphics g, String cual, int etapa, int x, int y, int ancho, int alto) {
        Hojas.dibuja(g, cual, Mth.clamp(etapa, 1, 5), true, x, y, ancho, alto);
    }

    /** Dónde escribir en una hoja, 0 izquierda y 1 derecha: {x, y, ancho, alto}. Con los mismos datos que {@link #pagina}. */
    public static int[] zona(String cual, int etapa, int lado, int x, int y, int ancho, int alto) {
        return Hojas.zona(cual, etapa, lado, x, y, ancho, alto);
    }

    /** Dónde cuelga la cinta {@code i}, de 0 a 5: {x, y, ancho, alto}. */
    public static int[] cinta(int i, int x, int y, int ancho, int alto) { return Hojas.cinta(i, x, y, ancho, alto); }

    public static int colorDeCinta(String cual, int i) { return Hojas.colorDeCinta(cual, i); }

    /** El color para escribir, el de lo secundario y el de lo que se destaca, sobre las hojas de ese libro. */
    public static int tinta(String cual) { return Hojas.color(cual, "tinta_hoja", 0xFF3A2A1C); }

    public static int tintaSuave(String cual) { return Hojas.color(cual, "tinta_suave", 0xFF6B4A32); }

    public static int tintaViva(String cual) { return Hojas.color(cual, "tinta_viva", 0xFF8A3A1C); }
}
