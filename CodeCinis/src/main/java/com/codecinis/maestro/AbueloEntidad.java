package com.codecinis.maestro;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Quien era, de quien es y desde cuando. */
public final class AbueloEntidad extends BlockEntity {
    private UUID de; private CompoundTag ficha = new CompoundTag(); private int nacio; private float mira;
    /** Lo pone el dibujo: suelta un grano cuando respira. */ public static java.util.function.BiConsumer<AbueloEntidad, RandomSource> aire = (a, r) -> { };
    public AbueloEntidad(BlockPos b, BlockState s) { super(RegistroMaestro.ABUELO_DATOS.get(), b, s); }
    void pone(UUID u, CompoundTag f, int dia, float hacia) { mira = hacia; de = u; ficha = f; nacio = dia; setChanged(); level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); }
    boolean es(UUID u) { return u.equals(de); }
    @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel l) RedDelSuelo.esta(l, worldPosition); }
    @Override public void setRemoved() { super.setRemoved(); if (level instanceof ServerLevel l) RedDelSuelo.falta(l, worldPosition); }
    void suelta(ServerLevel l) { if (de != null && !ficha.isEmpty()) { CompoundTag f = ficha; ficha = new CompoundTag(); Red.suelta(l, de, f); } }
    void respira(RandomSource r) { aire.accept(this, r); }
    public int hongo() { return ficha.getByte("hg"); } public int nacio() { return nacio; } /** Hacia donde quedo mirando, en grados. */ public float mira() { return mira; }
    @Override protected void saveAdditional(CompoundTag t) { super.saveAdditional(t); if (de != null) t.putUUID("de", de); t.put("ficha", ficha); t.putInt("nacio", nacio); t.putFloat("mira", mira); }
    @Override public void load(CompoundTag t) { super.load(t); de = t.hasUUID("de") ? t.getUUID("de") : null; ficha = t.getCompound("ficha"); nacio = t.getInt("nacio"); mira = t.getFloat("mira"); }
    @Override public CompoundTag getUpdateTag() { CompoundTag t = new CompoundTag(); CompoundTag f = new CompoundTag(); f.putByte("hg", ficha.getByte("hg")); t.put("ficha", f); t.putInt("nacio", nacio); t.putFloat("mira", mira); if (de != null) t.putUUID("de", de); return t; }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(3, 4, 3); }
}
