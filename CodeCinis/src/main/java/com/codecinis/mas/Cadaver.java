package com.codecinis.mas;

import com.codecinis.core.*;
import com.codecinis.core.partes.Partes;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Un cuerpo vencido. Queda un rato en el suelo y con las tijeras se le saca una parte por corte. La unica sangre del mod es la del corte. */
public final class Cadaver extends Entity {
    private static final EntityDataAccessor<String> RECETA = SynchedEntityData.defineId(Cadaver.class, EntityDataSerializers.STRING);
    static final int DURA = 1800, CORTES = 2;
    private int cortes; public float escala = 1;
    public Cadaver(EntityType<? extends Cadaver> t, Level l) { super(t, l); }
    void de(String criatura, LivingEntity q) { entityData.set(RECETA, Partes.junta(Partes.entera(criatura))); setPos(q.position()); setYRot(q.yBodyRot); }
    public String[] receta() { return Partes.separa(entityData.get(RECETA)); }
    @Override protected void defineSynchedData() { entityData.define(RECETA, ""); }
    @Override public void tick() {
        super.tick(); if (!isNoGravity()) setDeltaMovement(getDeltaMovement().add(0, -.04, 0)); move(MoverType.SELF, getDeltaMovement()); setDeltaMovement(getDeltaMovement().multiply(.6, .9, .6));
        if (level() instanceof ServerLevel l) { if (tickCount > DURA) { polvo(l); discard(); } else if (tickCount % 40 == 0 && Materia.es(l.getBlockState(blockPosition()), Materia.Tipo.ESPORA)) { l.setBlock(blockPosition(), Blocks.RED_MUSHROOM.defaultBlockState(), 3); polvo(l); discard(); } }
    }
    private void polvo(ServerLevel l) { l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Registro.MATERIA.get(0).get().defaultBlockState()), getX(), getY() + .2, getZ(), 30, .5, .1, .5, 0); if (l.random.nextInt(3) == 0 && l.getBlockState(blockPosition()).isAir()) l.setBlock(blockPosition(), Materia.hay(Materia.Tipo.CENIZA, 1), 3); }

    @Override public InteractionResult interact(Player p, InteractionHand m) {
        ItemStack s = p.getItemInHand(m); if (!(s.getItem() instanceof ShearsItem)) { if (!level().isClientSide && m == InteractionHand.MAIN_HAND) p.displayClientMessage(Component.translatable("codecinis.partes.tijeras"), true); return m == InteractionHand.MAIN_HAND ? InteractionResult.sidedSuccess(level().isClientSide) : InteractionResult.PASS; }
        if (p instanceof ServerPlayer sp && corta(sp)) s.hurtAndBreak(2, p, x -> x.broadcastBreakEvent(m)); return InteractionResult.sidedSuccess(level().isClientSide);
    }
    /** La parte que queda mas cerca de donde apunta. */
    private boolean corta(ServerPlayer p) {
        String[] r = receta(); Vec3 ojo = p.getEyePosition(), mira = p.getLookAngle(), ad = Vec3.directionFromRotation(0, getYRot() + 180), lado = Vec3.directionFromRotation(0, getYRot() + 90); int mejor = -1; double d = 9;
        // Tendido, la cabeza queda a un lado y las patas al otro.
        double[][] en = {{0, 0}, {.95, 0}, {.35, .45}, {.35, -.45}, {-.75, 0}, {.1, 0}};
        for (int i = 0; i < 6; i++) { if (r[i].isEmpty()) continue; Vec3 q = position().add(0, .2, 0).add(ad.scale(en[i][0])).add(lado.scale(en[i][1])).subtract(ojo); double x = q.cross(mira).lengthSqr() + (i == 5 ? .02 : 0); if (x < d) { d = x; mejor = i; } }
        if (mejor < 0) return false; String id = r[mejor]; r[mejor] = ""; entityData.set(RECETA, Partes.junta(r)); com.codecinis.pulso.Pulso.corto(p, id); cortes++;
        ServerLevel l = (ServerLevel) level(); Vec3 q = position().add(ad.scale(en[mejor][0])).add(lado.scale(en[mejor][1])); l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()), q.x, q.y + .25, q.z, 14, .12, .08, .12, 0); ParteItem.cae(p, q, id);
        l.playSound(null, blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1, .7F); l.playSound(null, blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, .6F, .7F);
        p.displayClientMessage(Component.translatable("codecinis.partes.sacas", Partes.de(id).nombre()), true); boolean queda = false; for (String x : r) queda |= !x.isEmpty(); if (!queda || cortes >= CORTES) { polvo(l); discard(); } return true;
    }
    @Override public boolean isPickable() { return true; }
    @Override protected void readAdditionalSaveData(CompoundTag t) { entityData.set(RECETA, t.getString("receta")); tickCount = t.getInt("edad"); cortes = t.getInt("cortes"); }
    @Override protected void addAdditionalSaveData(CompoundTag t) { t.putString("receta", entityData.get(RECETA)); t.putInt("edad", tickCount); t.putInt("cortes", cortes); }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
