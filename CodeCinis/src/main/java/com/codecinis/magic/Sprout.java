package com.codecinis.magic;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.data.PageDef.Margin;
import com.codecinis.magic.Spells.Force;
import com.codecinis.net.BookFx;
import com.codecinis.net.BookNetwork;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Brote: hacer crecer. Donde se mira se levanta un ramillete de plantas dibujadas, que cubren el suelo un momento y se
 * van: no son bloques. Y si lo que se mira es un cultivo de la lista, crece un paso; un solo paso al día por jugador, para
 * que no dé cosechas gratis. Los números salen de {@code tools/equilibrio/conjuros.py}.
 */
public final class Sprout {
    public static final int WAIT = 40;
    public static final double RANGE = 5;
    /** Hasta dónde llegan las plantas dibujadas alrededor del ramillete. */
    public static final double RADIUS = 1.5;
    public static final int STEPS_PER_DAY = 1;
    /** Los cultivos que Brote hace crecer. La lista está en los datos: {@code tags/blocks/brote_crece.json}. */
    public static final TagKey<Block> GROWS = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "brote_crece"));

    private Sprout() {
    }

    static boolean cast(ServerPlayer player, Optional<Margin> margin, Force force) {
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(RANGE * Spells.stretch(margin, force, Margin.LEJOS)));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 at = hit.getLocation();
        BlockPos crop = null;
        if (hit.getType() != HitResult.Type.MISS) {
            // Se mira el cultivo mismo, o la tierra donde está plantado.
            crop = level.getBlockState(hit.getBlockPos()).is(GROWS) ? hit.getBlockPos()
                    : level.getBlockState(hit.getBlockPos().above()).is(GROWS) ? hit.getBlockPos().above() : null;
            if (crop == null && hit.getDirection() != Direction.UP) {
                // Una pared: el ramillete nace al pie, no en el aire.
                at = at.add(hit.getDirection().getStepX() * 0.4, 0, hit.getDirection().getStepZ() * 0.4);
            }
        }
        double floor = crop != null ? crop.getY() : Root.ground(level, at.x, at.y, at.z);
        if (Double.isNaN(floor)) {
            // Sin suelo donde nacer no sale ni gasta.
            return false;
        }
        boolean weak = force == Force.WEAK;
        boolean grew = !weak && crop != null && grow(player, crop);
        double radius = RADIUS * (weak ? 0.6 : force == Force.FULL ? 2 : margin.filter(Margin.ANCHO::equals).isPresent() ? 1.5 : 1);
        Vec3 spot = crop != null ? Vec3.atBottomCenterOf(crop) : new Vec3(at.x, floor, at.z);
        BookNetwork.fx(level, new BookFx(BookFx.Kind.SPROUT, spot.x, spot.y, spot.z, (float) radius, grew ? 1 : 0, weak ? 1 : 0,
                Spells.usesOf(player, Spells.SPROUT)));
        return true;
    }

    /** Ese cultivo crece un paso, si hoy ese jugador todavía no hizo crecer ninguno y el lugar no está protegido. */
    private static boolean grow(ServerPlayer player, BlockPos pos) {
        Level level = player.level();
        CodeCinisColecciones all = CodeCinisColecciones.get(player.server);
        CodeCinisColecciones.Entry book = all.of(player.getUUID());
        int day = com.codecinis.memoria.Memoria.dia(player.server);
        BlockState next = next(level.getBlockState(pos));
        if (next == null || book.sproutedOn(day) || !level.mayInteract(player, pos)) {
            return false;
        }
        level.setBlock(pos, next, Block.UPDATE_ALL);
        book.setSprouted(day);
        all.setDirty();
        return true;
    }

    /** El mismo cultivo, un paso más crecido. Nulo si ya no crece más. */
    static BlockState next(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(state) ? null : crop.getStateForAge(crop.getAge(state) + 1);
        }
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty age && property.getName().equals("age")) {
                int now = state.getValue(age);
                return age.getPossibleValues().contains(now + 1) ? state.setValue(age, now + 1) : null;
            }
        }
        return null;
    }
}
