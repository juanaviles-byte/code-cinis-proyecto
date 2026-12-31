package com.codecinis.alchemy;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.Pillar;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.data.ArchetypeDef;
import com.codecinis.core.data.Definitions;
import com.codecinis.story.StoryNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * La clase Gran Alquimista en el juego. Hoy solo se llega a ella con {@link #become}: el Pedestal de Resonancia y el
 * Alambique de Campo, que son el camino que fija la bitácora, todavía no están construidos (docs/noche/lobo.md).
 */
public final class GrandAlchemist {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "gran_alquimista");
    /** El número fijo de la clase, por si sus datos no cargaron. */
    private static final int NUMBER = 2;

    private GrandAlchemist() {
    }

    public static int number() {
        ArchetypeDef def = Definitions.ARCHETYPES.get(ID);
        return def == null ? NUMBER : def.number();
    }

    public static boolean is(Player player) {
        return player.getCapability(PlayerDataEvents.DATA).map(data -> data.archetype() == number()).orElse(false);
    }

    /**
     * Vuelve Gran Alquimista a ese jugador, le da su matraz si no lo lleva y avisa a su juego para que cambie el libro y la
     * barra. Si ya lo era, solo repone el matraz. Falso si no tiene datos.
     */
    public static boolean become(ServerPlayer player) {
        CodeCinisPlayerData data = player.getCapability(PlayerDataEvents.DATA).orElse(null);
        if (data == null) {
            return false;
        }
        if (data.archetype() != number()) {
            ArchetypeDef def = Definitions.ARCHETYPES.get(ID);
            int pillars = def == null ? Pillar.ALQUIMIA.bit() : def.pillars().stream().mapToInt(Pillar::bit).reduce(0, (a, b) -> a | b);
            // Lo que era antes queda como origen y como eco: así el lobo lo recordará.
            data.evolveTo(number(), pillars);
            CodeCinisColecciones all = CodeCinisColecciones.get(player.server);
            all.of(player.getUUID()).reachRank(number(), 0);
            all.setDirty();
        }
        if (!player.getInventory().contains(new ItemStack(CodeCinis.FLASK.get()))) {
            player.getInventory().add(new ItemStack(CodeCinis.FLASK.get()));
        }
        StoryNetwork.sendClass(player);
        return true;
    }
}
