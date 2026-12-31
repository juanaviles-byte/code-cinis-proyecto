package com.codecinis.story;

import com.codecinis.CodeCinis;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * ¿Hay algo construido cerca? Lo pregunta el fuego de las misiones antes de nacer, una sola vez por hecho y nunca por tick.
 * Cuenta como construcción una aldea, cualquier bloque con contenido (cofres, hornos, camas, carteles) y los bloques de la
 * lista {@code codecinis:construccion}, que se amplía con datos. No cuentan un panal silvestre ni un generador de monstruos:
 * no los construyó nadie.
 */
public final class Builds {
    public static final TagKey<Block> BUILT = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "construccion"));
    /** Secciones de 16 bloques hasta la aldea más cercana que ya cuentan como «cerca». */
    private static final int VILLAGE_SECTIONS = 3;
    private static final int CONTENT_RADIUS = 24;
    private static final int CONTENT_HEIGHT = 10;
    private static final int BLOCK_RADIUS = 10;
    private static final int BLOCK_HEIGHT = 4;
    /** Cada llama que avanza respeta lo construido a esta distancia: dos bloques a los lados y uno arriba y abajo. */
    private static final int CLOSE_RADIUS = 2;
    private static final int CLOSE_HEIGHT = 1;

    private Builds() {
    }

    public static boolean near(ServerLevel level, BlockPos center) {
        if (level.isCloseToVillage(center, VILLAGE_SECTIONS)) {
            return true;
        }
        for (int cx = center.getX() - CONTENT_RADIUS >> 4; cx <= center.getX() + CONTENT_RADIUS >> 4; cx++) {
            for (int cz = center.getZ() - CONTENT_RADIUS >> 4; cz <= center.getZ() + CONTENT_RADIUS >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity content : chunk.getBlockEntities().values()) {
                    BlockPos pos = content.getBlockPos();
                    // Un panal silvestre o un generador de monstruos no los construyó nadie.
                    if (Math.abs(pos.getY() - center.getY()) <= CONTENT_HEIGHT && pos.closerThan(center, CONTENT_RADIUS + CONTENT_HEIGHT)
                            && !content.getBlockState().is(Blocks.BEE_NEST) && !content.getBlockState().is(Blocks.SPAWNER)) {
                        return true;
                    }
                }
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-BLOCK_RADIUS, -BLOCK_HEIGHT, -BLOCK_RADIUS),
                center.offset(BLOCK_RADIUS, BLOCK_HEIGHT, BLOCK_RADIUS))) {
            if (level.isLoaded(pos) && level.getBlockState(pos).is(BUILT)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A dos bloques de ese hay algo construido: el fuego de las misiones no lo toca. Lo mira cada llama al avanzar, así no
     * quema las flores de un jardín aunque haya nacido lejos de la casa.
     */
    public static boolean close(ServerLevel level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-CLOSE_RADIUS, -CLOSE_HEIGHT, -CLOSE_RADIUS),
                pos.offset(CLOSE_RADIUS, CLOSE_HEIGHT, CLOSE_RADIUS))) {
            if (level.isLoaded(near) && level.getBlockState(near).is(BUILT)) {
                return true;
            }
        }
        return false;
    }
}
