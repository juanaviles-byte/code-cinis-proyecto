package com.codecinis.herreria;

import com.codecinis.CodeCinis;
import com.codecinis.book.CodeCinisItem;
import com.codecinis.core.herreria.Forjada;
import com.codecinis.ritual.PedestalBlockEntity;
import com.codecinis.ritual.Rituals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * El Fogón, la primera etapa de la herrería: el Pedestal con el libro puesto y, a cinco bloques o menos, un alto horno, un
 * yunque y un caldero con agua. Es para todas las clases. No hay bloques nuevos, y el lugar se revisa solo al abrirlo y al
 * templar. Todo lo que el jugador prueba antes de templar ocurre en su pantalla: equivocarse no gasta metal. El metal se
 * cobra recién al templar, y ahí el servidor revisa la pieza entera.
 */
public final class Fogon {
    public static final int CERCA = 5;
    public static final int HORNO = 1, YUNQUE = 2, AGUA = 4, TODO = 7;
    /** Por qué no se puede templar: la pieza no vale, falta algo del lugar o falta metal. */
    public static final int VALE = 0, MALA = 1, LUGAR = 2, MATERIALES = 3;
    /** Los lingotes de cada metal, en el orden de los materiales de la herrería: hierro, cobre y oro. */
    public static final Item[] LINGOTE = {Items.IRON_INGOT, Items.COPPER_INGOT, Items.GOLD_INGOT};
    private static final String TEMPLADAS = "codecinis_templadas";

    private Fogon() { }

    /** Qué hay cerca del Pedestal. Si se pide, deja en {@code agua} dónde está el caldero. */
    static int estaciones(ServerLevel l, BlockPos pedestal, @Nullable BlockPos[] agua) {
        int hay = 0;
        for (BlockPos p : BlockPos.betweenClosed(pedestal.offset(-CERCA, -2, -CERCA), pedestal.offset(CERCA, 3, CERCA))) {
            if (!com.codecinis.mas.Cargado.esta(l, p)) continue;
            BlockState s = l.getBlockState(p);
            if (s.is(Blocks.BLAST_FURNACE)) hay |= HORNO;
            else if (s.is(BlockTags.ANVIL)) hay |= YUNQUE;
            else if (s.is(Blocks.WATER_CAULDRON)) {
                hay |= AGUA;
                if (agua != null) agua[0] = p.immutable();
            }
            if (hay == TODO && (agua == null || agua[0] != null)) break;
        }
        return hay;
    }

    private static int[] lingotes(ServerPlayer p) {
        int[] n = new int[LINGOTE.length];
        for (int i = 0; i < n.length; i++) n[i] = p.getAbilities().instabuild ? 64 : Math.min(64, p.getInventory().countItem(LINGOTE[i]));
        return n;
    }

    /**
     * Mano vacía sobre el Pedestal vacío, con el libro encima: si hay algo de la herrería cerca, se abre el Fogón, y la
     * pantalla muestra qué falta. Falso si no hay nada de la herrería: entonces el Pedestal sigue como siempre.
     */
    public static boolean abre(ServerPlayer p, BlockPos pedestal) {
        if (!CodeCinisItem.isCarriedBy(p)) return false;
        int hay = estaciones(p.serverLevel(), pedestal, null);
        if (hay == 0) return false;
        int[] n = lingotes(p);
        RedHerreria.abre(p, pedestal, hay, n[0], n[1], n[2]);
        return true;
    }

    /** Templar: el único momento en que el Fogón cambia algo. Revisa todo de nuevo y, si vale, cobra el metal y entrega el arma. */
    public static void templa(ServerPlayer p, BlockPos pedestal, byte[] bytes) {
        ServerLevel l = p.serverLevel();
        BlockPos[] agua = new BlockPos[1];
        Forjada f = Forjada.lee(bytes);
        if (revisa(p, pedestal, f, agua) != VALE) {
            // Algo cambió mientras forjaba: no se cobra nada y la pantalla vuelve a los moldes con lo que hay ahora.
            int[] tiene = lingotes(p);
            RedHerreria.templada(p, false, new byte[0]);
            RedHerreria.abre(p, pedestal, estaciones(l, pedestal, null), tiene[0], tiene[1], tiene[2]);
            return;
        }
        RedHerreria.templada(p, cobra(p, f, agua[0]), f.bytes());
    }

    /**
     * El pedido de una app: lo mismo que templar con el mando, en el Pedestal más cercano (a ocho bloques como mucho; no
     * recorre bloques para encontrarlo). No avisa a la pantalla del Fogón: la respuesta viaja con el pedido.
     *
     * @return {@link #VALE} si cobró y entregó; si no, {@link #MALA}, {@link #LUGAR} o {@link #MATERIALES}, sin gastar nada
     */
    public static int forja(ServerPlayer p, @Nullable Forjada f) {
        PedestalBlockEntity cerca = Rituals.nearest(p.serverLevel(), p.blockPosition());
        if (cerca == null) return f == null ? MALA : LUGAR;
        BlockPos[] agua = new BlockPos[1];
        int no = revisa(p, cerca.getBlockPos(), f, agua);
        if (no == VALE) cobra(p, f, agua[0]);
        return no;
    }

    /**
     * Revisa la pieza, el lugar y el metal, en ese orden, sin cambiar nada. Lo comparten el mando y los pedidos de las apps.
     * Si vale, deja en {@code agua} dónde está el caldero.
     */
    private static int revisa(ServerPlayer p, BlockPos pedestal, @Nullable Forjada f, BlockPos[] agua) {
        if (f == null) return MALA;
        ServerLevel l = p.serverLevel();
        if (!p.isAlive() || p.distanceToSqr(pedestal.getX() + .5, pedestal.getY() + .5, pedestal.getZ() + .5) > 64 || !com.codecinis.mas.Cargado.esta(l, pedestal)
                || !l.getBlockState(pedestal).is(CodeCinis.PEDESTAL.get()) || !CodeCinisItem.isCarriedBy(p) || estaciones(l, pedestal, agua) != TODO || agua[0] == null) return LUGAR;
        int[] falta = new int[LINGOTE.length], tiene = lingotes(p);
        for (int parte = 0; parte < 3; parte++) falta[f.metal(parte)] += Forjada.LINGOTES[parte];
        for (int i = 0; i < falta.length; i++) if (falta[i] > tiene[i]) return MATERIALES;
        return VALE;
    }

    /** Cobra el metal, gasta el agua y entrega el arma. Solo después de {@link #revisa}. Verdadero la primera vez que templa esa punta. */
    private static boolean cobra(ServerPlayer p, Forjada f, BlockPos agua) {
        ServerLevel l = p.serverLevel();
        if (!p.getAbilities().instabuild) {
            int[] falta = new int[LINGOTE.length];
            for (int parte = 0; parte < 3; parte++) falta[f.metal(parte)] += Forjada.LINGOTES[parte];
            for (int i = 0; i < falta.length; i++) {
                Item lingote = LINGOTE[i];
                if (falta[i] > 0) p.getInventory().clearOrCountMatchingItems(s -> s.is(lingote), falta[i], p.inventoryMenu.getCraftSlots());
            }
        }
        LayeredCauldronBlock.lowerFillLevel(l.getBlockState(agua), l, agua);
        l.sendParticles(ParticleTypes.CLOUD, agua.getX() + .5, agua.getY() + 1.1, agua.getZ() + .5, 16, .25, .2, .25, .02);
        if (!com.codecinis.sonido.Sonidos.suena(l, agua, "fogon.templa")) l.playSound(null, agua, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .8F, 1);
        ItemStack arma = ArmaForjadaItem.de(f);
        com.codecinis.mas.Herreria.deClase(p, arma, f.metal(0));
        if (!p.getInventory().add(arma)) p.drop(arma, false);
        // La primera vez que templa cada punta: solo cambia cómo se ve el vapor.
        CompoundTag propio = p.getPersistentData();
        if (!propio.contains(Player.PERSISTED_NBT_TAG)) propio.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag guardado = propio.getCompound(Player.PERSISTED_NBT_TAG);
        int ya = guardado.getByte(TEMPLADAS);
        boolean primera = (ya >> f.punta & 1) == 0;
        if (primera) guardado.putByte(TEMPLADAS, (byte) (ya | 1 << f.punta));
        return primera;
    }
}
