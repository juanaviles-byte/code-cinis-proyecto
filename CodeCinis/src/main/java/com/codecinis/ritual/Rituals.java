package com.codecinis.ritual;

import com.codecinis.CodeCinis;
import com.codecinis.alchemy.GrandAlchemist;
import com.codecinis.core.data.Definitions;
import com.codecinis.core.data.RitualDef;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Los rituales en el mundo: leen los bloques alrededor del Pedestal, cumplen el ritual que esté completo y, con el
 * Sintonizador, marcan lo que falta. Todo ocurre cuando alguien usa el Pedestal o el Sintonizador: nada mira por tiempo.
 * <p>
 * En esta parte solo existen los rituales de plano fijo. Los que piden reactivos de pilar (las clases de dos pilares) se
 * saltan: los reactivos todavía no existen.
 */
public final class Rituals {
    /** Tope de dibujos de una lectura del Sintonizador, y de cada lugar marcado. Duran menos de dos segundos. */
    public static final int TUNER_BUDGET = 40;
    public static final int TUNER_PER_PLACE = 8;
    /** Hasta dónde encuentra un Pedestal el Sintonizador usado al aire. */
    public static final int TUNER_REACH = 8;

    private Rituals() {
    }

    /** Los rituales que el Pedestal sabe cumplir hoy, siempre en el mismo orden. */
    private static List<RitualDef> known() {
        List<RitualDef> rituals = new ArrayList<>();
        for (RitualDef ritual : Definitions.RITUALS.all()) {
            if (!ritual.pattern().isEmpty() && ritual.reactants().isEmpty()) {
                rituals.add(ritual);
            }
        }
        rituals.sort(Comparator.comparing(ritual -> ritual.id().toString()));
        return rituals;
    }

    private static RitualMatch.World around(ServerLevel level, BlockPos pedestal) {
        return (offset, part) -> {
            BlockPos pos = pedestal.offset(offset);
            if (!level.isLoaded(pos)) {
                return RitualMatch.Spot.WRONG;
            }
            BlockState state = level.getBlockState(pos);
            if (fits(state, part)) {
                return RitualMatch.Spot.RIGHT;
            }
            return state.isAir() || state.canBeReplaced() ? RitualMatch.Spot.EMPTY : RitualMatch.Spot.WRONG;
        };
    }

    /** Ese bloque es uno de los que valen ahí. Lo que se enciende (una fogata) solo vale encendido. */
    static boolean fits(BlockState state, RitualDef.Part part) {
        if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) {
            return false;
        }
        for (ExtraCodecs.TagOrElementLocation block : part.block()) {
            if (block.tag() ? state.is(TagKey.create(Registries.BLOCK, block.id()))
                    : block.id().equals(ForgeRegistries.BLOCKS.getKey(state.getBlock()))) {
                return true;
            }
        }
        return false;
    }

    /** Lo que hay sobre el Pedestal es lo que ese ritual pide. Un ritual sin ofrenda no pide nada. */
    static boolean offers(RitualDef ritual, ItemStack item) {
        if (ritual.offering().isEmpty()) {
            return true;
        }
        ExtraCodecs.TagOrElementLocation offering = ritual.offering().get();
        if (item.isEmpty()) {
            return false;
        }
        return offering.tag() ? item.is(TagKey.create(Registries.ITEM, offering.id()))
                : offering.id().equals(ForgeRegistries.ITEMS.getKey(item.getItem()));
    }

    /**
     * Alguien usó el Pedestal. Si lo construido y lo que tiene encima completan un ritual, lo cumple: gasta la ofrenda y
     * el jugador pasa a la clase del ritual. Si falta algo, no cambia nada y devuelve falso.
     */
    public static boolean attempt(ServerLevel level, BlockPos pos, PedestalBlockEntity pedestal, ServerPlayer player) {
        RitualMatch.Result result = RitualMatch.complete(known(), around(level, pos), ritual -> offers(ritual, pedestal.item()));
        if (result == null || !fulfil(result.ritual(), player)) {
            return false;
        }
        if (result.ritual().offering().isPresent()) {
            pedestal.take();
        }
        pedestal.setState(PedestalBlockEntity.AWAKE);
        pedestal.rest(level.getGameTime() + PedestalBlock.AWAKE_TICKS);
        // El cobre resuena y del cuenco sube vapor: dieciocho dibujos, que duran menos de dos segundos.
        level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 12, 0.35, 0.1, 0.35, 0.5);
        level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 6, 0.1, 0.1, 0.1, 0.02);
        if (!com.codecinis.sonido.Sonidos.suena(level, pos, "rito.sale")) level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1, 0.9F);
        return true;
    }

    /**
     * Cumple el ritual para ese jugador. Hoy solo existe el camino a Gran Alquimista; quien ya lo es y lleva su matraz no
     * gasta nada. Falso si no hay nada que cumplir.
     */
    private static boolean fulfil(RitualDef ritual, ServerPlayer player) {
        if (!ritual.archetype().equals(GrandAlchemist.ID)) {
            return false;
        }
        if (GrandAlchemist.is(player) && player.getInventory().contains(new ItemStack(CodeCinis.FLASK.get()))) {
            return false;
        }
        return GrandAlchemist.become(player);
    }

    /**
     * El Sintonizador sobre el Pedestal: marca con dibujos breves, solo para quien lo usa, cada bloque que falta (cobre) o
     * está mal puesto (verde), con trocitos del bloque que va ahí. Si lo construido está completo y falta lo de encima,
     * marca el cuenco. Si no falta nada, suena afinado.
     */
    public static void tune(ServerLevel level, BlockPos pos, PedestalBlockEntity pedestal, ServerPlayer player) {
        RitualMatch.Result result = RitualMatch.closest(known(), around(level, pos), ritual -> offers(ritual, pedestal.item()));
        if (result == null || player.getCooldowns().isOnCooldown(CodeCinis.TUNER.get())) {
            return;
        }
        player.getCooldowns().addCooldown(CodeCinis.TUNER.get(), PedestalBlock.AWAKE_TICKS);
        if (result.complete()) {
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.2F);
            return;
        }
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 0.6F);
        if (result.built()) {
            level.sendParticles(player, ParticleTypes.WAX_ON, false, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5,
                    TUNER_PER_PLACE, 0.2, 0.05, 0.2, 0.5);
            return;
        }
        int[] share = RitualMatch.share(result.missing().size(), TUNER_BUDGET, TUNER_PER_PLACE);
        int marks = Math.max(1, share[1] / 2);
        int bits = share[1] - marks;
        for (int i = 0; i < share[0]; i++) {
            RitualMatch.Missing missing = result.missing().get(i);
            BlockPos at = pos.offset(missing.at());
            double x = at.getX() + 0.5;
            double y = at.getY() + 0.5;
            double z = at.getZ() + 0.5;
            level.sendParticles(player, missing.wrong() ? ParticleTypes.SCRAPE : ParticleTypes.WAX_ON, false, x, y, z, marks,
                    0.3, 0.3, 0.3, 0.5);
            ParticleOptions sample = sample(missing.part());
            if (bits > 0 && sample != null) {
                level.sendParticles(player, sample, false, x, y, z, bits, 0.25, 0.25, 0.25, 0.02);
            }
        }
    }

    /** Trocitos del bloque que va en ese lugar: el primero de la lista que sea un bloque y no un grupo. */
    @Nullable
    private static ParticleOptions sample(RitualDef.Part part) {
        for (ExtraCodecs.TagOrElementLocation block : part.block()) {
            if (!block.tag()) {
                Block found = ForgeRegistries.BLOCKS.getValue(block.id());
                if (found != null && found != Blocks.AIR) {
                    return new BlockParticleOption(ParticleTypes.BLOCK, found.defaultBlockState());
                }
            }
        }
        return null;
    }

    /**
     * El Pedestal más cercano a ese jugador, a ocho bloques como mucho. No recorre bloques: mira la lista de bloques con
     * contenido de las zonas que toca ese radio (cuatro como máximo). Solo se llama al usar el Sintonizador al aire.
     */
    @Nullable
    public static PedestalBlockEntity nearest(ServerLevel level, BlockPos from) {
        PedestalBlockEntity best = null;
        double bestDistance = (double) TUNER_REACH * TUNER_REACH + 1;
        for (int cx = from.getX() - TUNER_REACH >> 4; cx <= from.getX() + TUNER_REACH >> 4; cx++) {
            for (int cz = from.getZ() - TUNER_REACH >> 4; cz <= from.getZ() + TUNER_REACH >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (var content : chunk.getBlockEntities().values()) {
                    double distance = content.getBlockPos().distSqr(from);
                    if (content instanceof PedestalBlockEntity pedestal && distance < bestDistance) {
                        best = pedestal;
                        bestDistance = distance;
                    }
                }
            }
        }
        return best;
    }

}
