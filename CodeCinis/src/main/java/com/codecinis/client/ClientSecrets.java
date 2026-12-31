package com.codecinis.client;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * Lo que este jugador todavía no debe ver en JEI ni en Jade. Lo dice el servidor; aquí solo se guarda. No usa nada de
 * esos mods: son ellos, si están instalados, los que vienen a preguntar.
 */
public final class ClientSecrets {
    private static final Set<ResourceLocation> ITEMS = new HashSet<>();
    private static final Set<ResourceLocation> BLOCKS = new HashSet<>();
    private static final Set<ResourceLocation> ENTITIES = new HashSet<>();
    private static Runnable onChange = () -> { };

    private ClientSecrets() {
    }

    public static void accept(Collection<ResourceLocation> items, Collection<ResourceLocation> blocks, Collection<ResourceLocation> entities) {
        ITEMS.clear();
        ITEMS.addAll(items);
        BLOCKS.clear();
        BLOCKS.addAll(blocks);
        ENTITIES.clear();
        ENTITIES.addAll(entities);
        onChange.run();
    }

    /** Al salir de un mundo no queda nada oculto del mundo anterior. */
    static void forget() {
        accept(Set.of(), Set.of(), Set.of());
    }

    public static boolean hidesItem(ResourceLocation id) {
        return ITEMS.contains(id) || BLOCKS.contains(id);
    }

    public static boolean hidesBlock(ResourceLocation id) {
        return BLOCKS.contains(id);
    }

    public static boolean hidesEntity(ResourceLocation id) {
        return ENTITIES.contains(id);
    }

    public static Set<ResourceLocation> items() {
        Set<ResourceLocation> all = new HashSet<>(ITEMS);
        all.addAll(BLOCKS);
        return all;
    }

    /** JEI pide que le avisen cuando cambia la lista. */
    public static void listen(Runnable listener) {
        onChange = listener;
    }
}
