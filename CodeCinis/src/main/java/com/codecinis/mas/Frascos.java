package com.codecinis.mas;

import com.codecinis.core.Notas;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.*;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.network.NetworkHooks;

/** El frasco, el polvo y el mortero. */
public final class Frascos {
    private Frascos() { }
    private static Component nota(int n) { return Component.translatable("codecinis.nota." + Notas.CLAVE[n]); }

    /** Beber; agachado, lanzar; con un arma en la otra mano, untarla; sobre un cultivo, regar; sobre lo tuyo, darselo. */
    static final class Brebaje extends Item {
        Brebaje(Properties p) { super(p); }
        @Override public Component getName(ItemStack s) { int[] n = s.hasTag() ? s.getTag().getIntArray("son") : new int[0]; if (n.length < 3) return super.getName(s); return n[0] == n[1] ? Component.translatable("codecinis.brebaje.uno", nota(n[0])) : Component.translatable("codecinis.brebaje.dos", nota(n[0]), nota(n[1])); }
        @Override public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) { int[] n = s.hasTag() ? s.getTag().getIntArray("son") : new int[0]; if (n.length < 3) return; t.add(Component.translatable("codecinis.nota." + Notas.CLAVE[n[0]] + ".bien").withStyle(ChatFormatting.GOLD)); if (n[1] != n[0]) t.add(Component.translatable("codecinis.nota." + Notas.CLAVE[n[1]] + ".bien").withStyle(ChatFormatting.GOLD)); if (n[2] >= 0) t.add(Component.translatable("codecinis.brebaje.cobra", Component.translatable("codecinis.nota." + Notas.CLAVE[n[2]] + ".mal")).withStyle(ChatFormatting.GRAY)); t.add(Component.translatable("codecinis.brebaje.clase." + s.getTag().getInt("clase")).withStyle(ChatFormatting.DARK_AQUA)); if (s.getTag().getBoolean("turbio")) t.add(Component.translatable("codecinis.brebaje.turbio").withStyle(ChatFormatting.DARK_GREEN)); }
        @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.DRINK; } @Override public int getUseDuration(ItemStack s) { return 28; }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand m) {
            ItemStack s = p.getItemInHand(m), otra = p.getItemInHand(m == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND); if (!s.hasTag()) return InteractionResultHolder.pass(s); boolean lava = s.getTag().getInt("base") == 3;
            if (Herreria.arma(otra) && !p.isShiftKeyDown()) { if (!l.isClientSide) { CompoundTag t = s.getTag().copy(); t.putInt("usos", 25); otra.getOrCreateTag().put("temple", t); l.playSound(null, p.blockPosition(), SoundEvents.HONEY_BLOCK_PLACE, SoundSource.PLAYERS, 1, 1.2F); p.displayClientMessage(Component.translatable("codecinis.alquimia.unta"), true); gasta(p, s); } return InteractionResultHolder.sidedSuccess(p.getItemInHand(m), l.isClientSide); }
            if (p.isShiftKeyDown() || lava) { l.playSound(null, p.blockPosition(), SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS, .5F, .5F); if (!l.isClientSide) { Lanzado x = new Lanzado(l, p); x.setItem(s.copyWithCount(1)); x.shootFromRotation(p, p.getXRot(), p.getYRot(), -12, .9F, .6F); l.addFreshEntity(x); if (!p.getAbilities().instabuild) s.shrink(1); } return InteractionResultHolder.sidedSuccess(s, l.isClientSide); }
            return ItemUtils.startUsingInstantly(l, p, m);
        }
        private static void gasta(Player p, ItemStack s) { if (p.getAbilities().instabuild) return; s.shrink(1); ItemStack f = new ItemStack(Items.GLASS_BOTTLE); if (!p.getInventory().add(f)) p.drop(f, false); }
        @Override public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity q) { if (q instanceof ServerPlayer p) { CompoundTag t = s.getTag().copy(); gasta(p, s); Alquimia.bebe(p, t); } return s; }
        @Override public InteractionResult interactLivingEntity(ItemStack s, Player p, LivingEntity q, InteractionHand m) { if (!(q instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID()) || q instanceof com.codecinis.maestro.Esbirro || q instanceof Player) || p.isShiftKeyDown()) return InteractionResult.PASS; if (p instanceof ServerPlayer sp) { CompoundTag t = p.getItemInHand(m).getTag().copy(); gasta(p, p.getItemInHand(m)); Alquimia.da(sp, q, t); } return InteractionResult.sidedSuccess(p.level().isClientSide); }
        @Override public InteractionResult useOn(UseOnContext c) { BlockState b = c.getLevel().getBlockState(c.getClickedPos()); if (!(b.getBlock() instanceof CropBlock) && !b.is(Blocks.FARMLAND)) return InteractionResult.PASS; if (c.getLevel() instanceof ServerLevel l && c.getPlayer() != null) { Alquimia.riega(l, c.getClickedPos(), 3); l.playSound(null, c.getClickedPos(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 1, 1); gasta(c.getPlayer(), c.getItemInHand()); } return InteractionResult.sidedSuccess(c.getLevel().isClientSide); }
    }
    static final class Polvo extends Item {
        Polvo(Properties p) { super(p); }
        @Override public Component getName(ItemStack s) { int[] v = s.hasTag() ? s.getTag().getIntArray("notas") : new int[0]; return v.length < 8 ? super.getName(s) : Component.translatable("codecinis.polvo", nota(Notas.orden(v)[0])); }
    }
    public static final class Lanzado extends ThrowableItemProjectile {
        Lanzado(EntityType<? extends Lanzado> t, Level l) { super(t, l); } Lanzado(Level l, LivingEntity q) { super(Registro.LANZADO.get(), q, l); }
        @Override protected Item getDefaultItem() { return Registro.BREBAJE.get(); } @Override protected float getGravity() { return .05F; }
        @Override protected void onHit(HitResult h) { super.onHit(h); if (level().isClientSide) return; ItemStack s = getItem(); if (getOwner() instanceof ServerPlayer p && s.hasTag()) Alquimia.rompe(p, h.getLocation(), s.getTag()); discard(); }
        @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    }
    static final class Mortero extends Block {
        private static final VoxelShape F = Block.box(3, 0, 3, 13, 9, 13); Mortero(Properties p) { super(p); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos b, CollisionContext c) { return F; }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos b, Player p, InteractionHand m, BlockHitResult h) {
            ItemStack x = p.getItemInHand(m); int[] v = Alquimia.notas(x); if (v == null || x.is(Registro.POLVO.get())) { if (!l.isClientSide && m == InteractionHand.MAIN_HAND) p.displayClientMessage(Component.translatable("codecinis.alquimia.mortero"), true); return InteractionResult.sidedSuccess(l.isClientSide); }
            // Moler afina: la nota principal sube y salen dos partes de una cosa.
            if (!l.isClientSide) { int[] o = Notas.orden(v); int q = Math.min(3, v[o[1]]); v[o[0]] += q; v[o[1]] -= q; ItemStack r = new ItemStack(Registro.POLVO.get(), 2); r.getOrCreateTag().putIntArray("notas", v); r.getTag().putInt("color", Notas.color(v)); if (!p.getAbilities().instabuild) x.shrink(1); if (!p.getInventory().add(r)) p.drop(r, false); l.playSound(null, b, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, .6F, 1.4F); } return InteractionResult.sidedSuccess(l.isClientSide);
        }
    }
}
