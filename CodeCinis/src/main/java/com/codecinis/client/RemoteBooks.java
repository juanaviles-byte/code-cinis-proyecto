package com.codecinis.client;

import com.codecinis.book.BookLooks;
import com.codecinis.client.fx.Fx;
import com.codecinis.client.libro.Actor;
import com.codecinis.client.libro.Library;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.magic.Spells;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;

/**
 * Los libros de los demás jugadores que están a la vista. El servidor cuenta cómo está cada uno ({@link BookLooks}) y aquí
 * solo se anima: flota guardado o abierto, muestra su par de páginas, su Brasa, y lanza o se niega cuando su dueño lo
 * hace. Son dos jugadores: a lo más hay uno. Si nadie más está a la vista no hace nada.
 */
public final class RemoteBooks {
    private static final class Remote {
        BookLooks.Look look;
        final Actor actor = new Actor();
    }

    private static final Map<Integer, Remote> ALL = new HashMap<>();

    private RemoteBooks() {
    }

    public static void accept(BookLooks.Look look) {
        if (!look.carried()) {
            ALL.remove(look.entity());
            return;
        }
        ALL.computeIfAbsent(look.entity(), id -> new Remote()).look = look;
    }

    /** El libro de ese jugador lanza una página (0) o se niega (1). */
    public static void gesture(int entity, int kind, int page, int uses) {
        Remote remote = ALL.get(entity);
        if (remote == null) {
            return;
        }
        if (kind == 1) {
            remote.actor.refuse();
            return;
        }
        remote.actor.style = Fx.styleFor(Library.aspectOf(uses));
        remote.actor.castAs(Spells.page(page).map(def -> Library.gesture(def.id().toString())).orElse(0));
    }

    static void tick(@Nullable ClientLevel level) {
        if (ALL.isEmpty()) {
            return;
        }
        for (Iterator<Map.Entry<Integer, Remote>> all = ALL.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<Integer, Remote> entry = all.next();
            if (level == null || level.getEntity(entry.getKey()) == null) {
                // Ya no está a la vista. Si vuelve, el servidor manda su libro de nuevo.
                all.remove();
                continue;
            }
            BookLooks.Look look = entry.getValue().look;
            Actor actor = entry.getValue().actor;
            actor.book = Library.bookOf(look.archetype());
            actor.thickness = LiveBook.thicknessOf(look.pages());
            actor.rank = 1;
            String otro = com.codecinis.client.libros.OtrosLibros.deOtro(entry.getKey());
            actor.otro = otro == null ? "" : otro.substring(1);
            actor.otraEtapa = otro == null ? 1 : otro.charAt(0) - '0';
            actor.wantOpen = look.active();
            actor.emberLeft = look.ember() / (float) BookLooks.EMBER_STEPS;
            actor.dullTarget = look.ember() == 0 ? 1 : 0;
            if (!actor.busy()) {
                actor.leftGlyph = LiveBook.glyph(look.left());
                actor.rightGlyph = LiveBook.glyph(look.right());
            }
            actor.leftAspect = look.left() == CodeCinisPlayerData.NO_PAGE ? 0 : Library.aspectOf(look.leftUses());
            actor.rightAspect = look.right() == CodeCinisPlayerData.NO_PAGE ? 0 : Library.aspectOf(look.rightUses());
            actor.tick();
        }
    }

    /** El libro de ese jugador, si lo lleva y está a la vista. */
    @Nullable
    static Actor actor(int entity) {
        Remote remote = ALL.get(entity);
        return remote == null ? null : remote.actor;
    }

    public static int count() {
        return ALL.size();
    }

    static void forget() {
        ALL.clear();
    }
}
