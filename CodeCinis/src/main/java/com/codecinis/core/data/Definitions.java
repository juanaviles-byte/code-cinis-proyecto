package com.codecinis.core.data;

import java.util.List;
import net.minecraftforge.event.AddReloadListenerEvent;

/** Acceso al contenido en JSON del juego en marcha. Las pruebas pueden crear su propio {@link Catalog}. */
public final class Definitions {
    public static final Catalog LIVE = new Catalog();
    public static final DefinitionLoader<PageDef> PAGES = LIVE.pages;
    public static final DefinitionLoader<MissionDef> MISSIONS = LIVE.missions;
    public static final DefinitionLoader<MeaningDef> MEANINGS = LIVE.meanings;
    public static final DefinitionLoader<LinesDef> LINES = LIVE.lines;
    public static final DefinitionLoader<ArchetypeDef> ARCHETYPES = LIVE.archetypes;
    public static final DefinitionLoader<RitualDef> RITUALS = LIVE.rituals;
    public static final DefinitionLoader<DialogueDef> DIALOGUES = LIVE.dialogues;
    public static final List<DefinitionLoader<?>> ALL = LIVE.content;

    private Definitions() {
    }

    public static void onReload(AddReloadListenerEvent event) {
        event.addListener(LIVE);
        event.addListener(com.codecinis.core.Secrets.LISTENER);
    }
}
