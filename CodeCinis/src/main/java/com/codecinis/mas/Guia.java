package com.codecinis.mas;

import com.codecinis.CodeCinis;
import com.codecinis.core.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.memoria.Memoria;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * El paso a paso del libro. No manda ni bloquea nada: mira lo que cada uno ya hizo y dice que falta probar. Se da por hecho mirando
 * lo que los otros sistemas ya guardan, asi que quien juega hace dias no empieza de cero.
 */
public final class Guia {
    public static final String QUE = "guia";
    /** En el orden en que conviene. El primer numero es la etapa. */
    public record Leccion(String id, int etapa, String capitulo, Predicate<ServerPlayer> hecha) { }
    public static final List<Leccion> TODAS = new ArrayList<>();
    private static void l(int etapa, String id, String capitulo, Predicate<ServerPlayer> p) { TODAS.add(new Leccion(id, etapa, capitulo, p)); }
    static {
        l(0, "conjuro", "@conjuros", p -> Hilo.lee(p, QUE).getInt("lanzo") > 0);
        l(0, "vence", "@botones", p -> p.getStats().getValue(Stats.CUSTOM.get(Stats.MOB_KILLS)) > 0);
        l(0, "duerme", "caminos", p -> p.getStats().getValue(Stats.CUSTOM.get(Stats.SLEEP_IN_BED)) > 0);
        l(0, "pedestal", "caminos", p -> hizo(p, "pedestal_de_resonancia"));
        l(1, "camino", "caminos", p -> clase(p) >= 0 || Hilo.lee(p, "caminos").contains("va"));
        l(1, "clase", "caminos", p -> clase(p) >= 0);
        l(1, "marca", "viajes", p -> !Hilo.lee(p, "viajes").getList("son", Tag.TAG_COMPOUND).isEmpty());
        l(2, "lugar", "lugares", p -> Hilo.lee(p, "lugares").getList("son", Tag.TAG_STRING).size() >= 3);
        l(2, "pueblo", "pueblos", p -> !Hilo.lee(p, "pueblos").getCompound("vistos").isEmpty());
        l(2, "conversa", "cronica", p -> Memoria.paginas(p) > 0);
        l(2, "encargo", "pueblos", p -> { CompoundTag v = Hilo.lee(p, "pueblos").getCompound("vistos"); return v.getAllKeys().stream().anyMatch(k -> v.getCompound(k).getInt("hechos") > 0); });
        l(2, "portador", "portadores", p -> !Hilo.lee(p, "portador").getCompound("c").isEmpty());
        l(3, "carta", "cartas", p -> !Hilo.lee(p, "cartas").getCompound("hay").isEmpty());
        l(3, "arcano", "arcano", p -> Hilo.lee(p, "arcano").getIntArray("vistos").length > 0);
        if (!com.codecinis.core.Edicion.hay()) l(3, "parte", "cuerpos", p -> !Hilo.lee(p, "partes").getCompound("hay").isEmpty() || !ParteItem.lleva(p).isEmpty());
        l(3, "brebaje", "alquimia", p -> tiene(p, "brebaje"));
        l(3, "llama", "caminos", p -> rango(p) >= 1);
        l(4, "duelo", "portadores", p -> Hilo.lee(p, "portador").getInt("v") > 0);
        l(4, "fragua", "caminos", p -> rango(p) >= 2);
        l(4, "corona", "caminos", p -> rango(p) >= 3);
        l(4, "eterna", "caminos", p -> rango(p) >= 4);
    }
    private Guia() { }

    private static int clase(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1); }
    private static int rango(ServerPlayer p) { return clase(p) < 0 ? 0 : p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::tier).orElse(0); }
    private static Item cosa(String id) { return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, id)); }
    private static boolean tiene(ServerPlayer p, String id) { return p.getInventory().countItem(cosa(id)) > 0; }
    private static boolean hizo(ServerPlayer p, String id) { Item i = cosa(id); return p.getStats().getValue(Stats.ITEM_CRAFTED.get(i)) > 0 || p.getStats().getValue(Stats.ITEM_USED.get(i)) > 0 || tiene(p, id); }

    static void conecta() {
        Hilo.atiende(QUE, (p, t) -> { mira(p); cuenta(p, ""); });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.PlayerTickEvent e) -> { if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && p.tickCount % 100 == 60 && p.isAlive() && !p.isSpectator()) { String n = mira(p); if (!n.isEmpty()) cuenta(p, n); } });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { mira(p); cuenta(p, ""); } });
    }
    /** Lanzo un conjuro del libro. */
    public static void lanzo(ServerPlayer p) { CompoundTag t = Hilo.lee(p, QUE); if (t.getInt("lanzo") > 0) return; t.putInt("lanzo", 1); Hilo.guarda(p, QUE, t); }

    /** Anota lo recien hecho. @return la ultima, o vacio. La primera vez calla: eso ya lo sabia. */
    private static String mira(ServerPlayer p) {
        CompoundTag t = Hilo.lee(p, QUE), ya = t.getCompound("ya"); boolean primera = !t.contains("ya"), cambio = primera; String n = "";
        for (Leccion l : TODAS) if (!ya.contains(l.id) && l.hecha.test(p)) { ya.putBoolean(l.id, true); cambio = true; n = l.id; }
        if (cambio) { t.put("ya", ya); Hilo.guarda(p, QUE, t); } return primera ? "" : n;
    }
    private static void cuenta(ServerPlayer p, String nueva) { CompoundTag t = new CompoundTag(); t.put("ya", Hilo.lee(p, QUE).getCompound("ya")); if (!nueva.isEmpty()) t.putString("nueva", nueva); Hilo.a(p, QUE, t); }
}
