package com.codecinis.mas;

import com.codecinis.CodeCinis;
import com.codecinis.core.Edicion;
import com.codecinis.viva.Lista;
import java.nio.file.Path;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.resource.PathPackResources;

/** Lo que cambia en el mundo cuando la partida es de una sola clase: que recetas hay y que edificios nacen. */
public final class EdicionDelMundo {
    private static Map<String, Integer> clases;
    private EdicionDelMundo() { }
    /** Una cosa o una receta nuestra que aqui no va. */
    public static boolean esconde(String cosa) { if (!Edicion.hay()) return false; if (clases == null) { Map<String, Integer> m = new HashMap<>(); for (Lista l : Lista.values()) m.put(l.name().toLowerCase(Locale.ROOT), l.numero); clases = m; } return Edicion.esconde(cosa, clases); }

    public static void conecta(IEventBus bus) { if (!Edicion.hay()) return; MinecraftForge.EVENT_BUS.register(EdicionDelMundo.class); bus.addListener(EdicionDelMundo::alBuscar); }
    /** Un paquete que viene adentro y solo se pone en estas partidas: unos datos y unos textos. */
    private static void alBuscar(AddPackFindersEvent e) {
        Path a = ModList.get().getModFileById(CodeCinis.ID).getFile().findResource("ediciones/una"); Pack k = Pack.readMetaAndCreate("codecinis_una", Component.literal("Code Cinis"), true, id -> new PathPackResources(id, true, a), e.getPackType(), Pack.Position.TOP, PackSource.BUILT_IN); if (k != null) e.addRepositorySource(c -> c.accept(k));
    }
    @SubscribeEvent public static void alPartir(ServerAboutToStartEvent e) { var m = e.getServer().getRecipeManager(); var l = m.getRecipes().stream().filter(r -> !r.getId().getNamespace().equals(CodeCinis.ID) || !esconde(r.getId().getPath()) && !esconde(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(r.getResultItem(e.getServer().registryAccess()).getItem()).getPath())).toList(); m.replaceRecipes(new ArrayList<>(l)); }
}
