package com.codecinis.client.libro;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Un libro en escena: qué libro es, qué está haciendo y cuánto lleva haciéndolo. Avanza veinte veces por segundo y entrega
 * la pose de cualquier instante intermedio. Lo usan el libro que flota junto al jugador y el muestrario.
 */
public final class Actor {
    /** Duraciones en ticks. Abrir dura 0,6 s y cerrar 0,4 s, como pide el diseño visual. */
    private static final float OPEN_STEP = 1 / 12F;
    private static final float CLOSE_STEP = 1 / 8F;
    /** Arrimarse tarda poco más de un segundo en llegar, y lo mismo en volver. */
    public static final float NEAR_STEP = 0.04F;
    private static final int CAST = 9;
    /** Un conjuro de aliento se lanza sin apuro. */
    private static final int SOFT_CAST = 18;
    private static final int FLIP = 9;
    private static final int TEAR = 28;
    private static final int SEW = 36;
    private static final int SHAKE = 14;
    private static final int WRITE = 16;
    /** Casi un segundo: se cierra de golpe, dice que no dos veces y vuelve a abrirse. */
    private static final int REFUSE = 18;
    private static final float[] RANK_GLOW = {0, 0.3F, 0.6F, 0.8F, 1};

    /** El libro que se lleva en vez del propio, y su etapa; vacío si ninguno. El propio sigue siendo {@link #book}: su barra no cambia. */
    public String otro = "";
    public int otraEtapa = 1;
    /** Si el otro libro se abre por su cuenta: 1 abierto, 0 cerrado, negativo como el propio. */
    public int otroAbierto = -1;
    public String book = Library.FIRST;
    public int thickness = 1;
    public int rank = 1;
    public boolean wantOpen;
    /** Hasta dónde se abre, de 0 a 1. Menos de 1 cuando el libro todavía desconfía: se abre a medias. */
    public float openLimit = 1;
    public int leftGlyph = -1;
    public int rightGlyph = -1;
    public boolean leftTorn;
    public boolean rightTorn;
    public int leftAspect;
    public int rightAspect;
    /** Color de la veta del lomo: negativo, el del libro. */
    public String bar;
    public boolean veinBad;
    /** Fuerza de los efectos: 0 contenida, 1 intensa, 2 espectacular. */
    public int style = 1;
    /** A dónde quieren llegar el apagado y el arrimo; el libro va de a poco. */
    public float dullTarget;
    public float nearTarget;
    /** Cuánto se aleja por tick al volver a su lugar. Más rápido cuando niega que se había arrimado. */
    public float nearBack = NEAR_STEP;
    /** Cuánta Brasa le queda, de 0 a 1: baja el brillo de sus puntadas. */
    public float emberLeft = 1;

    private float open;
    private float openBefore;
    private float dull;
    private float dullBefore;
    private float near;
    private float nearBefore;
    private int age;
    private int cast = -1;
    private int castKind;
    private int flip = -1;
    private boolean flipBack;
    private int tear = -1;
    private int sew = -1;
    private int shake = -1;
    private int leftWrite = -1;
    private int rightWrite = -1;
    private int refuse = -1;
    /** Si al terminar de pasar la hoja la tinta de cada página se escribe sola. */
    private boolean writeLeftNext;
    private boolean writeRightNext;
    /** Los dibujos que quedarán a la vista cuando la hoja termine de pasar. */
    private int nextLeft = -2;
    private int nextRight = -2;
    private boolean opening;
    private Tomo built;
    private String builtBook;
    private int builtThickness;
    private int builtRank;
    private int builtFor = -1;

    public void tick() {
        boolean wantOpen = otro.isEmpty() || otroAbierto < 0 ? this.wantOpen : otroAbierto > 0;
        age++;
        openBefore = open;
        float target = wantOpen ? openLimit : 0;
        if (open != target) {
            open = Mth.approach(open, target, wantOpen ? OPEN_STEP : CLOSE_STEP);
            Tomo tomo = tomo();
            if (tomo != null) {
                if (wantOpen && !opening) {
                    BookSounds.play(tomo, "abrir");
                } else if (!wantOpen && opening) {
                    BookSounds.play(tomo, "cerrar");
                }
            }
            opening = wantOpen;
        }
        dullBefore = dull;
        dull = Mth.approach(dull, dullTarget, 0.05F);
        nearBefore = near;
        near = Mth.approach(near, nearTarget, near > nearTarget ? nearBack : NEAR_STEP);
        cast = advance(cast, castKind == 1 ? SOFT_CAST : CAST);
        tear = advance(tear, TEAR);
        sew = advance(sew, SEW);
        shake = advance(shake, SHAKE);
        refuse = advance(refuse, REFUSE);
        // La tinta solo se escribe con el libro abierto: si no, espera.
        if (open >= 0.9F * openLimit && flip < 0) {
            leftWrite = advance(leftWrite, WRITE);
            rightWrite = advance(rightWrite, WRITE);
        }
        if (flip >= 0) {
            flip++;
            if (flip == FLIP / 2 && nextLeft != -2) {
                leftGlyph = nextLeft;
                rightGlyph = nextRight;
                nextLeft = nextRight = -2;
                leftWrite = writeLeftNext ? 0 : -1;
                rightWrite = writeRightNext ? 0 : -1;
                writeLeftNext = writeRightNext = false;
            }
            if (flip > FLIP) {
                flip = -1;
            }
        }
    }

    private static int advance(int timer, int length) {
        return timer < 0 || timer >= length ? -1 : timer + 1;
    }

    public void cast() {
        castAs(0);
    }

    /** Lanza a la manera del conjuro: 0 golpe, 1 aliento. */
    public void castAs(int kind) {
        cast = 0;
        castKind = kind;
    }

    /** La tinta de una página, o de las dos, se escribe sola desde cero. */
    public void write(boolean left, boolean right) {
        if (left) {
            leftWrite = 0;
        }
        if (right) {
            rightWrite = 0;
        }
    }

    /** Se niega: se cierra de golpe, se apaga y dice que no. Sin mensaje. */
    public void refuse() {
        refuse = 0;
    }

    /** Pasa una hoja y deja a la vista otros dos dibujos; con {@code write}, su tinta se escribe sola al llegar. */
    public void flip(boolean back, int left, int right, boolean writeLeft, boolean writeRight) {
        writeLeftNext = writeLeft;
        writeRightNext = writeRight;
        flip(back, left, right);
        if (flip < 0) {
            write(writeLeft, writeRight);
            writeLeftNext = writeRightNext = false;
        }
    }

    /** Pasa una hoja y deja a la vista otros dos dibujos. */
    public void flip(boolean back, int left, int right) {
        if (open < 0.9F * openLimit) {
            leftGlyph = left;
            rightGlyph = right;
            return;
        }
        flip = 0;
        flipBack = back;
        nextLeft = left;
        nextRight = right;
        play("hoja");
    }

    /** Pasa una hoja sin cambiar nada: el libro hojea solo. */
    public void browse(boolean back) {
        Tomo quien = tomo();
        if (open >= 0.9F * openLimit && flip < 0 && (quien == null || !quien.quieto())) {
            flip = 0;
            flipBack = back;
            play("hoja");
        }
    }

    public void tear() {
        tear = 0;
        play("arrancar");
    }

    public void sew() {
        sew = 0;
        play("coser");
    }

    public void shake() {
        shake = 0;
        play("sacudir");
    }

    public boolean busy() {
        return cast >= 0 || flip >= 0 || tear >= 0 || sew >= 0;
    }

    public float open(float partial) {
        return Mth.lerp(partial, openBefore, open);
    }

    public float dull(float partial) {
        return Mth.lerp(partial, dullBefore, dull);
    }

    public float near(float partial) {
        return Mth.lerp(partial, nearBefore, near);
    }

    /** De 0 a 1 mientras sacude; negativo si no. */
    public float shake(float partial) {
        return progress(shake, SHAKE, partial);
    }

    public float cast(float partial) {
        return progress(cast, castKind == 1 ? SOFT_CAST : CAST, partial);
    }

    /** El libro armado. Se pide de nuevo solo si cambió cuál es o si se recargaron los datos. */
    @Nullable
    public Tomo tomo() {
        String book = otro.isEmpty() ? this.book : otro;
        int thickness = otro.isEmpty() ? this.thickness : Library.aparte(otro) ? 4 : otraEtapa;
        int rank = otro.isEmpty() ? this.rank : Library.aparte(otro) ? otraEtapa : 1;
        if (built == null || builtFor != Library.generation() || builtThickness != thickness || builtRank != rank || !book.equals(builtBook)) {
            built = Library.tomo(book, thickness, rank);
            builtFor = Library.generation();
            builtBook = book;
            builtThickness = thickness;
            builtRank = rank;
        }
        return built;
    }

    private void play(String what) {
        Tomo tomo = tomo();
        if (tomo != null) {
            BookSounds.play(tomo, what);
        }
    }

    /** La pose de este instante. Quien dibuja completa hacia dónde cae lo que cuelga y hacia dónde se mira. */
    public Pose pose(float partial, Pose out) {
        out.open = open(partial);
        out.openLimit = openLimit;
        out.closing = !(otro.isEmpty() || otroAbierto < 0 ? wantOpen : otroAbierto > 0) && open > 0;
        out.time = (age + partial) / 20F;
        out.cast = progress(cast, castKind == 1 ? SOFT_CAST : CAST, partial);
        out.castKind = castKind;
        out.flip = progress(flip, FLIP, partial);
        out.flipBack = flipBack;
        out.tear = progress(tear, TEAR, partial);
        out.sew = progress(sew, SEW, partial);
        out.shake = progress(shake, SHAKE, partial);
        out.dull = dull(partial);
        out.near = near(partial);
        out.ember = RANK_GLOW[Mth.clamp(rank, 1, 5) - 1] * (0.55F + 0.45F * emberLeft);
        out.leftGlyph = leftGlyph;
        out.rightGlyph = rightGlyph;
        out.leftTorn = leftTorn;
        out.rightTorn = rightTorn;
        out.leftAspect = leftAspect;
        out.rightAspect = rightAspect;
        out.leftWrite = progress(leftWrite, WRITE, partial);
        out.rightWrite = progress(rightWrite, WRITE, partial);
        out.refuse = progress(refuse, REFUSE, partial);
        if (out.refuse >= 0) {
            // Mientras se niega se apaga, como cuando no queda Brasa: se entiende de reojo, sin leer nada.
            out.dull = Math.max(out.dull, 0.9F * Pose.refusal(out.refuse));
        }
        out.brasa = emberLeft;
        out.bar = bar;
        out.veinBad = veinBad;
        out.style = style;
        out.pulso = com.codecinis.client.libros.OtrosLibros.pulso(partial);
        Tomo tomo = tomo();
        if (tomo != null && tomo.quieto()) {
            // Hay un libro que no respira ni flota: para él no pasa el tiempo.
            out.time = 0;
            out.shake = -1;
            out.near = 0;
        }
        return out;
    }

    private static float progress(int timer, int length, float partial) {
        return timer < 0 ? -1 : Mth.clamp((timer + partial) / length, 0, 1);
    }
}
