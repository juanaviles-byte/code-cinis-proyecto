package com.codecinis.story;

import com.codecinis.CodeCinis;
import com.codecinis.beast.CinisWolf;
import com.codecinis.beast.GestureRules;
import com.codecinis.beast.WanderingBramble;
import com.codecinis.book.BookSync;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.FixedNumbers;
import com.codecinis.core.PageMark;
import com.codecinis.core.data.Definitions;
import com.codecinis.core.data.MissionDef;
import com.codecinis.core.data.PageDef;
import com.codecinis.story.MissionRules.FirstEnd;
import com.codecinis.story.MissionRules.SecondEnd;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Las misiones 1 y 2 de la historia druídica. Avanzan por hechos que les avisan el matraz, el lobo, la Zarza, las marcas
 * del rastro y el fuego: aquí nada revisa el mundo por tick. Los textos están en {@code data/codecinis/missions}, copiados
 * tal cual de la historia. De cada jugador se guarda el paso y un avance de un byte; el lugar lo recuerdan las criaturas.
 */
public final class Missions {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation FIRST_ID = id("la_mano_que_estallo");
    private static final ResourceLocation SECOND_ID = id("la_maleza_que_respira");
    /** «La Mano que Estalló»: nace del primer estallido de presión al aire libre. */
    public static final int FIRST = FixedNumbers.MISSIONS.of(FIRST_ID.getPath()).orElse(1);
    /** «La Maleza que Respira»: nace de un animal. */
    public static final int SECOND = FixedNumbers.MISSIONS.of(SECOND_ID.getPath()).orElse(2);
    /** Las páginas que entregan. Viven en otra rama: si todavía no existen, se entregan cuando existan. */
    public static final ResourceLocation FIRST_PAGE = id("rocio");
    public static final ResourceLocation SECOND_PAGE = id("raiz");
    /** Cada cuánto se mira dónde está el jugador para la misión 2, dentro de la comprobación del jugador que ya existía. */
    private static final int CHECK_EVERY = 200;
    /** Por jugador, lo visto la vez anterior: si estaba en un bosque (1 o 0) y qué día era. No se guarda. */
    private static final Map<UUID, long[]> SEEN = new HashMap<>();

    private Missions() {
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, name);
    }

    private static CodeCinisColecciones.Entry book(ServerPlayer player) {
        return CodeCinisColecciones.get(player.server).of(player.getUUID());
    }

    private static void save(ServerPlayer player) {
        CodeCinisColecciones.get(player.server).setDirty();
    }

    /** Al salir del mundo. */
    static void forget(UUID player) {
        SEEN.remove(player);
    }

    /** Ni activa ni terminada. */
    public static boolean neverStarted(CodeCinisColecciones.Entry book, int mission) {
        return book.missionOutcome(mission) == 0 && book.missionSlot(mission) < 0;
    }

    private static boolean active(ServerPlayer player, int mission) {
        return book(player).missionSlot(mission) >= 0;
    }

    /**
     * Lo que anota el libro, con el texto aprobado tal cual. Sale por la línea del libro y queda en la cinta Hoy: lo dice
     * la misma voz que sus frases ({@link com.codecinis.mind.Mente#anotar}), no el aviso de Minecraft.
     */
    public static void note(ServerPlayer player, String text) {
        com.codecinis.mind.Mente.anotar(player, text);
    }

    private static void say(ServerPlayer player, @Nullable MissionDef.Step step) {
        if (step != null && !step.silent()) {
            note(player, step.text());
        }
    }

    @Nullable
    private static MissionDef.Step trail(ResourceLocation mission, int step) {
        MissionDef def = Definitions.MISSIONS.get(mission);
        return def == null || step < 1 || step > def.trail().size() ? null : def.trail().get(step - 1);
    }

    // ---------- Misión 1. La Mano que Estalló ----------

    /**
     * La presión reventó por primera vez, al aire libre y lejos de construcciones. Del humo sale el lobo, cojeando, y deja
     * su rastro. {@code flames} es cuántas llamas nacieron: si ninguna, no quedará nada humeando que apagar.
     */
    public static void onFirstBurst(ServerLevel level, ServerPlayer player, int flames) {
        if (!book(player).setMission(FIRST, 0, flames == 0 ? MissionRules.NOTHING_SMOKED : 0)) {
            return;
        }
        save(player);
        MissionDef def = Definitions.MISSIONS.get(FIRST_ID);
        say(player, def == null ? null : def.start());
        CinisWolf wolf = CinisWolf.spawnHurt(level, player);
        placeTrail(level, player, wolf.blockPosition(), wolf.lair());
        // El fuego espanta a los conejos: una sola vez, a los que estén cerca, se les dice que corran lejos del estallido.
        for (net.minecraft.world.entity.animal.Rabbit rabbit : level.getEntitiesOfClass(net.minecraft.world.entity.animal.Rabbit.class,
                player.getBoundingBox().inflate(12, 4, 12))) {
            net.minecraft.world.phys.Vec3 away = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(rabbit, 14, 5, player.position());
            if (away != null) {
                rabbit.getNavigation().moveTo(away.x, away.y, away.z, 2.2);
            }
        }
    }

    /**
     * Tres marcas entre el humo y la guarida. Usan lo que haya cerca: las huellas van siempre; la orilla revuelta, solo si
     * hay agua a seis bloques; el mechón de pelo, solo si hay un tronco a seis bloques. Si falta, esa marca se salta.
     */
    private static void placeTrail(ServerLevel level, ServerPlayer player, BlockPos from, @Nullable BlockPos lair) {
        if (lair == null) {
            return;
        }
        TrailMarkEntity.place(level, player, 1, along(level, from, lair, 0.3F));
        BlockPos middle = along(level, from, lair, 0.55F);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-6, -2, -6), middle.offset(6, 1, 6))) {
            if (level.getFluidState(pos).is(FluidTags.WATER)) {
                TrailMarkEntity.place(level, player, 2, pos.above());
                break;
            }
        }
        BlockPos last = along(level, from, lair, 0.8F);
        for (BlockPos pos : BlockPos.betweenClosed(last.offset(-6, 0, -6), last.offset(6, 2, 6))) {
            if (level.getBlockState(pos).is(BlockTags.LOGS)) {
                TrailMarkEntity.place(level, player, 3, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        pos.offset(pos.getX() < last.getX() ? 1 : -1, 0, 0)));
                break;
            }
        }
    }

    private static BlockPos along(ServerLevel level, BlockPos from, BlockPos to, float part) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(Mth.floor(Mth.lerp(part, from.getX(), to.getX())),
                from.getY(), Mth.floor(Mth.lerp(part, from.getZ(), to.getZ()))));
    }

    /** Ese jugador todavía sigue el rastro: las marcas que no encontró siguen ahí. */
    public static boolean followsTrail(ServerPlayer player) {
        int step = book(player).missionStep(FIRST);
        return step >= 0 && step < MissionRules.WOLF_SEEN;
    }

    /** Llegó a una marca del rastro: 1 huellas, 2 la orilla del arroyo, 3 el mechón de pelo. */
    public static void onTrailMark(ServerPlayer player, int kind) {
        CodeCinisColecciones.Entry book = book(player);
        if (!followsTrail(player)) {
            return;
        }
        book.setMission(FIRST, MissionRules.step(book.missionStep(FIRST), kind), book.missionProgress(FIRST));
        save(player);
        say(player, trail(FIRST_ID, kind));
    }

    /** El jugador llegó a ver al lobo echado. El libro escribe su nombre, y desde ahora se le ve. */
    public static void onWolfSeen(CinisWolf wolf, ServerPlayer player) {
        CodeCinisColecciones.Entry book = book(player);
        if (!active(player, FIRST) || !wolf.isVharok()) {
            return;
        }
        book.setMission(FIRST, MissionRules.WOLF_SEEN, book.missionProgress(FIRST));
        save(player);
        wolf.reveal();
        say(player, trail(FIRST_ID, MissionRules.WOLF_SEEN));
    }

    /** El lobo comió lo que le dejaron, de noche y sin que lo miraran: el jugador se quedó. */
    public static void onWolfAte(CinisWolf wolf, ServerPlayer player) {
        if (active(player, FIRST) && wolf.isVharok()) {
            finishFirst(player, wolf, FirstEnd.QUEDARSE);
        }
    }

    /** El jugador ya vio al lobo y se alejó de él. Llega una vez por segundo mientras siga lejos. */
    public static void onLeftWolf(CinisWolf wolf, ServerPlayer player) {
        if (active(player, FIRST) && wolf.isVharok()) {
            FirstEnd end = MissionRules.onLeaving(book(player).missionProgress(FIRST), wolf.wasApproached());
            if (end != null) {
                finishFirst(player, wolf, end);
            }
        }
    }

    /** Apagó con la mano algo que todavía humeaba. */
    public static void onSmolderOut(ServerPlayer player) {
        progress(player, MissionRules.PUT_OUT);
    }

    /** Juntó ceniza en un frasco. */
    public static void onAshCollected(ServerPlayer player) {
        progress(player, MissionRules.ASH);
    }

    private static void progress(ServerPlayer player, int bit) {
        CodeCinisColecciones.Entry book = book(player);
        if (active(player, FIRST)) {
            book.setMission(FIRST, book.missionStep(FIRST), book.missionProgress(FIRST) | bit);
            save(player);
        }
    }

    private static void finishFirst(ServerPlayer player, CinisWolf wolf, FirstEnd end) {
        switch (end) {
            case QUEDARSE -> {
                // Comió y descansó: acompaña a cierta distancia y duerme cerca del fuego del jugador.
                wolf.setLimping(false);
                wolf.setStance(CinisWolf.Stance.COMPANION);
            }
            case ALEJARSE -> {
                // Sana lejos.
                wolf.setLimping(false);
                wolf.setStance(CinisWolf.Stance.GONE);
            }
            case RECOGER -> wolf.setStance(CinisWolf.Stance.WATCHER); // cojea para siempre y observa desde lejos
        }
        finish(player, FIRST, FIRST_ID, end.ordinal(), FIRST_PAGE, end.mark());
    }

    // ---------- Misión 2. La Maleza que Respira ----------

    /**
     * Dentro de la comprobación del jugador que ya existía (una por segundo), una de cada diez veces: entrega las páginas
     * que se deban y mira dónde está el jugador. Aquí no se busca nada alrededor: solo se mira el bioma que pisa. La misión
     * 2 se intenta cuando ocurre un hecho: entra a un bosque, o amanece estando en uno ({@link MissionRules#secondChance}).
     */
    public static void check(ServerPlayer player) {
        if (player.tickCount % CHECK_EVERY != 0) {
            return;
        }
        CodeCinisColecciones.Entry book = book(player);
        owed(player, book, FIRST, FIRST_PAGE, FirstEnd.values().length, i -> FirstEnd.values()[i].mark());
        owed(player, book, SECOND, SECOND_PAGE, SecondEnd.values().length, i -> SecondEnd.values()[i].mark());
        if (book.missionOutcome(FIRST) != 0 && neverStarted(book, SECOND)) {
            ServerLevel level = player.serverLevel();
            boolean forest = level.dimension() == Level.OVERWORLD && level.getBiome(player.blockPosition()).is(BiomeTags.IS_FOREST);
            long day = com.codecinis.memoria.Memoria.dia(level.getServer());
            long[] before = SEEN.computeIfAbsent(player.getUUID(), id -> new long[] {0, Long.MIN_VALUE});
            boolean chance = MissionRules.secondChance(forest, before[0] != 0, day, before[1]);
            before[0] = forest ? 1 : 0;
            before[1] = day;
            if (chance) {
                tryStartSecond(level, player, book.missionOutcome(FIRST) == FirstEnd.ALEJARSE.ordinal() + 1);
            }
        }
    }

    /**
     * La misión 2 empieza en un bosque, lejos de construcciones, y siempre hay un lobo que avisa: el de la historia, si está
     * cargado en el mundo del jugador, a la distancia que sea. Si se fue a sanar lejos, vuelve para esto y se le ve dar el
     * rodeo. Si debía estar y no está (quedó atrás en una zona sin cargar, o ya no vive), guía otro lobo de Cinis, sin
     * nombre, como dice la historia; después se va. Así la misión puede empezar con cualquiera de los tres desenlaces de la
     * primera. Se llama una vez por hecho (entrar al bosque, amanecer en él), nunca por tiempo, y al lobo no se le busca:
     * se le conoce.
     */
    private static void tryStartSecond(ServerLevel level, ServerPlayer player, boolean vharokAway) {
        BlockPos spot = clearing(level, player);
        if (spot == null || Builds.near(level, spot)) {
            return;
        }
        PathfinderMob guide = CinisWolf.of(player);
        WanderingBramble bramble = WanderingBramble.plant(level, spot);
        if (guide == null) {
            guide = CinisWolf.spawnGuide(level, player, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    spot.offset(spot.getX() - player.getBlockX() > 0 ? 9 : -9, 0, spot.getZ() - player.getBlockZ() > 0 ? 9 : -9)),
                    vharokAway);
        }
        startSecond(player, bramble, guide);
    }

    /** Un claro: pasto a cielo abierto, entre 14 y 20 bloques del jugador. Ocho intentos; nulo si no hay. */
    @Nullable
    private static BlockPos clearing(ServerLevel level, ServerPlayer player) {
        for (int i = 0; i < 8; i++) {
            float angle = level.random.nextFloat() * Mth.TWO_PI;
            int distance = 14 + level.random.nextInt(7);
            BlockPos spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition()
                    .offset(Mth.floor(Mth.cos(angle) * distance), 0, Mth.floor(Mth.sin(angle) * distance)));
            if (level.getBlockState(spot.below()).is(Blocks.GRASS_BLOCK) && level.canSeeSky(spot) && Math.abs(spot.getY() - player.getBlockY()) <= 5) {
                return spot;
            }
        }
        return null;
    }

    /** Empieza la misión 2 con esa Zarza. El lobo, si hay, se detiene en el borde y da un rodeo larguísimo. */
    public static boolean startSecond(ServerPlayer player, WanderingBramble bramble, @Nullable PathfinderMob guide) {
        if (!book(player).setMission(SECOND, 0, 0)) {
            return false;
        }
        save(player);
        if (guide instanceof CinisWolf wolf) {
            wolf.detour(bramble.blockPosition());
        } else if (guide != null) {
            double angle = Math.atan2(guide.getZ() - bramble.getZ(), guide.getX() - bramble.getX()) + 1.2;
            guide.getNavigation().moveTo(bramble.getX() + Math.cos(angle) * 11, bramble.getY(), bramble.getZ() + Math.sin(angle) * 11, 1);
        }
        MissionDef def = Definitions.MISSIONS.get(SECOND_ID);
        say(player, def == null ? null : def.start());
        return true;
    }

    /** Un animal hizo un gesto a pedido del jugador. Si un lobo dio un rodeo por una Zarza, de ahí nace la misión 2. */
    public static void onGesture(ServerPlayer player, PathfinderMob animal, GestureRules.Kind kind, @Nullable WanderingBramble bramble) {
        CodeCinisColecciones.Entry book = book(player);
        if (kind == GestureRules.Kind.RODEA && bramble != null && (animal instanceof Wolf || animal instanceof CinisWolf)
                && book.missionOutcome(FIRST) != 0 && neverStarted(book, SECOND)) {
            startSecond(player, bramble, null);
        }
    }

    /** El jugador se acercó a una Zarza Errante: 1 la vio moverse, 2 y 3 cada vez más cerca, 4 llegó al centro. */
    public static void onBrambleNear(WanderingBramble bramble, ServerPlayer player, int stage) {
        CodeCinisColecciones.Entry book = book(player);
        int step = book.missionStep(SECOND);
        if (step >= 0 && stage > step) {
            book.setMission(SECOND, stage, 0);
            save(player);
            say(player, trail(SECOND_ID, stage));
        }
    }

    /** La Zarza ardió. */
    public static void onBrambleBurned(WanderingBramble bramble, ServerPlayer player) {
        finishSecond(player, SecondEnd.QUEMAR);
    }

    /** Le cortaron todas las raíces y regaron sus flores dos noches: se seca. */
    public static void onBrambleHealed(WanderingBramble bramble, ServerPlayer player) {
        finishSecond(player, SecondEnd.SANAR);
    }

    /** Quedó viva, con un cerco de bayas espinosas alrededor. */
    public static void onBrambleFenced(WanderingBramble bramble, ServerPlayer player) {
        finishSecond(player, SecondEnd.SEMBRAR);
    }

    private static void finishSecond(ServerPlayer player, SecondEnd end) {
        if (active(player, SECOND)) {
            finish(player, SECOND, SECOND_ID, end.ordinal(), SECOND_PAGE, end.mark());
        }
    }

    // ---------- Lo común ----------

    /** Cierra la misión con ese desenlace: el libro anota su frase y entrega la página con su mancha. */
    private static void finish(ServerPlayer player, int mission, ResourceLocation id, int outcome, ResourceLocation page, PageMark mark) {
        CodeCinisColecciones.Entry book = book(player);
        book.closeMission(mission, outcome + 1);
        MissionDef def = Definitions.MISSIONS.get(id);
        if (def != null && outcome < def.outcomes().size()) {
            note(player, def.outcomes().get(outcome).text());
        }
        give(player, book, page, mark);
        save(player);
        BookSync.send(player);
    }

    /** Cose la página con su mancha. Falso si la página todavía no existe en el juego: queda debida. */
    private static boolean give(ServerPlayer player, CodeCinisColecciones.Entry book, ResourceLocation page, PageMark mark) {
        PageDef def = Definitions.PAGES.get(page);
        if (def == null) {
            LOGGER.info("Code Cinis: la página {} todavía no existe; se entregará cuando exista.", page);
            return false;
        }
        if (book.sew(def.index())) {
            book.setMarks(def.index(), mark, null);
            bookmark(player, def.index());
        }
        return true;
    }

    /**
     * La página nueva queda en el primer par de marcapáginas libre, sola, para que se pueda lanzar: todavía no hay otra
     * manera de poner una página en un par. Si los seis pares están ocupados, queda cosida y sin par.
     */
    private static void bookmark(ServerPlayer player, int page) {
        player.getCapability(com.codecinis.core.PlayerDataEvents.DATA).ifPresent(data -> {
            for (int pair = 0; pair < com.codecinis.core.CodeCinisPlayerData.BOOKMARK_PAIRS; pair++) {
                if (data.bookmark(pair, false) == page || data.bookmark(pair, true) == page) {
                    return;
                }
            }
            for (int pair = 0; pair < com.codecinis.core.CodeCinisPlayerData.BOOKMARK_PAIRS; pair++) {
                if (data.bookmark(pair, false) == com.codecinis.core.CodeCinisPlayerData.NO_PAGE
                        && data.bookmark(pair, true) == com.codecinis.core.CodeCinisPlayerData.NO_PAGE) {
                    data.setBookmark(pair, false, page);
                    return;
                }
            }
        });
    }

    /** Si la misión terminó y su página no existía entonces, se entrega ahora, con la mancha de aquel desenlace. */
    private static void owed(ServerPlayer player, CodeCinisColecciones.Entry book, int mission, ResourceLocation page, int outcomes,
            java.util.function.IntFunction<PageMark> marks) {
        int outcome = book.missionOutcome(mission);
        PageDef def = Definitions.PAGES.get(page);
        if (outcome >= 1 && outcome <= outcomes && def != null && !book.hasPage(def.index()) && give(player, book, page, marks.apply(outcome - 1))) {
            save(player);
            BookSync.send(player);
        }
    }
}
