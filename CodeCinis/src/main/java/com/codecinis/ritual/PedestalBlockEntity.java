package com.codecinis.ritual;

import com.codecinis.CodeCinis;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lo que guarda el Pedestal de Resonancia: un objeto, un estado y una hora de espera. No tiene {@code tick()}: nada lo
 * revisa. Solo cambia cuando alguien lo usa.
 */
public final class PedestalBlockEntity extends BlockEntity {
    public static final byte QUIET = 0;
    public static final byte AWAKE = 1;

    private ItemStack item = ItemStack.EMPTY;
    private byte state = QUIET;
    /** Hora del mundo desde la que se puede volver a usar. */
    private long ready;

    public PedestalBlockEntity(BlockPos pos, BlockState blockState) {
        super(CodeCinis.PEDESTAL_ENTITY.get(), pos, blockState);
    }

    public ItemStack item() {
        return item;
    }

    public void setItem(ItemStack stack) {
        item = stack;
        changed();
    }

    /** Saca lo que guarda y lo devuelve. */
    public ItemStack take() {
        ItemStack taken = item;
        item = ItemStack.EMPTY;
        changed();
        return taken;
    }

    public byte state() {
        return state;
    }

    public void setState(byte value) {
        state = value;
        changed();
    }

    public boolean resting(long now) {
        return now < ready;
    }

    public void rest(long until) {
        ready = until;
        setChanged();
    }

    /** Guarda y avisa a los juegos que lo ven, para que dibujen lo que tiene encima. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!item.isEmpty()) {
            tag.put("it", item.save(new CompoundTag()));
        }
        tag.putByte("st", state);
        tag.putLong("cd", ready);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        item = tag.contains("it") ? ItemStack.of(tag.getCompound("it")) : ItemStack.EMPTY;
        state = tag.getByte("st");
        ready = tag.getLong("cd");
    }

    /** El objeto se dibuja encima del bloque: la caja de dibujo llega un bloque más arriba. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition, worldPosition.offset(1, 2, 1));
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
