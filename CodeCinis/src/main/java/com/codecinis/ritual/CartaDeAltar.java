package com.codecinis.ritual;

import com.codecinis.CodeCinis;
import com.codecinis.book.CodeCinisItem;
import com.codecinis.herreria.Fogon;
import com.codecinis.hilo.Hilo;
import com.codecinis.mas.Registro;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
import org.jetbrains.annotations.Nullable;

/**
 * El altar guardado en una carta. Con el libro encima, una carta en blanco sobre el Pedestal lo imprime con lo que le da la
 * herrería: su horno, su yunque y su caldero, uno de cada uno. La misma carta lo vuelve a poner y queda en blanco otra vez.
 * Todo o nada: si algo no cabe, no se mueve ningún bloque y la carta sigue llena.
 */
public final class CartaDeAltar extends Item {
    private static final DeferredRegister<Item> OBJETOS = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID);
    public static final RegistryObject<Item> CARTA = OBJETOS.register("carta_del_altar", CartaDeAltar::new);
    private static final String GUARDA = "altar", MIRA = "mira";
    /** Para confirmar hay que volver a usarla antes de este tiempo. */
    private static final int SEGURO = 100;
    private static final Map<UUID, long[]> PREGUNTA = new HashMap<>();
    private record Cosa(BlockPos lugar, BlockState estado, @Nullable CompoundTag dentro) { }

    private CartaDeAltar() { super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.UNCOMMON)); }
    public static void conecta(IEventBus bus) { OBJETOS.register(bus); net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> PREGUNTA.remove(e.getEntity().getUUID())); }

    // ------------------------------------------------------------------ guardar

    /** El Pedestal y, de cada cosa de la herrería, la que tiene más cerca. */
    private static List<BlockPos> suyos(ServerLevel l, BlockPos pedestal) {
        BlockPos[] q = new BlockPos[3];
        for (BlockPos b : BlockPos.betweenClosed(pedestal.offset(-Fogon.CERCA, -2, -Fogon.CERCA), pedestal.offset(Fogon.CERCA, 3, Fogon.CERCA))) {
            if (!com.codecinis.mas.Cargado.esta(l, b)) continue; int n = clase(l.getBlockState(b)); if (n < 0) continue;
            // Un caldero con agua le gana a uno vacío.
            if (q[n] == null || peso(l, b, pedestal) < peso(l, q[n], pedestal)) q[n] = b.immutable();
        }
        List<BlockPos> s = new ArrayList<>(); s.add(pedestal.immutable()); for (BlockPos b : q) if (b != null) s.add(b); return s;
    }
    private static int clase(BlockState s) { return s.is(Blocks.BLAST_FURNACE) ? 0 : s.is(BlockTags.ANVIL) ? 1 : s.is(Blocks.WATER_CAULDRON) || s.is(Blocks.CAULDRON) ? 2 : -1; }
    private static double peso(ServerLevel l, BlockPos b, BlockPos p) { return b.distSqr(p) + (l.getBlockState(b).is(Blocks.CAULDRON) ? 1000 : 0); }

    /** Usó una carta en blanco sobre el Pedestal. La primera vez dice qué se va; la segunda, lo guarda. */
    static void imprime(ServerPlayer p, BlockPos b, InteractionHand m) {
        ServerLevel l = p.serverLevel(); long t = l.getGameTime(); ItemStack s = p.getItemInHand(m); if (!s.is(Registro.CARTA.get())) return;
        if (!CodeCinisItem.isCarriedBy(p)) { di(p, "libro"); return; }
        List<BlockPos> son = suyos(l, b); for (BlockPos x : son) if (!l.mayInteract(p, x) || !p.mayBuild()) { di(p, "ajeno"); return; }
        long[] antes = PREGUNTA.get(p.getUUID()); int sello = son.hashCode();
        if (antes == null || antes[0] != b.asLong() || antes[1] != sello || t - antes[2] > SEGURO || t < antes[2]) { PREGUNTA.put(p.getUUID(), new long[] {b.asLong(), sello, t}); di(p, "pregunta", lista(son.stream().map(x -> l.getBlockState(x)).toList())); l.playSound(null, b, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, .8F, 1.2F); return; }
        PREGUNTA.remove(p.getUUID());
        ListTag g = new ListTag(); List<BlockState> eran = new ArrayList<>();
        for (BlockPos x : son) {
            BlockState q = l.getBlockState(x); eran.add(q); CompoundTag c = new CompoundTag(); BlockPos d = x.subtract(b); c.putIntArray("d", new int[] {d.getX(), d.getY(), d.getZ()}); c.put("e", NbtUtils.writeBlockState(q instanceof BlockState && q.hasProperty(PedestalBlock.AWAKE) && q.getBlock() instanceof PedestalBlock ? q.setValue(PedestalBlock.AWAKE, false) : q));
            BlockEntity e = l.getBlockEntity(x); if (e != null) c.put("n", e.saveWithoutMetadata()); g.add(c);
        }
        ItemStack carta = new ItemStack(CARTA.get()); CompoundTag n = new CompoundTag(); n.put("son", g); n.putInt(MIRA, p.getDirection().get2DDataValue()); carta.getOrCreateTag().put(GUARDA, n);
        // Ya está escrito. Ahora se van los bloques, vaciados antes: ni sueltan lo de adentro ni queda en una ventana abierta.
        for (int i = son.size() - 1; i >= 0; i--) { BlockPos x = son.get(i); if (l.getBlockEntity(x) instanceof Container c) c.clearContent(); if (l.getBlockEntity(x) instanceof PedestalBlockEntity c) c.take(); l.removeBlockEntity(x); l.setBlock(x, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL); }
        s.shrink(1); if (s.isEmpty()) p.setItemInHand(m, carta); else da(p, carta);
        for (int i = 0; i < son.size(); i++) { l.levelEvent(2001, son.get(i), Block.getId(eran.get(i))); CompoundTag v = new CompoundTag(); v.putLong("p", son.get(i).asLong()); v.putInt("q", p.getId()); for (ServerPlayer x : l.players()) if (x == p || x.distanceToSqr(son.get(i).getCenter()) < 256) Hilo.a(x, "recoge", v); }
        l.playSound(null, b, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 1, .8F); l.playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, .7F); di(p, "guardado");
    }
    /** Con la mochila llena cae a sus pies y no se apaga. En creativo, el juego borra lo que no cabe diciendo que entró: por eso se mira antes. */
    private static void da(ServerPlayer p, ItemStack s) { if (p.getInventory().getFreeSlot() >= 0 && p.getInventory().add(s) && s.isEmpty()) return; ItemEntity e = p.drop(s, false); if (e != null) { e.setUnlimitedLifetime(); e.setInvulnerable(true); e.setNoPickUpDelay(); } }

    // ------------------------------------------------------------------ poner

    private static List<Cosa> lee(ServerLevel l, ItemStack s, BlockPos en, Direction mira) {
        List<Cosa> r = new ArrayList<>(); if (!s.hasTag() || !s.getTag().contains(GUARDA, 10)) return r; CompoundTag n = s.getTag().getCompound(GUARDA);
        Rotation g = Rotation.values()[Math.floorMod(mira.get2DDataValue() - n.getInt(MIRA), 4)]; ListTag t = n.getList("son", 10); HolderGetter<Block> b = l.holderLookup(Registries.BLOCK);
        for (int i = 0; i < t.size(); i++) { CompoundTag c = t.getCompound(i); int[] d = c.getIntArray("d"); if (d.length != 3) continue; BlockState q = NbtUtils.readBlockState(b, c.getCompound("e")); if (q.isAir()) continue; r.add(new Cosa(en.offset(new BlockPos(d[0], d[1], d[2]).rotate(g)), q.rotate(l, en, g), c.contains("n", 10) ? c.getCompound("n") : null)); }
        return r;
    }
    private static boolean cabe(ServerPlayer p, ServerLevel l, BlockPos b, BlockState q, Set<BlockPos> ya, boolean vacio) {
        if (ya.contains(b) || !l.isInWorldBounds(b) || !com.codecinis.mas.Cargado.esta(l, b) || !l.getWorldBorder().isWithinBounds(b) || !l.mayInteract(p, b)) return false; BlockState s = l.getBlockState(b);
        if (vacio ? !s.isAir() : !s.canBeReplaced()) return false; BlockState abajo = l.getBlockState(b.below());
        return (ya.contains(b.below()) || abajo.isFaceSturdy(l, b.below(), Direction.UP)) && !ya.contains(b.above()) && l.isUnobstructed(q, b, CollisionContext.of(p)) && q.canSurvive(l, b);
    }

    @Override public InteractionResult useOn(UseOnContext c) {
        if (!(c.getPlayer() instanceof ServerPlayer p) || !(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        ItemStack s = c.getItemInHand(); BlockPos en = new BlockPlaceContext(c).getClickedPos(); List<Cosa> son = lee(l, s, en, p.getDirection());
        if (son.isEmpty()) { di(p, "vacia"); return InteractionResult.CONSUME; } if (!CodeCinisItem.isCarriedBy(p)) { di(p, "libro"); return InteractionResult.CONSUME; } if (!p.mayBuild()) { di(p, "ajeno"); return InteractionResult.CONSUME; }
        // Primero se busca lugar para todo. Lo que no cabe donde estaba va al hueco libre más cercano, sin salir de la herrería.
        Set<BlockPos> ya = new LinkedHashSet<>(); List<Cosa> van = new ArrayList<>();
        for (int i = 0; i < son.size(); i++) {
            Cosa x = son.get(i); BlockPos b = cabe(p, l, x.lugar, x.estado, ya, false) ? x.lugar : i == 0 ? null : hueco(p, l, en, x, ya);
            if (b == null) { di(p, "nocabe", x.estado.getBlock().getName()); l.playSound(null, en, SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, .5F, .8F); return InteractionResult.CONSUME; }
            ya.add(b); van.add(new Cosa(b, x.estado, x.dentro));
        }
        List<BlockSnapshot> antes = new ArrayList<>(); boolean bien = true;
        for (Cosa x : van) {
            BlockSnapshot f = BlockSnapshot.create(l.dimension(), l, x.lugar); antes.add(f);
            if (!l.setBlock(x.lugar, x.estado, Block.UPDATE_ALL) || !l.getBlockState(x.lugar).is(x.estado.getBlock()) || ForgeEventFactory.onBlockPlace(p, f, Direction.UP)) { bien = false; break; }
        }
        // Lo de adentro entra al final, cuando ya no hay vuelta atrás: así deshacer nunca lo bota ni lo repite.
        if (!bien) { for (int i = antes.size() - 1; i >= 0; i--) { l.removeBlockEntity(antes.get(i).getPos()); antes.get(i).restore(true, false); } di(p, "nocabe", CodeCinis.PEDESTAL.get().getName()); return InteractionResult.CONSUME; }
        for (Cosa x : van) if (x.dentro != null && l.getBlockEntity(x.lugar) != null) { BlockEntity e = l.getBlockEntity(x.lugar); e.load(x.dentro.copy()); e.setChanged(); l.sendBlockUpdated(x.lugar, x.estado, x.estado, 3); }
        p.setItemInHand(c.getHand(), new ItemStack(Registro.CARTA.get()));
        for (Cosa x : van) { l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, x.estado), x.lugar.getX() + .5, x.lugar.getY() + .4, x.lugar.getZ() + .5, 24, .35, .3, .35, .02); SoundType q = x.estado.getSoundType(l, x.lugar, p); l.playSound(null, x.lugar, q.getPlaceSound(), SoundSource.BLOCKS, .8F, q.getPitch() * .8F); }
        l.playSound(null, en, SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 1, .7F); di(p, "puesto"); Memoria.confirma(p, "altar_puesto", null, l.dimension().location() + " " + en.getX() + " " + en.getY() + " " + en.getZ());
        return InteractionResult.CONSUME;
    }
    @Nullable private static BlockPos hueco(ServerPlayer p, ServerLevel l, BlockPos en, Cosa x, Set<BlockPos> ya) {
        BlockPos mejor = null; for (BlockPos b : BlockPos.betweenClosed(en.offset(-Fogon.CERCA, -2, -Fogon.CERCA), en.offset(Fogon.CERCA, 3, Fogon.CERCA))) if ((mejor == null || b.distSqr(x.lugar) < mejor.distSqr(x.lugar)) && b.distSqr(en) >= 2 && cabe(p, l, b, x.estado, ya, true)) mejor = b.immutable(); return mejor;
    }

    // ------------------------------------------------------------------ lo que dice

    private static Component lista(List<BlockState> l) { net.minecraft.network.chat.MutableComponent c = Component.empty(); for (int i = 0; i < l.size(); i++) { if (i > 0) c.append(", "); c.append(l.get(i).getBlock().getName()); } return c; }
    private static void di(ServerPlayer p, String k, Object... con) { p.displayClientMessage(Component.translatable("codecinis.altar." + k, con), true); }
    @Override public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("codecinis.altar.dice").withStyle(net.minecraft.ChatFormatting.GRAY)); if (!s.hasTag()) return; ListTag g = s.getTag().getCompound(GUARDA).getList("son", 10);
        for (int i = 0; i < g.size(); i++) { CompoundTag c = g.getCompound(i); Block b = BuiltInRegistries.BLOCK.get(new net.minecraft.resources.ResourceLocation(c.getCompound("e").getString("Name"))); t.add(Component.literal("· ").append(b.getName()).withStyle(net.minecraft.ChatFormatting.DARK_GRAY)); CompoundTag q = c.getCompound("n").getCompound("it"); if (!q.isEmpty() && !ItemStack.of(q).isEmpty()) t.add(Component.literal("  ").append(ItemStack.of(q).getHoverName()).withStyle(net.minecraft.ChatFormatting.DARK_GRAY)); }
    }
    /** En el suelo no se apaga con los minutos ni la rompe una explosión: adentro va algo de su dueño. */
    @Override public boolean onEntityItemUpdate(ItemStack s, ItemEntity e) { if (!e.level().isClientSide && e.getAge() < 40 && e.tickCount % 20 == 1) { e.setUnlimitedLifetime(); e.setInvulnerable(true); } return false; }
    @Override public boolean isFoil(ItemStack s) { return false; }
}
