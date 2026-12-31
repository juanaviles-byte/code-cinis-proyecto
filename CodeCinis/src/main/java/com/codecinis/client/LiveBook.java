package com.codecinis.client;

import com.codecinis.client.libro.Actor;
import com.codecinis.client.libro.BookSounds;
import com.codecinis.client.libro.Library;
import com.codecinis.client.libro.Tomo;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.magic.Spells;
import com.codecinis.net.BookState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * El libro que flota junto a quien juega, como personaje: de lo que pasa en el juego saca qué hace y cómo se siente. Son
 * gestos: no dan poderes ni cambian ninguna regla. Solo existe en la pantalla de su dueño.
 */
public final class LiveBook {
    public static final Actor ACTOR = new Actor();
    private static final RandomSource RANDOM = RandomSource.create();
    private static final int LOW_EMBER = 5;
    private static final float LOW_HEALTH = 6;
    private static final int STILL_BEFORE_BROWSING = 80;

    /** El muestrario puede pedir que flote otro libro, para verlo en el mundo. No se guarda. */
    @Nullable
    private static String shownBook;
    private static int shownThickness = 1;
    private static int shownRank = 1;
    /** Lo que el muestrario deja ver en el libro del mundo: aspecto de los dibujos, color de la veta y mala senda. */
    private static int shownAspect = -1;
    @Nullable
    private static String shownVein;
    private static boolean shownBad;
    /** Las páginas que ya se vieron abiertas desde que se entró al mundo: en una nueva, la tinta se escribe sola. */
    private static final java.util.BitSet SEEN = new java.util.BitSet();
    private static boolean wasOpen;

    private static float lean;
    private static float leanBefore;
    private static float hide;
    private static float hideBefore;
    /** Ticks que le quedan mostrándose abierto sin estar activo: al arrancar o coser una página. */
    private static int presenting;
    /** Ticks que le quedan cerrado de golpe aunque esté activo: un gesto, o su manera de lanzar mientras está Cerrado. */
    private static int shut;
    /** Ticks que faltan para cerrarse de golpe después de un conjuro. */
    private static int shutIn;
    /** Ticks que le quedan arrimado por un gesto: se acerca a su portador un momento y vuelve a su lugar. */
    private static int nearing;
    /** Se arrimó de noche, sin que nadie se lo pidiera. Si el portador se mueve, vuelve rápido a su lugar: lo niega. */
    private static boolean nightNear;
    /** Cuánto se aparta de su portador, de 0 a 1: más mientras desconfía o si hoy lo trataron mal. */
    private static float aloof;
    private static float aloofBefore;
    private static final int SHUT_TICKS = 24;
    private static final int NEAR_TICKS = 50;
    /** A regañadientes: de noche, con el portador quieto este rato, se arrima; no del todo. */
    private static final int STILL_BEFORE_NIGHT_NEAR = 60;
    private static final float NIGHT_NEAR = 0.6F;
    private static final float DENY_STEP = 0.12F;
    private static final int NIGHTFALL = 13000;
    /** Estuvo en el agua o bajo la lluvia. Al secarse, alguna vez se sacude; nunca dos veces seguidas. */
    private static boolean soaked;
    private static boolean shookLast;
    private static int shakeIn;
    private static final int WET_ONE_IN = 12;
    /** Caída larga: el viento lo abre y le levanta las hojas y lo que cuelga. De 0 a 1. */
    private static final float LONG_FALL = 5;
    private static final int LAND_SHUT = 12;
    private static boolean fell;
    private static float lift;
    private static float liftBefore;
    private static int still;
    private static int nextBrowse;
    private static boolean wasDull;
    private static double lastX;
    private static double lastZ;
    private static float lastYaw;

    private LiveBook() {
    }

    public static void show(@Nullable String book, int thickness, int rank) {
        shownBook = book;
        shownThickness = thickness;
        shownRank = rank;
    }

    /** Solo para el muestrario: negativos y falso devuelven todo a lo que es de verdad. */
    public static void look(int aspect, @Nullable String bar, boolean bad) {
        shownAspect = aspect;
        shownVein = bar;
        shownBad = bad;
    }

    /** La barra de Brasa de quien juega, por su nombre interno: la de su libro, salvo que el muestrario muestre otra. */
    public static String barId() {
        return shownVein != null ? shownVein : book();
    }

    /** El libro que lleva hoy quien juega: el de su clase, o el inicial. */
    public static String book() {
        return ACTOR.book == null ? Library.FIRST : ACTOR.book;
    }

    public static boolean showing() {
        return shownBook != null;
    }

    static void forget() {
        presenting = still = shut = shutIn = nearing = shakeIn = 0;
        nightNear = soaked = fell = false;
        lift = liftBefore = 0;
        ACTOR.nearBack = Actor.NEAR_STEP;
        aloof = aloofBefore = 0;
        ACTOR.openLimit = 1;
        wasDull = wasOpen = false;
        SEEN.clear();
        ACTOR.wantOpen = false;
    }

    static void tick(LocalPlayer player) {
        BookState state = ClientBook.state();
        ACTOR.book = shownBook != null ? shownBook : com.codecinis.client.story.ClientStory.book();
        ACTOR.thickness = shownBook != null ? shownThickness : thicknessOf(state.pages().cardinality());
        ACTOR.rank = shownBook != null ? shownRank : 1;
        if (presenting > 0) {
            presenting--;
        }
        if (shutIn > 0 && --shutIn == 0) {
            shut = SHUT_TICKS;
        }
        if (shut > 0) {
            shut--;
        }
        if (nearing > 0) {
            nearing--;
        }
        whims(player);
        int stage = showing() ? ClientVoice.ACEPTA : ClientVoice.stage();
        // Mientras está Cerrado se abre a medias; cerrarse nunca impide lanzar.
        // Un libro con piezas que se posan sobre la tapa abierta no se abre a medias: quedarían separadas de él.
        com.codecinis.client.libro.Tomo shownTomo = ACTOR.tomo();
        ACTOR.openLimit = stage == ClientVoice.CERRADO && !(shownTomo != null && shownTomo.loosePieces) ? 0.72F : 1;
        ACTOR.wantOpen = (ClientBook.isActive() || presenting > 0) && shut == 0;
        aloofBefore = aloof;
        aloof = Mth.approach(aloof, showing() ? 0 : Math.min(1, (stage == ClientVoice.CERRADO ? 0.6F
                : stage == ClientVoice.ATENTO ? 0.3F : 0) + (ClientVoice.away() ? 0.4F : 0)), 0.02F);

        int ember = ClientBook.ember();
        boolean dull = ember < LOW_EMBER;
        ACTOR.emberLeft = ember / (float) CodeCinisPlayerData.MAX_EMBER;
        ACTOR.dullTarget = dull ? 1 : 0;
        if (wasDull && !dull && ClientBook.isCarried()) {
            ACTOR.shake();
        } else if (!wasDull && dull && ClientBook.isCarried()) {
            BookSounds.play("apagarse");
        }
        wasDull = dull;

        int pair = state.openPair();
        int left = state.bookmark(pair, false);
        int right = state.bookmark(pair, true);
        if (!ACTOR.busy()) {
            ACTOR.leftGlyph = glyph(left);
            ACTOR.rightGlyph = glyph(right);
        }
        ACTOR.leftAspect = shownAspect >= 0 ? shownAspect : Library.aspectOf(state.uses(pair, false));
        ACTOR.rightAspect = shownAspect >= 0 ? shownAspect : Library.aspectOf(state.uses(pair, true));
        ACTOR.bar = shownVein;
        ACTOR.veinBad = shownBad;
        if (ACTOR.wantOpen && !wasOpen) {
            // Al abrirse en páginas que todavía no se habían visto, la tinta se escribe sola.
            ACTOR.write(unseen(left), unseen(right));
        }
        wasOpen = ACTOR.wantOpen;
        ACTOR.leftTorn = left != CodeCinisPlayerData.NO_PAGE && state.torn().get(left);
        ACTOR.rightTorn = right != CodeCinisPlayerData.NO_PAGE && state.torn().get(right);

        // Se inclina hacia lo que miras, y hojea solo cuando estás quieto.
        HitResult target = Minecraft.getInstance().hitResult;
        leanBefore = lean;
        lean = Mth.approach(lean, target != null && target.getType() != HitResult.Type.MISS ? 1 : 0, 0.08F);
        hideBefore = hide;
        hide = Mth.approach(hide, player.level().isThundering() ? 1 : 0, 0.03F);
        boolean moved = player.getX() != lastX || player.getZ() != lastZ || player.getYRot() != lastYaw;
        lastX = player.getX();
        lastZ = player.getZ();
        lastYaw = player.getYRot();
        still = moved ? 0 : still + 1;
        if (still == STILL_BEFORE_BROWSING) {
            nextBrowse = still + 20;
        }
        if (still >= STILL_BEFORE_BROWSING && still == nextBrowse && ClientBook.isActive()) {
            ACTOR.browse(RANDOM.nextInt(4) == 0);
            nextBrowse = still + 70 + RANDOM.nextInt(90);
        }
        // Con poca vida se acerca y se queda cerca. Por un gesto se arrima un momento y vuelve. A regañadientes, además, se
        // arrima de noche cuando su portador está quieto, y lo niega: apenas él se mueve, vuelve rápido a su lugar. Es solo lugar.
        boolean close = player.isAlive() && player.getHealth() <= LOW_HEALTH || nearing > 0;
        boolean night = stage == ClientVoice.A_REGANADIENTES && ClientBook.isCarried() && player.level().dimensionType().hasSkyLight()
                && player.level().getDayTime() % 24000L >= NIGHTFALL;
        if (night && still >= STILL_BEFORE_NIGHT_NEAR) {
            nightNear = true;
        } else if (!night || moved) {
            if (nightNear && !close) {
                ACTOR.nearBack = DENY_STEP;
            }
            nightNear = false;
        }
        if (close || ACTOR.near(1) == 0) {
            ACTOR.nearBack = Actor.NEAR_STEP;
        }
        ACTOR.nearTarget = close ? 1 : nightNear ? NIGHT_NEAR : 0;
        ACTOR.tick();
    }

    /**
     * Dos gestos que no dicen nada ni cambian ninguna regla, y que no pasan con las partículas en «Mínimas». Mojado: el agua
     * es un dato que el jugador ya trae, y la lluvia se mira una vez por segundo; al secarse, una de cada doce veces se asoma
     * y se sacude el agua. Caída larga: se abre solo, el viento le pasa las hojas y le levanta lo que cuelga, y al tocar
     * suelo se cierra de golpe.
     */
    private static void whims(LocalPlayer player) {
        boolean frills = ClientBook.isCarried() && com.codecinis.client.fx.Fx.frills();
        soaked |= player.isInWater();
        if (player.tickCount % 20 == 0) {
            if (player.isInWaterOrRain()) {
                soaked = true;
            } else if (soaked) {
                soaked = false;
                boolean shakes = frills && !shookLast && RANDOM.nextInt(WET_ONE_IN) == 0;
                shookLast = shakes;
                if (shakes) {
                    nearing = Math.max(nearing, 40);
                    shakeIn = 10;
                }
            }
        }
        if (shakeIn > 0 && --shakeIn == 0) {
            ACTOR.shake();
            splash(player);
        }
        boolean falling = frills && player.fallDistance > LONG_FALL && !player.onGround() && !player.isFallFlying()
                && !player.getAbilities().flying && !player.isInWater();
        if (falling) {
            fell = true;
            presenting = Math.max(presenting, 2);
            if (player.tickCount % 6 == 0) {
                ACTOR.browse(false);
            }
        } else if (fell) {
            fell = false;
            // Lo justo para cerrarse del todo y un instante más; si está activo, vuelve a abrirse.
            shut = Math.max(shut, LAND_SHUT);
        }
        liftBefore = lift;
        lift = Mth.approach(lift, falling ? 1 : 0, falling ? 0.12F : 0.34F);
    }

    /** Unas gotas saltan desde donde flota el libro: a la izquierda de su portador, y en primera persona un poco adelante. */
    private static void splash(LocalPlayer player) {
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        boolean first = Minecraft.getInstance().options.getCameraType().isFirstPerson();
        float ahead = first ? 0.8F : 0.1F;
        float aside = first ? 0.55F : 0.65F;
        double x = player.getX() - Mth.sin(yaw) * ahead + Mth.cos(yaw) * aside;
        double y = first ? player.getEyeY() - 0.45 : player.getY() + 1;
        double z = player.getZ() + Mth.cos(yaw) * ahead + Mth.sin(yaw) * aside;
        for (int i = 0; i < 7; i++) {
            player.level().addParticle(net.minecraft.core.particles.ParticleTypes.SPLASH, x + (RANDOM.nextFloat() - 0.5F) * 0.3F, y,
                    z + (RANDOM.nextFloat() - 0.5F) * 0.3F, (RANDOM.nextFloat() - 0.5F) * 0.12F, 0, (RANDOM.nextFloat() - 0.5F) * 0.12F);
        }
    }

    /** Cuánto levanta el viento de la caída lo que cuelga del libro, de 0 a 1. */
    static float lift(float partial) {
        return Mth.lerp(partial, liftBefore, lift);
    }

    /** Llega un estado nuevo del servidor: si una página se rompió o se cosió, el libro lo muestra. */
    static void changed(BookState old, BookState fresh) {
        if (old == BookState.EMPTY || !ClientBook.isCarried()) {
            return;
        }
        boolean torn = false;
        boolean mended = false;
        for (int page = fresh.torn().nextSetBit(0); page >= 0; page = fresh.torn().nextSetBit(page + 1)) {
            torn |= !old.torn().get(page);
        }
        for (int page = old.torn().nextSetBit(0); page >= 0; page = old.torn().nextSetBit(page + 1)) {
            mended |= !fresh.torn().get(page);
        }
        if (torn) {
            presenting = 60;
            ACTOR.tear();
        } else if (mended || fresh.pages().cardinality() > old.pages().cardinality()) {
            presenting = 70;
            ACTOR.sew();
        }
    }

    /** Cambió el par abierto: pasa una hoja y aparecen los dibujos nuevos. */
    static void turned(boolean back) {
        BookState state = ClientBook.state();
        int left = state.bookmark(state.openPair(), false);
        int right = state.bookmark(state.openPair(), true);
        ACTOR.flip(back, glyph(left), glyph(right), unseen(left), unseen(right));
    }

    /** Verdadero la primera vez que se pregunta por esa página; desde entonces ya está leída. */
    private static boolean unseen(int page) {
        if (page == CodeCinisPlayerData.NO_PAGE || page < 0 || SEEN.get(page)) {
            return false;
        }
        SEEN.set(page);
        return true;
    }

    /** El servidor no dejó lanzar: el libro se cierra de golpe, se apaga y dice que no, con un sonido apagado. Sin mensaje. */
    public static void refuse() {
        ACTOR.refuse();
        Tomo tomo = ACTOR.tomo();
        if (tomo != null) {
            BookSounds.play(tomo, "negarse");
        }
    }

    /** El servidor confirmó un lanzamiento. Mientras está Cerrado, después de cada hechizo se cierra de golpe. */
    public static void cast(int kind, int style) {
        ACTOR.style = style;
        ACTOR.castAs(kind);
        if (ClientVoice.stage() == ClientVoice.CERRADO && !showing()) {
            shutIn = 12;
        }
    }

    /**
     * Un gesto que pide la mente del libro, con lo que ya sabe hacer: 1 se arrima, 2 se sacude, 3 se niega, 4 se abre solo
     * y 5 se cierra. Son los números de {@code Voz.Gesto}. No cambia ninguna regla. Con el libro guardado, arrimarse es
     * asomarse un momento por el borde de la vista; si el libro no está con su portador, no hay gesto.
     */
    public static void gesture(int kind) {
        if (!ClientBook.isCarried()) {
            return;
        }
        switch (kind) {
            case 1 -> nearing = NEAR_TICKS;
            case 2 -> ACTOR.shake();
            case 3 -> refuse();
            case 4 -> presenting = 80;
            case 5 -> shut = SHUT_TICKS;
            default -> { }
        }
    }

    /** Cuánto se aparta el libro de su portador, de 0 a 1. */
    static float aloof(float partial) {
        return Mth.lerp(partial, aloofBefore, aloof);
    }

    static float lean(float partial) {
        return Mth.lerp(partial, leanBefore, lean);
    }

    static float hide(float partial) {
        return Mth.lerp(partial, hideBefore, hide);
    }

    static int glyph(int page) {
        return page == CodeCinisPlayerData.NO_PAGE ? -1 : Spells.page(page).map(def -> Library.glyph(def.id().toString())).orElse(-1);
    }

    /** Cinco grosores: con 5, 12, 25, 40 y 60 páginas. */
    static int thicknessOf(int pages) {
        return pages < 12 ? 1 : pages < 25 ? 2 : pages < 40 ? 3 : pages < 60 ? 4 : 5;
    }
}
