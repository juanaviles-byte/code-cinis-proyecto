package com.codecinis.bloques;

import com.codecinis.CodeCinis;
import com.codecinis.hilo.Hilo;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.loot.*;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.registries.*;

/**
 * El libro recoge lo que su portador saca. Lo que entrega el bloque, con la suerte y la herramienta ya contadas, pasa directo al
 * inventario: no nace ningun objeto en el suelo. Lo que no cabe cae como siempre. Pasa por la misma puerta que recoger del suelo,
 * para que todo lo que escucha ese momento siga funcionando. Agachado no recoge.
 */
public final class Recoge extends LootModifier {
    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> TIPOS = DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, CodeCinis.ID);
    private static final Codec<Recoge> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> codecStart(i).apply(i, Recoge::new));
    static { TIPOS.register("recoge", () -> CODEC); }
    /** Quien rompe que, en este instante. Lo demas que suelte cosas sin que nadie las saque a mano no entra. */
    private static UUID quien; private static BlockPos donde; private static long cuando;

    private Recoge(net.minecraft.world.level.storage.loot.predicates.LootItemCondition[] c) { super(c); }
    @Override public Codec<? extends IGlobalLootModifier> codec() { return CODEC; }
    public static void conecta(IEventBus bus) { TIPOS.register(bus); MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, Recoge::alRomper); Hilo.atiende("recoge", (p, t) -> { CompoundTag g = Hilo.lee(p, "recoge"); g.putBoolean("no", !t.getBoolean("si")); Hilo.guarda(p, "recoge", g); }); }

    private static void alRomper(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p) || p instanceof FakePlayer || p.isCreative() || p.isShiftKeyDown() || Hilo.lee(p, "recoge").getBoolean("no")) { quien = null; return; }
        quien = p.getUUID(); donde = e.getPos().immutable(); cuando = p.serverLevel().getGameTime();
    }

    @Override protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> sale, LootContext c) {
        if (quien == null || sale.isEmpty() || !(c.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof ServerPlayer p) || !p.getUUID().equals(quien) || p.serverLevel().getGameTime() != cuando) return sale;
        BlockState s = c.getParamOrNull(LootContextParams.BLOCK_STATE); Vec3 o = c.getParamOrNull(LootContextParams.ORIGIN); if (s == null || o == null || !BlockPos.containing(o).equals(donde)) return sale;
        ObjectArrayList<ItemStack> queda = new ObjectArrayList<>(); int entro = 0;
        for (ItemStack x : sale) {
            int antes = x.getCount(); if (antes == 0) continue; ItemEntity e = new ItemEntity(p.level(), p.getX(), p.getY(), p.getZ(), x.copy()); e.setNoPickUpDelay(); e.playerTouch(p);
            ItemStack r = e.isRemoved() ? ItemStack.EMPTY : e.getItem(); entro += antes - r.getCount(); if (!r.isEmpty()) queda.add(r);
        }
        if (entro > 0) { CompoundTag t = new CompoundTag(); t.putLong("p", donde.asLong()); t.putInt("q", p.getId()); for (ServerPlayer v : p.serverLevel().players()) if (v == p || v.distanceToSqr(o) < 256) Hilo.a(v, "recoge", t); }
        return queda;
    }
}
