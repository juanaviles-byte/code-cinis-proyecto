package com.codecinis.book;

import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.magic.CandleLights;
import com.codecinis.net.BookNetwork;
import com.codecinis.net.BookState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Mantiene al día lo que el libro dibuja y hace volver la Brasa. */
public final class BookSync {
    private static final int CHISPA = 0;
    private static final int CANDIL = 1;
    private static final int ALIENTO = 2;
    /** El par que trae Aliento de Brasa: el tercero. */
    private static final int ALIENTO_PAIR = 2;
    private static final int CHECK_EVERY = 20;
    private static final int FIRE_RADIUS = 4;

    private BookSync() {
    }

    public static void send(ServerPlayer player) {
        player.getCapability(PlayerDataEvents.DATA).ifPresent(data -> {
            // Un jugador de prueba o a medio entrar no tiene a quién enviarle nada.
            if (player.connection != null) {
                CodeCinisColecciones.Entry book = CodeCinisColecciones.get(player.server).of(player.getUUID());
                BookNetwork.send(player, BookState.of(data, book));
                // Lo secreto que ya descubrió deja de estar oculto en JEI y en Jade.
                BookLooks.refresh(player);
                BookNetwork.sendHidden(player, data.archetype(), page -> com.codecinis.pulso.Pulso.conoce(player, page) || com.codecinis.core.data.Definitions.PAGES.all().stream()
                        .anyMatch(def -> def.id().equals(page) && book.hasPage(def.index())));
            }
        });
    }

    public static void openPair(ServerPlayer player, int pair) {
        player.getCapability(PlayerDataEvents.DATA).ifPresent(data -> {
            if (pair >= 0 && pair < CodeCinisPlayerData.BOOKMARK_PAIRS
                    && data.bookmark(pair, false) != CodeCinisPlayerData.NO_PAGE) {
                data.setOpenPair(pair);
            }
        });
        send(player);
    }

    /**
     * El libro empieza con Chispa, Candil y Aliento de Brasa y, si no hay ningún marcapáginas puesto, con sus pares. Quien
     * ya tenía libro recibe Aliento de Brasa la primera vez, en el tercer par si está libre: todavía no hay otra manera de
     * poner una página en un par.
     */
    static void giveFirstPages(ServerPlayer player) {
        CodeCinisColecciones all = CodeCinisColecciones.get(player.server);
        CodeCinisColecciones.Entry book = all.of(player.getUUID());
        boolean newBreath = book.sew(ALIENTO);
        if (book.sew(CHISPA) | book.sew(CANDIL) | newBreath) {
            all.setDirty();
        }
        player.getCapability(PlayerDataEvents.DATA).ifPresent(data -> {
            // Se mira antes de poner nada: un libro recién nacido no tiene ningún marcapáginas.
            boolean fresh = !data.hasBookmarks();
            if ((newBreath || fresh) && data.bookmark(ALIENTO_PAIR, false) == CodeCinisPlayerData.NO_PAGE
                    && data.bookmark(ALIENTO_PAIR, true) == CodeCinisPlayerData.NO_PAGE) {
                data.setBookmark(ALIENTO_PAIR, false, ALIENTO);
                data.setBookmark(ALIENTO_PAIR, true, CHISPA);
            }
            if (fresh) {
                data.setBookmark(0, false, CHISPA);
                data.setBookmark(0, true, CANDIL);
                data.setBookmark(1, false, CANDIL);
                data.setBookmark(1, true, CHISPA);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            send(player);
        }
    }

    /** La única comprobación periódica: una vez por segundo, y con la Brasa completa ni siquiera mira alrededor. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player
                && player.tickCount % CHECK_EVERY == 0) {
            CandleLights.expire(player, player.level().getGameTime());
            BookKeeping.check(player);
            // Si lo guardó, lo perdió o le volvió la Brasa, los demás lo ven en un segundo a lo más.
            BookLooks.refresh(player);
            player.getCapability(PlayerDataEvents.DATA).ifPresent(data -> recoverEmber(player, data));
            // Lo que un conjuro dejó para un momento después (Vaho, Raíz, Llamado) también va aquí: no hay otra por tick.
            com.codecinis.magic.Spells.check(player);
            com.codecinis.ingeniero.Ingeniero.revisa(player);
            // La mente del libro mira aquí lo que no tiene evento propio: el cambio de día, el fin de una pelea, la noche.
            com.codecinis.mind.Mente.revisar(player);
            // La historia aprovecha esta misma comprobación, una de cada diez veces: no hay otra por tick.
            com.codecinis.story.Missions.check(player);
        }
    }

    private static void recoverEmber(ServerPlayer player, CodeCinisPlayerData data) {
        long now = player.level().getGameTime();
        boolean paga = com.codecinis.magic.Pago.quiere(player, data);
        if (!paga && data.emberAt(now) >= CodeCinisPlayerData.MAX_EMBER) {
            return;
        }
        BlockPos fire = nearFire(player);
        if (fire != null && paga && com.codecinis.magic.Pago.segundo(player, data, fire)) {
            send(player);
        } else if (fire != null && data.emberAt(now) < CodeCinisPlayerData.MAX_EMBER) {
            // Al lado del fuego la Brasa vuelve cinco veces mas rapido, y se ve de donde viene.
            data.warm(CHECK_EVERY * 4, now);
            if (player.level() instanceof net.minecraft.server.level.ServerLevel l) {
                net.minecraft.world.phys.Vec3 a = net.minecraft.world.phys.Vec3.atCenterOf(fire), b = player.position().add(0, 1, 0);
                for (int i = 1; i <= 6; i++) { net.minecraft.world.phys.Vec3 v = a.lerp(b, i / 6.0); l.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1, .55F, .15F), .8F), v.x, v.y, v.z, 1, .05, .05, .05, 0); }
                if (player.tickCount % 60 == 0) l.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.CAMPFIRE_CRACKLE, net.minecraft.sounds.SoundSource.PLAYERS, .7F, 1.4F);
            }
            send(player);
            com.codecinis.mind.Mente.juntoAlFuego(player);
            // La historia aprovecha lo que aquí ya se sabe: el lobo no vuelve a buscar la fogata por su cuenta.
            com.codecinis.story.Hearths.seen(player, fire);
        }
    }

    /** Fogata, fuego, horno prendido, magma, lava, y la brasa viva. */
    private static boolean calienta(net.minecraft.world.level.block.state.BlockState s) {
        return CampfireBlock.isLitCampfire(s) || s.is(net.minecraft.tags.BlockTags.FIRE) || s.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK) || s.is(net.minecraft.world.level.block.Blocks.LAVA_CAULDRON) || s.is(net.minecraft.world.level.block.Blocks.LAVA)
                || s.getBlock() instanceof net.minecraft.world.level.block.AbstractFurnaceBlock && s.getValue(net.minecraft.world.level.block.AbstractFurnaceBlock.LIT) || s.getBlock() instanceof com.codecinis.mas.Materia m && (m.tipo == com.codecinis.mas.Materia.Tipo.BRASA || m.tipo == com.codecinis.mas.Materia.Tipo.RESCOLDO);
    }

    /** El fuego que el jugador tiene al lado, o nulo. */
    @org.jetbrains.annotations.Nullable
    private static BlockPos nearFire(ServerPlayer player) {
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-FIRE_RADIUS, -2, -FIRE_RADIUS),
                center.offset(FIRE_RADIUS, 2, FIRE_RADIUS))) {
            if (com.codecinis.mas.Cargado.esta(player.level(), pos) && calienta(player.level().getBlockState(pos))) {
                return pos.immutable();
            }
        }
        return null;
    }
}
