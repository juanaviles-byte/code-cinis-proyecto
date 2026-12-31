package com.codecinis.metal.cartas;

import com.codecinis.metal.core.*;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** El almacen comun. Toda clase que se transforma o invoca guarda aqui sus criaturas, y las saca de aqui. Una carta esta en un solo lugar a la vez. */
public final class Mazo {
    /** Como llego la carta. Lo nuevo, al final. */
    public enum Via { CORROMPIDA, ALMA, AMIGA, LEIDA, FORJADA, INVOCADA }
    /** En que anda la carta ahora. */
    public enum Uso { LIBRE, CUERPO, PARTE, INVOCADA }
    public static final class Carta { public final String especie; public Via via; public int nivel = 1; public Uso uso = Uso.LIBRE; public long descansa; Predicate<ServerPlayer> sigue; Carta(String e, Via v) { especie = e; via = v; } }
    private static final Map<UUID, Map<String, Carta>> DE = new HashMap<>();
    private Mazo() { }

    private static CompoundTag caja(Player p) { CompoundTag r = p.getPersistentData(), n = r.getCompound(Player.PERSISTED_NBT_TAG); r.put(Player.PERSISTED_NBT_TAG, n); return n; }
    public static Map<String, Carta> de(Player p) { return DE.computeIfAbsent(p.getUUID(), u -> lee(caja(p).getList("cartas", Tag.TAG_COMPOUND))); }
    private static Map<String, Carta> lee(ListTag l) { Map<String, Carta> m = new LinkedHashMap<>(); for (int i = 0; i < l.size(); i++) { CompoundTag n = l.getCompound(i); String e = n.getString("especie"); if (e.isEmpty()) continue; Carta c = new Carta(e, Via.values()[Math.floorMod(n.getInt("via"), Via.values().length)]); c.nivel = Math.max(1, Math.min(3, n.getInt("nivel"))); c.descansa = n.getLong("descansa"); m.put(e, c); } return m; }
    /** El uso no se guarda: al volver al mundo, toda carta esta en el libro. */
    private static void guarda(ServerPlayer p) { ListTag l = new ListTag(); for (Carta c : de(p).values()) { CompoundTag n = new CompoundTag(); n.putString("especie", c.especie); n.putInt("via", c.via.ordinal()); n.putInt("nivel", c.nivel); n.putLong("descansa", c.descansa); l.add(n); } caja(p).put("cartas", l); RedCartas.avisa(p); }

    /** Guarda una criatura. Si ya estaba, sube de nivel hasta tres. Devuelve el nivel, o 0 si ya no podia subir. */
    public static int guarda(ServerPlayer p, String especie, Via via) { Carta c = de(p).get(especie); if (c == null) { de(p).put(especie, new Carta(especie, via)); guarda(p); return 1; } if (c.nivel >= 3) return 0; c.nivel++; guarda(p); return c.nivel; }
    public static String especie(Entity e) { return EntityType.getKey(e.getType()).toString(); }
    public static boolean tiene(Player p, String especie) { return de(p).containsKey(especie); }
    /** Nadie parte sin cuerpo: el zombi es de todos. */
    public static boolean abre(Player p, String parte) { return parte.equals("-") || parte.equals("zombi") || de(p).values().stream().anyMatch(c -> Especie.abre(c.especie).contains(parte)); }
    public static boolean abre(Player p, com.codecinis.core.cuerpos.Cuerpo f) { return abre(p, f.id()); }
    public static boolean abre(Player p, Cuerpo6 c) { for (int z = 0; z < 6; z++) if (!abre(p, c.parte(z))) return false; return true; }
    /** La mejor carta libre y descansada que da esa parte. */
    public static Carta libre(ServerPlayer p, String parte) { long t = p.level().getGameTime(); return de(p).values().stream().filter(c -> c.uso == Uso.LIBRE && c.descansa <= t && Especie.abre(c.especie).contains(parte)).max(Comparator.comparingInt(c -> c.nivel)).orElse(null); }
    /** Saca la carta del libro mientras se cumpla «sigue»: cuando deja de cumplirse, vuelve sola. Falso si ya esta afuera o descansa. */
    public static boolean toma(ServerPlayer p, String especie, Uso uso, Predicate<ServerPlayer> sigue) { Carta c = de(p).get(especie); if (c == null || uso == Uso.LIBRE || c.uso != Uso.LIBRE || c.descansa > p.level().getGameTime()) return false; c.uso = uso; c.sigue = sigue; RedCartas.avisa(p); return true; }
    /** La carta vuelve al libro. Si la criatura cayo, descansa. */
    public static void vuelve(ServerPlayer p, String especie, int ticks) { Carta c = de(p).get(especie); if (c == null || c.uso == Uso.LIBRE) return; c.uso = Uso.LIBRE; if (ticks > 0) c.descansa = p.level().getGameTime() + ticks; guarda(p); }
    @SubscribeEvent public static void alPasar(net.minecraftforge.event.TickEvent.PlayerTickEvent x) { if (x.phase != net.minecraftforge.event.TickEvent.Phase.END || !(x.player instanceof ServerPlayer p) || p.tickCount % 5 != 0) return; var m = DE.get(p.getUUID()); if (m == null) return; for (Carta c : List.copyOf(m.values())) if (c.uso != Uso.LIBRE && !c.sigue.test(p)) vuelve(p, c.especie, 0); }
    /** El cuerpo entero que da una criatura: de lo que abre, lo ultimo que tenga torso. */
    public static String cuerpo(String especie) { String r = null; for (String s : Especie.abre(especie)) if (Especie.entera(s) != null) r = s; return r; }
    /** Con esto en verdadero, el aparato solo deja entrar en formas que tengan carta. */
    public static boolean EXIGE = false;
    /** Solo pruebas. */
    public static void todas(ServerPlayer p) { for (String e : Especie.todas()) if (!tiene(p, e)) de(p).put(e, new Carta(e, Via.LEIDA)); guarda(p); }

    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent x) { if (x.getEntity() instanceof ServerPlayer p) { DE.remove(p.getUUID()); RedCartas.avisa(p); } }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent x) { DE.remove(x.getEntity().getUUID()); }
    @SubscribeEvent public static void alVolver(PlayerEvent.PlayerRespawnEvent x) { if (x.getEntity() instanceof ServerPlayer p) { for (Carta c : de(p).values()) c.uso = Uso.LIBRE; RedCartas.avisa(p); } }
}
