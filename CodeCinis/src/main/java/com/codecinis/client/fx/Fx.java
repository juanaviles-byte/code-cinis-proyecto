package com.codecinis.client.fx;

import com.codecinis.CodeCinis;
import com.codecinis.client.LiveBook;
import com.codecinis.client.libro.BookSounds;
import com.codecinis.client.libro.Tomo;
import com.codecinis.net.BookFx;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Los efectos de los conjuros: dibujos propios y livianos, más unas pocas partículas de Minecraft (la de cada conjuro está
 * en {@code docs/code-cinis-conjuros.md}). Chispa es una línea roja, de ángulos y astillas; Candil es claro y redondo, y no
 * viaja. No comparten dibujos ni sonidos. Ningún efecto pasa de 40 dibujos, contando los propios y las partículas de
 * Minecraft. Los dos segundos son para lo que queda después (restos y marcas), no para el conjuro mismo: la nube de Vaho
 * dura lo que dura Vaho y las raíces lo que sujetan. Con el ajuste de partículas del juego en «Menos» o «Mínimas» salen
 * menos. La llama de Candil no usa ninguno: es un solo dibujo animado.
 */
public final class Fx {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/efecto/hoja.png");
    public static final float SHEET_SIZE = 128;
    /** Recortes de la hoja: columna, fila, ancho y alto de un cuadro. Los dibuja tools/efectos/hoja.py. */
    static final int[][] ASH = {{32, 8, 8, 8}, {40, 8, 8, 8}};
    public static final int[] FLAME = {0, 48, 8, 16};
    public static final int[] HALO = {32, 48, 16, 16};
    static final int[][] SMOKE = {{48, 48, 8, 8}, {56, 48, 8, 8}};
    /** Motas tibias: lo que queda flotando cuando la llama de Candil ya nació. */
    static final int[][] MOTES = {{112, 16, 8, 8}, {120, 16, 8, 8}};
    /** Chispa: la línea, sus astillas, el rastro que se enfría, el tajo y la marca agrietada. Todo rojo y en ángulo. */
    public static final int[] LINE = {0, 64, 32, 4};
    static final int[][] SHARDS = {{32, 64, 8, 4}, {40, 64, 8, 4}};
    static final int[] AFTER = {0, 68, 16, 4};
    static final int[] SLASH = {0, 76, 16, 16};
    static final int[] CRACKS = {0, 92, 16, 16};
    /** Candil antes de nacer: motas claras y un resplandor claro. Nada naranja. */
    static final int[][] PALE = {{64, 32, 8, 8}, {72, 32, 8, 8}, {80, 32, 8, 8}};
    public static final int[] PALE_HALO = {96, 32, 16, 16};

    /** Aliento de Brasa: lenguas en cuña echadas en el suelo y las brasas sueltas que deja. Naranja oscuro y humo. */
    static final int[] TONGUE = {64, 48, 16, 8};
    static final int[] GROUND_EMBER = {64, 56, 8, 8};

    /** Rocío: rayitas que caen, gotas de cuatro puntas que brillan y la salpicadura en el suelo. Celeste. */
    static final int[][] DROPS = {{88, 56, 8, 8}, {96, 56, 8, 8}};
    static final int[] GLINT = {104, 56, 8, 8};
    static final int[] SPLASH = {64, 64, 8, 8};

    /** Raíz: el surco quebrado, echado en el suelo, y la raíz torcida que sube y se seca. Café tierra. */
    static final int[] FURROW = {64, 72, 16, 8};
    static final int[] ROOT = {96, 64, 8, 16};
    /** Lo que tarda el surco en llegar, igual que en el servidor: un bloque por tick. */
    private static final int ROOT_EMERGE = com.codecinis.magic.Root.EMERGE;

    /** Vaho: bocanadas grandes de bordes en lóbulos, y las gotas que dejan en los bloques. Blanco grisáceo. */
    static final int[][] PUFF = {{64, 80, 16, 16}, {80, 80, 16, 16}};
    static final int[] DROPLETS = {96, 80, 8, 8};

    /** Brote: el tallo que brota, echa hojas, abre su flor (roja o clara) y se marchita; y las matas de pasto. Verde y flores. */
    static final int[][] STEM = {{64, 96, 8, 16}, {96, 96, 8, 16}};
    static final int[] TUFT = {64, 112, 8, 8};

    /** Llamado: la onda (un arco abierto), las notas y las huellas de pezuña y de pata. Verde claro. */
    static final int[] WAVE = {112, 80, 8, 16};
    static final int[][] NOTES = {{88, 112, 8, 8}, {96, 112, 8, 8}};
    static final int[][] PRINTS = {{104, 112, 8, 8}, {112, 112, 8, 8}};
    /** El verde de las notas de Minecraft: su color sale de este número. */
    private static final double NOTE_GREEN = 0.9;
    /** Cuándo empiezan a volver las respuestas: después de que las ondas salieron. */
    private static final int ANSWER = 14;

    /** La versión de los efectos en uso: 0 contenida, 1 intensa, 2 espectacular. La decide {@link #styleFor}. */
    private static int style = 1;

    /** La versión con que se dibuja lo que está en curso. */
    public static int style() {
        return style;
    }

    /**
     * Intensa es la normal. Espectacular se gana: solo sale en los conjuros cuya página ya está dominada. Quien quiera
     * menos en pantalla elige «contenidos» en la Contratapa, y entonces todo sale contenido.
     */
    public static int styleFor(int aspect) {
        int forced = com.codecinis.client.ClientPrefs.forcedStyle();
        if (forced >= 0) {
            return forced;
        }
        return com.codecinis.client.ClientPrefs.calmFx() ? 0 : aspect >= 2 ? 2 : 1;
    }

    /** Lo que sigue se dibuja con esa versión, hasta que se diga otra. */
    public static void use(int version) {
        style = Mth.clamp(version, 0, 2);
    }

    /**
     * Solo para medir: con esto encendido se suma en {@link #nanos} lo que tarda dibujar los efectos en cada cuadro (sus
     * dibujos, la línea de Chispa y las llamas de Candil). Lo enciende, lo lee y lo apaga el taller de pruebas.
     */
    public static boolean timed;
    public static long nanos;
    private static long sheetStarted;

    public static final ParticleRenderType SHEET = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder builder, TextureManager textures) {
            if (timed) {
                sheetStarted = System.nanoTime();
            }
            RenderSystem.depthMask(false);
            RenderSystem.setShaderTexture(0, TEXTURE);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.depthMask(true);
            if (timed) {
                nanos += System.nanoTime() - sheetStarted;
            }
        }

        @Override
        public String toString() {
            return "CODECINIS_EFECTOS";
        }
    };

    private static final RandomSource RANDOM = RandomSource.create();
    /** Cuenta lo que sale, para que las pruebas comprueben el tope. */
    private static int spawned;

    private Fx() {
    }

    public static int spawned() {
        return spawned;
    }

    public static void resetCount() {
        spawned = 0;
    }

    /** Llega del servidor. Cada cosa trae cuánto se ha usado ese conjuro: de ahí sale si se ve intensa o espectacular. */
    public static void accept(BookFx fx) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        use(styleFor(com.codecinis.client.libro.Library.aspectOf(fx.uses())));
        com.codecinis.client.claro.Marca.efecto(fx);
        com.codecinis.client.bloques.ConectaBloques.efecto(fx);
        switch (fx.kind()) {
            case CAST -> {
                com.codecinis.client.claro.Claro.lanzo((int) fx.a());
                // Cada conjuro se lanza a su manera: Chispa da un golpe, Candil es un aliento. Solo el golpe hace sonar el libro.
                int gesture = com.codecinis.magic.Spells.page((int) fx.a())
                        .map(page -> com.codecinis.client.libro.Library.gesture(page.id().toString())).orElse(0);
                LiveBook.cast(gesture, style);
                Tomo tomo = LiveBook.ACTOR.tomo();
                if (tomo != null && gesture == 0) {
                    BookSounds.play(tomo, "lanzar");
                }
            }
            case REFUSE -> {
                // El libro se cierra de golpe solo cuando es él quien se niega. Lo demás se dice en la línea del conjuro.
                if (fx.b() == 0) {
                    LiveBook.refuse();
                }
                com.codecinis.client.claro.Claro.fallo((int) fx.a(), (int) fx.b(), (int) fx.c());
            }
            case SPARK_HIT -> sparkHit(level, fx.x(), fx.y(), fx.z(), fx.a(), fx.b(), fx.c(), false);
            case SPARK_HIT_SMALL -> sparkHit(level, fx.x(), fx.y(), fx.z(), fx.a(), fx.b(), fx.c(), true);
            case SPARK_FIZZLE -> {
                fizzle(level, fx.x(), fx.y(), fx.z(), fx.a(), fx.b(), fx.c());
                sparkOnWater(level, fx.x(), fx.y(), fx.z(), fx.a(), fx.b(), fx.c());
            }
            case CANDLE_LIT -> candleLit(level, fx.x(), fx.y(), fx.z(), fx.a() != 0);
            case CANDLE_OUT -> candleOut(level, fx.x(), fx.y(), fx.z());
            case CANDLE_FLASH -> candleFlash(level, fx.x(), fx.y(), fx.z());
            case EMBER_BREATH -> emberBreath(level, fx.x(), fx.y(), fx.z(), fx.a(), Math.abs(fx.b()), fx.c(), fx.b() < 0);
            case DEW -> dew(level, fx.x(), fx.y(), fx.z(), level.getEntity(fx.entity()), fx.b(), fx.c() != 0);
            case DEW_BROKEN -> dewBroken(level, fx.x(), fx.y(), fx.z());
            case ROOT -> root(level, fx.x(), fx.y(), fx.z(), fx.a(), Math.round(Math.abs(fx.b())), (int) fx.c() % 1000, (int) fx.c() / 1000 % 2 == 1,
                    fx.c() >= 2000, fx.b() < 0);
            case ROOT_HOLD -> rootHold(level, fx.x(), fx.y(), fx.z(), fx.a(), (int) fx.b(), (int) fx.c() % com.codecinis.magic.Root.WAITS_FOR_FURROW,
                    fx.c() >= com.codecinis.magic.Root.WAITS_FOR_FURROW ? ROOT_EMERGE : 0);
            case MIST -> mist(level, fx.x(), fx.y(), fx.z(), fx.a(), (int) fx.b(), fx.c() != 0);
            case SPROUT -> sprout(level, fx.x(), fx.y(), fx.z(), fx.a(), fx.b() != 0, fx.c() != 0);
            case CALL -> call(level, fx.x(), fx.y(), fx.z(), fx.a(), (int) fx.b(), fx.c() != 0);
            case CALL_ANSWER -> callAnswer(level, fx.x(), fx.y(), fx.z(), fx.a(), fx.c(), (int) fx.b());
        }
    }

    /** Los adornos chicos solo pasan si el ajuste de partículas del juego no está en «Mínimas». */
    public static boolean frills() {
        return Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL;
    }

    /** Cuántos de {@code count} salen con el ajuste de partículas del juego. */
    private static int budget(int count) {
        ParticleStatus status = Minecraft.getInstance().options.particles().get();
        return status == ParticleStatus.ALL ? count : Math.max(1, Math.round(count * (status == ParticleStatus.DECREASED ? 0.6F : 0.3F)));
    }

    private static FxParticle add(ClientLevel level, double x, double y, double z, int[] sprite) {
        FxParticle particle = new FxParticle(level, x, y, z, sprite);
        Minecraft.getInstance().particleEngine.add(particle);
        spawned++;
        return particle;
    }

    private static float spread(float amount) {
        return (RANDOM.nextFloat() - 0.5F) * 2 * amount;
    }

    /** Hasta cuántos bloques de vuelo suelta astillas el rastro espectacular. Más allá no: así una Chispa arrancada cabe en 40 dibujos. */
    static final double SHARD_REACH = 9;

    /**
     * Viaja: por donde pasó la línea queda un rastro rojo que en un cuarto de segundo se enfría a ceniza. {@code flown} es
     * cuántos bloques llevaba en vuelo al empezar este tramo.
     */
    public static void sparkAfter(ClientLevel level, double x0, double y0, double z0, double x1, double y1, double z1, boolean weak,
            double flown) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;
        float half = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) / 2;
        if (half < 0.05F) {
            return;
        }
        add(level, (x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2, AFTER).frames(4, 0).life(weak ? 4 : 5 + style * 2, 0).size(half, half)
                .alpha(0.95F, 0.45F).along(dx, dy, dz, weak ? 0.02F : 0.026F + 0.008F * style);
        if (style >= 1 && !weak && Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL) {
            // En el viaje pierde materia, y esa materia cae: un grano de ceniza por tramo.
            double lost = RANDOM.nextFloat();
            add(level, x0 + dx * lost, y0 + dy * lost, z0 + dz * lost, ASH[RANDOM.nextInt(ASH.length)]).life(16 + RANDOM.nextInt(8), 2)
                    .size(0.06F, 0.04F).alpha(0.9F, 0).move(spread(0.01F), -0.01, spread(0.01F), 0.35F, 0.95F).spin(spread(0.12F));
        }
        if (style == 2 && !weak && flown < SHARD_REACH && Minecraft.getInstance().options.particles().get() == ParticleStatus.ALL) {
            // Espectacular: del rastro se suelta una astilla que cae. Solo en los primeros tramos.
            double at = RANDOM.nextFloat();
            shard(level, x0 + dx * at, y0 + dy * at, z0 + dz * at, dx * 0.02 + spread(0.03F), 0.02 + spread(0.02F), dz * 0.02 + spread(0.03F),
                    7 + RANDOM.nextInt(4), 1, 0.12F);
        }
    }

    /** Una astilla: un trozo corto de la línea, que vuela hacia donde apunta y se apaga. */
    private static void shard(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, int life, int delay,
            float half) {
        add(level, x, y, z, SHARDS[RANDOM.nextInt(SHARDS.length)]).life(life, delay).size(half, half * 0.4F).alpha(1, 0.5F)
                .move(vx, vy, vz, 0.45F, 0.84F).along(vx, vy, vz, 0.024F);
    }

    /** Astillas que saltan desde el golpe: se abren en torno a la cara golpeada, o hacia todos lados si fue en una criatura. */
    private static void shards(ClientLevel level, double x, double y, double z, float nx, float ny, float nz, int count, float speed,
            int delay) {
        for (int i = budget(count); i > 0; i--) {
            float fast = speed * (0.7F + RANDOM.nextFloat() * 0.6F);
            shard(level, x, y, z, (nx * 0.55F + spread(0.8F)) * fast, (ny * 0.55F + spread(0.8F) + 0.15F) * fast, (nz * 0.55F + spread(0.8F)) * fast,
                    5 + RANDOM.nextInt(4), delay, 0.13F + RANDOM.nextFloat() * 0.07F);
        }
    }

    private static void ash(ClientLevel level, double x, double y, double z, float nx, float nz, int count, int delay) {
        for (int i = budget(count); i > 0; i--) {
            add(level, x + spread(0.12F), y + spread(0.12F), z + spread(0.12F), ASH[RANDOM.nextInt(ASH.length)])
                    .life(24 + RANDOM.nextInt(11), delay).size(0.07F, 0.05F).alpha(0.9F, 0)
                    .move(nx * 0.02 + spread(0.02F), 0.01, nz * 0.02 + spread(0.02F), 0.1F, 0.95F).spin(spread(0.12F));
        }
    }

    /**
     * Golpea: seco. Saltan astillas rojas, y queda una marca agrietada que se enfría del rojo al gris; en una criatura, un
     * tajo. Nada redondo, ni luz ni resplandor: eso es de Candil. Todo termina antes de dos segundos, también la marca. Contenida: tres astillas y la marca. Intensa: seis, ceniza
     * y un hilo de humo. Espectacular: dos tandas de astillas y la grieta se abre una segunda vez, más grande.
     */
    public static void sparkHit(ClientLevel level, double x, double y, double z, float nx, float ny, float nz, boolean weak) {
        boolean block = nx != 0 || ny != 0 || nz != 0;
        double ox = x + nx * 0.06;
        double oy = y + ny * 0.06;
        double oz = z + nz * 0.06;
        // La partícula de Chispa en Minecraft: una o dos gotas de lava que saltan del golpe. Duran menos de un segundo.
        lava(level, ox, oy, oz, weak || style == 0 ? 1 : 2);
        if (weak) {
            shards(level, ox, oy, oz, nx, ny, nz, 2, 0.14F, 0);
            if (block) {
                add(level, x + nx * 0.012, y + ny * 0.012, z + nz * 0.012, CRACKS).frames(4, 0).life(24, 0).size(0.2F, 0.2F).alpha(1, 0.3F)
                        .onFace(nx, ny, nz);
            } else {
                add(level, ox, oy, oz, SLASH).frames(3, 0).life(4, 0).size(0.2F, 0.26F);
            }
            return;
        }
        shards(level, ox, oy, oz, nx, ny, nz, style == 0 ? 3 : style == 1 ? 6 : 8, 0.22F + 0.05F * style, 0);
        if (style == 2) {
            shards(level, ox, oy, oz, nx, ny, nz, 4, 0.13F, 3);
        }
        if (block) {
            float mark = 0.32F + 0.1F * style;
            add(level, x + nx * 0.012, y + ny * 0.012, z + nz * 0.012, CRACKS).frames(4, 0).life(30 + 5 * style, 0).size(mark, mark)
                    .alpha(1, 0.3F).onFace(nx, ny, nz);
            if (style == 2) {
                add(level, x + nx * 0.014, y + ny * 0.014, z + nz * 0.014, CRACKS).frames(4, 0).life(36, 2).size(0.3F, 0.74F).alpha(0.7F, 0)
                        .onFace(nx, ny, nz);
            }
        } else {
            add(level, ox, oy, oz, SLASH).frames(3, 0).life(5 + style, 0).size(0.3F + 0.07F * style, 0.42F + 0.1F * style);
            if (style == 2) {
                add(level, ox, oy, oz, SLASH).frames(3, 0).life(7, 2).size(0.4F, 0.7F).alpha(0.7F, 0);
            }
        }
        ash(level, ox, oy, oz, nx, nz, 1 + style, 2);
        for (int i = 0; i < style; i++) {
            add(level, ox, oy, oz, SMOKE[i % 2]).life(20, 5 + i * 4).size(0.08F, 0.18F).alpha(0.55F, 0)
                    .move(spread(0.012F), 0.026, spread(0.012F), 0, 0.95F);
        }
    }

    /**
     * Lo más que dura una gota de lava de Chispa: Minecraft le daría hasta cuatro segundos. Mientras dura, la gota suelta
     * su propio humo (una voluta cada dos ticks, más o menos), que es de Minecraft y no se cuenta: por eso dura poco.
     */
    private static final int LAVA_TICKS = 12;

    /** Gotas de lava de Minecraft en el golpe. Cuentan dentro del tope de 40, y se les acorta la vida. */
    private static void lava(ClientLevel level, double x, double y, double z, int count) {
        for (int i = budget(count); i > 0; i--) {
            net.minecraft.client.particle.Particle drop = Minecraft.getInstance().particleEngine
                    .createParticle(net.minecraft.core.particles.ParticleTypes.LAVA, x, y, z, 0, 0, 0);
            if (drop != null) {
                drop.setLifetime(Math.min(drop.getLifetime(), LAVA_TICKS));
                spawned++;
            }
        }
    }

    /** Termina en el aire: la línea se quiebra en un par de astillas que siguen de largo, y ceniza. */
    public static void fizzle(ClientLevel level, double x, double y, double z, float dx, float dy, float dz) {
        for (int i = budget(1 + style); i > 0; i--) {
            shard(level, x, y, z, dx * 0.12 + spread(0.04F), dy * 0.12 + spread(0.04F), dz * 0.12 + spread(0.04F), 6 + RANDOM.nextInt(3), 0,
                    0.14F);
        }
        ash(level, x, y, z, 0, 0, 2 + style, 1);
    }

    /**
     * Si la línea murió en el agua: chirría donde entró, una astilla da dos saltos sobre ella y se apaga con un hilo de humo.
     * Es solo adorno, en el juego de quien mira: lo que hace la Chispa no cambia. Mira a lo más quince bloques, una vez, al
     * llegar el aviso. Con las partículas en «Mínimas» no pasa.
     */
    private static void sparkOnWater(ClientLevel level, double x, double y, double z, float dx, float dy, float dz) {
        if (Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL) {
            return;
        }
        // Desde donde se deshizo, hacia atrás por su camino: busca el agua y después por dónde entró a ella.
        net.minecraft.core.BlockPos.MutableBlockPos pos = new net.minecraft.core.BlockPos.MutableBlockPos();
        boolean wet = false;
        double back = 0;
        for (; back <= 7; back += 0.5) {
            boolean water = level.getFluidState(pos.set(Mth.floor(x - dx * back), Mth.floor(y - dy * back), Mth.floor(z - dz * back)))
                    .is(net.minecraft.tags.FluidTags.WATER);
            if (wet && !water) {
                break;
            }
            wet |= water;
        }
        if (!wet || back > 7) {
            return;
        }
        double inX = x - dx * (back - 0.25);
        double inY = y - dy * (back - 0.25);
        double inZ = z - dz * (back - 0.25);
        // Si entró por arriba, salta a ras del agua; si entró por el costado de una caída, a la altura por donde entró.
        int top = Mth.floor(y - dy * (back - 0.5));
        if (!level.getFluidState(pos.set(Mth.floor(x - dx * (back - 0.5)), top + 1, Mth.floor(z - dz * (back - 0.5)))).is(net.minecraft.tags.FluidTags.WATER)) {
            inY = top + 0.95;
        }
        double flat = Math.sqrt(dx * dx + dz * dz);
        float turn = RANDOM.nextFloat() * Mth.TWO_PI;
        double hx = flat > 0.2 ? dx / flat : Mth.cos(turn);
        double hz = flat > 0.2 ? dz / flat : Mth.sin(turn);
        later(inX, inY, inZ, SoundEvents.FIRE_EXTINGUISH, 0.3F, 2, 0);
        // Dos saltos, el segundo más corto. Cada uno cae donde empieza lo siguiente.
        double[] reach = {0, 0.85, 1.3};
        for (int hop = 0; hop < 2; hop++) {
            double fromX = inX + hx * reach[hop];
            double fromZ = inZ + hz * reach[hop];
            float up = hop == 0 ? 0.11F : 0.08F;
            int ticks = hop == 0 ? 6 : 5;
            double along = (reach[hop + 1] - reach[hop]) / ticks;
            add(level, fromX, inY + 0.05, fromZ, SHARDS[hop]).life(ticks, hop * 6).size(0.12F, 0.05F).alpha(1, 0.6F)
                    .move(hx * along, up, hz * along, 0.9F, 1).along(hx, 0.3, hz, 0.024F);
            sparkle(net.minecraft.core.particles.ParticleTypes.SPLASH, inX + hx * reach[hop + 1], inY, inZ + hz * reach[hop + 1], hx * 0.05, 0,
                    hz * 0.05, hop * 6 + ticks, 8);
        }
        double outX = inX + hx * reach[2];
        double outZ = inZ + hz * reach[2];
        for (int i = 0; i < 3; i++) {
            add(level, outX + spread(0.04F), inY + 0.05, outZ + spread(0.04F), SMOKE[i % 2]).life(18 + RANDOM.nextInt(6), 11 + i * 2)
                    .size(0.05F, 0.14F).alpha(0.7F, 0).move(spread(0.006F), 0.03, spread(0.006F), 0, 0.97F).spin(spread(0.05F));
        }
        later(outX, inY, outZ, SoundEvents.FIRE_EXTINGUISH, 0.2F, 1.5F, 11);
    }

    /** Un resplandor redondo y claro que crece y se va: el lenguaje de Candil. Nada de puntas ni de líneas. */
    private static void bloom(ClientLevel level, double x, double y, double z, float from, float to, int life, int delay, float alpha) {
        add(level, x, y, z, PALE_HALO).life(life, delay).size(from, to).alpha(alpha, 0).upright();
    }

    /**
     * Candil no viaja. Las motas claras del lugar se juntan donde se mira, cada vez más apretadas, y cuando llegan se abren
     * en llama. Hasta ese momento no hay nada naranja: solo puntos claros y redondos. Contenida: seis motas y un resplandor.
     * Intensa: nueve, y dos motas tibias suben de la llama recién nacida. Espectacular: vienen de más lejos en dos tandas,
     * el resplandor late dos veces y quedan tres luciérnagas dando una vuelta. Al nacer la llama saltan de ella unos
     * destellos de cera de Minecraft. Lo que queda es la llama; las motas tibias, las luciérnagas y los destellos son restos,
     * y todos se van antes de {@value #REMAINS} ticks desde que se lanzó.
     */
    public static void candleLit(ClientLevel level, double x, double y, double z, boolean weak) {
        int arrival = CandleRenderer.ARRIVAL;
        int count = weak ? 4 : 6 + style * 3 + (style == 2 ? 2 : 0);
        float reach = weak ? 0.6F : 0.85F + 0.3F * style;
        for (int i = budget(count); i > 0; i--) {
            gather(level, x, y, z, reach * (0.7F + RANDOM.nextFloat() * 0.5F), RANDOM.nextInt(4), arrival, i % 3 == 0 ? 1 : 0);
        }
        if (style == 2 && !weak) {
            // La primera tanda: motas diminutas que vienen de lejos y llegan antes.
            for (int i = budget(6); i > 0; i--) {
                gather(level, x, y, z, 1.7F + RANDOM.nextFloat() * 0.6F, 0, arrival - 2, 2);
            }
        }
        bloom(level, x, y, z, 0.1F, weak ? 0.34F : 0.5F + 0.14F * style, 6 + style, arrival - 1, 0.8F);
        if (style == 2 && !weak) {
            bloom(level, x, y, z, 0.2F, 0.95F, 12, arrival + 6, 0.35F);
        }
        // La llama ya nació: de ella suben motas tibias. Son restos: se van antes de dos segundos desde el lanzamiento.
        for (int i = budget(weak ? 0 : style * 2); i > 0; i--) {
            double angle = i * 2.4;
            int delay = arrival + 2 + i * 2;
            add(level, x + Math.cos(angle) * 0.14, y - 0.05, z + Math.sin(angle) * 0.14, MOTES[i % 2])
                    .life(Math.min(18 + RANDOM.nextInt(6), REMAINS - delay), delay)
                    .size(0.09F, 0.02F).alpha(1, 0.1F).move(spread(0.004F), 0.018 + RANDOM.nextFloat() * 0.01, spread(0.004F), 0, 0.98F);
        }
        if (style == 2 && !weak) {
            for (int i = 0; i < 3; i++) {
                double angle = i * 2.1 + 0.5;
                int delay = arrival + 2 + i * 2;
                add(level, x + Math.cos(angle) * 0.45, y + 0.1 + i * 0.12, z + Math.sin(angle) * 0.45, PALE[1]).life(REMAINS - delay, delay)
                        .size(0.08F, 0.03F).alpha(0.9F, 0).move(-Math.sin(angle) * 0.035, 0.004, Math.cos(angle) * 0.035, 0, 0.955F);
            }
        }
        // La partícula de Candil en Minecraft: destellos de cera que saltan de la llama recién nacida, no antes.
        for (int i = budget(weak ? 1 : 2 + style); i > 0; i--) {
            double angle = i * 2.3 + RANDOM.nextFloat();
            sparkle(net.minecraft.core.particles.ParticleTypes.WAX_ON, x + Math.cos(angle) * 0.16, y + 0.05 + RANDOM.nextFloat() * 0.2,
                    z + Math.sin(angle) * 0.16, Math.cos(angle) * 4, 2 + RANDOM.nextFloat() * 3, Math.sin(angle) * 4, arrival,
                    REMAINS - arrival - 2);
        }
        candleSound(x, y, z, weak);
    }

    /** Los restos de un efecto (lo que queda cuando el conjuro ya hizo lo suyo) se van antes de estos ticks: dos segundos. */
    static final int REMAINS = 40;

    /** El sonido sigue al dibujo: tres notas que suben mientras las motas se juntan, y la vela al abrirse en llama. */
    public static void candleSound(double x, double y, double z, boolean weak) {
        int arrival = CandleRenderer.ARRIVAL;
        float loud = weak ? 0.6F : 1;
        later(x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, 0.3F * loud, 1.15F, 0);
        later(x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, 0.36F * loud, 1.45F, arrival / 3);
        later(x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, 0.42F * loud, 1.8F, arrival * 2 / 3);
        later(x, y, z, SoundEvents.CANDLE_AMBIENT, 1.5F * loud, 1.05F, arrival);
        later(x, y, z, SoundEvents.AMETHYST_BLOCK_RESONATE, (0.3F + 0.12F * style) * loud, 1.3F, arrival);
    }

    /** Una mota clara que viene desde {@code reach} bloques y llega justo cuando la llama nace. Se aprieta al acercarse. */
    private static void gather(ClientLevel level, double x, double y, double z, float reach, int delay, int arrival, int sprite) {
        double turn = RANDOM.nextFloat() * Mth.TWO_PI;
        double rise = (RANDOM.nextFloat() - 0.35F) * 1.2;
        double flat = Math.sqrt(Math.max(0.1, 1 - Math.min(1, rise * rise)));
        double fx = Math.cos(turn) * flat * reach;
        double fy = rise * reach * 0.8;
        double fz = Math.sin(turn) * flat * reach;
        int life = Math.max(3, arrival - delay);
        add(level, x + fx, y + fy, z + fz, PALE[sprite]).life(life, delay).size(sprite == 2 ? 0.07F : 0.1F, 0.05F).alpha(0.55F, 1)
                .move(-fx / life, -fy / life, -fz / life, 0, 1).upright();
    }

    /** Ya había una luz ahí: responde con un destello breve y claro. No gasta nada. */
    public static void candleFlash(ClientLevel level, double x, double y, double z) {
        bloom(level, x, y, z, 0.2F, 0.55F + 0.1F * style, 6, 0, 0.75F);
        for (int i = budget(3 + style); i > 0; i--) {
            double angle = i * 2.2 + RANDOM.nextFloat();
            add(level, x, y, z, PALE[i % 2]).life(9, 0).size(0.08F, 0.03F).alpha(1, 0.2F)
                    .move(Math.cos(angle) * 0.045, 0.02 + spread(0.02F), Math.sin(angle) * 0.045, 0, 0.86F).upright();
        }
        later(x, y, z, SoundEvents.AMETHYST_BLOCK_HIT, 0.45F, 1.7F, 0);
    }

    /** Termina: la llama se apaga con un hilo de humo y una última mota que baja. Con más fuerza, el hilo es más largo. */
    public static void candleOut(ClientLevel level, double x, double y, double z) {
        for (int i = budget(4 + style * 2); i > 0; i--) {
            add(level, x + Mth.sin(i * 1.9F) * 0.03, y - 0.05, z + Mth.cos(i * 1.3F) * 0.03, SMOKE[i % 2])
                    .life(Math.min(26 + RANDOM.nextInt(8), REMAINS - i * 2), i * 2)
                    .size(0.05F, 0.13F).alpha(0.75F, 0).move(Mth.sin(i * 2.4F) * 0.006, 0.035, Mth.cos(i * 1.7F) * 0.006, 0, 0.97F)
                    .spin(spread(0.05F));
        }
        for (int i = 0; i < 1 + style; i++) {
            add(level, x + spread(0.08F), y, z + spread(0.08F), MOTES[i % 2]).life(24, i * 3).size(0.09F, 0.02F).alpha(1, 0.1F)
                    .move(spread(0.01F), -0.012, spread(0.01F), 0.08F, 0.96F);
        }
    }

    /** La altura del suelo en ese punto, mirando un bloque arriba y dos abajo: los dibujos echados se apoyan ahí. */
    private static double groundY(ClientLevel level, double x, double y, double z) {
        net.minecraft.core.BlockPos.MutableBlockPos pos = new net.minecraft.core.BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(y + 0.5), Mth.floor(z));
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            pos.move(0, 1, 0);
        }
        for (int down = 0; down < 3; down++) {
            pos.move(0, -1, 0);
            net.minecraft.world.phys.shapes.VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                return pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
            }
        }
        return y;
    }

    /** Una partícula de Minecraft: cuenta dentro del tope de 40 igual que un dibujo propio. */
    private static void vanilla(ClientLevel level, net.minecraft.core.particles.ParticleOptions type, double x, double y, double z, double vx,
            double vy, double vz) {
        level.addParticle(type, x, y, z, vx, vy, vz);
        spawned++;
    }

    /**
     * Aliento de Brasa: un abanico ancho, a ras de suelo, que se frena solo. Dos filas de lenguas echadas en el suelo salen
     * de los pies, se abren y se alargan; de ellas saltan llamas chicas, y donde se frenan queda humo y brasas sueltas que
     * se enfrían. Nada vuela ni sube: eso es de Chispa y de Candil. Contenida: siete lenguas. Intensa: diez, con llamas y
     * más brasas. Espectacular: doce y una tercera fila que relame el suelo.
     */
    public static void emberBreath(ClientLevel level, double x, double y, double z, float yaw, float range, float halfArc, boolean weak) {
        float wide = halfArc * Mth.DEG_TO_RAD;
        int inner = weak ? 2 : 3 + style;
        int outer = weak ? 3 : 4 + style * 2 - (style == 2 ? 1 : 0);
        row(level, x, y, z, yaw, wide * 0.8F, range * 0.42F, budget(inner), 0, weak);
        row(level, x, y, z, yaw, wide, range * 0.8F, budget(outer), 2, weak);
        if (style == 2 && !weak) {
            row(level, x, y, z, yaw + 0.12F, wide * 0.7F, range * 0.62F, budget(3), 6, false);
        }
        // Las llamas de Minecraft: pocas, bajas, hacia afuera. Y lo que queda: humo en el borde y brasas sueltas en el suelo.
        for (int i = budget(weak ? 2 : 3 + style * 2); i > 0; i--) {
            float angle = yaw + spread(wide);
            double dx = -Mth.sin(angle);
            double dz = Mth.cos(angle);
            double far = range * (0.25 + RANDOM.nextFloat() * 0.4);
            double px = x + dx * far;
            double pz = z + dz * far;
            vanilla(level, net.minecraft.core.particles.ParticleTypes.FLAME, px, groundY(level, px, y, pz) + 0.12, pz, dx * 0.07, 0.012, dz * 0.07);
        }
        for (int i = budget(weak ? 1 : 2 + style * 2); i > 0; i--) {
            float angle = yaw + spread(wide);
            double far = range * (0.45 + RANDOM.nextFloat() * 0.5);
            double px = x - Mth.sin(angle) * far;
            double pz = z + Mth.cos(angle) * far;
            // Las brasas sueltas son lo que queda: cada una se enfría en dos segundos a lo más.
            add(level, px, groundY(level, px, y, pz) + 0.02, pz, GROUND_EMBER).frames(3, 0)
                    .life(Math.min(REMAINS, 30 + RANDOM.nextInt(16) + style * 6), 8 + RANDOM.nextInt(5))
                    .size(0.11F, 0.09F).alpha(1, 0.5F).ground(Mth.cos(angle), Mth.sin(angle));
        }
        for (int i = weak ? 1 : 1 + style; i > 0; i--) {
            float angle = yaw + spread(wide);
            double far = range * (0.7 + RANDOM.nextFloat() * 0.25);
            add(level, x - Mth.sin(angle) * far, y + 0.25, z + Mth.cos(angle) * far, SMOKE[i % 2]).life(22 + RANDOM.nextInt(8), 9 + i * 2)
                    .size(0.12F, 0.3F).alpha(0.6F, 0).move(spread(0.01F), 0.03, spread(0.01F), 0, 0.95F);
        }
        emberBreathSound(x, y, z, weak);
    }

    /** Una fila de lenguas del abanico: nacen cerca de los pies, corren hacia afuera frenándose y se alargan. */
    private static void row(ClientLevel level, double x, double y, double z, float yaw, float wide, float far, int count, int delay, boolean weak) {
        for (int i = 0; i < count; i++) {
            float angle = yaw + (count == 1 ? 0 : (i / (float) (count - 1) - 0.5F) * 2 * wide) + spread(0.05F);
            double dx = -Mth.sin(angle);
            double dz = Mth.cos(angle);
            int life = 10 + style * 2 + RANDOM.nextInt(3);
            float drag = 0.8F;
            // Con ese freno recorre «far» en su vida: sale rápido y llega casi quieta.
            double speed = (far - 0.5) * (1 - drag) / (1 - Math.pow(drag, life));
            float length = Math.min(1.25F, far * 0.5F) * (weak ? 0.7F : 1);
            add(level, x + dx * 0.5, groundY(level, x + dx * far, y, z + dz * far) + 0.03 + i * 0.003 + delay * 0.002, z + dz * 0.5, TONGUE)
                    .frames(3, 0).life(life, delay + i % 2).size(0.3F, length).alpha(1, 0.4F).move(dx * speed, 0, dz * speed, 0, drag).ground(dx, dz);
        }
    }

    /** El soplo grave, el crujido de las brasas y, al frenarse, el humo. Ninguno lo usa otro conjuro. */
    public static void emberBreathSound(double x, double y, double z, boolean weak) {
        float loud = weak ? 0.6F : 1;
        later(x, y, z, SoundEvents.FIRECHARGE_USE, 0.5F * loud, weak ? 0.8F : 0.62F, 0);
        later(x, y, z, SoundEvents.FURNACE_FIRE_CRACKLE, 0.9F * loud, 0.8F, 2);
        later(x, y, z, SoundEvents.SMOKER_SMOKE, 0.7F * loud, 1.15F, 10);
    }

    /**
     * Rocío: una llovizna que cae suave desde arriba, derecha, sobre quien sana, y lo sigue si camina. Nada sale de quien
     * lanza ni viaja de lado. Donde las gotas tocan el suelo salpican, y al final quedan gotas que brillan sobre el cuerpo.
     * Contenida: doce rayitas y tres brillos. Intensa: dieciséis, con gotas de agua de Minecraft. Espectacular: veinte, en
     * un círculo más ancho, y cinco brillos.
     */
    public static void dew(ClientLevel level, double x, double y, double z, net.minecraft.world.entity.Entity target, float height, boolean weak) {
        float wide = 0.55F + 0.12F * style;
        for (int i = budget(weak ? 8 : 12 + style * 4); i > 0; i--) {
            double angle = RANDOM.nextFloat() * Mth.TWO_PI;
            double far = Math.sqrt(RANDOM.nextFloat()) * wide;
            FxParticle drop = add(level, x + Math.cos(angle) * far, y + height + 0.9 + RANDOM.nextFloat() * 0.5, z + Math.sin(angle) * far,
                    DROPS[i % 2]).life(14, RANDOM.nextInt(22)).size(0.1F, 0.08F).alpha(0.95F, 0.45F).move(0, -0.085, 0, 0, 1).upright();
            follow(drop, target);
        }
        for (int i = budget(weak ? 1 : 1 + style * 2); i > 0; i--) {
            double angle = RANDOM.nextFloat() * Mth.TWO_PI;
            vanilla(level, net.minecraft.core.particles.ParticleTypes.FALLING_WATER, x + Math.cos(angle) * wide * 0.8, y + height + 1.1,
                    z + Math.sin(angle) * wide * 0.8, 0, 0, 0);
        }
        double floor = groundY(level, x, y, z) + 0.02;
        for (int i = budget(weak ? 1 : 2 + style); i > 0; i--) {
            double angle = RANDOM.nextFloat() * Mth.TWO_PI;
            add(level, x + Math.cos(angle) * wide, floor, z + Math.sin(angle) * wide, SPLASH).frames(3, 0).life(7, 12 + RANDOM.nextInt(16))
                    .size(0.12F, 0.2F).alpha(0.9F, 0.2F).ground(Math.cos(angle), Math.sin(angle));
        }
        // Lo que queda: gotas que brillan sobre quien sana.
        for (int i = weak ? 2 : 3 + style; i > 0; i--) {
            double angle = i * 2.3 + RANDOM.nextFloat();
            FxParticle glint = add(level, x + Math.cos(angle) * 0.33, y + height * (0.35 + 0.5 * RANDOM.nextFloat()), z + Math.sin(angle) * 0.33,
                    GLINT).frames(2, 3).life(12, 18 + i * 2).size(0.07F, 0.12F).alpha(1, 0.1F).upright();
            follow(glint, target);
        }
        dewSound(x, y + height, z, weak);
    }

    private static void follow(FxParticle particle, net.minecraft.world.entity.Entity target) {
        if (target != null) {
            particle.follow(target);
        }
    }

    /** Tres gotas de estalactita, cada una a su altura, sobre un hilo de agua; al final, dos gotas claras que brillan. */
    public static void dewSound(double x, double y, double z, boolean weak) {
        float loud = weak ? 0.6F : 1;
        later(x, y, z, SoundEvents.BOTTLE_FILL, 0.22F * loud, 1.7F, 1);
        later(x, y, z, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1.4F * loud, 1.2F, 0);
        later(x, y, z, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1.4F * loud, 1.5F, 7);
        later(x, y, z, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1.4F * loud, 1.35F, 15);
        later(x, y, z, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, 1.1F * loud, 1.5F, 22);
        if (!weak) {
            later(x, y, z, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, 0.9F, 1.8F, 28);
        }
    }

    /** Un golpe cortó el Rocío: las gotas saltan hacia los lados y caen. */
    public static void dewBroken(ClientLevel level, double x, double y, double z) {
        for (int i = budget(4 + style); i > 0; i--) {
            double angle = i * 1.7 + RANDOM.nextFloat();
            add(level, x, y, z, DROPS[i % 2]).life(9, 0).size(0.09F, 0.06F).alpha(1, 0.2F)
                    .move(Math.cos(angle) * 0.09, 0.07 + RANDOM.nextFloat() * 0.05, Math.sin(angle) * 0.09, 0.7F, 0.9F).upright();
        }
        later(x, y, z, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1.2F, 0.6F, 0);
        later(x, y, z, SoundEvents.GENERIC_SPLASH, 0.12F, 1.9F, 0);
    }

    /**
     * Raíz: un surco quebrado avanza por el suelo, un bloque por tick, levantando tierra del propio suelo; cuando llega,
     * de él suben raíces torcidas, que se quedan lo que dura el agarre y después se secan. Va pegado al suelo y sube y
     * baja escalones. Contenida: el surco y una raíz cada dos bloques. Intensa: tierra que salta y una raíz por bloque.
     * Espectacular: más raíces, a los dos lados, y un segundo salto de tierra al emerger.
     */
    public static void root(ClientLevel level, double x, double y, double z, float yaw, int length, int hold, boolean wide, boolean forked,
            boolean weak) {
        double dx = -Mth.sin(yaw);
        double dz = Mth.cos(yaw);
        double floor = y;
        // El conjuro entero no pasa de 40 dibujos: un surco solo usa hasta 28 y deja 12 para las raíces que sujetan; dos surcos, 16 cada uno.
        int room = (forked ? 16 : 28) - length;
        int dust = weak || style == 0 || Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL ? 0
                : Math.max(0, Math.min((length + 1) / 2, room / 3));
        int roots = Math.max(0, Math.min(weak ? length / 2 : style == 0 ? (length + 1) / 2 : style == 1 ? length : length + length / 2, room - dust));
        int spare = roots;
        for (int step = 1; step <= length; step++) {
            double px = x + dx * step;
            double pz = z + dz * step;
            floor = groundY(level, px, floor, pz);
            int stays = ROOT_EMERGE - step + hold + 12;
            add(level, px, floor + 0.02 + step * 0.001, pz, FURROW).frames(2, 0).life(stays, step - 1).size(wide ? 1.0F : 0.7F, wide ? 1.0F : 0.7F)
                    .alpha(1, 0.7F).ground(dx, dz);
            if (dust > 0 && step % 2 == 1) {
                dust--;
                // La tierra que levanta es la del suelo que pisa: la partícula de bloque de Minecraft.
                net.minecraft.core.BlockPos under = net.minecraft.core.BlockPos.containing(px, floor - 0.1, pz);
                net.minecraft.world.level.block.state.BlockState ground = level.getBlockState(under);
                if (!ground.isAir()) {
                    vanilla(level, new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, ground).setPos(under),
                            px, floor + 0.1, pz, spread(0.05F), 0.12, spread(0.05F));
                }
            }
            // Las raíces emergen cuando el surco ya llegó, de la punta hacia quien lanzó.
            for (int here = Math.round(spare / (float) (length - step + 1)); here > 0; here--, spare--) {
                double side = (wide ? 0.6 : 0.4) * (spare % 2 == 0 ? 1 : -1) * (0.4 + RANDOM.nextFloat() * 0.6);
                double along = spread(0.35F);
                add(level, px + dx * along - dz * side, floor + 0.5, pz + dz * along + dx * side, ROOT).frames(4, 0)
                        .life(hold + 16 + RANDOM.nextInt(6), ROOT_EMERGE + (length - step) / 2).size(0.2F, 0.27F).alpha(1, 0.75F).upright();
            }
        }
        rootSound(x + dx * length / 2, y, z + dz * length / 2, weak);
    }

    /**
     * Las raíces que sujetan a una criatura: suben pegadas a sus pies y la rodean. Más altas que las del surco. La raíz
     * sujeta en cuanto sale el conjuro, pero el dibujo conserva su crecimiento: con {@code wait}, estas raíces y su sonido
     * esperan a que el surco llegue.
     */
    public static void rootHold(ClientLevel level, double x, double y, double z, float width, int hold, int grip, int wait) {
        double around = width / 2 + 0.12;
        for (int i = Mth.clamp(grip, 1, 3); i > 0; i--) {
            double angle = i * 2.1 + RANDOM.nextFloat() * 0.6;
            add(level, x + Math.cos(angle) * around, y + 0.62, z + Math.sin(angle) * around, ROOT).frames(4, 0).life(hold + 10, wait + i % 3)
                    .size(0.26F, 0.33F).alpha(1, 0.8F).upright();
        }
        later(x, y, z, SoundEvents.MANGROVE_ROOTS_BREAK, 0.9F, 0.6F, wait);
        later(x, y, z, SoundEvents.ROOTED_DIRT_BREAK, 0.6F, 1.3F, wait + 2);
    }

    /** La tierra con raíces que se rompe tres veces, cada vez más cerca de emerger, y la raíz que sale. */
    public static void rootSound(double x, double y, double z, boolean weak) {
        float loud = weak ? 0.6F : 1;
        later(x, y, z, SoundEvents.ROOTED_DIRT_BREAK, 0.8F * loud, 0.7F, 0);
        later(x, y, z, SoundEvents.ROOTED_DIRT_BREAK, 0.8F * loud, 0.82F, 3);
        later(x, y, z, SoundEvents.ROOTED_DIRT_BREAK, 0.8F * loud, 0.95F, 6);
        later(x, y, z, SoundEvents.MANGROVE_ROOTS_PLACE, 1.0F * loud, 0.8F, ROOT_EMERGE);
    }

    /**
     * Vaho: una nube baja y redonda que se hincha despacio donde estás, y se queda. Las bocanadas nacen chicas en el centro,
     * se abren hacia su lugar frenándose y crecen en un segundo y medio; después casi no se mueven, y al final se
     * desvanecen y dejan gotas en los bloques. Como la llama de Candil, el cuerpo de la nube son dibujos que duran lo que
     * dura el conjuro, sin partículas continuas. Contenida: siete bocanadas. Intensa: diez. Espectacular: trece, más alta.
     */
    public static void mist(ClientLevel level, double x, double y, double z, float radius, int duration, boolean weak) {
        int swell = 30;
        int inner = weak ? 2 : 3 + style;
        int outer = weak ? 3 : 4 + style + (style == 2 ? 1 : 0);
        float big = Math.max(0.7F, radius * 0.3F);
        puff(level, x, y + 0.7, z, 0, 0, big * 1.1F, duration, swell, 0);
        for (int ring = 0; ring < 2; ring++) {
            int count = budget(ring == 0 ? inner : outer);
            double far = radius * (ring == 0 ? 0.45 : 0.85);
            for (int i = 0; i < count; i++) {
                double angle = (i + ring * 0.5) * Mth.TWO_PI / count + spread(0.2F);
                puff(level, x, y + 0.55 + RANDOM.nextFloat() * (0.5F + 0.25F * style), z, Math.cos(angle) * far, Math.sin(angle) * far,
                        big * (ring == 0 ? 1 : 0.85F), duration, swell, 2 + ring * 4 + i % 3);
            }
        }
        // El vapor de Minecraft, solo mientras se hincha.
        for (int i = budget(weak ? 1 : 2 + style * 2); i > 0; i--) {
            double angle = RANDOM.nextFloat() * Mth.TWO_PI;
            vanilla(level, net.minecraft.core.particles.ParticleTypes.CLOUD, x, y + 0.4, z, Math.cos(angle) * 0.06, 0.01, Math.sin(angle) * 0.06);
        }
        // Lo que queda cuando se va: gotas en los bloques.
        for (int i = budget(weak ? 2 : 3 + style * 2); i > 0; i--) {
            double angle = RANDOM.nextFloat() * Mth.TWO_PI;
            double far = Math.sqrt(RANDOM.nextFloat()) * radius;
            double px = x + Math.cos(angle) * far;
            double pz = z + Math.sin(angle) * far;
            add(level, px, groundY(level, px, y, pz) + 0.02, pz, DROPLETS).frames(2, 0).life(34, duration - 12 + RANDOM.nextInt(16)).size(0.16F, 0.14F)
                    .alpha(0.95F, 0.3F).ground(Math.cos(angle), Math.sin(angle));
        }
        mistSound(x, y, z, duration, weak);
    }

    /** Una bocanada: sale del centro hacia su lugar, frenándose, y se hincha; se queda lo que dura la nube y se desvanece. */
    private static void puff(ClientLevel level, double x, double y, double z, double toX, double toZ, float big, int duration, int swell, int delay) {
        float drag = 0.88F;
        double push = (1 - drag) / (1 - Math.pow(drag, swell));
        add(level, x, y, z, PUFF[RANDOM.nextInt(PUFF.length)]).life(duration - delay, delay).size(big * 0.3F, big * (0.9F + RANDOM.nextFloat() * 0.25F))
                .alpha(0.25F, 0.62F).settle(swell, 24).move(toX * push, 0.002, toZ * push, 0, drag).spin(spread(0.004F));
    }

    /** El borboteo del alambique, grave, y una botella que se vacía; cuando la nube se va, dos gotas espesas. Con duración cero, solo el comienzo. */
    public static void mistSound(double x, double y, double z, int duration, boolean weak) {
        float loud = weak ? 0.6F : 1;
        later(x, y, z, SoundEvents.BREWING_STAND_BREW, 0.7F * loud, 0.7F, 0);
        later(x, y, z, SoundEvents.BOTTLE_EMPTY, 0.45F * loud, 0.6F, 6);
        later(x, y, z, SoundEvents.BREWING_STAND_BREW, 0.45F * loud, 0.55F, 15);
        if (duration > 0) {
            later(x, y, z, SoundEvents.BEEHIVE_DRIP, 0.9F * loud, 1.1F, duration - 8);
            later(x, y, z, SoundEvents.BEEHIVE_DRIP, 0.7F * loud, 1.4F, duration + 2);
        }
    }

    /**
     * Brote: un ramillete que se abre hacia arriba. Los tallos nacen juntos de un punto del suelo y suben abriéndose, cada uno
     * inclinado hacia su lado; echan hojas, abren su flor y se marchitan. Alrededor, el suelo se cubre de matas de pasto
     * que brotan en onda desde el centro y se van. Todo crece desde el suelo: nada cae, vuela ni se queda. Contenida: cinco
     * tallos y seis matas. Intensa: seis y nueve. Espectacular: siete y doce, con más altura.
     */
    public static void sprout(ClientLevel level, double x, double y, double z, float radius, boolean grew, boolean weak) {
        int stems = weak ? 3 : 5 + style;
        for (int i = 0; i < stems; i++) {
            // Repartidos de un lado al otro: los de afuera, más inclinados y más bajos.
            float lean = stems == 1 ? 0 : (i / (float) (stems - 1) - 0.5F) * 2;
            double angle = RANDOM.nextFloat() * Mth.TWO_PI;
            float tall = (weak ? 0.2F : 0.3F + 0.04F * style) * (1 - 0.25F * Math.abs(lean)) * (0.9F + RANDOM.nextFloat() * 0.2F);
            int life = 32 + RANDOM.nextInt(6);
            // La base se queda en el suelo: mientras el tallo crece, su centro sube lo justo.
            add(level, x + Math.cos(angle) * 0.1, y + 0.1 * 2, z + Math.sin(angle) * 0.1, STEM[i % 2]).frames(4, 0).life(life, i % 3)
                    .size(0.1F, tall).alpha(1, 0.85F).move(Math.cos(angle) * 0.004, 2 * (tall - 0.1F) / life, Math.sin(angle) * 0.004, 0, 1)
                    .tilt(-lean * 0.5F);
        }
        for (int i = budget(weak ? 3 : 6 + style * 3); i > 0; i--) {
            double angle = RANDOM.nextFloat() * Mth.TWO_PI;
            double far = 0.4 + Math.sqrt(RANDOM.nextFloat()) * (radius - 0.4);
            double px = x + Math.cos(angle) * far;
            double pz = z + Math.sin(angle) * far;
            float size = 0.13F + RANDOM.nextFloat() * 0.07F;
            add(level, px, groundY(level, px, y + 0.5, pz) + size, pz, TUFT).frames(3, 0).life(26 + RANDOM.nextInt(8), 2 + (int) (far * 4))
                    .size(size, size).alpha(1, 0.8F).upright();
        }
        // Las chispas verdes de Minecraft: pocas, sobre el ramillete, y dos más sobre el cultivo que creció.
        for (int i = budget(weak ? 1 : 2 + style * 2 + (grew ? 2 : 0)); i > 0; i--) {
            vanilla(level, net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, x + spread(0.4F), y + 0.3 + RANDOM.nextFloat() * 0.6, z + spread(0.4F),
                    0, 0, 0);
        }
        sproutSound(x, y, z, grew, weak);
    }

    /** El polvo de hueso, las flores que se abren y, al marchitarse, el pasto. Si un cultivo creció, la semilla en la tierra. */
    public static void sproutSound(double x, double y, double z, boolean grew, boolean weak) {
        float loud = weak ? 0.6F : 1;
        later(x, y, z, SoundEvents.BONE_MEAL_USE, 0.8F * loud, 0.9F, 0);
        later(x, y, z, SoundEvents.FLOWERING_AZALEA_PLACE, 0.6F * loud, 1.3F, 12);
        later(x, y, z, SoundEvents.GRASS_BREAK, 0.3F * loud, 1.5F, 32);
        if (grew) {
            later(x, y, z, SoundEvents.CROP_PLANTED, 0.9F, 1.2F, 5);
        }
    }

    /**
     * Llamado: ondas con notas que salen de quien llama. Son arcos abiertos, como paréntesis, nunca anillos: dos tandas hacia
     * seis lados, a la altura del pecho, que se alejan frenándose y se apagan. Ninguna sale justo hacia donde mira quien
     * llama, porque de frente se vería de canto. Lo que vuelve lo dibuja {@link #callAnswer}. Contenida: cuatro lados.
     * Intensa: seis, con una nota de Minecraft. Espectacular: seis y tres notas.
     */
    public static void call(ClientLevel level, double x, double y, double z, float radius, int coming, boolean weak) {
        int ways = weak || style == 0 ? 4 : 6;
        float turn = Minecraft.getInstance().gameRenderer.getMainCamera().getYRot() * Mth.DEG_TO_RAD + Mth.PI / ways;
        float drag = 0.86F;
        for (int wave = 0; wave < (weak ? 1 : 2); wave++) {
            for (int i = 0; i < ways; i++) {
                float angle = turn + i * Mth.TWO_PI / ways;
                double dx = -Mth.sin(angle);
                double dz = Mth.cos(angle);
                int life = 14;
                // Las ondas se dibujan cerca: recorren unos cuatro bloques, no todo el alcance de la llamada.
                double speed = Math.min(4, radius * 0.3) * (1 - drag) / (1 - Math.pow(drag, life));
                add(level, x + dx * 0.6, y + 1.1, z + dz * 0.6, WAVE).frames(2, 0).life(life, wave * 5).size(0.17F, 0.22F).alpha(0.95F, 0.15F)
                        .move(dx * speed, 0, dz * speed, 0, drag).band(dx, 0, dz, 0.36F + 0.1F * wave);
            }
        }
        for (int i = weak ? 1 : 1 + style; i > 0; i--) {
            double angle = turn + i * 2.2;
            add(level, x - Math.sin(angle) * 0.9, y + 1.5, z + Math.cos(angle) * 0.9, NOTES[i % 2]).life(22, 2 + i * 4).size(0.11F, 0.14F).alpha(1, 0.2F)
                    .move(-Math.sin(angle) * 0.03, 0.03, Math.cos(angle) * 0.03, 0, 0.94F).upright();
        }
        if (style >= 1 && !weak) {
            vanilla(level, net.minecraft.core.particles.ParticleTypes.NOTE, x, y + 2.1, z, NOTE_GREEN, 0, 0);
        }
        callSound(x, y + 1.2, z, weak);
    }

    /**
     * Un animal responde: una onda vuelve desde él hacia quien llamó, con su nota, y en el suelo quedan huellas que vienen,
     * una tras otra. Si responden muchos, cada uno dibuja menos, para que entre todos no pasen del tope.
     */
    public static void callAnswer(ClientLevel level, double x, double y, double z, float dx, float dz, int answers) {
        int each = Math.max(2, 24 / Math.max(1, answers));
        float drag = 0.86F;
        double speed = 3.0 * (1 - drag) / (1 - Math.pow(drag, 14));
        add(level, x + dx * 0.5, y + 0.9, z + dz * 0.5, WAVE).frames(2, 0).life(14, ANSWER).size(0.13F, 0.16F).alpha(0.9F, 0.15F)
                .move(dx * speed, 0, dz * speed, 0, drag).band(dx, 0, dz, 0.28F);
        if (style >= 1 && each >= 3) {
            vanilla(level, net.minecraft.core.particles.ParticleTypes.NOTE, x, y + 1.3, z, NOTE_GREEN, 0, 0);
        } else {
            add(level, x, y + 1.3, z, NOTES[0]).life(18, ANSWER).size(0.1F, 0.13F).alpha(1, 0.2F).move(0, 0.03, 0, 0, 0.94F).upright();
        }
        // Las huellas: desde el animal hacia quien llamó, a un lado y al otro, apareciendo en orden.
        int[] print = PRINTS[Math.floorMod(Mth.floor(x * 3 + z * 5), PRINTS.length)];
        double floor = y;
        for (int step = 1; step <= Math.min(each - 2, 3 + (style == 2 ? 1 : 0)); step++) {
            double side = step % 2 == 0 ? 0.16 : -0.16;
            double px = x + dx * step * 0.7 - dz * side;
            double pz = z + dz * step * 0.7 + dx * side;
            floor = groundY(level, px, floor, pz);
            add(level, px, floor + 0.02, pz, print).life(30, ANSWER + 4 + step * 3).size(0.13F, 0.13F).alpha(0.9F, 0.25F).ground(dx, dz);
        }
        later(x, y, z, SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.45F, 1.3F + Math.floorMod(Mth.floor(x + z), 4) * 0.1F, ANSWER + 2);
        later(x, y, z, SoundEvents.GRASS_STEP, 0.35F, 1.0F, ANSWER + 10);
    }

    /** La flauta: dos notas que suben. Las respuestas suenan después, una por animal, más agudas y desde donde está cada uno. */
    public static void callSound(double x, double y, double z, boolean weak) {
        float loud = weak ? 0.6F : 1;
        later(x, y, z, SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.9F * loud, 0.84F, 0);
        later(x, y, z, SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.9F * loud, 1.12F, 5);
    }

    /**
     * Tres notas que suben, una tras otra. Solo las oye quien soltó el matraz a último momento; no cambia nada más. Con
     * las partículas en «Mínimas» no suena.
     */
    public static void whistle(double x, double y, double z) {
        if (Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL) {
            return;
        }
        float[] notes = {1.19F, 1.5F, 1.89F};
        for (int i = 0; i < notes.length; i++) {
            later(x, y, z, SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.5F, notes[i], i * 3);
        }
    }

    /**
     * Un sonido en su lugar, ahora o dentro de unos ticks, para que siga al dibujo. El que es para ahora suena directamente:
     * no adelanta a los que están esperando.
     */
    private static void later(double x, double y, double z, net.minecraft.sounds.SoundEvent sound, float volume, float pitch, int delay) {
        Later next = new Later(x, y, z, sound, com.codecinis.sonido.Sonidos.ENCENDIDO ? volume * 0.45F : volume, pitch * (0.96F + RANDOM.nextFloat() * 0.08F), delay);
        if (delay <= 0) {
            play(Minecraft.getInstance().level, next);
        } else {
            LATER.add(next);
        }
    }

    private static void play(ClientLevel level, Later next) {
        if (level == null) {
            return;
        }
        if (next.sparkle != null) {
            net.minecraft.client.particle.Particle particle = Minecraft.getInstance().particleEngine.createParticle(next.sparkle, next.x, next.y,
                    next.z, next.vx, next.vy, next.vz);
            if (particle != null) {
                particle.setLifetime(Math.min(particle.getLifetime(), next.life));
            }
        } else if (!muted) {
            level.playLocalSound(next.x, next.y, next.z, next.sound, net.minecraft.sounds.SoundSource.PLAYERS, next.volume, next.pitch, false);
        }
    }

    /**
     * Una partícula de Minecraft que debe salir unos ticks después, junto con su momento del dibujo, y que no dura más de
     * {@code life} ticks. Cuenta dentro del tope de 40 igual que un dibujo propio. Espera en la misma fila que los sonidos.
     */
    private static void sparkle(net.minecraft.core.particles.ParticleOptions type, double x, double y, double z, double vx, double vy,
            double vz, int delay, int life) {
        Later next = new Later(x, y, z, null, 0, 0, delay);
        next.sparkle = type;
        next.vx = vx;
        next.vy = vy;
        next.vz = vz;
        next.life = life;
        spawned++;
        if (delay <= 0) {
            play(Minecraft.getInstance().level, next);
        } else {
            LATER.add(next);
        }
    }

    /** Una vez por tick del cliente: toca lo que ya le llegó la hora. */
    public static void tick() {
        if (LATER.isEmpty()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        for (java.util.Iterator<Later> all = LATER.iterator(); all.hasNext(); ) {
            Later next = all.next();
            if (next.delay-- <= 0) {
                all.remove();
                play(level, next);
            }
        }
    }

    /** El muestrario y las mediciones pueden callarlo. */
    public static boolean muted;
    private static final java.util.List<Later> LATER = new java.util.ArrayList<>();

    private static final class Later {
        final double x;
        final double y;
        final double z;
        final net.minecraft.sounds.SoundEvent sound;
        final float volume;
        final float pitch;
        int delay;
        /** Si no es nulo, esto no es un sonido sino una partícula de Minecraft que espera su momento. */
        net.minecraft.core.particles.ParticleOptions sparkle;
        double vx;
        double vy;
        double vz;
        int life;

        Later(double x, double y, double z, net.minecraft.sounds.SoundEvent sound, float volume, float pitch, int delay) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.sound = sound;
            this.volume = volume;
            this.pitch = pitch;
            this.delay = delay;
        }
    }
}
