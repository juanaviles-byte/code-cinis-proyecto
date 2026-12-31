package com.codecinis.core.data;

import com.codecinis.hilo.Hilo;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.OnDatapackSyncEvent;

/**
 * Las páginas se leen solo donde corre el mundo. Quien entra a la partida de otro no las tiene, y su libro salía en blanco aunque
 * sus conjuros estuvieran guardados. Por eso el anfitrión se las cuenta al entrar y cada vez que se recargan los datos.
 */
public final class PaginasDelAnfitrion {
    private static final String QUE = "paginas";

    private PaginasDelAnfitrion() {
    }

    /** Se llama una vez, al armar el mod. */
    public static void conecta() {
        Hilo.escucha(QUE, t -> {
            Definitions.PAGES.recibe(lee(t));
            LogUtils.getLogger().info("Code Cinis: el anfitrión mandó {} páginas", Definitions.PAGES.all().size());
        });
    }

    public static void alSincronizar(OnDatapackSyncEvent event) {
        CompoundTag t = escribe(Definitions.PAGES.all());
        if (event.getPlayer() != null) {
            envia(event.getPlayer(), t);
        } else {
            event.getPlayerList().getPlayers().forEach(player -> envia(player, t));
        }
    }

    /** A quien hospeda no: su juego y su mundo ya comparten las mismas páginas. */
    private static void envia(ServerPlayer player, CompoundTag t) {
        if (player.connection != null && !player.connection.connection.isMemoryConnection()) {
            Hilo.a(player, QUE, t);
        }
    }

    static CompoundTag escribe(Collection<PageDef> pages) {
        ListTag list = new ListTag();
        pages.forEach(page -> PageDef.CODEC.encodeStart(NbtOps.INSTANCE, page)
                .resultOrPartial(e -> LogUtils.getLogger().error("Code Cinis: no se pudo enviar {}: {}", page.id(), e)).ifPresent(list::add));
        CompoundTag t = new CompoundTag();
        t.put("son", list);
        return t;
    }

    static List<PageDef> lee(CompoundTag t) {
        List<PageDef> pages = new ArrayList<>();
        for (Tag one : t.getList("son", Tag.TAG_COMPOUND)) {
            PageDef.CODEC.parse(NbtOps.INSTANCE, one)
                    .resultOrPartial(e -> LogUtils.getLogger().error("Code Cinis: llegó una página que no se entiende: {}", e)).ifPresent(pages::add);
        }
        return pages;
    }
}
