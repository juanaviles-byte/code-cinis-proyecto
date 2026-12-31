package com.codecinis.pulso;

import com.codecinis.core.pulso.Costumbres;
import java.util.List;
import net.minecraft.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/** Tela y placas cosidas. Aprende de lo que te pasa: dos costumbres que ayudan y una mana. No pega mas ni se dice en voz alta. */
public final class Peto extends ArmorItem {
    private static final ArmorMaterial TELA = new ArmorMaterial() {
        @Override public int getDurabilityForType(Type t) { return 260; } @Override public int getDefenseForType(Type t) { return 6; } @Override public int getEnchantmentValue() { return 12; } @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(ItemTags.WOOL); } @Override public String getName() { return "codecinis:peto_que_aprende"; } @Override public float getToughness() { return 0; } @Override public float getKnockbackResistance() { return 0; }
    };
    Peto() { super(TELA, Type.CHESTPLATE, new Item.Properties()); }
    static int sabe(ItemStack s) { return s.hasTag() ? s.getTag().getInt("sabe") : 0; }
    private static ItemStack de(LivingEntity q) { ItemStack s = q.getItemBySlot(EquipmentSlot.CHEST); return s.getItem() instanceof Peto ? s : ItemStack.EMPTY; }
    /** Le pasa algo mas. Verdadero si con eso se le quedo la costumbre. */
    private static void nota(ServerPlayer p, ItemStack s, Costumbres c) {
        int sabe = sabe(s); if (!Pulso.tiene(p) || !c.cabe(sabe)) return; CompoundTag t = s.getOrCreateTag(), v = t.getCompound("van"); int n = v.getInt(c.id) + 1; if (n < c.veces) { v.putInt(c.id, n); t.put("van", v); return; }
        v.remove(c.id); t.put("van", v); t.putInt("sabe", sabe | 1 << c.ordinal()); Pulso.di(p, "peto.aprende", Component.translatable("codecinis.pulso.peto." + c.id)); Pulso.suena(p, SoundEvents.ARMOR_EQUIP_LEATHER, 1, .8F); com.codecinis.memoria.Memoria.confirma(p, "peto_aprende", null, c.id);
    }
    @SubscribeEvent(priority = EventPriority.LOW) public static void alDoler(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; ItemStack s = de(p); if (s.isEmpty()) return; int k = sabe(s); DamageSource d = e.getSource(); Costumbres c = d.is(DamageTypeTags.IS_FALL) ? Costumbres.CAIDA : d.is(DamageTypeTags.IS_FIRE) ? Costumbres.FUEGO : d.getEntity() instanceof LivingEntity q && q != p && !(q instanceof Player) ? Costumbres.GOLPE : null; if (c == null) return;
        if (Costumbres.sabe(k, c)) e.setAmount(e.getAmount() * (1 - (c == Costumbres.CAIDA ? Costumbres.CAIDA_QUITA : c == Costumbres.FUEGO ? Costumbres.FUEGO_QUITA : Costumbres.GOLPE_QUITA))); else nota(p, s, c);
    }
    @SubscribeEvent public static void alComer(LivingEntityUseItemEvent.Finish e) { if (!(e.getEntity() instanceof ServerPlayer p) || !e.getItem().isEdible()) return; ItemStack s = de(p); if (s.isEmpty()) return; if (Costumbres.sabe(sabe(s), Costumbres.COME)) queja(p, .9F); else nota(p, s, Costumbres.COME); }
    private static void queja(ServerPlayer p, float t) { p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, .9F, t * (.9F + p.getRandom().nextFloat() * .2F)); }
    @Override public void onArmorTick(ItemStack s, Level l, Player q) {
        if (!(q instanceof ServerPlayer p) || p.tickCount % 20 != 13) return; int k = sabe(s); long h = l.getDayTime() % 24000;
        if (p.isSprinting()) { if (Costumbres.sabe(k, Costumbres.CORRE)) { if (p.getRandom().nextInt(3) == 0) queja(p, .55F); } else if (p.tickCount % 100 == 13) nota(p, s, Costumbres.CORRE); }
        if (p.isUnderWater()) { if (Costumbres.sabe(k, Costumbres.FONDO)) { if (p.tickCount % 40 == 13) p.setAirSupply(Math.min(p.getMaxAirSupply(), p.getAirSupply() + 20)); } else if (p.getAirSupply() < p.getMaxAirSupply() / 2 && p.tickCount % 60 == 13) nota(p, s, Costumbres.FONDO); }
        if (h >= 18000 && h < 18020 && l.canSeeSky(p.blockPosition())) { if (Costumbres.sabe(k, Costumbres.NOCHE)) queja(p, .4F); else nota(p, s, Costumbres.NOCHE); }
    }
    @Override public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> d, TooltipFlag f) { int k = sabe(s); if (k == 0) d.add(Component.translatable("codecinis.pulso.peto.nada").withStyle(ChatFormatting.GRAY)); for (Costumbres c : Costumbres.values()) if (Costumbres.sabe(k, c)) d.add(Component.translatable("codecinis.pulso.peto." + c.id).withStyle(c.mana ? ChatFormatting.DARK_RED : ChatFormatting.GRAY)); }
    @Override public String getArmorTexture(ItemStack s, Entity e, EquipmentSlot q, String tipo) { return "codecinis:textures/models/armor/peto_que_aprende_" + Math.min(3, Integer.bitCount(sabe(s))) + ".png"; }
}
