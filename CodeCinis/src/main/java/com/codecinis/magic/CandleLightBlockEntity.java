package com.codecinis.magic;

import com.codecinis.CodeCinis;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Lo único que recuerda una luz de Candil: cuándo nació. Con eso su llama sabe crecer, respirar y apagarse. No hace nada por tick. */
public final class CandleLightBlockEntity extends BlockEntity {
    private long born;
    /** Cuánto había usado Candil quien la encendió: solo cambia cómo nace la llama. */
    private int uses;

    public CandleLightBlockEntity(BlockPos pos, BlockState state) {
        super(CodeCinis.CANDLE_LIGHT_ENTITY.get(), pos, state);
    }

    public long born() {
        return born;
    }

    public int uses() {
        return uses;
    }

    void setUses(int count) {
        uses = Math.max(0, Math.min(255, count));
        setChanged();
    }

    void setBorn(long gameTime) {
        born = gameTime;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("nace", born);
        tag.putByte("usos", (byte) uses);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        born = tag.getLong("nace");
        uses = tag.getByte("usos") & 0xFF;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(0.5);
    }
}
