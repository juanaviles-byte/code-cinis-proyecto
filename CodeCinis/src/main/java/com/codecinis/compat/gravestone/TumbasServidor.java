package com.codecinis.compat.gravestone;

import com.codecinis.core.tumba.AvisoTumba;
import com.codecinis.core.tumba.MarcaTumba;
import com.mojang.logging.LogUtils;
import de.maxhenkel.gravestone.GraveUtils;
import de.maxhenkel.gravestone.corelib.death.Death;
import de.maxhenkel.gravestone.corelib.death.PlayerDeathEvent;
import de.maxhenkel.gravestone.tileentity.GraveStoneTileEntity;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;

/**
 * Solo se carga si Gravestone está instalado: ver {@code Tumbas}. Nunca toca los objetos ni los datos de la otra parte.
 */
public final class TumbasServidor {
    private static final Logger LOG = LogUtils.getLogger();
    /** En los datos del jugador que pasan de un cuerpo al siguiente. */
    private static final String ULTIMA = "codecinis_ultima_tumba";

    private final Function<ServerPlayer, MarcaTumba> clase;
    private final BiConsumer<ServerPlayer, UUID> reabre;
    /** Todo ocurre seguido en el hilo del servidor, dentro del mismo aviso: basta con uno. */
    private BlockPos lugar;

    public TumbasServidor(Function<ServerPlayer, MarcaTumba> clase, BiConsumer<ServerPlayer, UUID> reabre) {
        this.clase = clase;
        this.reabre = reabre;
    }

    /** Antes de que Gravestone ponga la tumba: con su misma cuenta, dónde va a quedar. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void antes(PlayerDeathEvent e) {
        lugar = null;
        try {
            BlockPos p = GraveUtils.getGraveStoneLocation(e.getPlayer().level(), e.getDeath().getBlockPos());
            lugar = p == null ? null : p.immutable();
        } catch (Throwable t) {
            LOG.warn("No se pudo prever dónde queda la tumba; se verá la de siempre", t);
        }
    }

    /**
     * Después de que la puso. El {@code try} es obligatorio: si algo saliera de aquí, Gravestone se saltaría el paso de
     * vaciar lo que cae al suelo, y los objetos quedarían a la vez en la tumba y en el suelo.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void despues(PlayerDeathEvent e) {
        try {
            if (lugar == null || !(e.getPlayer().level().getBlockEntity(lugar) instanceof GraveStoneTileEntity tumba)
                    || !tumba.getDeath().getId().equals(e.getDeath().getId())) return;
            MarcaTumba marca = clase.apply(e.getPlayer());
            if (marca != null) {
                tumba.getPersistentData().putLong(MarcaTumba.CLAVE, marca.empaca());
                tumba.setChanged();
            }
            guardado(e.getPlayer()).putUUID(ULTIMA, e.getDeath().getId());
        } catch (Throwable t) {
            LOG.warn("No se pudo anotar la clase en la tumba; se verá la de siempre", t);
        } finally {
            lugar = null;
        }
    }

    /** Mirarla con el botón de usar. No cancela nada: Gravestone sigue diciendo quién y cuándo. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void toca(PlayerInteractEvent.RightClickBlock e) {
        avisa(e.getEntity(), e.getLevel(), e.getPos());
    }

    /** Romperla. Llega antes de que se quite el bloque, así que todavía se puede leer de quién es. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void rompe(BlockEvent.BreakEvent e) {
        avisa(e.getPlayer(), e.getLevel(), e.getPos());
    }

    private void avisa(Player quien, LevelAccessor mundo, BlockPos pos) {
        if (!(quien instanceof ServerPlayer p) || quien instanceof FakePlayer) return;
        try {
            if (!(mundo.getBlockEntity(pos) instanceof GraveStoneTileEntity tumba)) return;
            Death d = tumba.getDeath();
            CompoundTag datos = guardado(p);
            UUID ultima = datos.hasUUID(ULTIMA) ? datos.getUUID(ULTIMA) : null;
            if (!AvisoTumba.reabre(p.getUUID(), d.getPlayerUUID(), d.getId(), ultima)) return;
            datos.remove(ULTIMA);
            reabre.accept(p, d.getId());
        } catch (Throwable t) {
            LOG.warn("No se pudo avisar que se tocó la tumba", t);
        }
    }

    private static CompoundTag guardado(Player p) {
        CompoundTag raiz = p.getPersistentData();
        if (!raiz.contains(Player.PERSISTED_NBT_TAG)) raiz.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return raiz.getCompound(Player.PERSISTED_NBT_TAG);
    }
}
